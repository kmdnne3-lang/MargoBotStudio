package com.example

import com.example.data.network.CloudflareApiClient
import com.example.data.network.RubikaBotApiClient
import com.example.data.network.TelegramBotApiClient
import com.example.data.repository.BotRepository
import com.example.data.templates.BotTemplateCatalog
import com.example.domain.model.ApiResult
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
        assertTrue(capturedUrls.all { it == "https://my-bot.demo.workers.dev" })
    }

    @Test
    fun `telegram getMe and setWebhook normalize bot prefix and send webhook payload`() = runTest {
        var capturedPath = ""
        var capturedWebhookUrl = ""
        val client = fakeClient { req, bodyStr ->
            capturedPath = req.url.encodedPath
            if (capturedPath.endsWith("/getMe")) {
                200 to """{"ok": true, "result": {"id": 42, "first_name": "MargoTG", "username": "margo_tg_bot"}}"""
            } else {
                val json = JSONObject(bodyStr)
                capturedWebhookUrl = json.getString("url")
                200 to """{"ok": true, "description": "Webhook was set"}"""
            }
        }

        val tg = TelegramBotApiClient(client = client)
        val meRes = tg.getMe("bot12345:ABCDE")
        assertTrue(meRes is ApiResult.Success)
        assertEquals("/bot12345:ABCDE/getMe", capturedPath)

        val hookRes = tg.setWebhook("12345:ABCDE", "https://my-bot.demo.workers.dev/telegram")
        assertTrue(hookRes is ApiResult.Success)
        assertEquals("https://my-bot.demo.workers.dev/telegram", capturedWebhookUrl)
    }

    @Test
    fun `cloudflare uploadModuleWorker sends multipart metadata and ES module worker`() = runTest {
        var capturedBody = ""
        val client = fakeClient { req, bodyStr ->
            assertEquals("PUT", req.method)
            assertTrue(req.header("Authorization")?.startsWith("Bearer cf_tok") == true)
            capturedBody = bodyStr
            200 to """{"success": true, "errors": [], "result": {"id": "test-worker"}}"""
        }

        val cf = CloudflareApiClient(client = client)
        val res = cf.uploadModuleWorker(
            apiToken = "cf_tok",
            accountId = "acc_1",
            scriptName = "test-worker",
            workerJsCode = "export default { async fetch() { return new Response('ok'); } };",
            kvNamespaceId = "kv_123",
            plainVars = mapOf("BOT_PLATFORM" to "RUBIKA"),
            secretVars = mapOf("RUBIKA_TOKEN" to "rtok"),
            includeAiBinding = true
        )
        assertTrue(res is ApiResult.Success)
        assertTrue(capturedBody.contains("application/javascript+module"))
        assertTrue(capturedBody.contains("kv_namespace"))
        assertTrue(capturedBody.contains("kv_123"))
        assertTrue(capturedBody.contains("\"type\":\"ai\""))
    }

    @Test
    fun `all 14 bot templates generate valid unified Telegram and Rubika Worker code`() {
        assertEquals(14, BotTemplateCatalog.allTemplates.size)
        val nodeBin = listOf("/usr/local/bin/node", "/usr/bin/node").firstOrNull { java.io.File(it).exists() }
        BotTemplateCatalog.allTemplates.forEach { tpl ->
            val js = BotTemplateCatalog.generateWorkerScript(tpl.id, tpl.titleFa)
            assertTrue("Missing export default in ${tpl.id}", js.contains("export default"))
            assertTrue("Missing handleBotEvent in ${tpl.id}", js.contains("async function handleBotEvent"))
            assertTrue("Missing Rubika v3 endpoint in ${tpl.id}", js.contains("botapi.rubika.ir/v3/"))
            assertTrue("Missing Rubika inline_keypad in ${tpl.id}", js.contains("inline_keypad"))
            assertTrue("Missing Telegram endpoint in ${tpl.id}", js.contains("api.telegram.org/bot"))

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
    }

    @Test
    fun `worker name and subdomain sanitization produce valid DNS labels`() {
        assertEquals("margo-ai-bot-1", BotRepository.sanitizeWorkerName("Margo AI Bot 1!"))
        assertEquals("bot-123worker", BotRepository.sanitizeWorkerName("123worker"))
        assertEquals("margo-studio", BotRepository.sanitizeSubdomain("a"))
    }
}
