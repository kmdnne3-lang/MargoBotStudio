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

async function appendLog(env, level, source, detail) {
  if (!env.BOT_KV) return;
  try {
    const existing = await kvGetJson(env, "_margo_logs", []);
    const list = Array.isArray(existing) ? existing : [];
    const detailStr = typeof detail === "string" ? detail : JSON.stringify(detail);
    list.unshift({
      at: new Date().toISOString(),
      level: String(level || "info"),
      source: String(source || "worker"),
      detail: detailStr.slice(0, 450)
    });
    await kvPutJson(env, "_margo_logs", list.slice(0, 30));
  } catch {}
}

async function tgCall(token, method, payload, env = null) {
  if (!token) return null;
  try {
    const res = await fetch("https://api.telegram.org/bot" + token + "/" + method, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    const data = await res.json().catch(() => null);
    if (env && (!res.ok || (data && data.ok === false))) {
      await appendLog(env, "error", "tg:" + method, data || ("HTTP " + res.status));
    }
    return data;
  } catch (err) {
    if (env) {
      await appendLog(env, "error", "tg:" + method, err?.message || String(err));
    }
    return null;
  }
}

async function rubikaCall(token, method, payload, env = null, outbox = null, skipEdgeWhenOutbox = true) {
  if (!token) return null;
  if (outbox && skipEdgeWhenOutbox) {
    outbox.push({ method, payload: payload || {} });
    return { status: "QUEUED_FOR_BRIDGE", ok: true };
  }
  try {
    const fetchOpts = {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Accept": "application/json",
        "User-Agent": "Mozilla/5.0 (compatible; MargoBotWorker/3.1)"
      },
      body: JSON.stringify(payload || {})
    };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      fetchOpts.signal = AbortSignal.timeout(8000);
    }
    const res = await fetch("https://botapi.rubika.ir/v3/" + token + "/" + method, fetchOpts);
    const rawText = await res.text().catch(() => "");
    const data = safeJsonParse(rawText, null);
    const statusOk = data && String(data.status || "").toUpperCase() === "OK";
    if (!res.ok || !statusOk) {
      if (outbox) {
        outbox.push({ method, payload: payload || {} });
        return { status: "QUEUED_FOR_BRIDGE", ok: true };
      }
      if (env && method !== "getUpdates") {
        await appendLog(
          env,
          "warn",
          "rubika:" + method,
          data || ("HTTP " + res.status + " " + rawText.slice(0, 180))
        );
      }
      return data || { status: "HTTP_" + res.status, status_det: rawText.slice(0, 180) };
    }
    return data;
  } catch (err) {
    if (outbox) {
      outbox.push({ method, payload: payload || {} });
      return { status: "QUEUED_FOR_BRIDGE", ok: true };
    }
    if (env && method !== "getUpdates") {
      await appendLog(env, "warn", "rubika:" + method, err?.message || String(err));
    }
    return null;
  }
}

function toTgKeyboard(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  const rows = buttonsGrid
    .filter(row => Array.isArray(row) && row.length > 0)
    .map(row =>
      row.map(btn => btn.url
        ? { text: String(btn.label), url: String(btn.url) }
        : { text: String(btn.label), callback_data: String(btn.id).slice(0, 64) }
      )
    );
  return rows.length > 0 ? { inline_keyboard: rows } : undefined;
}

function toRubikaKeypad(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  const rows = buttonsGrid
    .filter(row => Array.isArray(row) && row.length > 0)
    .map(row => ({
      buttons: row.map((btn, idx) => ({
        id: String(btn.id || ("btn_" + idx)).slice(0, 64),
        type: "Simple",
        button_text: btn.url ? (String(btn.label) + " 🔗") : String(btn.label)
      }))
    }));
  return rows.length > 0 ? { rows } : undefined;
}

function extractButtonLabelMap(buttonsGrid) {
  const map = {};
  if (!Array.isArray(buttonsGrid)) return map;
  for (const row of buttonsGrid) {
    if (!Array.isArray(row)) continue;
    for (const btn of row) {
      if (!btn || !btn.id || !btn.label) continue;
      const lbl = String(btn.label).trim();
      const bid = String(btn.id).slice(0, 64);
      map[lbl] = bid;
      if (btn.url) {
        map[lbl + " 🔗"] = bid;
        map["__url__" + bid] = String(btn.url);
      }
    }
  }
  return map;
}

