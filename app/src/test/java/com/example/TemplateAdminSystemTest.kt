package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialsStore
import com.example.data.local.MargoDatabase
import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.network.TelegramBotApiClient
import com.example.data.repository.AdminRepository
import com.example.data.repository.BotRepository
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.AdminMutationContext
import com.example.domain.model.AdminRole
import com.example.domain.model.ApiResult
import com.example.domain.model.ReportType
import com.example.domain.model.TemplatePanelTab
import com.example.domain.model.TemplateRegistry
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TemplateAdminSystemTest {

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
    fun `all 15 templates have unique numbered specs namespaces and domain-specific menus`() {
        val catalogIds = BotTemplateCatalog.allTemplates.map { it.id }.toSet()
        val specs = TemplateRegistry.specs
        assertEquals(15, catalogIds.size)
        assertEquals(15, specs.size)
        assertEquals(catalogIds, specs.map { it.templateId }.toSet())

        val numbers = specs.map { it.number }.toSet()
        assertEquals((1..15).toSet(), numbers)

        val namespaces = specs.map { it.namespacePrefix }.toSet()
        assertEquals(15, namespaces.size)
        specs.forEach { sp ->
            val expectedPrefix = "margo:template:${sp.number.toString().padStart(2, '0')}:"
            assertEquals(expectedPrefix, sp.namespacePrefix)
            // Every template must include core tabs + at least 2 domain-specific tabs
            val specializedTabs = sp.menuTabs.filterNot {
                it in setOf(
                    TemplatePanelTab.DASHBOARD,
                    TemplatePanelTab.USERS,
                    TemplatePanelTab.MESSAGES,
                    TemplatePanelTab.SETTINGS,
                    TemplatePanelTab.REPORTS
                )
            }
            assertTrue("Template ${sp.templateId} missing specialized domain tabs", specializedTabs.size >= 2)
        }

        // Verify store_panel menu is genuinely distinct from anon_chat
        val storeTabs = TemplateRegistry.specFor("store_panel").menuTabs.toSet()
        val anonTabs = TemplateRegistry.specFor("anon_chat").menuTabs.toSet()
        assertFalse(storeTabs == anonTabs)
        assertTrue(storeTabs.contains(TemplatePanelTab.STORE_ORDERS))
        assertTrue(anonTabs.contains(TemplatePanelTab.ANON_QUEUE_MATCH))
    }

    @Test
    fun `template module records enforce namespace isolation rbac csrf and change audit`() = runTest {
        adminRepo.ensureBootstrapped()
        val superAuth = (adminRepo.setupInitialSuperAdmin("root", "مدیر کل", "Super@2026!") as ApiResult.Success).data
        val ctx = AdminMutationContext(superAuth.session.token, superAuth.session.csrfToken)

        // Read-only admin blocked from template mutations
        val roRes = adminRepo.createOrUpdateManager(
            ctx, null, "readonly", "ناظر", AdminRole.READ_ONLY_ADMIN,
            AdminRole.READ_ONLY_ADMIN.defaultSections, "Read@2026!", true
        )
        assertTrue(roRes is ApiResult.Success)
        val roAuth = (adminRepo.login("readonly", "Read@2026!") as ApiResult.Success).data
        val roCtx = AdminMutationContext(roAuth.session.token, roAuth.session.csrfToken)

        val blocked = adminRepo.templateWorkspace.saveModuleRecord(
            roCtx, "store_panel", "", null, "DISCOUNT", "OFF20", "۲۰٪ تخفیف", "{}", true
        )
        assertTrue(blocked is ApiResult.Error)
        assertEquals(403, (blocked as ApiResult.Error).code)

        // Super admin creates record in store_panel (Template 13) and quiz (Template 06)
        val savedStore = adminRepo.templateWorkspace.saveModuleRecord(
            ctx, "store_panel", "", null, "DISCOUNT", "MARGO20", "۲۰ درصد تخفیف", """{"percent":20}""", true
        )
        assertTrue(savedStore is ApiResult.Success)
        val storeRec = (savedStore as ApiResult.Success).data
        assertEquals("margo:template:13:", storeRec.namespacePrefix)

        val savedQuiz = adminRepo.templateWorkspace.saveModuleRecord(
            ctx, "entertainment_quiz", "", null, "QUIZ_Q", "پایتخت ایران؟", "تهران", "{}", true
        )
        assertTrue(savedQuiz is ApiResult.Success)

        // Update store record & verify old -> new change history
        val updatedStore = adminRepo.templateWorkspace.saveModuleRecord(
            ctx, "store_panel", "", storeRec.id, "DISCOUNT", "MARGO30", "۳۰ درصد تخفیف", """{"percent":30}""", true
        )
        assertTrue(updatedStore is ApiResult.Success)

        val storeWs = adminRepo.templateWorkspace.loadWorkspace("store_panel", emptyList())
        val anonWs = adminRepo.templateWorkspace.loadWorkspace("anon_chat", emptyList())

        assertEquals(1, storeWs.moduleRecords.size)
        assertEquals("MARGO30", storeWs.moduleRecords.first().title)
        assertEquals(0, anonWs.moduleRecords.size)
        assertTrue(storeWs.changeHistory.any { it.oldValue.contains("MARGO20") && it.newValue.contains("MARGO30") && it.adminName == "مدیر کل" })

        // Test AdminApiRouter /api/admin/templates/{id}/records
        val (postStatus, postBody) = adminRepo.apiRouter.dispatch(
            "POST", "/api/admin/templates/store_panel/records", ctx,
            JSONObject().put("recordType", "INVENTORY").put("title", "کالای نمونه").put("subtitle", "موجودی ۱۰").toString()
        )
        assertEquals(200, postStatus)
        assertTrue(JSONObject(postBody).getBoolean("ok"))

        val (getStatus, getBody) = adminRepo.apiRouter.dispatch("GET", "/api/admin/templates/store_panel/records", ctx)
        assertEquals(200, getStatus)
        assertEquals(2, JSONObject(getBody).getJSONObject("data").getJSONArray("records").length())
    }

    @Test
    fun `template backup restore and per-template reporting operate independently`() = runTest {
        adminRepo.ensureBootstrapped()
        val superAuth = (adminRepo.setupInitialSuperAdmin("root2", "مدیر ارشد", "Super@2026!") as ApiResult.Success).data
        val ctx = AdminMutationContext(superAuth.session.token, superAuth.session.csrfToken)

        // Populate Template 02 (world_war) and Template 14 (support_ticket)
        val ww1 = (adminRepo.templateWorkspace.saveModuleRecord(ctx, "world_war", "", null, "COUNTRY", "🇮🇷 ایران", "نفت +۲۰٪", "{}", true) as ApiResult.Success).data
        adminRepo.templateWorkspace.saveModuleRecord(ctx, "support_ticket", "", null, "CANNED_REPLY", "سلام", "در حال بررسی هستیم", "{}", true)

        // Create backup of world_war
        val bkRes = adminRepo.templateWorkspace.createTemplateBackup(ctx, "world_war", "v1.0-season1")
        assertTrue(bkRes is ApiResult.Success)
        val backup = (bkRes as ApiResult.Success).data
        assertEquals("margo:template:02:", backup.namespacePrefix)
        assertTrue(backup.payloadJson.contains("MARGO_TPL_BACKUP_V1"))

        // Mutate world_war (delete record + change config)
        adminRepo.templateWorkspace.deleteModuleRecord(ctx, "world_war", ww1.id)
        assertEquals(0, db.adminDao().getTemplateRecords("world_war").size)

        // Restore world_war backup -> restores world_war without touching support_ticket
        val restoreRes = adminRepo.templateWorkspace.restoreTemplateBackup(ctx, "world_war", backup.id)
        assertTrue(restoreRes is ApiResult.Success)
        assertEquals(1, db.adminDao().getTemplateRecords("world_war").size)
        assertEquals("🇮🇷 ایران", db.adminDao().getTemplateRecords("world_war").first().title)
        assertEquals(1, db.adminDao().getTemplateRecords("support_ticket").size)

        // Generate per-template report
        val ws = adminRepo.templateWorkspace.loadWorkspace("world_war", emptyList())
        val rep = adminRepo.templateWorkspace.generateTemplateReport("world_war", ReportType.TEMPLATES, ws)
        assertTrue(rep.csvContent.startsWith("\uFEFF"))
        assertTrue(rep.jsonContent.contains("margo:template:02:"))
        assertTrue(rep.jsonContent.contains("world_war"))
    }
}
