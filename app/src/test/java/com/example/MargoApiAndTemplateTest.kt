package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialsStore
import com.example.data.local.DeployedBotEntity
import com.example.data.local.MargoDatabase
import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.network.TelegramBotApiClient
import com.example.data.repository.BotRepository
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.ApiResult
import com.example.domain.model.BotBroadcastUser
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotStoreProduct
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MargoApiAndTemplateTest {

    private fun fakeClient(handler: (okhttp3.Request, String) -> Pair<Int, String>): OkHttpClient {
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val buf = Buffer()
            req.body?.writeTo(buf)
            val bodyStr = buf.readUtf8()
            val (code, respJson) = handler(req, bodyStr)
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .body(respJson.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }

    @Test
    fun `rubika getMe parses official v3 bot response and handles INVALID_AUTH`() = runTest {
        val client = fakeClient { req, _ ->
            assertEquals("POST", req.method)
            if (req.url.encodedPath.contains("good_token")) {
                200 to """
                    {
                      "status": "OK",
                      "data": {
                        "bot": {
                          "bot_id": "b0123",
                          "bot_title": "ربات مارگو",
                          "username": "margo_rubika_bot",
                          "share_url": "https://rubika.ir/margo_rubika_bot"
                        }
                      }
                    }
                """.trimIndent()
            } else {
                200 to """{"status": "INVALID_AUTH", "status_det": "Invalid token"}"""
            }
        }
        val rubika = RubikaBotApiClient(client = client)

        val okRes = rubika.getMe("good_token")
        assertTrue(okRes is ApiResult.Success)
        val identity = (okRes as ApiResult.Success).data
        assertEquals("margo_rubika_bot", identity.username)
        assertEquals("ربات مارگو", identity.title)

        val errRes = rubika.getMe("bad_token")
        assertTrue(errRes is ApiResult.Error)
        assertTrue((errRes as ApiResult.Error).message.contains("نامعتبر"))
    }

    @Test
    fun `rubika registerAllEndpoints sends POST updateBotEndpoints with ReceiveUpdate and ReceiveInlineMessage`() = runTest {
        val capturedTypes = mutableListOf<String>()
        val capturedUrls = mutableListOf<String>()

        val client = fakeClient { req, bodyStr ->
            assertEquals("POST", req.method)
            assertTrue(req.url.encodedPath.endsWith("/updateBotEndpoints"))
            val json = JSONObject(bodyStr)
            capturedTypes += json.getString("type")
            capturedUrls += json.getString("url")
            200 to """{"status": "OK"}"""
        }

        val rubika = RubikaBotApiClient(client = client)
        val res = rubika.registerAllEndpoints("rubika_tok_123", "https://my-bot.demo.workers.dev/")
        assertTrue(res is ApiResult.Success)
        assertTrue(capturedTypes.contains("ReceiveUpdate"))
        assertTrue(capturedTypes.contains("ReceiveInlineMessage"))
        assertTrue(capturedUrls.contains("https://my-bot.demo.workers.dev/receiveUpdate"))
        assertTrue(capturedUrls.contains("https://my-bot.demo.workers.dev/receiveInlineMessage"))

        capturedTypes.clear()
        capturedUrls.clear()
        val clearRes = rubika.clearWebhookEndpoints("rubika_tok_123")
        assertTrue(clearRes is ApiResult.Success)
        assertEquals(listOf("ReceiveUpdate", "ReceiveInlineMessage"), capturedTypes)
        assertEquals(listOf("", ""), capturedUrls)
    }

    @Test
    fun `rubika getUpdates parses official v3 updates array and next_offset_id`() = runTest {
        val client = fakeClient { req, bodyStr ->
            assertEquals("POST", req.method)
            assertTrue(req.url.encodedPath.endsWith("/getUpdates"))
            val bodyJson = JSONObject(bodyStr)
            assertEquals(20, bodyJson.getInt("limit"))
            assertEquals("off_1", bodyJson.getString("offset_id"))
            200 to """
                {
                  "status": "OK",
                  "data": {
                    "next_offset_id": "off_2",
                    "updates": [
                      {
                        "type": "NewMessage",
                        "chat_id": "u0ABC",
                        "new_message": {
                          "message_id": 1001,
                          "text": "/start",
                          "sender_id": "u0SENDER"
                        }
                      }
                    ]
                  }
                }
            """.trimIndent()
        }
        val rubika = RubikaBotApiClient(client = client)
        val res = rubika.getUpdates("rubika_tok_123", offsetId = "off_1", limit = 20)
        assertTrue(res is ApiResult.Success)
        val page = (res as ApiResult.Success).data
        assertEquals("off_2", page.nextOffsetId)
        assertEquals(1, page.updatesJson.size)
        assertTrue(page.updatesJson[0].contains("/start"))
    }

    @Test
    fun `telegram getMe and setWebhook normalize bot prefix and send allowed_updates`() = runTest {
        var capturedPath = ""
        var capturedWebhookUrl = ""
        var capturedAllowedUpdates = ""
        val client = fakeClient { req, bodyStr ->
            capturedPath = req.url.encodedPath
            if (capturedPath.endsWith("/getMe")) {
                200 to """{"ok": true, "result": {"id": 42, "first_name": "MargoTG", "username": "margo_tg_bot"}}"""
            } else {
                val json = JSONObject(bodyStr)
                capturedWebhookUrl = json.getString("url")
                capturedAllowedUpdates = json.getJSONArray("allowed_updates").toString()
                200 to """{"ok": true, "description": "Webhook was set"}"""
            }
        }

        val tg = TelegramBotApiClient(client = client)
        assertEquals("12345:ABCDE", tg.normalizeToken("  bot12345:ABCDE \n"))
        assertEquals("12345:ABCDE", tg.normalizeToken("https://api.telegram.org/bot12345:ABCDE"))

        val meRes = tg.getMe("bot12345:ABCDE")
        assertTrue(meRes is ApiResult.Success)
        assertEquals("/bot12345:ABCDE/getMe", capturedPath)

        val hookRes = tg.setWebhook("bot12345:ABCDE", "https://my-bot.demo.workers.dev/telegram")
        assertTrue(hookRes is ApiResult.Success)
        assertEquals("https://my-bot.demo.workers.dev/telegram", capturedWebhookUrl)
        assertTrue(capturedAllowedUpdates.contains("message"))
        assertTrue(capturedAllowedUpdates.contains("callback_query"))
    }

    @Test
    fun `cloudflare uploadModuleWorker puts secrets via dedicated secrets endpoint and sets cron schedules`() = runTest {
        var uploadMetadataBody = ""
        val secretPayloads = mutableListOf<Pair<String, String>>()
        var cronBody = ""

        val client = fakeClient { req, bodyStr ->
            assertEquals("PUT", req.method)
            assertTrue(req.header("Authorization")?.startsWith("Bearer cf_tok") == true)
            val path = req.url.encodedPath
            when {
                path.endsWith("/secrets") -> {
                    secretPayloads += path to bodyStr
                    200 to """{"success": true, "errors": [], "result": {"name": "secret"}}"""
                }
                path.endsWith("/schedules") -> {
                    cronBody = bodyStr
                    200 to """{"success": true, "errors": [], "result": []}"""
                }
                else -> {
                    uploadMetadataBody = bodyStr
                    200 to """{"success": true, "errors": [], "result": {"id": "test-worker"}}"""
                }
            }
        }

        val cf = CloudflareApiClient(client = client)
        val res = cf.uploadModuleWorker(
            apiToken = "cf_tok",
            accountId = "acc_1",
            scriptName = "test-worker",
            workerJsCode = "export default { async fetch() { return new Response('ok'); } };",
            kvNamespaceId = "kv_123",
            plainVars = mapOf("BOT_PLATFORM" to "DUAL"),
            secretVars = mapOf("TG_TOKEN" to "123:ABC", "RUBIKA_TOKEN" to "rtok"),
            includeAiBinding = true
        )
        assertTrue(res is ApiResult.Success)
        assertTrue(uploadMetadataBody.contains("application/javascript+module"))
        assertTrue(uploadMetadataBody.contains("kv_namespace"))
        assertTrue(uploadMetadataBody.contains("kv_123"))
        assertTrue(uploadMetadataBody.contains("\"type\":\"ai\""))
        // Secret text MUST NOT be embedded inside multipart metadata bindings
        assertTrue(!uploadMetadataBody.contains("secret_text"))

        assertEquals(2, secretPayloads.size)
        assertTrue(secretPayloads.any { it.second.contains("\"name\":\"TG_TOKEN\"") && it.second.contains("\"text\":\"123:ABC\"") && it.second.contains("\"type\":\"secret_text\"") })
        assertTrue(secretPayloads.any { it.second.contains("\"name\":\"RUBIKA_TOKEN\"") && it.second.contains("\"text\":\"rtok\"") && it.second.contains("\"type\":\"secret_text\"") })

        val cronRes = cf.setWorkerCronSchedules("cf_tok", "acc_1", "test-worker", listOf("* * * * *"))
        assertTrue(cronRes is ApiResult.Success)
        assertTrue(cronBody.contains("* * * * *"))
    }

    @Test
    fun `all 14 bot templates generate valid unified Telegram and Rubika Worker code and pass runtime simulation`() {
        assertEquals(14, BotTemplateCatalog.allTemplates.size)
        val nodeBin = listOf("/usr/local/bin/node", "/usr/bin/node").firstOrNull { java.io.File(it).exists() }
        BotTemplateCatalog.allTemplates.forEach { tpl ->
            val js = BotTemplateCatalog.generateWorkerScript(tpl.id, tpl.titleFa)
            assertTrue("Missing export default in ${tpl.id}", js.contains("export default"))
            assertTrue("Missing handleBotEvent in ${tpl.id}", js.contains("async function handleBotEvent"))
            assertTrue("Missing Rubika v3 endpoint in ${tpl.id}", js.contains("botapi.rubika.ir/v3/"))
            assertTrue("Missing Rubika inline_keypad in ${tpl.id}", js.contains("inline_keypad"))
            assertTrue("Missing Telegram endpoint in ${tpl.id}", js.contains("api.telegram.org/bot"))
            assertTrue("Missing /logs endpoint in ${tpl.id}", js.contains("/logs"))
            assertTrue("Missing /test-rubika endpoint in ${tpl.id}", js.contains("/test-rubika"))
            assertTrue("Missing /poll-rubika endpoint in ${tpl.id}", js.contains("/poll-rubika"))
            assertTrue("Missing scheduled handler in ${tpl.id}", js.contains("async scheduled(event, env, ctx)"))

            if (nodeBin != null) {
                val proc = ProcessBuilder(nodeBin, "--input-type=module", "--check")
                    .redirectErrorStream(true)
                    .start()
                proc.outputStream.bufferedWriter().use { it.write(js) }
                val output = proc.inputStream.bufferedReader().readText()
                val exit = proc.waitFor()
                assertEquals("JS syntax error in template ${tpl.id}: $output", 0, exit)
            }
        }

        if (nodeBin != null) {
            val workerCode = BotTemplateCatalog.generateWorkerScript("anon_chat", "تست مارگو")
            val b64 = android.util.Base64.encodeToString(workerCode.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
            val aiCode = BotTemplateCatalog.generateWorkerScript("ai_assistant", "تست هوش")
            val aiB64 = android.util.Base64.encodeToString(aiCode.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
            val harness = """
                import assert from 'node:assert/strict';
                const calls = [];
                const kvMap = new Map();
                globalThis.fetch = async (url, opts) => {
                  const body = opts?.body ? JSON.parse(opts.body) : {};
                  calls.push({ url: String(url), body });
                  if (String(url).includes('/getMe')) {
                    return new Response(JSON.stringify({ status: 'OK', data: { bot: { bot_title: 'تست', username: 'test_bot' } } }), { status: 200 });
                  }
                  if (String(url).includes('/getUpdates')) {
                    return new Response(JSON.stringify({
                      status: 'OK',
                      data: {
                        next_offset_id: 'off_99',
                        updates: [
                          {
                            type: 'NewMessage',
                            chat_id: 'b0POLLCHAT',
                            new_message: { message_id: 505, text: '/start', sender_id: 'u0POLLUSER', sender_type: 'User' }
                          },
                          {
                            type: 'NewMessage',
                            chat_id: 'b0POLLCHAT',
                            new_message: { message_id: 506, text: 'bot echo', sender_id: 'b0BOT', sender_type: 'Bot' }
                          }
                        ]
                      }
                    }), { status: 200 });
                  }
                  if (String(url).includes('botapi.rubika.ir')) {
                    return new Response(JSON.stringify({ status: 'OK', data: { message_id: 'r1' } }), { status: 200 });
                  }
                  return new Response(JSON.stringify({ ok: true, result: { message_id: 1 } }), { status: 200 });
                };

                const src = Buffer.from('$b64', 'base64').toString('utf8');
                const mod = await import('data:text/javascript;base64,' + Buffer.from(src).toString('base64'));
                const worker = mod.default;
                const env = {
                  TG_TOKEN: '12345:TG_SECRET',
                  RUBIKA_TOKEN: 'RUBIKA_SECRET',
                  BOT_PLATFORM: 'DUAL',
                  EXTRA_CONFIG: '{}',
                  BOT_KV: {
                    get: async (k) => kvMap.has(k) ? kvMap.get(k) : null,
                    put: async (k, v) => { kvMap.set(k, v); },
                    delete: async (k) => { kvMap.delete(k); }
                  }
                };

                // 1. Health check & /test-rubika edge probe
                const healthResp = await (await worker.fetch(new Request('https://w.example.workers.dev/'), env, {})).json();
                assert.equal(healthResp.hasTgToken, true);
                assert.equal(healthResp.hasRubikaToken, true);
                const probeResp = await (await worker.fetch(new Request('https://w.example.workers.dev/test-rubika'), env, {})).json();
                assert.equal(probeResp.rubikaReachable, true);
                assert.equal(probeResp.username, 'test_bot');

                // 2. Telegram /start webhook triggers sendMessage to Telegram API
                await worker.fetch(new Request('https://w.example.workers.dev/telegram', {
                  method: 'POST',
                  body: JSON.stringify({ update_id: 1, message: { message_id: 101, chat: { id: 777, type: 'private' }, from: { id: 777, first_name: 'Ali' }, text: '/start' } })
                }), env, {});
                assert.ok(calls.some(c => c.url.includes('https://api.telegram.org/bot12345:TG_SECRET/sendMessage') && String(c.body.chat_id) === '777'));

                // 3. Rubika receiveUpdate webhook triggers sendMessage to Rubika API v3
                await worker.fetch(new Request('https://w.example.workers.dev/receiveUpdate', {
                  method: 'POST',
                  body: JSON.stringify({ update: { type: 'NewMessage', chat_id: 'b0CHAT1', new_message: { message_id: 202, text: '/start', sender_id: 'u0USER1' } } })
                }), env, {});
                assert.ok(calls.some(c => c.url.includes('https://botapi.rubika.ir/v3/RUBIKA_SECRET/sendMessage') && c.body.chat_id === 'b0CHAT1'));

                // 4. GET /poll-rubika fetches Rubika getUpdates and replies via sendMessage
                const pollResp = await (await worker.fetch(new Request('https://w.example.workers.dev/poll-rubika'), env, {})).json();
                assert.equal(pollResp.ok, true);
                assert.equal(pollResp.processed, 1);
                assert.ok(calls.some(c => c.url.includes('https://botapi.rubika.ir/v3/RUBIKA_SECRET/sendMessage') && c.body.chat_id === 'b0POLLCHAT'));

                // 5. GET /logs exposes recorded logs
                const logsResp = await (await worker.fetch(new Request('https://w.example.workers.dev/logs'), env, {})).json();
                assert.equal(logsResp.ok, true);
                assert.ok(Array.isArray(logsResp.logs) && logsResp.logs.length >= 3);

                // 6. POST /tg-admin proxies setWebhook with matching auth token and rejects invalid auth
                const badProxy = await worker.fetch(new Request('https://w.example.workers.dev/tg-admin', {
                  method: 'POST',
                  body: JSON.stringify({ auth: 'WRONG', method: 'getWebhookInfo', payload: {} })
                }), env, {});
                assert.equal(badProxy.status, 403);
                const goodProxy = await (await worker.fetch(new Request('https://w.example.workers.dev/tg-admin', {
                  method: 'POST',
                  body: JSON.stringify({ auth: '12345:TG_SECRET', method: 'setWebhook', payload: { url: 'https://w.example.workers.dev/telegram' } })
                }), env, {})).json();
                assert.equal(goodProxy.ok, true);
                assert.ok(calls.some(c => c.url.includes('https://api.telegram.org/bot12345:TG_SECRET/setWebhook')));

                // 7. ai_assistant /help responds immediately without needing AI binding
                const aiSrc = Buffer.from('$aiB64', 'base64').toString('utf8');
                const aiWorker = (await import('data:text/javascript;base64,' + Buffer.from(aiSrc).toString('base64'))).default;
                const helpRes = await (await aiWorker.fetch(new Request('https://w.example.workers.dev/receiveUpdate', {
                  method: 'POST',
                  body: JSON.stringify({ update: { type: 'NewMessage', chat_id: 'b0AIHELP', new_message: { message_id: 707, text: '/help', sender_id: 'u0AI' } } })
                }), env, {})).json();
                assert.equal(helpRes.handled, true);
                assert.ok(calls.some(c => c.body.chat_id === 'b0AIHELP' && c.body.text.includes('هوش مصنوعی')));

                // 8. ?bridge=1 returns pendingActions (once per reply) if Rubika API is unreachable from Cloudflare edge
                const origFetch = globalThis.fetch;
                globalThis.fetch = async (url, opts) => {
                  if (String(url).includes('botapi.rubika.ir')) {
                    throw new Error('Blocked from edge');
                  }
                  return origFetch(url, opts);
                };
                const bridgeResp = await (await worker.fetch(new Request('https://w.example.workers.dev/receiveUpdate?bridge=1', {
                  method: 'POST',
                  body: JSON.stringify({ type: 'NewMessage', chat_id: 'b0BRIDGE', new_message: { message_id: 909, text: '/start', sender_id: 'u0B' } })
                }), env, {})).json();
                assert.equal(bridgeResp.handled, true);
                assert.equal(bridgeResp.pendingActions.length, 1);
                assert.equal(bridgeResp.pendingActions[0].method, 'sendMessage');
                assert.equal(bridgeResp.pendingActions[0].payload.chat_id, 'b0BRIDGE');

                console.log('WORKER_RUNTIME_OK');
            """.trimIndent()

            val proc = ProcessBuilder(nodeBin, "--input-type=module")
                .redirectErrorStream(true)
                .start()
            proc.outputStream.bufferedWriter().use { it.write(harness) }
            val output = proc.inputStream.bufferedReader().readText()
            val exit = proc.waitFor()
            assertEquals("Worker runtime simulation failed:\n$output", 0, exit)
            assertTrue("Expected WORKER_RUNTIME_OK in output:\n$output", output.contains("WORKER_RUNTIME_OK"))
        }
    }

    @Test
    fun `worker name and subdomain sanitization produce valid DNS labels`() {
        assertEquals("margo-ai-bot-1", BotRepository.sanitizeWorkerName("Margo AI Bot 1!"))
        assertEquals("bot-123worker", BotRepository.sanitizeWorkerName("123worker"))
        assertEquals("margo-studio", BotRepository.sanitizeSubdomain("a"))
    }

    @Test
    fun `per-bot management operations read and update KV content, tickets, orders, logs, broadcast, and worker state`() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val credsStore = CredentialsStore(context)
        credsStore.saveCloudflareConfig("cf_tok_mgr", "acc_mgr", "TestAcc", "margo", true)
        val db = Room.inMemoryDatabaseBuilder(context, MargoDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val kvStore = mutableMapOf(
                "store_orders" to """[{"id":"ORD-101","userId":"u1","chatId":"c_rub_1","platform":"rubika","total":250000,"status":"در انتظار بررسی","createdAt":"2026-12-12T10:00:00Z","items":[{"name":"پکیج ویژه"}]}]""",
                "tickets_list" to """[{"id":"55123","userId":"u2","chatId":"998877","platform":"telegram","message":"سلام مشکل پرداخت دارم","status":"باز","createdAt":"2026-12-12T10:01:00Z"}]"""
            )
            val sentMessages = mutableListOf<String>()
            var lastSubdomainEnabled: Boolean? = null

            val client = fakeClient { req, bodyStr ->
                val url = req.url.toString()
                when {
                    url.endsWith("/logs") -> {
                        200 to """{"ok":true,"logs":[{"at":"2026-12-12T10:05:00Z","level":"info","source":"incoming:rubika","detail":"{\"chatId\":\"c_rub_1\",\"text\":\"/start\"}"}]}"""
                    }
                    url.contains("/storage/kv/namespaces/kv_1/values/") -> {
                        val key = req.url.pathSegments.last()
                        when (req.method) {
                            "GET" -> {
                                val v = kvStore[key]
                                if (v != null) 200 to v else 404 to """{"success":false,"errors":[{"message":"not found"}]}"""
                            }
                            "PUT" -> {
                                kvStore[key] = bodyStr
                                200 to """{"success":true,"errors":[],"result":{}}"""
                            }
                            "DELETE" -> {
                                kvStore.remove(key)
                                200 to """{"success":true,"errors":[],"result":{}}"""
                            }
                            else -> 400 to """{}"""
                        }
                    }
                    url.endsWith("/subdomain") -> {
                        val j = JSONObject(bodyStr)
                        lastSubdomainEnabled = j.getBoolean("enabled")
                        200 to """{"success":true,"errors":[],"result":{"enabled":$lastSubdomainEnabled}}"""
                    }
                    url.contains("botapi.rubika.ir") && url.endsWith("/sendMessage") -> {
                        sentMessages += "rubika:$bodyStr"
                        200 to """{"status":"OK","data":{"message_id":"r_sent_1"}}"""
                    }
                    url.contains("api.telegram.org") && url.endsWith("/sendMessage") -> {
                        sentMessages += "telegram:$bodyStr"
                        200 to """{"ok":true,"result":{"message_id":777}}"""
                    }
                    else -> 200 to """{"ok":true,"status":"OK"}"""
                }
            }

            val repo = BotRepository(
                credentialsStore = credsStore,
                botDao = db.deployedBotDao(),
                cloudflareApi = CloudflareApiClient(client = client),
                telegramApi = TelegramBotApiClient(client = client),
                rubikaApi = RubikaBotApiClient(client = client)
            )

            val bot = DeployedBotEntity(
                id = "bot_mgr_1",
                displayName = "فروشگاه مارگو",
                workerName = "margo-store-1",
                workerUrl = "https://margo-store-1.margo.workers.dev",
                platformName = BotPlatform.DUAL.name,
                templateId = "store_panel",
                telegramToken = "12345:TG_MGR",
                telegramUsername = "margo_store_bot",
                rubikaToken = "RUB_MGR",
                rubikaUsername = "margo_rub_bot",
                kvNamespaceId = "kv_1",
                adminChatId = "1001",
                aiApiKey = "",
                extraConfigJson = "{}",
                workerScript = "",
                webhookStatusMessage = "متصل ✓",
                lastDeployedAt = 1L,
                isActive = true
            )

            // 1. Structured logs
            val logsRes = repo.fetchStructuredWorkerLogs(bot.workerUrl)
            assertTrue(logsRes is ApiResult.Success)
            val logs = (logsRes as ApiResult.Success).data
            assertEquals(1, logs.size)
            assertEquals("incoming:rubika", logs[0].source)

            // 2. Store products save & load
            val saveProd = repo.saveStoreProducts("kv_1", listOf(BotStoreProduct("p1", "اشتراک طلایی", "190000", "۱ ماهه")))
            assertTrue(saveProd is ApiResult.Success)
            val loadedProd = repo.loadStoreProducts("kv_1")
            assertTrue(loadedProd is ApiResult.Success)
            assertEquals("اشتراک طلایی", (loadedProd as ApiResult.Success).data.first().name)

            // 3. Store order update notifies customer via Rubika
            val ordRes = repo.updateStoreOrderStatus(bot, "ORD-101", "ارسال شد")
            assertTrue(ordRes is ApiResult.Success)
            val ordersAfter = (repo.loadStoreOrders("kv_1") as ApiResult.Success).data
            assertEquals("ارسال شد", ordersAfter.first().status)
            assertTrue(sentMessages.any { it.startsWith("rubika:") && it.contains("ORD-101") })

            // 4. Support ticket reply sends Telegram message & marks answered
            val tRes = repo.replySupportTicket(bot, "55123", "بررسی و حل شد")
            assertTrue(tRes is ApiResult.Success)
            val ticketsAfter = (repo.loadSupportTickets("kv_1") as ApiResult.Success).data
            assertEquals("پاسخ داده شد", ticketsAfter.first().status)
            assertTrue(sentMessages.any { it.startsWith("telegram:") && it.contains("55123") })

            // 5. Auto-reply rules save & load
            assertTrue(repo.saveAutoRules("kv_1", mapOf("قیمت" to "۱۰۰ هزار تومان")) is ApiResult.Success)
            val rulesAfter = (repo.loadAutoRules("kv_1") as ApiResult.Success).data
            assertEquals("۱۰۰ هزار تومان", rulesAfter["قیمت"])

            // 6. Broadcast to mixed Rubika + Telegram targets
            val bcRes = repo.broadcastToTargets(
                bot,
                listOf(BotBroadcastUser("c_rub_1", "rubika"), BotBroadcastUser("998877", "telegram")),
                "اطلاعیه جدید"
            )
            assertTrue(bcRes is ApiResult.Success)
            assertEquals(2 to 0, (bcRes as ApiResult.Success).data)

            // 7. Pause & resume worker state
            val pauseRes = repo.setWorkerActiveState(bot, false)
            assertTrue(pauseRes is ApiResult.Success)
            assertEquals(false, lastSubdomainEnabled)
            assertEquals(false, (pauseRes as ApiResult.Success).data.isActive)
        } finally {
            db.close()
        }
    }
}