async function sendToPlatform(env, platform, chatId, text, buttonsGrid = [], outbox = null) {
  let safeText = String(text || "").slice(0, 3800);
  if (!safeText) return null;

  if (platform === "telegram" && env.TG_TOKEN) {
    const body = { chat_id: chatId, text: safeText };
    const kb = toTgKeyboard(buttonsGrid);
    if (kb) body.reply_markup = kb;
    const res = await tgCall(env.TG_TOKEN, "sendMessage", body, env);
    if ((!res || res.ok === false) && kb) {
      return tgCall(env.TG_TOKEN, "sendMessage", { chat_id: chatId, text: safeText }, env);
    }
    return res;
  }

  if (platform === "rubika" && env.RUBIKA_TOKEN) {
    const urlLinks = [];
    if (Array.isArray(buttonsGrid)) {
      for (const row of buttonsGrid) {
        if (!Array.isArray(row)) continue;
        for (const btn of row) {
          if (btn && btn.url && !safeText.includes(String(btn.url))) {
            urlLinks.push("🔗 " + String(btn.label || "لینک") + ": " + String(btn.url));
          }
        }
      }
    }
    if (urlLinks.length > 0) {
      safeText = (safeText + "\n\n" + urlLinks.join("\n")).slice(0, 4000);
    }

    const kp = toRubikaKeypad(buttonsGrid);
    if (kp && env.BOT_KV) {
      const prevMap = await kvGetJson(env, "_btn_map_rubika_" + String(chatId), {});
      const nextMap = { ...(prevMap && typeof prevMap === "object" ? prevMap : {}), ...extractButtonLabelMap(buttonsGrid) };
      await kvPutJson(env, "_btn_map_rubika_" + String(chatId), nextMap, 86400);
    }

    const body = { chat_id: String(chatId), text: safeText };
    if (kp) {
      body.inline_keypad = kp;
      body.chat_keypad = kp;
      body.chat_keypad_type = "New";
    }
    if (outbox) {
      outbox.push({ method: "sendMessage", payload: body });
      return { status: "QUEUED_FOR_BRIDGE", ok: true };
    }
    const res = await rubikaCall(env.RUBIKA_TOKEN, "sendMessage", body, env, null, false);
    const statusOk = res && String(res.status || "").toUpperCase() === "OK";
    if (!statusOk && kp) {
      return rubikaCall(env.RUBIKA_TOKEN, "sendMessage", { chat_id: String(chatId), text: safeText }, env, null, false);
    }
    return res;
  }

  if (env) {
    await appendLog(env, "warn", "sendToPlatform", "Missing token for platform: " + platform);
  }
  return null;
}

async function sendFileToPlatform(env, platform, chatId, fileId, fileType, caption, outbox = null) {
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
    }, env);
  }
  if (platform === "rubika" && env.RUBIKA_TOKEN) {
    return rubikaCall(env.RUBIKA_TOKEN, "sendFile", {
      chat_id: String(chatId),
      file_id: fileId,
      text: caption || ""
    }, env, outbox, true);
  }
  return null;
}

async function deleteMessageOnPlatform(env, platform, chatId, messageId, outbox = null) {
  if (!messageId) return;
  if (platform === "telegram" && env.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "deleteMessage", { chat_id: chatId, message_id: Number(messageId) }, env);
  } else if (platform === "rubika" && env.RUBIKA_TOKEN) {
    await rubikaCall(env.RUBIKA_TOKEN, "deleteMessage", { chat_id: String(chatId), message_id: String(messageId) }, env, outbox, true);
  }
}

async function banUserOnPlatform(env, platform, chatId, userId, outbox = null) {
  if (!userId) return;
  if (platform === "telegram" && env.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "banChatMember", { chat_id: chatId, user_id: Number(userId) }, env);
  } else if (platform === "rubika" && env.RUBIKA_TOKEN) {
    await rubikaCall(env.RUBIKA_TOKEN, "banChatMember", { chat_id: String(chatId), user_id: String(userId) }, env, outbox, true);
  }
}

