package com.example.data.templates

object WorkerRuntimeHeader {
    fun buildHeader(botName: String, templateId: String): String {
        val safeName = botName.replace("\"", "\\\"").replace("\n", " ")
        return """
// ============================================================
// Margo Bot Studio — Unified Cloudflare Worker Runtime
// MARGO_RT_VER=6
// Bot: $safeName | Template: $templateId
// Platforms: Telegram Bot API & Rubika Bot API v3
// ============================================================

const __margoKvMem = new Map();
const __margoKvExp = new Map();
const __margoKvWrittenRaw = new Map();
const __margoKvDirty = new Set();
let __margoKvQuotaBlockedUntil = 0;

const __margoSeenMsgs = new Map();
let __margoMemLogs = [];
const __margoOutboxQueue = [];
const __margoBtnMaps = new Map();
let __margoLastEdgeLogTs = 0;
const __MARGO_META = { bot: "$safeName", template: "$templateId" };

function safeJsonParse(raw, fallback = {}) {
  try { return raw ? JSON.parse(raw) : fallback; } catch { return fallback; }
}

function readMemKvRaw(key) {
  if (!__margoKvMem.has(key)) return null;
  const exp = __margoKvExp.get(key);
  if (exp && Date.now() > exp) {
    __margoKvMem.delete(key);
    __margoKvExp.delete(key);
    __margoKvDirty.delete(key);
    return null;
  }
  return __margoKvMem.get(key);
}

async function kvGetJson(env, key, fallback = null) {
  const memRaw = readMemKvRaw(key);
  if (__margoKvDirty.has(key) && memRaw !== null) {
    return safeJsonParse(memRaw, fallback);
  }
  if (Date.now() < __margoKvQuotaBlockedUntil && memRaw !== null) {
    return safeJsonParse(memRaw, fallback);
  }
  if (!env || !env.BOT_KV) {
    return memRaw !== null ? safeJsonParse(memRaw, fallback) : fallback;
  }
  try {
    const raw = await env.BOT_KV.get(key);
    if (raw === null || raw === undefined) {
      return memRaw !== null ? safeJsonParse(memRaw, fallback) : fallback;
    }
    __margoKvMem.set(key, raw);
    __margoKvWrittenRaw.set(key, raw);
    return safeJsonParse(raw, fallback);
  } catch {
    return memRaw !== null ? safeJsonParse(memRaw, fallback) : fallback;
  }
}

async function kvPutJson(env, key, value, ttlSeconds = null) {
  let raw = "null";
  try {
    raw = JSON.stringify(value);
  } catch {
    return { ok: false, error: "JSON stringify failed" };
  }
  __margoKvMem.set(key, raw);
  if (ttlSeconds && Number(ttlSeconds) > 0) {
    __margoKvExp.set(key, Date.now() + Number(ttlSeconds) * 1000);
  } else {
    __margoKvExp.delete(key);
  }

  if (__margoKvWrittenRaw.get(key) === raw && !__margoKvDirty.has(key)) {
    return { ok: true, cached: true };
  }
  if (!env || !env.BOT_KV) {
    return { ok: false, memoryOnly: true };
  }
  if (Date.now() < __margoKvQuotaBlockedUntil) {
    __margoKvDirty.add(key);
    return { ok: false, quotaLimited: true };
  }
  try {
    const options = ttlSeconds ? { expirationTtl: ttlSeconds } : undefined;
    await env.BOT_KV.put(key, raw, options);
    __margoKvWrittenRaw.set(key, raw);
    __margoKvDirty.delete(key);
    return { ok: true };
  } catch (err) {
    __margoKvDirty.add(key);
    const msg = String(err?.message || err || "");
    if (/limit|quota|exceeded|429/i.test(msg)) {
      __margoKvQuotaBlockedUntil = Date.now() + 300000;
    }
    return { ok: false, error: msg, memoryFallback: true };
  }
}

async function kvDel(env, key) {
  __margoKvMem.delete(key);
  __margoKvExp.delete(key);
  __margoKvWrittenRaw.delete(key);
  __margoKvDirty.delete(key);
  if (!env || !env.BOT_KV) return;
  if (Date.now() < __margoKvQuotaBlockedUntil) return;
  try {
    await env.BOT_KV.delete(key);
  } catch (err) {
    const msg = String(err?.message || err || "");
    if (/limit|quota|exceeded|429/i.test(msg)) {
      __margoKvQuotaBlockedUntil = Date.now() + 300000;
    }
  }
}

function getConfig(env) {
  return safeJsonParse(env?.EXTRA_CONFIG, {});
}

function isDuplicateMessage(platform, messageId) {
  const cleanId = String(messageId || "").trim();
  if (!cleanId) return false;
  const key = String(platform || "unk") + "_" + cleanId;
  const now = Date.now();
  const prevExp = __margoSeenMsgs.get(key);
  if (prevExp && now < prevExp) {
    return true;
  }
  __margoSeenMsgs.set(key, now + 180000);
  if (__margoSeenMsgs.size > 400) {
    for (const [k, exp] of __margoSeenMsgs.entries()) {
      if (now >= exp) __margoSeenMsgs.delete(k);
    }
    if (__margoSeenMsgs.size > 400) {
      const oldestKey = __margoSeenMsgs.keys().next().value;
      if (oldestKey) __margoSeenMsgs.delete(oldestKey);
    }
  }
  return false;
}

async function appendLog(env, level, source, detail) {
  const detailStr = typeof detail === "string" ? detail : JSON.stringify(detail);
  const entry = {
    at: new Date().toISOString(),
    level: String(level || "info"),
    source: String(source || "worker"),
    detail: String(detailStr || "").slice(0, 450)
  };
  __margoMemLogs.unshift(entry);
  if (__margoMemLogs.length > 40) {
    __margoMemLogs = __margoMemLogs.slice(0, 40);
  }
  // Only persist error logs to KV to protect Cloudflare Free tier 1,000 puts/day quota
  if (entry.level === "error" && env && env.BOT_KV && Date.now() >= __margoKvQuotaBlockedUntil) {
    try {
      const existing = await kvGetJson(env, "_margo_logs", []);
      const list = Array.isArray(existing) ? existing : [];
      list.unshift(entry);
      await kvPutJson(env, "_margo_logs", list.slice(0, 25));
    } catch {}
  }
}

async function enqueueBridgeAction(env, method, payload) {
  const action = { method: String(method || ""), payload: payload || {} };
  if (!action.method) return;
  __margoOutboxQueue.push(action);
  if (__margoOutboxQueue.length > 50) {
    __margoOutboxQueue.splice(0, __margoOutboxQueue.length - 50);
  }
  if (env && env.BOT_KV && Date.now() >= __margoKvQuotaBlockedUntil) {
    const existing = await kvGetJson(env, "_margo_bridge_q", []);
    const list = Array.isArray(existing) ? existing : [];
    list.push(action);
    await kvPutJson(env, "_margo_bridge_q", list.slice(-25), 300);
  }
}

async function drainBridgeOutbox(env) {
  const items = __margoOutboxQueue.splice(0, __margoOutboxQueue.length);
  if (env && env.BOT_KV) {
    const kvItems = await kvGetJson(env, "_margo_bridge_q", []);
    if (Array.isArray(kvItems) && kvItems.length > 0) {
      await kvDel(env, "_margo_bridge_q");
      const seen = new Set(items.map(a => JSON.stringify(a)));
      for (const a of kvItems) {
        const sig = JSON.stringify(a);
        if (!seen.has(sig)) {
          seen.add(sig);
          items.push(a);
        }
      }
    }
  }
  return items;
}

async function tgCall(token, method, payload, env = null) {
  if (!token) return null;
  try {
    const opts = {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      opts.signal = AbortSignal.timeout(8000);
    }
    const res = await fetch("https://api.telegram.org/bot" + token + "/" + method, opts);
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
  const canQueueFallback = !outbox && method !== "getUpdates" && method !== "getMe" && method !== "getFile";
  try {
    const fetchOpts = {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Accept": "application/json",
        "User-Agent": "Mozilla/5.0 (compatible; MargoBotWorker/3.2)"
      },
      body: JSON.stringify(payload || {})
    };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      fetchOpts.signal = AbortSignal.timeout(8000);
    }
    const res = await fetch("https://botapi.rubika.ir/v3/" + token + "/" + method, fetchOpts);
    const rawText = await res.text().catch(() => "");
    const data = safeJsonParse(rawText, null);
    const statusStr = String(data?.status || "").toUpperCase();
    const statusOk = Boolean(data && statusStr === "OK");
    if (!res.ok || !statusOk) {
      if (outbox) {
        outbox.push({ method, payload: payload || {} });
        return { status: "QUEUED_FOR_BRIDGE", ok: true };
      }
      // If Rubika explicitly rejected input payload, let caller retry with simpler payload
      if (res.ok && statusStr.includes("INPUT")) {
        return data || { status: statusStr, status_det: rawText.slice(0, 180) };
      }
      // Cloudflare edge failed or got blocked -> queue for Live Bridge pickup
      if (canQueueFallback) {
        await enqueueBridgeAction(env, method, payload);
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
    if (canQueueFallback) {
      await enqueueBridgeAction(env, method, payload);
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

function buildRubikaKeypadRows(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return [];
  return buttonsGrid
    .filter(row => Array.isArray(row) && row.length > 0)
    .map(row => ({
      buttons: row.map((btn, idx) => ({
        id: String(btn.id || ("btn_" + idx)).slice(0, 64),
        type: "Simple",
        button_text: btn.url ? (String(btn.label) + " 🔗") : String(btn.label)
      }))
    }));
}

function toRubikaKeypad(buttonsGrid) {
  const rows = buildRubikaKeypadRows(buttonsGrid);
  return rows.length > 0 ? { rows } : undefined;
}

function toRubikaChatKeypad(buttonsGrid) {
  const rows = buildRubikaKeypadRows(buttonsGrid);
  return rows.length > 0 ? { rows, resize_keyboard: true, on_time_keyboard: false } : undefined;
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

  if (platform === "rubika" && (env?.RUBIKA_TOKEN || outbox)) {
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
    const chatKp = toRubikaChatKeypad(buttonsGrid);
    if (kp) {
      const mapKey = "_btn_map_rubika_" + String(chatId);
      const prevMap = __margoBtnMaps.get(mapKey) || (await kvGetJson(env, mapKey, {})) || {};
      const added = extractButtonLabelMap(buttonsGrid);
      const nextMap = { ...(typeof prevMap === "object" ? prevMap : {}), ...added };
      __margoBtnMaps.set(mapKey, nextMap);
      if (env.BOT_KV) {
        await kvPutJson(env, mapKey, nextMap, 86400);
      }
    }

    const body = { chat_id: String(chatId), text: safeText };
    if (kp) {
      body.inline_keypad = kp;
      if (chatKp) {
        body.chat_keypad = chatKp;
        body.chat_keypad_type = "New";
      }
    }
    if (outbox) {
      outbox.push({ method: "sendMessage", payload: body });
      return { status: "QUEUED_FOR_BRIDGE", ok: true };
    }
    const res = await rubikaCall(env.RUBIKA_TOKEN, "sendMessage", body, env, null, false);
    const statusStr = String(res?.status || "").toUpperCase();
    if (statusStr === "OK" || statusStr === "QUEUED_FOR_BRIDGE") {
      return res;
    }
    if (kp && chatKp) {
      const inlineOnly = { chat_id: String(chatId), text: safeText, inline_keypad: kp };
      const r2 = await rubikaCall(env.RUBIKA_TOKEN, "sendMessage", inlineOnly, env, null, false);
      if (r2 && ["OK", "QUEUED_FOR_BRIDGE"].includes(String(r2.status || "").toUpperCase())) return r2;
    }
    if (kp) {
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
  if (platform === "rubika" && (env?.RUBIKA_TOKEN || outbox)) {
    return rubikaCall(env?.RUBIKA_TOKEN || "bridge", "sendFile", {
      chat_id: String(chatId),
      file_id: fileId,
      text: caption || ""
    }, env, outbox, true);
  }
  return null;
}

async function deleteMessageOnPlatform(env, platform, chatId, messageId, outbox = null) {
  if (!messageId) return;
  if (platform === "telegram" && env?.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "deleteMessage", { chat_id: chatId, message_id: Number(messageId) }, env);
  } else if (platform === "rubika" && (env?.RUBIKA_TOKEN || outbox)) {
    await rubikaCall(env?.RUBIKA_TOKEN || "bridge", "deleteMessage", { chat_id: String(chatId), message_id: String(messageId) }, env, outbox, true);
  }
}

async function banUserOnPlatform(env, platform, chatId, userId, outbox = null) {
  if (!userId) return;
  if (platform === "telegram" && env?.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "banChatMember", { chat_id: chatId, user_id: Number(userId) }, env);
  } else if (platform === "rubika" && (env?.RUBIKA_TOKEN || outbox)) {
    await rubikaCall(env?.RUBIKA_TOKEN || "bridge", "banChatMember", { chat_id: String(chatId), user_id: String(userId) }, env, outbox, true);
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
  const im = upd.inline_message || upd.inlineMessage || null;
  if (im && typeof im === "object") {
    const chatId = String(im.chat_id || upd.chat_id || im.sender_id || upd.sender_id || "");
    const buttonId = String(
      im.aux_data?.button_id ||
      im.button_id ||
      upd.aux_data?.button_id ||
      upd.button_id ||
      ""
    ).trim();
    return {
      platform: "rubika",
      isCallback: true,
      callbackQueryId: "",
      chatId,
      userId: String(im.sender_id || upd.sender_id || chatId),
      firstName: "کاربر روبیکا",
      username: "",
      text: String(im.text || upd.text || "").trim(),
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
  if (!chatId && !upd.new_message && !upd.updated_message && !upd.aux_data && !upd.button_id) return null;
  const nm = upd.new_message || upd.updated_message || {};
  if (String(nm.sender_type || "").toLowerCase() === "bot") return null;
  const buttonId = String(
    nm.aux_data?.button_id ||
    nm.button_id ||
    upd.aux_data?.button_id ||
    upd.button_id ||
    ""
  ).trim();
  const file = nm.file || nm.file_inline || upd.file || upd.file_inline || {};
  const sticker = nm.sticker || null;
  const fileId = String(file.file_id || sticker?.file_id || "");
  const eventType = String(upd.type || "NewMessage");
  const isInlineType = /inline|callback/i.test(eventType);
  const resolvedChatId = chatId || String(nm.sender_id || upd.sender_id || "");
  const isNewMember = eventType === "AddedToGroup" ||
    Boolean(nm.event_data && String(nm.event_data.type || "").includes("Joined"));
  const rawText = nm.text !== undefined ? nm.text : (upd.text || "");
  return {
    platform: "rubika",
    isCallback: Boolean(buttonId || isInlineType),
    callbackQueryId: "",
    chatId: resolvedChatId,
    userId: String(nm.sender_id || upd.sender_id || resolvedChatId),
    firstName: "کاربر روبیکا",
    username: "",
    text: eventType === "StartedBot" && !rawText ? "/start" : String(rawText || "").trim(),
    buttonId,
    messageId: nm.message_id ? String(nm.message_id) : (upd.message_id ? String(upd.message_id) : ""),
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
  if (body.inline_message || body.inlineMessage) {
    return normalizeRubikaUpdateObject(body);
  }

  // Rubika v3 Webhook Update (receiveUpdate)
  if (body.update) {
    return normalizeRubikaUpdateObject(body.update);
  }

  // Rubika v3 Nested data.update or data.inline_message
  if (body.data && (body.data.update || body.data.inline_message || body.data.inlineMessage)) {
    return normalizeRubikaUpdateObject(body.data.update || body.data);
  }

  // Rubika v3 Direct Update Object (from getUpdates or direct payload)
  if (body.chat_id || body.new_message || body.updated_message || body.aux_data || body.button_id || body.type) {
    return normalizeRubikaUpdateObject(body);
  }

  return null;
}

function checkAdminApiAuth(request, env) {
  const tok = String(request.headers.get("X-Admin-Token") || "");
  const valid = String(env.ADMIN_API_TOKEN || env.TG_TOKEN || env.RUBIKA_TOKEN || "");
  return valid.length > 0 && tok.length > 0 && tok === valid;
}

async function upsertRuntimeUser(env, event) {
  const key = "u_" + event.platform + "_" + event.userId;
  const now = Date.now();
  const prev = await kvGetJson(env, key, null);
  const rec = prev && typeof prev === "object" ? prev : {};
  rec.id = String(event.userId);
  rec.platform = event.platform;
  rec.chatId = String(event.chatId);
  if (event.firstName) rec.name = event.firstName;
  if (event.username) rec.username = event.username;
  if (!rec.joinedAt) rec.joinedAt = now;
  rec.lastActive = now;
  rec.msgs = (rec.msgs || 0) + 1;
  if (!rec.status) rec.status = "active";
  await kvPutJson(env, key, rec);
  const idx = await kvGetJson(env, "_user_index", []);
  if (!idx.includes(key)) {
    idx.push(key);
    await kvPutJson(env, "_user_index", idx.slice(-5000));
  }
  return rec;
}

async function adminFindUserRecord(env, userId) {
  const id = String(userId || "");
  if (!id) return null;
  const direct1 = await kvGetJson(env, "u_telegram_" + id, null);
  if (direct1 && direct1.id) return direct1;
  const direct2 = await kvGetJson(env, "u_rubika_" + id, null);
  if (direct2 && direct2.id) return direct2;
  const idx = await kvGetJson(env, "_user_index", []);
  for (const k of idx) {
    const r = await kvGetJson(env, k, null);
    if (r && String(r.id) === id) return r;
  }
  return null;
}

async function walletGet(env, userId) {
  return await kvGetJson(env, "w_" + userId, { userId: String(userId), balance: 0, purchased: 0, spent: 0, lastTxAt: 0 });
}

async function finRecord(env, tx) {
  const arr = await kvGetJson(env, "fin_transactions", []);
  arr.unshift(tx);
  await kvPutJson(env, "fin_transactions", arr.slice(0, 500));
}

async function walletAdjust(env, userId, delta, reason, meta) {
  const m = meta || {};
  const d = Math.round(Number(delta) || 0);
  if (d === 0) return { ok: false, error: "zero_delta" };
  const lockKey = "lock_w_" + userId;
  const existingLock = await kvGetJson(env, lockKey, null);
  if (existingLock) return { ok: false, error: "locked" };
  await kvPutJson(env, lockKey, { t: Date.now() }, 8);
  try {
    const w = await walletGet(env, userId);
    const next = (Number(w.balance) || 0) + d;
    if (next < 0) return { ok: false, error: "insufficient", balance: Number(w.balance) || 0 };
    const upd = {
      userId: String(userId),
      balance: next,
      purchased: (Number(w.purchased) || 0) + (d > 0 ? d : 0),
      spent: (Number(w.spent) || 0) + (d < 0 ? -d : 0),
      lastTxAt: Date.now()
    };
    await kvPutJson(env, "w_" + userId, upd);
    const tx = {
      transaction_id: m.txId || ("TX-" + Date.now() + "-" + Math.floor(Math.random() * 900 + 100)),
      bot_id: __MARGO_META.bot,
      template_id: __MARGO_META.template,
      user_id: String(userId),
      order_id: m.orderId || "",
      amount: Math.abs(d),
      currency: "IRT",
      payment_method: m.method || "admin",
      status: d > 0 ? "credit" : "debit",
      reason: reason || "",
      created_at: new Date().toISOString(),
      verified_at: d > 0 && m.method === "receipt" ? new Date().toISOString() : "",
      verified_by: m.by || ""
    };
    await finRecord(env, tx);
    return { ok: true, wallet: upd, tx: tx };
  } finally {
    await kvDel(env, lockKey);
  }
}

async function adminApiListUsers(url, request, env) {
  const q = (url.searchParams.get("q") || "").toLowerCase();
  const filter = url.searchParams.get("filter") || "all";
  const page = Math.max(1, parseInt(url.searchParams.get("page") || "1", 10) || 1);
  const size = Math.min(100, Math.max(5, parseInt(url.searchParams.get("size") || "30", 10) || 30));
  const idx = await kvGetJson(env, "_user_index", []);
  const now = Date.now();
  const recs = [];
  for (const k of idx) {
    const r = await kvGetJson(env, k, null);
    if (r && r.id) recs.push(r);
  }
  let out = recs;
  if (q) {
    out = out.filter(r => String(r.id).includes(q) || String(r.name || "").toLowerCase().includes(q) || String(r.username || "").toLowerCase().includes(q));
  }
  if (filter === "new") out = out.filter(r => now - (r.joinedAt || 0) < 86400000);
  else if (filter === "active") out = out.filter(r => now - (r.lastActive || 0) < 7 * 86400000);
  else if (filter === "banned") out = out.filter(r => r.status === "banned");
  out.sort((a, b) => (b.lastActive || 0) - (a.lastActive || 0));
  const total = out.length;
  const start = (page - 1) * size;
  return Response.json({ ok: true, total: total, page: page, size: size, users: out.slice(start, start + size) });
}

async function adminApiUserDetail(url, request, env) {
  const id = String(url.searchParams.get("id") || "");
  const rec = await adminFindUserRecord(env, id);
  if (!rec) return Response.json({ ok: false, error: "not_found" }, { status: 404 });
  const uid = String(rec.id);
  const storeOrders = (await kvGetJson(env, "store_orders", [])).filter(o => String(o.userId) === uid);
  const coinOrders = (await kvGetJson(env, "coin_orders", [])).filter(o => String(o.userId) === uid);
  const tickets = (await kvGetJson(env, "tickets_list", [])).filter(t => String(t.userId) === uid);
  const finTx = (await kvGetJson(env, "fin_transactions", [])).filter(t => String(t.user_id) === uid);
  const wallet = await walletGet(env, uid);
  return Response.json({ ok: true, user: rec, wallet: wallet, storeOrders: storeOrders.slice(0, 20), coinOrders: coinOrders.slice(0, 20), tickets: tickets.slice(0, 20), transactions: finTx.slice(0, 30) });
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

  // Resolve chat_keypad / text-based button click via in-memory or KV button map
  if (!event.buttonId && event.text) {
    const mapKey = "_btn_map_" + event.platform + "_" + event.chatId;
    const btnMap = __margoBtnMaps.get(mapKey) || (await kvGetJson(env, mapKey, null));
    if (btnMap && typeof btnMap === "object") {
      const cleanTxt = String(event.text).trim();
      const matchedId = btnMap[cleanTxt] || btnMap[cleanTxt.replace(/[\u200c\u200f]/g, "").trim()];
      if (matchedId) {
        event.buttonId = String(matchedId);
        event.isCallback = true;
      }
    }
  }

  if (event.messageId && !event.isCallback) {
    if (isDuplicateMessage(event.platform, event.messageId)) {
      return { handled: false, reason: "duplicate", pendingActions: [] };
    }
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
    kvDel: (key) => kvDel(env, key),
    wallet: (uid = event.userId) => walletGet(env, uid),
    walletAdjust: (uid, delta, reason, meta) => walletAdjust(env, uid, delta, reason, meta),
    finRecord: (tx) => finRecord(env, tx),
    userRecord: (uid = event.userId) => adminFindUserRecord(env, uid)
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
    if (!event.isGroup) {
      try { await upsertRuntimeUser(env, event); } catch (uErr) {
        await appendLog(env, "warn", "user_upsert", uErr?.message || String(uErr));
      }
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
    const now = Date.now();
    if (now - __margoLastEdgeLogTs > 1800000) {
      __margoLastEdgeLogTs = now;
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
    try {
      const url = new URL(request.url);

      if (request.method === "GET") {
        if (url.pathname.startsWith("/download/")) {
          const code = url.pathname.replace("/download/", "").trim();
          return await handleFileDownloadRoute(code, env);
        }
        if (url.pathname === "/bridge-outbox") {
          const pendingActions = await drainBridgeOutbox(env);
          return Response.json({ ok: true, pendingActions });
        }
        if (url.pathname === "/logs") {
          if (url.searchParams.get("clear") === "1") {
            __margoMemLogs = [];
            await kvDel(env, "_margo_logs");
            return Response.json({
              ok: true,
              bot: "$safeName",
              template: "$templateId",
              runtimeVersion: 6,
              cleared: true,
              logs: []
            });
          }
          const kvLogs = await kvGetJson(env, "_margo_logs", []);
          const combined = [...__margoMemLogs, ...(Array.isArray(kvLogs) ? kvLogs : [])];
          const seenLogs = new Set();
          const merged = [];
          for (const l of combined) {
            if (!l || typeof l !== "object") continue;
            const sig = String(l.at || "") + "|" + String(l.source || "") + "|" + String(l.detail || "");
            if (!seenLogs.has(sig)) {
              seenLogs.add(sig);
              merged.push(l);
            }
          }
          merged.sort((a, b) => String(b.at || "").localeCompare(String(a.at || "")));
          return Response.json({
            ok: true,
            bot: "$safeName",
            template: "$templateId",
            runtimeVersion: 6,
            cleared: false,
            logs: merged.slice(0, 40)
          });
        }
        if (url.pathname === "/test-rubika") {
          if (!env?.RUBIKA_TOKEN) {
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
        if (url.pathname === "/admin/users") {
          if (!checkAdminApiAuth(request, env)) return Response.json({ ok: false, error: "Unauthorized" }, { status: 403 });
          return await adminApiListUsers(url, request, env);
        }
        if (url.pathname === "/admin/user") {
          if (!checkAdminApiAuth(request, env)) return Response.json({ ok: false, error: "Unauthorized" }, { status: 403 });
          return await adminApiUserDetail(url, request, env);
        }
        return Response.json({
          ok: true,
          studio: "Margo Bot Builder",
          runtimeVersion: 6,
          bot: "$safeName",
          template: "$templateId",
          platform: env?.BOT_PLATFORM || "DUAL",
          kvConnected: Boolean(env?.BOT_KV),
          aiConnected: Boolean(env?.AI),
          hasTgToken: Boolean(env?.TG_TOKEN),
          hasRubikaToken: Boolean(env?.RUBIKA_TOKEN),
          kvQuotaLimited: Date.now() < __margoKvQuotaBlockedUntil,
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
        if (!env?.TG_TOKEN || !body || body.auth !== env.TG_TOKEN) {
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

      if (url.pathname === "/admin/user/block" || url.pathname === "/admin/user/credit" || url.pathname === "/admin/send") {
        if (!checkAdminApiAuth(request, env)) {
          return Response.json({ ok: false, error: "Unauthorized" }, { status: 403 });
        }
        if (url.pathname === "/admin/user/block") {
          const rec = await adminFindUserRecord(env, body.id);
          if (!rec) return Response.json({ ok: false, error: "not_found" }, { status: 404 });
          rec.status = body.banned === false ? "active" : "banned";
          const uKey = "u_" + rec.platform + "_" + rec.id;
          await kvPutJson(env, uKey, rec);
          await appendLog(env, "warn", "admin_api", "user " + rec.id + " status -> " + rec.status);
          return Response.json({ ok: true, user: rec });
        }
        if (url.pathname === "/admin/user/credit") {
          const delta = Math.round(Number(body.delta) || 0);
          const res = await walletAdjust(env, body.id, delta, String(body.reason || ""), { method: "admin", by: String(body.by || "app-admin"), orderId: String(body.orderId || "") });
          return Response.json(res);
        }
        if (url.pathname === "/admin/send") {
          const rec = await adminFindUserRecord(env, body.id);
          if (!rec) return Response.json({ ok: false, error: "not_found" }, { status: 404 });
          const sendRes = await sendToPlatform(env, rec.platform, rec.chatId, String(body.text || ""), [], null);
          await appendLog(env, "info", "admin_api", "direct message sent to " + rec.id + " via " + rec.platform);
          return Response.json({ ok: true, platform: rec.platform, chatId: rec.chatId, result: sendRes || null });
        }
      }

      const collectOutbox = url.searchParams.get("bridge") === "1" || request.headers.get("X-Margo-Bridge") === "1";

      if (!collectOutbox) {
        await appendLog(env, "info", "webhook_hit:" + url.pathname, JSON.stringify(body).slice(0, 240));
      }

      if (Array.isArray(body.updates)) {
        let processed = 0;
        const allActions = [];
        for (const upd of body.updates) {
          try {
            const ev = normalizeRubikaUpdateObject(upd);
            if (ev && ev.chatId) {
              const r = await processNormalizedEvent(ev, env, collectOutbox, url.origin);
              if (r.handled) processed++;
              if (Array.isArray(r.pendingActions)) allActions.push(...r.pendingActions);
            }
          } catch (itemErr) {
            await appendLog(env, "error", "batch_item", itemErr?.message || String(itemErr));
          }
        }
        if (collectOutbox) {
          const extraQueued = await drainBridgeOutbox(env);
          if (extraQueued.length > 0) allActions.push(...extraQueued);
        }
        return Response.json({ status: "OK", handled: processed > 0, processed, pendingActions: allActions });
      }

      const event = normalizeIncoming(url.pathname, body);
      if (!event || !event.chatId) {
        await appendLog(env, "warn", "webhook:" + url.pathname, "Ignored payload: " + JSON.stringify(body).slice(0, 220));
        return Response.json({ status: "OK", ignored: true });
      }

      const result = await processNormalizedEvent(event, env, collectOutbox, url.origin);
      if (collectOutbox) {
        const extraQueued = await drainBridgeOutbox(env);
        if (extraQueued.length > 0) {
          result.pendingActions = [...(result.pendingActions || []), ...extraQueued];
        }
      }
      return Response.json({ status: "OK", ...result });
    } catch (fatal) {
      try {
        await appendLog(env, "error", "worker_fatal", fatal?.message || String(fatal));
      } catch {}
      return Response.json({
        status: "OK",
        handled: false,
        error: fatal?.message || String(fatal),
        pendingActions: []
      });
    }
  },

  async scheduled(event, env, ctx) {
    try {
      if (env?.RUBIKA_TOKEN) {
        await pollRubikaUpdates(env);
      }
    } catch {}
  }
};
""".trimIndent()
    }
}
