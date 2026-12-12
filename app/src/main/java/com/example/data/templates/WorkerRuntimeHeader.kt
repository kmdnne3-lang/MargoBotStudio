package com.example.data.templates

object WorkerRuntimeHeader {
    fun buildHeader(botName: String, templateId: String): String {
        val safeName = botName.replace("\"", "\\\"").replace("\n", " ")
        return """
// ============================================================
// Margo Bot Studio — Unified Cloudflare Worker Runtime
// Bot: $safeName | Template: $templateId
// Platforms: Telegram Bot API & Rubika Bot API v3
// ============================================================

function safeJsonParse(raw, fallback = {}) {
  try { return raw ? JSON.parse(raw) : fallback; } catch { return fallback; }
}

async function kvGetJson(env, key, fallback = null) {
  if (!env.BOT_KV) return fallback;
  const raw = await env.BOT_KV.get(key);
  if (raw === null || raw === undefined) return fallback;
  return safeJsonParse(raw, fallback);
}

async function kvPutJson(env, key, value, ttlSeconds = null) {
  if (!env.BOT_KV) return;
  const options = ttlSeconds ? { expirationTtl: ttlSeconds } : undefined;
  await env.BOT_KV.put(key, JSON.stringify(value), options);
}

async function kvDel(env, key) {
  if (!env.BOT_KV) return;
  await env.BOT_KV.delete(key);
}

function getConfig(env) {
  return safeJsonParse(env.EXTRA_CONFIG, {});
}

async function tgCall(token, method, payload) {
  if (!token) return null;
  const res = await fetch("https://api.telegram.org/bot" + token + "/" + method, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  return res.json().catch(() => null);
}

async function rubikaCall(token, method, payload) {
  if (!token) return null;
  const res = await fetch("https://botapi.rubika.ir/v3/" + token + "/" + method, {
    method: "POST",
    headers: { "Content-Type": "application/json", "Accept": "application/json" },
    body: JSON.stringify(payload || {})
  });
  return res.json().catch(() => null);
}

function toTgKeyboard(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  return {
    inline_keyboard: buttonsGrid.map(row =>
      row.map(btn => btn.url
        ? { text: String(btn.label), url: String(btn.url) }
        : { text: String(btn.label), callback_data: String(btn.id).slice(0, 64) }
      )
    )
  };
}

function toRubikaKeypad(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  return {
    rows: buttonsGrid.map(row => ({
      buttons: row.map(btn => ({
        id: String(btn.id).slice(0, 64),
        type: "Simple",
        button_text: btn.url ? (String(btn.label) + " 🔗") : String(btn.label)
      }))
    }))
  };
}

async function sendToPlatform(env, platform, chatId, text, buttonsGrid = []) {
  const safeText = String(text || "").slice(0, 4000);
  if (!safeText) return null;
  if (platform === "telegram" && env.TG_TOKEN) {
    const body = { chat_id: chatId, text: safeText };
    const kb = toTgKeyboard(buttonsGrid);
    if (kb) body.reply_markup = kb;
    return tgCall(env.TG_TOKEN, "sendMessage", body);
  }
  if (platform === "rubika" && env.RUBIKA_TOKEN) {
    const body = { chat_id: String(chatId), text: safeText };
    const kp = toRubikaKeypad(buttonsGrid);
    if (kp) body.inline_keypad = kp;
    return rubikaCall(env.RUBIKA_TOKEN, "sendMessage", body);
  }
  return null;
}

async function sendFileToPlatform(env, platform, chatId, fileId, fileType, caption) {
  if (platform === "telegram" && env.TG_TOKEN) {
    const methodMap = {
      photo: "sendPhoto",
      video: "sendVideo",
      audio: "sendAudio",
      document: "sendDocument"
    };
    const fieldMap = {
      photo: "photo",
      video: "video",
      audio: "audio",
      document: "document"
    };
    const method = methodMap[fileType] || "sendDocument";
    const field = fieldMap[fileType] || "document";
    return tgCall(env.TG_TOKEN, method, {
      chat_id: chatId,
      [field]: fileId,
      caption: caption || ""
    });
  }
  if (platform === "rubika" && env.RUBIKA_TOKEN) {
    return rubikaCall(env.RUBIKA_TOKEN, "sendFile", {
      chat_id: String(chatId),
      file_id: fileId,
      text: caption || ""
    });
  }
  return null;
}

async function deleteMessageOnPlatform(env, platform, chatId, messageId) {
  if (!messageId) return;
  if (platform === "telegram" && env.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "deleteMessage", { chat_id: chatId, message_id: Number(messageId) });
  } else if (platform === "rubika" && env.RUBIKA_TOKEN) {
    await rubikaCall(env.RUBIKA_TOKEN, "deleteMessage", { chat_id: String(chatId), message_id: String(messageId) });
  }
}

async function banUserOnPlatform(env, platform, chatId, userId) {
  if (!userId) return;
  if (platform === "telegram" && env.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "banChatMember", { chat_id: chatId, user_id: Number(userId) });
  } else if (platform === "rubika" && env.RUBIKA_TOKEN) {
    await rubikaCall(env.RUBIKA_TOKEN, "banChatMember", { chat_id: String(chatId), user_id: String(userId) });
  }
}

function normalizeIncoming(pathname, body) {
  if (!body || typeof body !== "object") return null;

  // Telegram Callback Query
  if (body.callback_query) {
    const cq = body.callback_query;
    const msg = cq.message || {};
    const chat = msg.chat || {};
    return {
      platform: "telegram",
      isCallback: true,
      callbackQueryId: cq.id,
      chatId: String(chat.id || cq.from.id),
      userId: String(cq.from.id),
      firstName: cq.from.first_name || "کاربر",
      username: cq.from.username || "",
      text: "",
      buttonId: cq.data || "",
      messageId: msg.message_id ? String(msg.message_id) : "",
      isGroup: chat.type === "group" || chat.type === "supergroup",
      isNewMember: false,
      fileId: "",
      fileType: "",
      fileName: ""
    };
  }

  // Telegram Message
  if (body.message || body.edited_message) {
    const m = body.message || body.edited_message;
    const chat = m.chat || {};
    const from = m.from || {};
    const bestPhoto = Array.isArray(m.photo) && m.photo.length > 0 ? m.photo[m.photo.length - 1] : null;
    const fileId = m.document?.file_id || m.video?.file_id || m.audio?.file_id || bestPhoto?.file_id || "";
    const fileType = m.document ? "document" : m.video ? "video" : m.audio ? "audio" : bestPhoto ? "photo" : "";
    const fileName = m.document?.file_name || m.audio?.file_name || "";
    return {
      platform: "telegram",
      isCallback: false,
      callbackQueryId: "",
      chatId: String(chat.id),
      userId: String(from.id || chat.id),
      firstName: from.first_name || "کاربر",
      username: from.username || "",
      text: (m.text || m.caption || "").trim(),
      buttonId: "",
      messageId: String(m.message_id || ""),
      isGroup: chat.type === "group" || chat.type === "supergroup",
      isNewMember: Array.isArray(m.new_chat_members) && m.new_chat_members.length > 0,
      fileId,
      fileType,
      fileName
    };
  }

  // Rubika v3 Inline Keypad Click (receiveInlineMessage)
  if (body.inline_message) {
    const im = body.inline_message;
    const chatId = String(im.chat_id || "");
    const buttonId = im.aux_data?.button_id || "";
    return {
      platform: "rubika",
      isCallback: true,
      callbackQueryId: "",
      chatId,
      userId: String(im.sender_id || chatId),
      firstName: "کاربر روبیکا",
      username: "",
      text: (im.text || "").trim(),
      buttonId,
      messageId: im.message_id ? String(im.message_id) : "",
      isGroup: chatId.startsWith("g"),
      isNewMember: false,
      fileId: "",
      fileType: "",
      fileName: ""
    };
  }

  // Rubika v3 Standard Update (receiveUpdate)
  if (body.update) {
    const upd = body.update;
    const chatId = String(upd.chat_id || "");
    const nm = upd.new_message || {};
    const buttonId = nm.aux_data?.button_id || "";
    const file = nm.file || {};
    const eventType = String(upd.type || "NewMessage");
    return {
      platform: "rubika",
      isCallback: Boolean(buttonId),
      callbackQueryId: "",
      chatId,
      userId: String(nm.sender_id || chatId),
      firstName: "کاربر روبیکا",
      username: "",
      text: eventType === "StartedBot" && !nm.text ? "/start" : String(nm.text || "").trim(),
      buttonId,
      messageId: nm.message_id ? String(nm.message_id) : "",
      isGroup: chatId.startsWith("g"),
      isNewMember: eventType === "AddedToGroup",
      fileId: file.file_id || "",
      fileType: file.file_id ? "document" : "",
      fileName: file.file_name || ""
    };
  }

  return null;
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (request.method === "GET") {
      return Response.json({
        ok: true,
        studio: "Margo Bot Builder",
        bot: "$safeName",
        template: "$templateId",
        platform: env.BOT_PLATFORM || "DUAL",
        kvConnected: Boolean(env.BOT_KV),
        aiConnected: Boolean(env.AI),
        timestamp: new Date().toISOString()
      });
    }

    if (request.method !== "POST") {
      return Response.json({ status: "OK", message: "Method ignored" });
    }

    let body = {};
    try {
      body = await request.json();
    } catch {
      return Response.json({ status: "OK", error: "Invalid JSON" });
    }

    const event = normalizeIncoming(url.pathname, body);
    if (!event || !event.chatId) {
      return Response.json({ status: "OK", ignored: true });
    }

    const botCtx = {
      ...event,
      env,
      config: getConfig(env),
      isAdmin: () => {
        const adminId = String(env.ADMIN_CHAT_ID || "").trim();
        return adminId.length > 0 && (adminId === event.userId || adminId === event.chatId);
      },
      reply: (text, buttons = []) => sendToPlatform(env, event.platform, event.chatId, text, buttons),
      sendTo: (targetChatId, text, buttons = []) => sendToPlatform(env, event.platform, targetChatId, text, buttons),
      sendFile: (fileId, fileType, caption) => sendFileToPlatform(env, event.platform, event.chatId, fileId, fileType, caption),
      deleteMsg: (msgId = event.messageId) => deleteMessageOnPlatform(env, event.platform, event.chatId, msgId),
      banUser: (targetUserId = event.userId) => banUserOnPlatform(env, event.platform, event.chatId, targetUserId),
      kvGet: (key, fallback = null) => kvGetJson(env, key, fallback),
      kvPut: (key, val, ttl = null) => kvPutJson(env, key, val, ttl),
      kvDel: (key) => kvDel(env, key)
    };

    const work = (async () => {
      try {
        if (event.platform === "telegram" && event.callbackQueryId && env.TG_TOKEN) {
          await tgCall(env.TG_TOKEN, "answerCallbackQuery", { callback_query_id: event.callbackQueryId });
        }
        await handleBotEvent(botCtx, env);
      } catch (err) {
        const msg = "⚠️ خطای داخلی ربات: " + (err?.message || String(err));
        if (env.ADMIN_CHAT_ID) {
          await sendToPlatform(env, event.platform, env.ADMIN_CHAT_ID, msg);
        }
      }
    })();

    if (ctx && typeof ctx.waitUntil === "function") {
      ctx.waitUntil(work);
    } else {
      await work;
    }

    return Response.json({ status: "OK" });
  }
};
""".trimIndent()
    }
}
