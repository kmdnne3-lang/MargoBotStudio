package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotEntity
import com.example.data.local.ManagedUserEntity
import com.example.data.local.MargoDatabase
import com.example.data.local.SystemSettingsEntity
import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.network.TelegramBotApiClient
import com.example.data.repository.AdminReportingAndBackup
import com.example.data.repository.AdminRepository
import com.example.data.repository.BotRepository
import com.example.data.repository.DeployBotRequest
import com.example.data.security.CryptoManager
import com.example.data.security.LogSanitizer
import com.example.data.security.PasswordHasher
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminSection
import com.example.domain.model.ApiResult
import com.example.domain.model.BotPlatform
import com.example.domain.model.ReportType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminPanelEnterpriseTest {

    private lateinit var db: MargoDatabase
    private lateinit var creds: CredentialsStore
    private lateinit var botRepo: BotRepository
    private lateinit var adminRepo: AdminRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, MargoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        creds = CredentialsStore(ctx)
        botRepo = BotRepository(
            credentialsStore = creds,
            botDao = db.deployedBotDao(),
            adminDao = db.adminDao(),
            cloudflareApi = CloudflareApiClient(),
            telegramApi = TelegramBotApiClient(),
            rubikaApi = RubikaBotApiClient()
        )
        adminRepo = AdminRepository(
            adminDao = db.adminDao(),
            botDao = db.deployedBotDao(),
            credentialsStore = creds,
            botRepository = botRepo
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `password hasher crypto manager and log sanitizer protect secrets and inputs`() {
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword("Margo@2026!", salt)
        assertTrue(PasswordHasher.verifyPassword("Margo@2026!", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", salt, hash))

        val secret = "sample_secret_value_for_crypto_test"
        val enc = CryptoManager.encrypt(secret)
        assertNotEquals(secret, enc)
        assertEquals(secret, CryptoManager.decrypt(enc))
        assertTrue(CryptoManager.maskSecret(secret).contains("••••"))

        val fakeTg = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567"
        val fakeRb = "A".repeat(64)
        val sanitized = LogSanitizer.sanitizeLogText("token=$fakeTg and rubika=$fakeRb Bearer token_value_123456")
        assertFalse(sanitized.contains(fakeTg))
        assertFalse(sanitized.contains(fakeRb))
        assertTrue(sanitized.contains("REDACTED"))

        val xssCleaned = LogSanitizer.sanitizeUserInput("<script>alert(1)</script>سلام <b>مارگو</b>")
        assertFalse(xssCleaned.contains("<script>"))
        assertTrue(xssCleaned.contains("سلام"))

        val csvSafe = LogSanitizer.csvEscape("=CMD('calc')")
        assertTrue(csvSafe.startsWith("\"'="))
    }

    @Test
    fun `auth lockout rbac permissions and csrf verification enforce zero trust`() = runTest {
        adminRepo.ensureBootstrapped()
        assertFalse(adminRepo.hasAnyAdmin())
        assertEquals(15, db.adminDao().getAllTemplateConfigs().size)

        val setupRes = adminRepo.setupInitialSuperAdmin("rootadmin", "مدیر کل", "StrongPass!99")
        assertTrue(setupRes is ApiResult.Success)
        val superAuth = (setupRes as ApiResult.Success).data
        val superCtx = AdminMutationContext(superAuth.session.token, superAuth.session.csrfToken)

        // Duplicate initial setup blocked
        val dupSetup = adminRepo.setupInitialSuperAdmin("other", "دوم", "StrongPass!99")
        assertTrue(dupSetup is ApiResult.Error)

        // Create READ_ONLY_ADMIN and USER_MANAGER
        val createRo = adminRepo.createOrUpdateManager(
            superCtx, null, "viewer1", "ناظر", AdminRole.READ_ONLY_ADMIN,
            AdminRole.READ_ONLY_ADMIN.defaultSections, "Viewer!123", true
        )
        assertTrue(createRo is ApiResult.Success)

        val createUm = adminRepo.createOrUpdateManager(
            superCtx, null, "usermgr1", "مدیر کاربر", AdminRole.USER_MANAGER,
            AdminRole.USER_MANAGER.defaultSections, "UserMgr!123", true
        )
        assertTrue(createUm is ApiResult.Success)

        // 5 failed login attempts trigger temporary lockout (429)
        repeat(5) {
            val fail = adminRepo.login("viewer1", "badpass")
            assertTrue(fail is ApiResult.Error)
        }
        val locked = adminRepo.login("viewer1", "Viewer!123")
        assertTrue(locked is ApiResult.Error)
        assertEquals(429, (locked as ApiResult.Error).code)

        // Login as USER_MANAGER
        val umLogin = (adminRepo.login("usermgr1", "UserMgr!123") as ApiResult.Success).data
        val umCtx = AdminMutationContext(umLogin.session.token, umLogin.session.csrfToken)

        // Invalid CSRF rejected
        val badCsrf = adminRepo.saveTemplateConfig(
            AdminMutationContext(superAuth.session.token, "wrong_csrf"),
            db.adminDao().getTemplateConfig("ai_assistant")!!
        )
        assertTrue(badCsrf is ApiResult.Error)
        assertEquals(403, (badCsrf as ApiResult.Error).code)

        // USER_MANAGER blocked from TEMPLATES & ADMINS (403)
        val forbiddenTpl = adminRepo.saveTemplateConfig(
            umCtx,
            db.adminDao().getTemplateConfig("ai_assistant")!!
        )
        assertTrue(forbiddenTpl is ApiResult.Error)
        assertEquals(403, (forbiddenTpl as ApiResult.Error).code)

        // USER_MANAGER allowed on USERS
        db.adminDao().upsertUser(
            ManagedUserEntity(
                userId = "u_99",
                displayName = "کاربر تست",
                platform = "RUBIKA",
                sourceBotIdsCsv = "bot_1"
            )
        )
        val okUserUpdate = adminRepo.updateUserGovernance(umCtx, "u_99", false, 5, 1000, "کاربر VIP", "VIP", 30)
        assertTrue(okUserUpdate is ApiResult.Success)
        assertEquals("VIP", db.adminDao().getUser("u_99")?.subscriptionPlan)
    }

    @Test
    fun `admin api router and reporting plus backup restore work without leaking secrets`() = runTest {
        adminRepo.ensureBootstrapped()
        val superAuth = (adminRepo.setupInitialSuperAdmin("superone", "مدیر کل", "Admin@2026") as ApiResult.Success).data
        val ctx = AdminMutationContext(superAuth.session.token, superAuth.session.csrfToken)

        db.deployedBotDao().upsert(
            DeployedBotEntity(
                id = "bot_t1",
                displayName = "ربات فروشگاه",
                workerName = "margo-store-1",
                workerUrl = "https://margo-store-1.example.workers.dev",
                platformName = BotPlatform.RUBIKA.name,
                templateId = "store_panel",
                telegramToken = "",
                telegramUsername = "",
                rubikaToken = "SECRET_SHOULD_NOT_APPEAR_IN_BACKUP",
                rubikaUsername = "store_test_bot",
                kvNamespaceId = "kv_1",
                adminChatId = "112233",
                aiApiKey = "",
                extraConfigJson = "{}",
                workerScript = "// worker",
                webhookStatusMessage = "متصل",
                lastDeployedAt = System.currentTimeMillis(),
                isActive = true
            )
        )

        // Router endpoints check
        val (dashStatus, dashBody) = adminRepo.apiRouter.dispatch("GET", "/api/admin/dashboard", ctx)
        assertEquals(200, dashStatus)
        assertEquals(15, JSONObject(dashBody).getJSONObject("data").getInt("templatesCount"))

        val (mgrStatus, mgrBody) = adminRepo.apiRouter.dispatch("GET", "/api/admin/managers", ctx)
        assertEquals(200, mgrStatus)
        assertFalse(mgrBody.contains("passwordHash"))
        assertFalse(mgrBody.contains("passwordSalt"))

        val allBots = db.deployedBotDao().observeAll().first()

        // All 9 reports generate non-empty UTF-8 BOM CSV & JSON
        for (type in ReportType.entries) {
            val rep = adminRepo.generateReport(type, allBots)
            assertTrue(rep.csvContent.startsWith("\uFEFF"))
            assertTrue(rep.jsonContent.contains("\"reportType\""))
        }

        // Backup & Restore excludes plaintext tokens
        val bkpRes = adminRepo.createBackup(ctx, "بکاپ تست", allBots)
        assertTrue(bkpRes is ApiResult.Success)
        val snap = (bkpRes as ApiResult.Success).data
        assertFalse(snap.payloadJson.contains("SECRET_SHOULD_NOT_APPEAR_IN_BACKUP"))

        // Mutate settings then restore backup
        adminRepo.updateSystemSettings(ctx, SystemSettingsEntity(systemName = "تغییریافته", maintenanceMode = true))
        val restoreRes = adminRepo.restoreBackup(ctx, snap.payloadJson)
        assertTrue(restoreRes is ApiResult.Success)
        assertEquals("ربات ساز مارگو", db.adminDao().getSettings()?.systemName)
        assertFalse(db.adminDao().getSettings()?.maintenanceMode == true)
    }

    @Test
    fun `deployBot enforces maintenance mode and disabled templates from admin settings`() = runTest {
        adminRepo.ensureBootstrapped()
        val superAuth = (adminRepo.setupInitialSuperAdmin("adm", "ادمین", "Admin@2026") as ApiResult.Success).data
        val ctx = AdminMutationContext(superAuth.session.token, superAuth.session.csrfToken)

        creds.saveCloudflareConfig(
            apiToken = "cf_dummy_token",
            accountId = "acc_123",
            accountName = "Test",
            workersSubdomain = "testsub",
            isVerified = true
        )

        // 1. Maintenance mode blocks deployBot
        adminRepo.updateSystemSettings(ctx, SystemSettingsEntity(maintenanceMode = true))
        val maintOutcome = botRepo.deployBot(
            DeployBotRequest(
                displayName = "تست",
                workerName = "margo-test-1",
                platform = BotPlatform.RUBIKA,
                templateId = "world_war",
                telegramToken = "",
                rubikaToken = "tok",
                adminChatId = "",
                aiApiKey = "",
                extraConfig = emptyMap()
            )
        )
        assertFalse(maintOutcome.success)
        assertTrue(maintOutcome.summaryMessage.contains("تعمیرات"))

        // 2. Disabled template blocks deployBot
        adminRepo.updateSystemSettings(ctx, SystemSettingsEntity(maintenanceMode = false))
        val tplCfg = db.adminDao().getTemplateConfig("world_war")!!
        adminRepo.saveTemplateConfig(ctx, tplCfg.copy(isEnabled = false))

        val disabledOutcome = botRepo.deployBot(
            DeployBotRequest(
                displayName = "تست ۲",
                workerName = "margo-test-2",
                platform = BotPlatform.RUBIKA,
                templateId = "world_war",
                telegramToken = "",
                rubikaToken = "tok",
                adminChatId = "",
                aiApiKey = "",
                extraConfig = emptyMap()
            )
        )
        assertFalse(disabledOutcome.success)
        assertTrue(disabledOutcome.summaryMessage.contains("غیرفعال"))
        assertEquals(15, BotTemplateCatalog.allTemplates.size)
    }
}