function detectRubikaFileType(fileObj, stickerObj) {
  if (stickerObj) return "photo";
  const rawType = String(fileObj?.type || fileObj?.mime || "").toLowerCase();
  if (rawType.includes("image") || rawType === "photo" || rawType === "picture") return "photo";
  if (rawType.includes("video")) return "video";
  if (rawType.includes("audio") || rawType.includes("voice") || rawType.includes("music")) return "audio";
  return "document";
}

function normalizeRubikaUpdateObject(upd) {
  if (!upd || typeof upd !== "object") return null;
  if (upd.inline_message) {
    const im = upd.inline_message;
    const chatId = String(im.chat_id || upd.chat_id || im.sender_id || "");
    const buttonId = String(im.aux_data?.button_id || upd.aux_data?.button_id || "");
    return {
      platform: "rubika",
      isCallback: true,
      callbackQueryId: "",
      chatId,
      userId: String(im.sender_id || chatId),
      firstName: "کاربر روبیکا",
      username: "",
      text: String(im.text || "").trim(),
      buttonId,
      messageId: im.message_id ? String(im.message_id) : "",
      isGroup: chatId.startsWith("g"),
      isNewMember: false,
      fileId: "",
      fileType: "",
      fileName: ""
    };
  }
  const chatId = String(upd.chat_id || "");
  if (!chatId && !upd.new_message && !upd.updated_message && !upd.aux_data) return null;
  const nm = upd.new_message || upd.updated_message || {};
  if (String(nm.sender_type || "").toLowerCase() === "bot") return null;
  const buttonId = String(
    nm.aux_data?.button_id ||
    upd.aux_data?.button_id ||
    upd.button_id ||
    ""
  ).trim();
  const file = nm.file || nm.file_inline || upd.file || upd.file_inline || {};
  const sticker = nm.sticker || null;
  const fileId = String(file.file_id || sticker?.file_id || "");
  const eventType = String(upd.type || "NewMessage");
  const resolvedChatId = chatId || String(nm.sender_id || "");
  const isNewMember = eventType === "AddedToGroup" ||
    Boolean(nm.event_data && String(nm.event_data.type || "").includes("Joined"));
  return {
    platform: "rubika",
    isCallback: Boolean(buttonId),
    callbackQueryId: "",
    chatId: resolvedChatId,
    userId: String(nm.sender_id || resolvedChatId),
    firstName: "کاربر روبیکا",
    username: "",
    text: eventType === "StartedBot" && !nm.text ? "/start" : String(nm.text || "").trim(),
    buttonId,
    messageId: nm.message_id ? String(nm.message_id) : "",
    isGroup: resolvedChatId.startsWith("g") || upd.chat_type === "Group" || upd.is_group === true,
    isNewMember,
    fileId,
    fileType: fileId ? detectRubikaFileType(file, sticker) : "",
    fileName: String(file.file_name || file.name || "")
  };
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
    const fileId = m.document?.file_id || m.video?.file_id || m.audio?.file_id || m.voice?.file_id || bestPhoto?.file_id || "";
    const fileType = m.document ? "document" : m.video ? "video" : (m.audio || m.voice) ? "audio" : bestPhoto ? "photo" : "";
    const fileName = m.document?.file_name || m.audio?.file_name || m.video?.file_name || (bestPhoto ? "photo.jpg" : "");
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
    return normalizeRubikaUpdateObject(body);
  }

  // Rubika v3 Webhook Update (receiveUpdate)
  if (body.update) {
    return normalizeRubikaUpdateObject(body.update);
  }

  // Rubika v3 Nested data.update
  if (body.data && body.data.update) {
    return normalizeRubikaUpdateObject(body.data.update);
  }

  // Rubika v3 Direct Update Object (from getUpdates)
  if (body.chat_id && (body.new_message || body.updated_message || body.type)) {
    return normalizeRubikaUpdateObject(body);
  }

  return null;
}

function matchesAdminId(adminRaw, userId, chatId) {
  const tokens = String(adminRaw || "")
    .split(/[\s,;|]+/)
    .map(s => s.trim())
    .filter(Boolean);
  if (tokens.length === 0) return false;
  return tokens.includes(String(userId)) || tokens.includes(String(chatId));
}

async function processNormalizedEvent(event, env, collectOutbox = false, workerOrigin = "") {
  if (!event || !event.chatId) return { handled: false, reason: "empty_event", pendingActions: [] };

  // Resolve chat_keypad / text-based button click via KV button map
  if (!event.buttonId && event.text && env.BOT_KV) {
    const btnMap = await kvGetJson(env, "_btn_map_" + event.platform + "_" + event.chatId, null);
    if (btnMap && typeof btnMap === "object" && btnMap[event.text]) {
      event.buttonId = String(btnMap[event.text]);
      event.isCallback = true;
    }
  }

  if (event.messageId && !event.isCallback && env.BOT_KV) {
    const dedupKey = "seen_" + event.platform + "_" + event.messageId;
    const already = await env.BOT_KV.get(dedupKey);
    if (already) {
      return { handled: false, reason: "duplicate", pendingActions: [] };
    }
    await env.BOT_KV.put(dedupKey, "1", { expirationTtl: 300 });
  }

  const outbox = collectOutbox ? [] : null;
  const botCtx = {
    ...event,
    env,
    workerOrigin,
    config: getConfig(env),
    isAdmin: () => matchesAdminId(env.ADMIN_CHAT_ID, event.userId, event.chatId),
    isGroupAdmin: async () => {
      if (matchesAdminId(env.ADMIN_CHAT_ID, event.userId, event.chatId)) return true;
      if (!event.isGroup) return false;
      if (event.platform === "telegram" && env.TG_TOKEN) {
        const res = await tgCall(env.TG_TOKEN, "getChatMember", { chat_id: event.chatId, user_id: Number(event.userId) });
        const st = res?.result?.status;
        if (st === "creator" || st === "administrator") return true;
      }
      if (event.platform === "rubika" && !String(env.ADMIN_CHAT_ID || "").trim()) {
        return true;
      }
      return false;
    },
    reply: (text, buttons = []) => sendToPlatform(env, event.platform, event.chatId, text, buttons, outbox),
    sendTo: (targetChatId, text, buttons = []) => sendToPlatform(env, event.platform, targetChatId, text, buttons, outbox),
    sendFile: (fileId, fileType, caption) => sendFileToPlatform(env, event.platform, event.chatId, fileId, fileType, caption, outbox),
    sendFileTo: (targetChatId, fileId, fileType, caption) => sendFileToPlatform(env, event.platform, targetChatId, fileId, fileType, caption, outbox),
    _outbox: outbox,
    deleteMsg: (msgId = event.messageId) => deleteMessageOnPlatform(env, event.platform, event.chatId, msgId, outbox),
    banUser: (targetUserId = event.userId) => banUserOnPlatform(env, event.platform, event.chatId, targetUserId, outbox),
    kvGet: (key, fallback = null) => kvGetJson(env, key, fallback),
    kvPut: (key, val, ttl = null) => kvPutJson(env, key, val, ttl),
    kvDel: (key) => kvDel(env, key)
  };

  try {
    await appendLog(env, "info", "incoming:" + event.platform, {
      chatId: event.chatId,
      userId: event.userId,
      text: event.text.slice(0, 80),
      buttonId: event.buttonId,
      hasFile: Boolean(event.fileId)
    });
    if (event.platform === "telegram" && event.callbackQueryId && env.TG_TOKEN) {
      await tgCall(env.TG_TOKEN, "answerCallbackQuery", { callback_query_id: event.callbackQueryId }, env);
    }
    await handleBotEvent(botCtx, env);
    return { handled: true, pendingActions: outbox || [] };
  } catch (err) {
    const msg = "⚠️ خطای داخلی ربات: " + (err?.message || String(err));
    await appendLog(env, "error", "handleBotEvent", err?.message || String(err));
    await sendToPlatform(env, event.platform, event.chatId, msg, [], outbox);
    return { handled: false, error: err?.message || String(err), pendingActions: outbox || [] };
  }
}

async function pollRubikaUpdates(env) {
  if (!env.RUBIKA_TOKEN) {
    return { ok: false, reason: "RUBIKA_TOKEN missing", processed: 0 };
  }
  const offset = await kvGetJson(env, "_rubika_offset", null);
  const reqPayload = typeof offset === "string" && offset.length > 0
    ? { offset_id: offset, limit: 25 }
    : { limit: 25 };
  const res = await rubikaCall(env.RUBIKA_TOKEN, "getUpdates", reqPayload, env, null, false);
  if (!res || String(res.status || "").toUpperCase() !== "OK") {
    const lastWarn = await kvGetJson(env, "_rubika_edge_warn_ts", 0);
    const now = Date.now();
    if (now - Number(lastWarn) > 1800000) {
      await kvPutJson(env, "_rubika_edge_warn_ts", now, 3600);
      await appendLog(env, "warn", "rubika:edge", "سرور کلادفلر به روبیکا دسترسی مستقیم ندارد؛ پل زنده اپلیکیشن پیام‌ها را دریافت و پاسخ می‌دهد.");
    }
    return { ok: false, reason: res?.status_det || res?.status || "getUpdates failed", processed: 0 };
  }
  const data = res.data || res;
  const updates = Array.isArray(data.updates) ? data.updates : [];
  const nextOffset = data.next_offset_id || "";
  if (nextOffset && nextOffset !== offset) {
    await kvPutJson(env, "_rubika_offset", nextOffset);
  }
  let processed = 0;
  for (const upd of updates) {
    const event = normalizeRubikaUpdateObject(upd);
    if (event && event.chatId) {
      const r = await processNormalizedEvent(event, env);
      if (r.handled) processed++;
    }
  }
  return { ok: true, received: updates.length, processed, nextOffset };
}

async function handleFileDownloadRoute(code, env) {
  const record = await kvGetJson(env, "file_" + code, null);
  if (!record) {
    return new Response("File not found", { status: 404 });
  }
  if (record.directUrl) {
    return Response.redirect(record.directUrl, 302);
  }
  if (record.platform === "telegram" && env.TG_TOKEN) {
    const info = await tgCall(env.TG_TOKEN, "getFile", { file_id: record.fileId }, env);
    const filePath = info?.result?.file_path;
    if (!filePath) return new Response("Telegram file expired or unavailable", { status: 404 });
    const fileResp = await fetch("https://api.telegram.org/file/bot" + env.TG_TOKEN + "/" + filePath);
    if (!fileResp.ok) return new Response("Download failed", { status: 502 });
    const headers = new Headers(fileResp.headers);
    headers.set("Content-Disposition", 'attachment; filename="' + (record.name || "file").replace(/"/g, "") + '"');
    return new Response(fileResp.body, { status: 200, headers });
  }
  if (record.platform === "rubika" && env.RUBIKA_TOKEN) {
    const info = await rubikaCall(env.RUBIKA_TOKEN, "getFile", { file_id: record.fileId }, env, null, false);
    const dlUrl = info?.data?.download_url || info?.download_url;
    if (dlUrl) {
      return Response.redirect(dlUrl, 302);
    }
    return Response.json({
      ok: false,
      code,
      fileId: record.fileId,
      name: record.name,
      message: "برای دانلود این فایل روبیکا در ربات بنویسید: /get " + code
    }, { status: 200 });
  }
  return new Response("Download handler unavailable", { status: 404 });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);

    if (request.method === "GET") {
      if (url.pathname.startsWith("/download/")) {
        const code = url.pathname.replace("/download/", "").trim();
        return handleFileDownloadRoute(code, env);
      }
      if (url.pathname === "/logs") {
        if (url.searchParams.get("clear") === "1") {
          await kvPutJson(env, "_margo_logs", []);
          return Response.json({
            ok: true,
            bot: "$safeName",
            template: "$templateId",
            cleared: true,
            logs: []
          });
        }
        const logs = await kvGetJson(env, "_margo_logs", []);
        return Response.json({
          ok: true,
          bot: "$safeName",
          template: "$templateId",
          hasTgToken: Boolean(env.TG_TOKEN),
          hasRubikaToken: Boolean(env.RUBIKA_TOKEN),
          logs: Array.isArray(logs) ? logs : []
        });
      }
      if (url.pathname === "/test-rubika") {
        if (!env.RUBIKA_TOKEN) {
          return Response.json({ ok: false, hasRubikaToken: false, rubikaReachable: false, detail: "RUBIKA_TOKEN missing" });
        }
        const me = await rubikaCall(env.RUBIKA_TOKEN, "getMe", {}, env, null, false);
        const reachable = Boolean(me && String(me.status || "").toUpperCase() === "OK");
        const botObj = me?.data?.bot || {};
        return Response.json({
          ok: reachable,
          hasRubikaToken: true,
          rubikaReachable: reachable,
          botTitle: botObj.bot_title || "",
          username: botObj.username || "",
          detail: reachable ? "Cloudflare edge connected to botapi.rubika.ir" : (me?.status_det || me?.status || "Cloudflare edge failed to reach botapi.rubika.ir")
        });
      }
      if (url.pathname === "/poll-rubika") {
        const pollRes = await pollRubikaUpdates(env);
        return Response.json(pollRes);
      }
      return Response.json({
        ok: true,
        studio: "Margo Bot Builder",
        bot: "$safeName",
        template: "$templateId",
        platform: env.BOT_PLATFORM || "DUAL",
        kvConnected: Boolean(env.BOT_KV),
        aiConnected: Boolean(env.AI),
        hasTgToken: Boolean(env.TG_TOKEN),
        hasRubikaToken: Boolean(env.RUBIKA_TOKEN),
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
      await appendLog(env, "warn", "post:" + url.pathname, "Invalid JSON body received");
      return Response.json({ status: "OK", error: "Invalid JSON" });
    }

    if (url.pathname === "/tg-admin") {
      if (!env.TG_TOKEN || !body || body.auth !== env.TG_TOKEN) {
        return Response.json({ ok: false, description: "Unauthorized" }, { status: 403 });
      }
      const allowed = new Set(["getMe", "setWebhook", "getWebhookInfo", "deleteWebhook", "sendMessage", "getFile"]);
      const method = String(body.method || "");
      if (!allowed.has(method)) {
        return Response.json({ ok: false, description: "Unsupported method" }, { status: 400 });
      }
      const tgResp = await tgCall(env.TG_TOKEN, method, body.payload || {}, env);
      return Response.json(tgResp || { ok: false, description: "Telegram request failed" });
    }

    const collectOutbox = url.searchParams.get("bridge") === "1" || request.headers.get("X-Margo-Bridge") === "1";

    if (!collectOutbox) {
      await appendLog(env, "info", "webhook_hit:" + url.pathname, JSON.stringify(body).slice(0, 240));
    }

    if (Array.isArray(body.updates)) {
      let processed = 0;
      const allActions = [];
      for (const upd of body.updates) {
        const ev = normalizeRubikaUpdateObject(upd);
        if (ev && ev.chatId) {
          const r = await processNormalizedEvent(ev, env, collectOutbox, url.origin);
          if (r.handled) processed++;
          if (Array.isArray(r.pendingActions)) allActions.push(...r.pendingActions);
        }
      }
      return Response.json({ status: "OK", handled: processed > 0, processed, pendingActions: allActions });
    }

    const event = normalizeIncoming(url.pathname, body);
    if (!event || !event.chatId) {
      await appendLog(env, "warn", "webhook:" + url.pathname, "Ignored payload: " + JSON.stringify(body).slice(0, 220));
      return Response.json({ status: "OK", ignored: true });
    }

    const result = await processNormalizedEvent(event, env, collectOutbox, url.origin);
    return Response.json({ status: "OK", ...result });
  },

  async scheduled(event, env, ctx) {
    if (env.RUBIKA_TOKEN) {
      await pollRubikaUpdates(env);
    }
  }
};
""".trimIndent()
    }
}
