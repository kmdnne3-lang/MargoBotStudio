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

function matchesAdminId(adminRaw, userId, chatId) {
  const tokens = String(adminRaw || "")
    .split(/[\s,;|]+/)
    .map(s => s.trim())
    .filter(Boolean);
  if (tokens.length === 0) return false;
  return tokens.includes(String(userId)) || tokens.includes(String(chatId));
}

// ================= COIN PURCHASE SYSTEM (MARGO_COIN_VER=1) =================
// Financial safety model (MANDATORY):
//  - With D1 binding (env.DB): atomic batch transactions + UNIQUE constraints.
//    Double-credit is impossible: tx_id = "TX-<orderId>-PURCHASE" is UNIQUE and the
//    order row is guarded by "credited = 0" inside the same transaction.
//  - Without D1: write-once idempotency marker per order (coin_tx_once_<orderId>)
//    guards the credit; panel shows a KV-mode warning banner.
//  - Receipts are ALWAYS reviewed manually by an admin; never auto-approved.
//  - Order amount is snapshotted at creation and can never be edited later.

const COIN_SCHEMA_SQL = [
  "CREATE TABLE IF NOT EXISTS coin_packages (id TEXT PRIMARY KEY UNIQUE, name TEXT NOT NULL, coins INTEGER NOT NULL, price INTEGER NOT NULL, discount INTEGER DEFAULT 0, description TEXT DEFAULT '', sort INTEGER DEFAULT 0, active INTEGER DEFAULT 1, updated_at TEXT)",
  "CREATE TABLE IF NOT EXISTS coin_orders (order_id TEXT PRIMARY KEY UNIQUE, user_id TEXT NOT NULL, chat_id TEXT, platform TEXT, package_id TEXT, package_name TEXT, package_coins INTEGER, package_price INTEGER, package_discount INTEGER, package_desc TEXT, amount INTEGER NOT NULL, coins INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'PENDING', credited INTEGER DEFAULT 0, reject_reason TEXT DEFAULT '', receipt_count INTEGER DEFAULT 0, created_at TEXT, updated_at TEXT, confirmed_by TEXT)",
  "CREATE TABLE IF NOT EXISTS coin_receipts (id INTEGER PRIMARY KEY AUTOINCREMENT, order_id TEXT, user_id TEXT, file_id TEXT, file_type TEXT, file_code TEXT, note TEXT, status TEXT DEFAULT 'UNDER_REVIEW', created_at TEXT, reviewed_by TEXT, review_note TEXT)",
  "CREATE TABLE IF NOT EXISTS coin_txs (tx_id TEXT PRIMARY KEY UNIQUE, order_id TEXT, user_id TEXT, type TEXT, coins INTEGER, amount INTEGER DEFAULT 0, status TEXT DEFAULT 'SUCCESS', created_at TEXT, by_admin TEXT, note TEXT)",
  "CREATE TABLE IF NOT EXISTS coin_wallets (user_key TEXT PRIMARY KEY UNIQUE, user_id TEXT, chat_id TEXT, platform TEXT, balance INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0), updated_at TEXT)",
  "CREATE TABLE IF NOT EXISTS coin_events (id INTEGER PRIMARY KEY AUTOINCREMENT, at TEXT, actor TEXT, action TEXT, order_id TEXT, detail TEXT)"
];

let __coinSchemaReady = false;

function coinDb(env) {
  return (env && env.DB && typeof env.DB.batch === "function" && typeof env.DB.prepare === "function") ? env.DB : null;
}

function coinUserKey(platform, userId) {
  return String(platform || "tg") + ":" + String(userId);
}

function coinNow() {
  return new Date().toISOString();
}

function coinFmt(n) {
  let s = String(Math.round(Number(n) || 0));
  let out = "";
  while (s.length > 3) { out = "," + s.slice(-3) + out; s = s.slice(0, -3); }
  return s + out;
}

function coinAmountOf(pkg) {
  const price = Math.max(0, Number(pkg.price) || 0);
  const discount = Math.min(90, Math.max(0, Number(pkg.discount) || 0));
  return Math.round(price * (100 - discount) / 100);
}

async function coinEnsureSchema(env) {
  const db = coinDb(env);
  if (!db || __coinSchemaReady) return;
  for (let i = 0; i < COIN_SCHEMA_SQL.length; i++) {
    try { await db.prepare(COIN_SCHEMA_SQL[i]).run(); } catch (e) {
      await appendLog(env, "error", "coin:schema", COIN_SCHEMA_SQL[i].slice(0, 40) + " :: " + (e && e.message ? e.message : String(e)));
    }
  }
  __coinSchemaReady = true;
}

async function coinLog(env, action, orderId, actor, detail) {
  const at = coinNow();
  const db = coinDb(env);
  if (db) {
    try {
      await db.prepare("INSERT INTO coin_events (at, actor, action, order_id, detail) VALUES (?,?,?,?,?)")
        .bind(at, String(actor || ""), String(action || ""), String(orderId || ""), String(detail || "").slice(0, 500)).run();
      return;
    } catch (e) {}
  }
  try {
    const log = await kvGetJson(env, "coin_events", []);
    log.unshift({ at, actor: String(actor || ""), action: String(action || ""), orderId: String(orderId || ""), detail: String(detail || "").slice(0, 500) });
    await kvPutJson(env, "coin_events", log.slice(0, 200));
  } catch (e) {}
}

async function coinEventsForOrder(env, orderId, limit) {
  const db = coinDb(env);
  if (db) {
    try {
      const res = await db.prepare("SELECT at, actor, action, detail FROM coin_events WHERE order_id = ? ORDER BY at DESC LIMIT " + (Number(limit) || 30)).bind(String(orderId)).all();
      return res && res.results ? res.results : [];
    } catch (e) { return []; }
  }
  const log = await kvGetJson(env, "coin_events", []);
  return log.filter(e => e && e.orderId === String(orderId)).slice(0, Number(limit) || 30);
}

// ---------------- packages ----------------
function coinDefaultPackages() {
  return [
    { id: "pkg1", name: "پکیج برنزی", coins: 100, price: 95000, discount: 0, description: "۱۰۰ سکه برای شروع گفتگوهای ناشناس", sort: 1, active: 1 },
    { id: "pkg2", name: "پکیج نقره‌ای", coins: 550, price: 490000, discount: 10, description: "۵۵۰ سکه همراه با ۱۰٪ تخفیف ویژه", sort: 2, active: 1 },
    { id: "pkg3", name: "پکیج طلایی", coins: 1200, price: 990000, discount: 20, description: "۱۲۰۰ سکه با ۲۰٪ تخفیف ویژه", sort: 3, active: 1 }
  ];
}

async function coinPackagesSeed(env) {
  const defs = coinDefaultPackages();
  const db = coinDb(env);
  if (db) {
    for (let i = 0; i < defs.length; i++) {
      const p = defs[i];
      try {
        await db.prepare("INSERT INTO coin_packages (id, name, coins, price, discount, description, sort, active, updated_at) VALUES (?,?,?,?,?,?,?,?,?)")
          .bind(p.id, p.name, p.coins, p.price, p.discount, p.description, p.sort, 1, coinNow()).run();
      } catch (e) {}
    }
    return;
  }
  await kvPutJson(env, "coin_packages", defs);
}

function coinPackageRow(r) {
  return {
    id: String(r.id), name: String(r.name), coins: Number(r.coins) || 0, price: Number(r.price) || 0,
    discount: Number(r.discount) || 0, description: String(r.description || ""), sort: Number(r.sort) || 0,
    active: Number(r.active) === 0 ? 0 : 1
  };
}

async function coinPackagesGet(env, includeInactive) {
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const res = await db.prepare("SELECT * FROM coin_packages ORDER BY sort ASC, id ASC").all();
    let rows = (res && res.results) ? res.results.map(coinPackageRow) : [];
    if (rows.length === 0) {
      await coinPackagesSeed(env);
      const res2 = await db.prepare("SELECT * FROM coin_packages ORDER BY sort ASC, id ASC").all();
      rows = (res2 && res2.results) ? res2.results.map(coinPackageRow) : [];
    }
    return includeInactive ? rows : rows.filter(p => p.active === 1);
  }
  let list = await kvGetJson(env, "coin_packages", null);
  if (!list || !Array.isArray(list) || list.length === 0) {
    list = coinDefaultPackages();
    await kvPutJson(env, "coin_packages", list);
  }
  const norm = list.map(coinPackageRow);
  return includeInactive ? norm : norm.filter(p => p.active === 1);
}

async function coinPackageSave(env, pkg) {
  const db = coinDb(env);
  const now = coinNow();
  const id = String(pkg.id || ("pkg-" + Date.now().toString(36) + Math.random().toString(36).slice(2, 5)));
  const row = {
    id, name: String(pkg.name || "پکیج جدید").slice(0, 80), coins: Math.max(1, Number(pkg.coins) || 0),
    price: Math.max(0, Number(pkg.price) || 0), discount: Math.min(90, Math.max(0, Number(pkg.discount) || 0)),
    description: String(pkg.description || "").slice(0, 300), sort: Number(pkg.sort) || 0,
    active: Number(pkg.active) === 0 ? 0 : 1
  };
  if (db) {
    await coinEnsureSchema(env);
    await db.prepare("INSERT INTO coin_packages (id, name, coins, price, discount, description, sort, active, updated_at) VALUES (?,?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET name=excluded.name, coins=excluded.coins, price=excluded.price, discount=excluded.discount, description=excluded.description, sort=excluded.sort, active=excluded.active, updated_at=excluded.updated_at")
      .bind(row.id, row.name, row.coins, row.price, row.discount, row.description, row.sort, row.active, now).run();
  } else {
    let list = await kvGetJson(env, "coin_packages", null);
    if (!Array.isArray(list)) list = [];
    const i = list.findIndex(p => p && String(p.id) === id);
    if (i >= 0) list[i] = row; else list.push(row);
    await kvPutJson(env, "coin_packages", list);
  }
  await coinLog(env, "package_saved", "", "admin", id + " :: " + row.name);
  return row;
}

async function coinPackageDelete(env, pkgId) {
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    await db.prepare("DELETE FROM coin_packages WHERE id = ?").bind(String(pkgId)).run();
  } else {
    let list = await kvGetJson(env, "coin_packages", []);
    list = list.filter(p => p && String(p.id) !== String(pkgId));
    await kvPutJson(env, "coin_packages", list);
  }
  await coinLog(env, "package_deleted", "", "admin", String(pkgId));
  return { ok: true };
}

// ---------------- orders ----------------
const COIN_OPEN_STATUSES = ["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "REJECTED"];

async function coinOrderGet(env, orderId) {
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const row = await db.prepare("SELECT * FROM coin_orders WHERE order_id = ?").bind(String(orderId)).first();
    if (!row) return null;
    return {
      orderId: String(row.order_id), userId: String(row.user_id), chatId: String(row.chat_id || row.user_id),
      platform: String(row.platform || "telegram"), packageId: String(row.package_id || ""),
      packageName: String(row.package_name || ""), packageCoins: Number(row.package_coins) || 0,
      packagePrice: Number(row.package_price) || 0, packageDiscount: Number(row.package_discount) || 0,
      packageDesc: String(row.package_desc || ""), amount: Number(row.amount) || 0, coins: Number(row.coins) || 0,
      status: String(row.status || "PENDING"), credited: Number(row.credited) === 1,
      rejectReason: String(row.reject_reason || ""), receiptCount: Number(row.receipt_count) || 0,
      createdAt: String(row.created_at || ""), updatedAt: String(row.updated_at || ""), confirmedBy: String(row.confirmed_by || "")
    };
  }
  return await kvGetJson(env, "coin_order_" + String(orderId), null);
}

async function coinOrderCreate(env, p) {
  const open = await coinFindOpenOrder(env, p.userId);
  if (open) return { ok: false, reason: "open_order", order: open };
  const db = coinDb(env);
  const now = coinNow();
  const orderId = "ORD-" + now.slice(2, 10).replace(/-/g, "") + "-" + Math.random().toString(36).slice(2, 8).toUpperCase();
  const order = {
    orderId, userId: String(p.userId), chatId: String(p.chatId || p.userId), platform: String(p.platform || "telegram"),
    packageId: String(p.pkg.id || "pkg"), packageName: String(p.pkg.name || "").slice(0, 80),
    packageCoins: Number(p.pkg.coins) || 0, packagePrice: Number(p.pkg.price) || 0,
    packageDiscount: Number(p.pkg.discount) || 0, packageDesc: String(p.pkg.description || "").slice(0, 300),
    amount: Number(p.amount) || 0, coins: Number(p.pkg.coins) || 0,
    status: "PENDING", credited: false, rejectReason: "", receiptCount: 0, createdAt: now, updatedAt: now, confirmedBy: ""
  };
  if (db) {
    await coinEnsureSchema(env);
    await db.prepare("INSERT INTO coin_orders (order_id, user_id, chat_id, platform, package_id, package_name, package_coins, package_price, package_discount, package_desc, amount, coins, status, credited, reject_reason, receipt_count, created_at, updated_at, confirmed_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,0,'',0,?,?,'')")
      .bind(order.orderId, order.userId, order.chatId, order.platform, order.packageId, order.packageName, order.packageCoins, order.packagePrice, order.packageDiscount, order.packageDesc, order.amount, order.coins, "PENDING", now, now).run();
  } else {
    const idx = await kvGetJson(env, "coin_orders_idx", []);
    idx.push(orderId);
    await kvPutJson(env, "coin_orders_idx", idx.slice(-500));
    await kvPutJson(env, "coin_order_" + orderId, order);
  }
  await coinLog(env, "order_created", orderId, "user:" + order.userId, "amount=" + order.amount + " coins=" + order.coins);
  await coinOrderSetStatus(env, orderId, "AWAITING_RECEIPT", "user:" + order.userId, "اطلاعات پرداخت نمایش داده شد؛ در انتظار رسید واریز");
  const fresh = await coinOrderGet(env, orderId);
  return { ok: true, order: fresh || order };
}

async function coinOrderSetStatus(env, orderId, status, actor, note) {
  const now = coinNow();
  const db = coinDb(env);
  if (db) {
    if (String(status) === "REJECTED" && note) {
      await db.prepare("UPDATE coin_orders SET status = ?, updated_at = ?, reject_reason = ? WHERE order_id = ?").bind(String(status), now, String(note).slice(0, 300), String(orderId)).run();
    } else {
      await db.prepare("UPDATE coin_orders SET status = ?, updated_at = ? WHERE order_id = ?").bind(String(status), now, String(orderId)).run();
    }
  } else {
    const order = await kvGetJson(env, "coin_order_" + String(orderId), null);
    if (!order) return;
    order.status = String(status);
    order.updatedAt = now;
    if (String(status) === "REJECTED" && note) order.rejectReason = String(note);
    await kvPutJson(env, "coin_order_" + String(orderId), order);
  }
  await coinLog(env, "status_" + String(status), String(orderId), String(actor || ""), String(note || ""));
}

async function coinFindOpenOrder(env, userId) {
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const ph = COIN_OPEN_STATUSES.map(() => "?").join(",");
    const row = await db.prepare("SELECT * FROM coin_orders WHERE user_id = ? AND status IN (" + ph + ") ORDER BY created_at DESC LIMIT 1")
      .bind(String(userId), COIN_OPEN_STATUSES[0], COIN_OPEN_STATUSES[1], COIN_OPEN_STATUSES[2], COIN_OPEN_STATUSES[3]).first();
    return row ? await coinOrderGet(env, row.order_id) : null;
  }
  const idx = await kvGetJson(env, "coin_orders_idx", []);
  for (let i = idx.length - 1; i >= 0; i--) {
    const o = await kvGetJson(env, "coin_order_" + String(idx[i]), null);
    if (o && String(o.userId) === String(userId) && COIN_OPEN_STATUSES.indexOf(String(o.status)) >= 0) return o;
  }
  return null;
}

function coinStatusGroup(group) {
  if (group === "NEW") return ["PENDING", "AWAITING_RECEIPT"];
  if (group === "REVIEW") return ["UNDER_REVIEW"];
  if (group === "PAID") return ["COMPLETED"];
  if (group === "REJECTED") return ["REJECTED"];
  if (group === "COMPLETED") return ["COMPLETED"];
  if (group === "CANCELLED") return ["CANCELLED"];
  return null;
}

async function coinOrdersList(env, group, limit) {
  const lim = Math.min(200, Math.max(1, Number(limit) || 60));
  const statuses = coinStatusGroup(group);
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    let res;
    if (statuses) {
      const ph = statuses.map(() => "?").join(",");
      res = await db.prepare("SELECT * FROM coin_orders WHERE status IN (" + ph + ") ORDER BY updated_at DESC LIMIT " + lim)
        .bind(...statuses).all();
    } else {
      res = await db.prepare("SELECT * FROM coin_orders ORDER BY updated_at DESC LIMIT " + lim).all();
    }
    const rows = (res && res.results) ? res.results : [];
    const out = [];
    for (let i = 0; i < rows.length; i++) {
      const o = await coinOrderGet(env, rows[i].order_id);
      if (o) out.push(o);
    }
    return out;
  }
  const idx = await kvGetJson(env, "coin_orders_idx", []);
  const out = [];
  for (let i = idx.length - 1; i >= 0 && out.length < lim; i--) {
    const o = await kvGetJson(env, "coin_order_" + String(idx[i]), null);
    if (!o) continue;
    if (!statuses || statuses.indexOf(String(o.status)) >= 0) out.push(o);
  }
  return out;
}

// ---------------- receipts ----------------
async function coinReceiptAdd(env, orderId, rc) {
  const order = await coinOrderGet(env, orderId);
  if (!order) return { ok: false, reason: "no_order", message: "سفارش یافت نشد." };
  if (order.status === "COMPLETED" || order.status === "CANCELLED") {
    return { ok: false, reason: "order_closed", message: "این سفارش بسته شده است." };
  }
  const now = coinNow();
  const code = "rc" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
  try {
    await kvPutJson(env, "file_" + code, {
      platform: String(rc.platform || order.platform), fileId: String(rc.fileId || ""),
      name: "receipt-" + orderId + "-" + code + (rc.fileType === "photo" ? ".jpg" : ""), directUrl: ""
    });
  } catch (e) {}
  const db = coinDb(env);
  const receipt = {
    orderId: order.orderId, userId: String(rc.userId || order.userId), fileId: String(rc.fileId || ""),
    fileType: String(rc.fileType || "photo"), fileCode: code, note: String(rc.note || "").slice(0, 300),
    status: "UNDER_REVIEW", createdAt: now
  };
  if (db) {
    await coinEnsureSchema(env);
    await db.prepare("INSERT INTO coin_receipts (order_id, user_id, file_id, file_type, file_code, note, status, created_at) VALUES (?,?,?,?,?,?,?,?)")
      .bind(receipt.orderId, receipt.userId, receipt.fileId, receipt.fileType, receipt.fileCode, receipt.note, "UNDER_REVIEW", now).run();
    await db.prepare("UPDATE coin_orders SET receipt_count = receipt_count + 1 WHERE order_id = ?").bind(order.orderId).run();
  } else {
    const list = await kvGetJson(env, "coin_receipts_" + order.orderId, []);
    list.push(receipt);
    await kvPutJson(env, "coin_receipts_" + order.orderId, list.slice(-20));
    order.receiptCount = (Number(order.receiptCount) || 0) + 1;
    await kvPutJson(env, "coin_order_" + order.orderId, order);
  }
  await coinOrderSetStatus(env, order.orderId, "UNDER_REVIEW", "user:" + receipt.userId, "رسید جدید دریافت شد (" + (Number(order.receiptCount) + 1) + "م)");
  await coinNotifyAdmin(env, "🧾 رسید خرید سکه دریافت شد\n\nشناسه سفارش: " + order.orderId + "\nکاربر: " + receipt.userId + "\nمبلغ: " + coinFmt(order.amount) + " تومان\nپکیج: " + order.packageName + " (" + order.coins + " سکه)\n\nبرای تأیید به پنل مدیریت مراجعه کنید: " + "/admin");
  return { ok: true, orderId: order.orderId };
}

async function coinReceiptsForOrder(env, orderId) {
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const res = await db.prepare("SELECT * FROM coin_receipts WHERE order_id = ? ORDER BY created_at DESC LIMIT 20").bind(String(orderId)).all();
    const rows = (res && res.results) ? res.results : [];
    return rows.map(r => ({
      id: Number(r.id), orderId: String(r.order_id), userId: String(r.user_id), fileId: String(r.file_id || ""),
      fileType: String(r.file_type || "photo"), fileCode: String(r.file_code || ""), note: String(r.note || ""),
      status: String(r.status || "UNDER_REVIEW"), createdAt: String(r.created_at || "")
    }));
  }
  return await kvGetJson(env, "coin_receipts_" + String(orderId), []);
}

// ---------------- wallet & transactions (atomic credit) ----------------
async function coinWalletGet(env, platform, userId) {
  const ukey = coinUserKey(platform, userId);
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const row = await db.prepare("SELECT balance FROM coin_wallets WHERE user_key = ?").bind(ukey).first();
    return { balance: row ? Number(row.balance) || 0 : 0 };
  }
  const w = await kvGetJson(env, "coin_wallet_" + ukey, { balance: 0 });
  return { balance: Number(w.balance) || 0 };
}

async function coinTxsForUser(env, platform, userId, limit) {
  const lim = Math.min(100, Math.max(1, Number(limit) || 15));
  const db = coinDb(env);
  if (db) {
    await coinEnsureSchema(env);
    const res = await db.prepare("SELECT tx_id, order_id, type, coins, amount, status, created_at, by_admin, note FROM coin_txs WHERE user_id = ? ORDER BY created_at DESC LIMIT " + lim).bind(String(userId)).all();
    const rows = (res && res.results) ? res.results : [];
    return rows.map(r => ({
      txId: String(r.tx_id), orderId: String(r.order_id || ""), type: String(r.type || ""), coins: Number(r.coins) || 0,
      amount: Number(r.amount) || 0, status: String(r.status || ""), at: String(r.created_at || ""), byAdmin: String(r.by_admin || ""), note: String(r.note || "")
    }));
  }
  const w = await kvGetJson(env, "coin_wallet_" + coinUserKey(platform, userId), { balance: 0, txs: [] });
  return (Array.isArray(w.txs) ? w.txs : []).slice(0, lim);
}

function coinTxTypeFa(t) {
  if (t === "PURCHASE") return "خرید سکه";
  if (t === "USAGE") return "مصرف";
  if (t === "ADMIN_ADD") return "افزودن دستی مدیر";
  if (t === "ADMIN_REMOVE") return "کسر دستی مدیر";
  if (t === "REFUND") return "بازگشت وجه";
  return String(t || "");
}

async function coinConfirmAndCredit(env, orderId, adminId, note) {
  const order = await coinOrderGet(env, orderId);
  if (!order) return { ok: false, reason: "no_order", message: "سفارش یافت نشد." };
  if (order.credited || order.status === "COMPLETED") {
    return { ok: false, reason: "already", message: "این سفارش قبلاً تأیید و شارژ شده است؛ تراکنش تکراری ثبت نشد." };
  }
  if (["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "REJECTED"].indexOf(order.status) < 0) {
    return { ok: false, reason: "bad_status", message: "وضعیت فعلی سفارش (" + order.status + ") اجازه تأیید نمی‌دهد." };
  }
  const db = coinDb(env);
  const now = coinNow();
  const txId = "TX-" + order.orderId + "-PURCHASE";
  const ukey = coinUserKey(order.platform, order.userId);
  if (db) {
    await coinEnsureSchema(env);
    try {
      await db.batch([
        db.prepare("UPDATE coin_orders SET status = 'COMPLETED', credited = 1, confirmed_by = ?, updated_at = ? WHERE order_id = ? AND credited = 0")
          .bind(String(adminId || ""), now, order.orderId),
        db.prepare("INSERT INTO coin_txs (tx_id, order_id, user_id, type, coins, amount, status, created_at, by_admin, note) VALUES (?,?,?,'PURCHASE',?,?,'SUCCESS',?,?,?)")
          .bind(txId, order.orderId, order.userId, order.coins, order.amount, now, String(adminId || ""), String(note || "")),
        db.prepare("INSERT INTO coin_wallets (user_key, user_id, chat_id, platform, balance, updated_at) VALUES (?,?,?,?,?,?) ON CONFLICT(user_key) DO UPDATE SET balance = balance + excluded.balance, updated_at = excluded.updated_at")
          .bind(ukey, order.userId, order.chatId, order.platform, Number(order.coins) || 0, now)
      ]);
      const after = await db.prepare("SELECT balance FROM coin_wallets WHERE user_key = ?").bind(ukey).first();
      await coinLog(env, "order_completed", order.orderId, "admin:" + String(adminId || ""), "credited=" + order.coins + " balance=" + (after ? after.balance : "?"));
      return { ok: true, balance: after ? Number(after.balance) || 0 : Number(order.coins) || 0, txId, order };
    } catch (e) {
      const again = await coinOrderGet(env, orderId);
      if (again && (again.credited || again.status === "COMPLETED")) {
        return { ok: false, reason: "already", message: "این سفارش قبلاً تأیید و شارژ شده است؛ تراکنش تکراری ثبت نشد." };
      }
      return { ok: false, reason: "db_error", message: "خطای تراکنش دیتابیس: " + (e && e.message ? e.message : String(e)) };
    }
  }
  // KV fallback: write-once idempotency marker (degraded mode; panel shows warning)
  const onceKey = "coin_tx_once_" + order.orderId;
  const marker = await kvGetJson(env, onceKey, null);
  if (marker && marker.txId) {
    return { ok: false, reason: "already", message: "این سفارش قبلاً تأیید و شارژ شده است؛ تراکنش تکراری ثبت نشد." };
  }
  await kvPutJson(env, onceKey, { txId, at: now, coins: order.coins, by: String(adminId || "") });
  const w = await kvGetJson(env, "coin_wallet_" + ukey, { balance: 0, txs: [] });
  w.balance = Number(w.balance) || 0;
  w.txs = Array.isArray(w.txs) ? w.txs : [];
  w.txs.unshift({ txId, orderId: order.orderId, type: "PURCHASE", coins: Number(order.coins) || 0, amount: Number(order.amount) || 0, status: "SUCCESS", at: now, byAdmin: String(adminId || ""), note: String(note || "") });
  w.txs = w.txs.slice(0, 100);
  w.balance += Number(order.coins) || 0;
  await kvPutJson(env, "coin_wallet_" + ukey, w);
  await coinOrderSetStatus(env, order.orderId, "COMPLETED", "admin:" + String(adminId || ""), "تأیید پرداخت و شارژ کیف پول");
  await coinLog(env, "order_completed", order.orderId, "admin:" + String(adminId || ""), "credited=" + order.coins + " (kv-mode)");
  return { ok: true, balance: w.balance, txId, order };
}

async function coinRejectReceipt(env, orderId, reason, adminId) {
  const order = await coinOrderGet(env, orderId);
  if (!order) return { ok: false, message: "سفارش یافت نشد." };
  if (order.credited || order.status === "COMPLETED") return { ok: false, message: "سفارش تأییدشده قابل رد کردن نیست." };
  const cleanReason = String(reason || "").trim().slice(0, 300);
  if (!cleanReason) return { ok: false, message: "دلیل رد رسید الزامی است." };
  await coinOrderSetStatus(env, orderId, "REJECTED", "admin:" + String(adminId || ""), cleanReason);
  const db = coinDb(env);
  if (db) {
    try {
      await db.prepare("UPDATE coin_receipts SET status = 'REJECTED', reviewed_by = ?, review_note = ? WHERE order_id = ? AND status = 'UNDER_REVIEW'")
        .bind(String(adminId || ""), cleanReason, String(orderId)).run();
    } catch (e) {}
  } else {
    const list = await kvGetJson(env, "coin_receipts_" + String(orderId), []);
    let changed = false;
    for (let i = 0; i < list.length; i++) {
      if (list[i] && list[i].status === "UNDER_REVIEW") { list[i].status = "REJECTED"; list[i].reviewNote = cleanReason; changed = true; }
    }
    if (changed) await kvPutJson(env, "coin_receipts_" + String(orderId), list);
  }
  await coinLog(env, "receipt_rejected", orderId, "admin:" + String(adminId || ""), cleanReason);
  return { ok: true, order: await coinOrderGet(env, orderId), reason: cleanReason };
}

async function coinRequestNewReceipt(env, orderId, adminMsg, adminId) {
  const order = await coinOrderGet(env, orderId);
  if (!order) return { ok: false, message: "سفارش یافت نشد." };
  if (order.credited || order.status === "COMPLETED") return { ok: false, message: "سفارش تکمیل‌شده نیازی به رسید ندارد." };
  await coinOrderSetStatus(env, orderId, "AWAITING_RECEIPT", "admin:" + String(adminId || ""), "درخواست رسید جدید از کاربر");
  return { ok: true, order: await coinOrderGet(env, orderId), adminMsg: String(adminMsg || "").slice(0, 500) };
}

async function coinAdminAdjust(env, platform, userId, coins, type, adminId, note) {
  const amt = Math.abs(Number(coins) || 0);
  if (amt <= 0) return { ok: false, message: "مقدار سکه باید بزرگ‌تر از صفر باشد." };
  const ukey = coinUserKey(platform, userId);
  const db = coinDb(env);
  const now = coinNow();
  const txId = "TX-MANUAL-" + Date.now().toString(36).toUpperCase() + "-" + Math.random().toString(36).slice(2, 7).toUpperCase();
  if (db) {
    await coinEnsureSchema(env);
    if (type === "ADMIN_ADD") {
      await db.batch([
        db.prepare("INSERT INTO coin_wallets (user_key, user_id, chat_id, platform, balance, updated_at) VALUES (?,?,?,?,?,?) ON CONFLICT(user_key) DO UPDATE SET balance = balance + excluded.balance, updated_at = excluded.updated_at")
          .bind(ukey, String(userId), String(userId), String(platform || "telegram"), amt, now),
        db.prepare("INSERT INTO coin_txs (tx_id, order_id, user_id, type, coins, amount, status, created_at, by_admin, note) VALUES (?, '', ?, 'ADMIN_ADD', ?, 0, 'SUCCESS', ?, ?, ?)")
          .bind(txId, String(userId), amt, now, String(adminId || ""), String(note || ""))
      ]);
      const after = await db.prepare("SELECT balance FROM coin_wallets WHERE user_key = ?").bind(ukey).first();
      await coinLog(env, "admin_add", "", "admin:" + String(adminId || ""), "user=" + userId + " coins=" + amt);
      return { ok: true, balance: after ? Number(after.balance) || 0 : amt, txId };
    }
    const res = await db.prepare("UPDATE coin_wallets SET balance = balance - ?, updated_at = ? WHERE user_key = ? AND balance >= ?")
      .bind(amt, now, ukey, amt).run();
    const changes = res && res.meta ? Number(res.meta.changes) : 0;
    if (changes === 0) return { ok: false, message: "موجودی کیف پول کافی نیست؛ موجودی کیف پول هرگز منفی نمی‌شود." };
    await db.prepare("INSERT INTO coin_txs (tx_id, order_id, user_id, type, coins, amount, status, created_at, by_admin, note) VALUES (?, '', ?, 'ADMIN_REMOVE', ?, 0, 'SUCCESS', ?, ?, ?)")
      .bind(txId, String(userId), amt, now, String(adminId || ""), String(note || "")).run();
    const after2 = await db.prepare("SELECT balance FROM coin_wallets WHERE user_key = ?").bind(ukey).first();
    await coinLog(env, "admin_remove", "", "admin:" + String(adminId || ""), "user=" + userId + " coins=" + amt);
    return { ok: true, balance: after2 ? Number(after2.balance) || 0 : 0, txId };
  }
  const w = await kvGetJson(env, "coin_wallet_" + ukey, { balance: 0, txs: [] });
  w.balance = Number(w.balance) || 0;
  w.txs = Array.isArray(w.txs) ? w.txs : [];
  if (type === "ADMIN_ADD") {
    w.balance += amt;
  } else {
    if (w.balance < amt) return { ok: false, message: "موجودی کیف پول کافی نیست؛ موجودی کیف پول هرگز منفی نمی‌شود." };
    w.balance -= amt;
  }
  w.txs.unshift({ txId, orderId: "", type, coins: amt, amount: 0, status: "SUCCESS", at: now, byAdmin: String(adminId || ""), note: String(note || "") });
  w.txs = w.txs.slice(0, 100);
  await kvPutJson(env, "coin_wallet_" + ukey, w);
  await coinLog(env, type.toLowerCase(), "", "admin:" + String(adminId || ""), "user=" + userId + " coins=" + amt);
  return { ok: true, balance: w.balance, txId };
}

async function coinUserProfile(env, platform, userId) {
  const wallet = await coinWalletGet(env, platform, userId);
  const txs = await coinTxsForUser(env, platform, userId, 20);
  const db = coinDb(env);
  let orders = [];
  if (db) {
    await coinEnsureSchema(env);
    const res = await db.prepare("SELECT * FROM coin_orders WHERE user_id = ? ORDER BY created_at DESC LIMIT 20").bind(String(userId)).all();
    const rows = (res && res.results) ? res.results : [];
    for (let i = 0; i < rows.length; i++) {
      const o = await coinOrderGet(env, rows[i].order_id);
      if (o) orders.push(o);
    }
  } else {
    const idx = await kvGetJson(env, "coin_orders_idx", []);
    for (let i = idx.length - 1; i >= 0; i--) {
      const o = await kvGetJson(env, "coin_order_" + String(idx[i]), null);
      if (o && String(o.userId) === String(userId)) orders.push(o);
    }
  }
  let prof = {};
  try { prof = await kvGetJson(env, "prof_" + String(userId), { chats: 0 }); } catch (e) {}
  return { userId: String(userId), platform: String(platform || ""), wallet, txs, orders, profile: prof };
}

async function coinNotifyAdmin(env, text) {
  const tokens = String(env.ADMIN_CHAT_ID || "").split(/[\s,;|]+/).map(s => s.trim()).filter(Boolean);
  if (tokens.length === 0) return { ok: false, reason: "no_admin_chat_id" };
  const adminId = tokens[0];
  try {
    if (env.TG_TOKEN) {
      await sendToPlatform(env, "telegram", adminId, text, [], null);
      return { ok: true };
    }
    if (env.RUBIKA_TOKEN) {
      await sendToPlatform(env, "rubika", adminId, text, [], null);
      return { ok: true };
    }
  } catch (e) {
    await appendLog(env, "warn", "coin:notify_admin", e && e.message ? e.message : String(e));
  }
  return { ok: false, reason: "no_token" };
}

async function coinAdminMessageUser(env, orderId, text, fileId, fileType, adminId) {
  const order = await coinOrderGet(env, orderId);
  if (!order) return { ok: false, message: "سفارش یافت نشد." };
  const cleanText = String(text || "").slice(0, 1500);
  let res;
  try {
    if (fileId) {
      res = await sendFileToPlatform(env, order.platform, order.chatId, String(fileId), String(fileType || "photo"), cleanText ? "💬 پیام پشتیبانی:\n" + cleanText : "📎 پیوست پشتیبانی", null);
    } else {
      res = await sendToPlatform(env, order.platform, order.chatId, "💬 پیام از پشتیبانی ربات:\n\n" + cleanText, [], null);
    }
  } catch (e) {
    res = { ok: false, error: e && e.message ? e.message : String(e) };
  }
  const delivered = !res || res.ok !== false;
  await coinLog(env, "admin_message", orderId, "admin:" + String(adminId || ""), delivered ? "delivered" : "failed");
  return { ok: delivered, delivered, message: delivered ? "پیام ارسال شد." : "ارسال پیام ناموفق بود؛ در لاگ ثبت شد." };
}

async function coinOverview(env) {
  const db = coinDb(env);
  const out = { dbMode: db ? "D1" : "KV", adminKeySet: Boolean(coinAdminKey(env)), counts: {}, totalCreditedCoins: 0, walletSum: 0, receiptsUnderReview: 0 };
  const groups = ["NEW", "REVIEW", "PAID", "REJECTED", "COMPLETED", "CANCELLED"];
  for (let i = 0; i < groups.length; i++) {
    const list = await coinOrdersList(env, groups[i], 200);
    out.counts[groups[i]] = list.length;
    for (let j = 0; j < list.length; j++) {
      if (list[j].credited) out.totalCreditedCoins += Number(list[j].coins) || 0;
    }
    if (groups[i] === "REVIEW") out.receiptsUnderReview = list.length;
  }
  return out;
}

function coinAdminKey(env) {
  const direct = String(env && env.ADMIN_PANEL_KEY ? env.ADMIN_PANEL_KEY : "").trim();
  if (direct) return direct;
  const cfg = getConfig(env) || {};
  return String(cfg.ADMIN_PANEL_KEY || "").trim();
}

function coinAdminAuthorized(env, key) {
  const expected = coinAdminKey(env);
  if (!expected) return false;
  return String(key || "").trim() === expected;
}

const COIN_ADMIN_HTML = "<!DOCTYPE html><html lang=\"fa\" dir=\"rtl\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>پنل مدیریت خرید سکه — مارگو</title><style>body{font-family:Vazirmatn,Tahoma,sans-serif;background:#0f172a;color:#e2e8f0;margin:0;padding:16px}h1{font-size:20px;margin:0 0 4px}h2{font-size:16px}#keybar{background:#1e293b;padding:10px;border-radius:10px;margin-bottom:14px}input,select,textarea{background:#0f172a;color:#e2e8f0;border:1px solid #334155;border-radius:8px;padding:8px;font-family:inherit}button{background:#2563eb;color:#fff;border:0;border-radius:8px;padding:8px 14px;cursor:pointer;font-family:inherit}button.green{background:#16a34a}button.red{background:#dc2626}button.amber{background:#d97706}button.gray{background:#475569}table{width:100%;border-collapse:collapse;margin-top:10px;font-size:13px}th,td{border-bottom:1px solid #1e293b;padding:8px;text-align:right}th{color:#94a3b8}.chip{display:inline-block;padding:6px 12px;border-radius:999px;background:#1e293b;margin:3px;cursor:pointer;border:1px solid #334155}.chip.on{background:#2563eb;border-color:#2563eb}.badge{padding:3px 10px;border-radius:999px;font-size:11px}.b-AWAITING_RECEIPT{background:#7c2d12}.b-UNDER_REVIEW{background:#92400e}.b-PENDING{background:#334155}.b-REJECTED{background:#991b1b}.b-COMPLETED{background:#166534}.b-CANCELLED{background:#475569}.card{background:#1e293b;border-radius:12px;padding:14px;margin-top:12px}.row{display:flex;gap:8px;flex-wrap:wrap;align-items:center}.warn{background:#7c2d12;border-radius:10px;padding:10px;margin-bottom:10px;font-size:13px}.ok{background:#14532d;border-radius:10px;padding:10px;margin:10px 0;font-size:13px}.err{background:#7f1d1d;border-radius:10px;padding:10px;margin:10px 0;font-size:13px}img.rc{max-width:220px;border-radius:8px;border:1px solid #334155}.kpi{display:inline-block;background:#1e293b;border-radius:12px;padding:10px 16px;margin:4px;text-align:center}.kpi b{display:block;font-size:20px;color:#60a5fa}small{color:#94a3b8}</style></head><body><h1>🪙 پنل مدیریت خرید سکه — ربات چت ناشناس</h1><small>ربات: BOTNAME | حالت مالی: <b id=\"dbmode\">…</b></small><div id=\"keybar\" class=\"row\">🔑 کلید مدیریت: <input id=\"admkey\" type=\"password\" placeholder=\"ADMIN_PANEL_KEY\" style=\"flex:1\"> <button onclick=\"saveKey()\">اتصال</button> <span id=\"authstate\"></span></div><div id=\"alert\"></div><div id=\"banner\"></div><div class=\"row\" id=\"tabs\"><span class=\"chip on\" data-tab=\"orders\" onclick=\"setTab('orders')\">🧾 مدیریت خرید سکه</span><span class=\"chip\" data-tab=\"packages\" onclick=\"setTab('packages')\">📦 پکیج‌های سکه</span><span class=\"chip\" data-tab=\"user\" onclick=\"setTab('user')\">👤 کاربر و کیف پول</span><span class=\"chip\" data-tab=\"overview\" onclick=\"setTab('overview')\">📊 نمای کلی</span></div><div id=\"orders\" class=\"tab\"><div class=\"row\" id=\"ofilters\"><span class=\"chip on\" data-f=\"ALL\" onclick=\"setFilter('ALL')\">همه سفارش‌ها</span><span class=\"chip\" data-f=\"NEW\" onclick=\"setFilter('NEW')\">سفارش‌های جدید</span><span class=\"chip\" data-f=\"REVIEW\" onclick=\"setFilter('REVIEW')\">رسیدهای در انتظار بررسی</span><span class=\"chip\" data-f=\"PAID\" onclick=\"setFilter('PAID')\">پرداخت‌های تأییدشده</span><span class=\"chip\" data-f=\"REJECTED\" onclick=\"setFilter('REJECTED')\">پرداخت‌های ردشده</span><span class=\"chip\" data-f=\"COMPLETED\" onclick=\"setFilter('COMPLETED')\">خریدهای تکمیل‌شده</span></div><div id=\"ordersBox\"></div><div id=\"detailBox\"></div></div><div id=\"packages\" class=\"tab\" style=\"display:none\"><div id=\"pkgBox\"></div><div class=\"card\"><h2>افزودن / ویرایش پکیج</h2><div class=\"row\"><input id=\"pk_id\" placeholder=\"شناسه (برای ویرایش)\"><input id=\"pk_name\" placeholder=\"نام پکیج\"><input id=\"pk_coins\" type=\"number\" placeholder=\"تعداد سکه\"></div><div class=\"row\" style=\"margin-top:8px\"><input id=\"pk_price\" type=\"number\" placeholder=\"قیمت (تومان)\"><input id=\"pk_discount\" type=\"number\" placeholder=\"تخفیف ٪\"><input id=\"pk_sort\" type=\"number\" placeholder=\"ترتیب نمایش\"></div><textarea id=\"pk_desc\" rows=\"2\" placeholder=\"توضیحات پکیج\" style=\"width:100%;margin-top:8px\"></textarea><div class=\"row\" style=\"margin-top:8px\"><button class=\"green\" onclick=\"pkgSave()\">💾 ذخیره پکیج</button><button class=\"gray\" onclick=\"pkgClear()\">پاک کردن فرم</button><label><input type=\"checkbox\" id=\"pk_active\" checked> فعال</label></div><small>تغییر پکیج‌ها روی سفارش‌های قبلی اثر ندارد؛ اطلاعات پکیج هنگام ثبت سفارش به‌صورت Snapshot ذخیره می‌شود.</small></div></div><div id=\"user\" class=\"tab\" style=\"display:none\"><div class=\"card\"><h2>جستجوی کاربر</h2><div class=\"row\"><input id=\"u_id\" placeholder=\"شناسه عددی کاربر\" style=\"flex:1\"><select id=\"u_platform\"><option value=\"telegram\">تلگرام</option><option value=\"rubika\">روبیکا</option></select><button onclick=\"userLoad()\">جستجو</button></div><div class=\"row\" style=\"margin-top:8px\"><input id=\"u_coins\" type=\"number\" placeholder=\"مقدار سکه\"><button class=\"green\" onclick=\"userAdjust('ADMIN_ADD')\">➕ افزودن دستی</button><button class=\"red\" onclick=\"userAdjust('ADMIN_REMOVE')\">➖ کسر دستی</button></div></div><div id=\"userBox\"></div></div><div id=\"overview\" class=\"tab\" style=\"display:none\"><div id=\"ovBox\"></div></div><script>var CUR={tab:'orders',filter:'ALL'};function el(i){return document.getElementById(i)}function esc(s){var d=document.createElement('div');d.appendChild(document.createTextNode(String(s==null?'':s)));return d.innerHTML}function saveKey(){localStorage.setItem('margoAdminKey',el('admkey').value);loadAll()}function key(){return localStorage.getItem('margoAdminKey')||''}function alertBox(t,ok){el('alert').innerHTML=t?(ok?'<div class=\"ok\">'+esc(t)+'</div>':'<div class=\"err\">'+esc(t)+'</div>'):''}function api(p,b){return fetch('/admin/api/'+p,{method:'POST',headers:{'Content-Type':'application/json','x-admin-key':key()},body:JSON.stringify(b||{})}).then(function(r){return r.json()})}function setTab(t){CUR.tab=t;var c=document.querySelectorAll('#tabs .chip');for(var i=0;i<c.length;i++){c[i].className='chip'+(c[i].getAttribute('data-tab')===t?' on':'')}var ts=document.querySelectorAll('.tab');for(var j=0;j<ts.length;j++){ts[j].style.display='none'}el(t).style.display='block';loadAll()}function setFilter(f){CUR.filter=f;var c=document.querySelectorAll('#ofilters .chip');for(var i=0;i<c.length;i++){c[i].className='chip'+(c[i].getAttribute('data-f')===f?' on':'')}loadOrders()}var STFA={PENDING:'ثبت‌شده',AWAITING_RECEIPT:'در انتظار رسید',UNDER_REVIEW:'در حال بررسی',COMPLETED:'تأیید و شارژ شده',REJECTED:'رد شده',CANCELLED:'لغو شده'};function fmt(n){n=Math.round(Number(n)||0);return String(n).replace(/\B(?=(\d{3})+(?!\d))/g,',')}function loadAll(){api('ping').then(function(r){if(!r||!r.ok){el('authstate').textContent='❌';alertBox(r&&r.message?r.message:'دسترسی رد شد؛ کلید را بررسی کنید.',false);return}el('authstate').textContent='✅ متصل';el('dbmode').textContent=r.dbMode;el('banner').innerHTML=r.dbMode==='KV'?'<div class=\"warn\">⚠️ اتصال D1 (متغیر DB) یافت نشد؛ سیستم در حالت جایگزین KV کار می‌کند. برای امنیت کامل مالی (تراکنش اتمیک و قید UNIQUE) در تنظیمات Worker یک دیتابیس D1 با نام متغیر DB متصل کنید.</div>':'';alertBox('');if(CUR.tab==='orders')loadOrders();if(CUR.tab==='packages')loadPkgs();if(CUR.tab==='overview')loadOverview()})}function loadOrders(){api('orders',{group:CUR.filter}).then(function(r){if(!r||!r.ok){alertBox(r&&r.message?r.message:'خطا',false);return}var rows=r.orders||[];var h='<table><tr><th>شناسه سفارش</th><th>کاربر</th><th>شناسه کاربر</th><th>سکه</th><th>مبلغ (تومان)</th><th>تاریخ</th><th>وضعیت</th><th>عملیات</th></tr>';if(rows.length===0)h+='<tr><td colspan=\"8\">سفارشی در این دسته نیست.</td></tr>';for(var i=0;i<rows.length;i++){var o=rows[i];h+='<tr><td>'+esc(o.orderId)+'</td><td>'+esc(o.userName||'-')+'</td><td>'+esc(o.userId)+'</td><td>'+fmt(o.coins)+'</td><td>'+fmt(o.amount)+'</td><td><small>'+esc((o.updatedAt||'').slice(0,16).replace('T',' '))+'</small></td><td><span class=\"badge b-'+esc(o.status)+'\">'+esc(STFA[o.status]||o.status)+'</span></td><td><button onclick=\"showDetail(\''+esc(o.orderId)+'\')\">جزئیات</button></td></tr>'}el('ordersBox').innerHTML=h+'</table>'})}function showDetail(id){api('order',{orderId:id}).then(function(r){if(!r||!r.ok){alertBox(r&&r.message?r.message:'خطا',false);return}var o=r.order,rcs=r.receipts||[],evs=r.events||[],w=r.wallet||{balance:0};var h='<div class=\"card\"><h2>🧾 سفارش '+esc(o.orderId)+'</h2><div class=\"row\"><span class=\"badge b-'+esc(o.status)+'\">'+esc(STFA[o.status]||o.status)+'</span><small>ثبت: '+esc((o.createdAt||'').slice(0,16).replace('T',' '))+' | آخرین تغییر: '+esc((o.updatedAt||'').slice(0,16).replace('T',' '))+'</small></div><h2>👤 اطلاعات خریدار</h2><div>شناسه کاربر: '+esc(o.userId)+' | چت: '+esc(o.chatId)+' | پلتفرم: '+esc(o.platform)+'</div><h2>📦 اطلاعات پکیج (Snapshot)</h2><div>نام: '+esc(o.packageName)+' | سکه: '+fmt(o.packageCoins)+' | قیمت: '+fmt(o.packagePrice)+' تومان | تخفیف: '+fmt(o.packageDiscount)+'٪ | مبلغ نهایی: <b>'+fmt(o.amount)+' تومان</b>'+(o.packageDesc?'<br>توضیح: '+esc(o.packageDesc):'')+'</div><div>💰 وضعیت کیف پول کاربر: <b>'+fmt(w.balance)+' سکه</b> | وضعیت شارژ: '+(o.credited?'✅ شارژ شده':'⏳ شارژ نشده')+(o.confirmedBy?' | تأییدکننده: '+esc(o.confirmedBy):'')+(o.rejectReason?'<br>❌ دلیل رد: '+esc(o.rejectReason):'')+'</div><h2>🧾 رسیدها ('+rcs.length+')</h2>';if(rcs.length===0)h+='<small>رسیدی ثبت نشده است.</small>';for(var i=0;i<rcs.length;i++){var c=rcs[i];h+='<div class=\"row\" style=\"margin:6px 0\">'+(c.fileCode?'<a href=\"/download/'+esc(c.fileCode)+'\" target=\"_blank\"><img class=\"rc\" src=\"/download/'+esc(c.fileCode)+'\" alt=\"رسید\"></a>':'<small>بدون فایل</small>')+'<small>وضعیت: '+esc(STFA[c.status]||c.status)+' | '+esc((c.createdAt||'').slice(0,16).replace('T',' '))+'</small></div>'}h+='<h2>🕘 تاریخچه سفارش</h2>';for(var j=0;j<evs.length;j++){h+='<small>• '+esc((evs[j].at||'').slice(0,16).replace('T',' '))+' — '+esc(evs[j].action)+' — '+esc(evs[j].actor||'')+(evs[j].detail?' — '+esc(evs[j].detail):'')+'</small><br>'}h+='<div class=\"row\" style=\"margin-top:10px\"><button class=\"green\" onclick=\"actConfirm(\''+esc(o.orderId)+'\')\">✅ تأیید پرداخت و شارژ</button><button class=\"red\" onclick=\"actReject(\''+esc(o.orderId)+'\')\">❌ رد رسید</button><button class=\"amber\" onclick=\"actRequest(\''+esc(o.orderId)+'\')\">📩 درخواست رسید جدید</button><button onclick=\"actMsg(\''+esc(o.orderId)+'\')\">✉️ ارسال پیام به کاربر</button><button class=\"gray\" onclick=\"userTabFor(\''+esc(o.userId)+'\',\''+esc(o.platform)+'\')\">👤 پروفایل کاربر</button>'+(o.status!=='CANCELLED'&&!o.credited?'<button class=\"gray\" onclick=\"actCancel(\''+esc(o.orderId)+'\')\">🚫 لغو سفارش</button>':'')+'</div></div>';el('detailBox').innerHTML=h;el('detailBox').scrollIntoView({behavior:'smooth'})})}function actConfirm(id){if(!confirm('تأیید پرداخت و شارژ '+id+'؟ هر سفارش فقط یک‌بار شارژ می‌شود.'))return;api('confirm',{orderId:id}).then(function(r){alertBox(r.message||'',r.ok);loadOrders();if(r.ok)showDetail(id)})}function actReject(id){var rs=prompt('دلیل رد رسید (برای کاربر ارسال می‌شود):');if(rs===null)return;if(!rs.trim()){alertBox('دلیل رد الزامی است.',false);return}api('reject',{orderId:id,reason:rs}).then(function(r){alertBox(r.message||'',r.ok);loadOrders();if(r.ok)showDetail(id)})}function actRequest(id){var m=prompt('پیام درخواست رسید جدید برای کاربر:','لطفاً تصویر رسید واریز را واضح و کامل ارسال کنید.');if(m===null)return;api('request_receipt',{orderId:id,message:m}).then(function(r){if(r.ok){api('message',{orderId:id,text:m||'لطفاً تصویر رسید واریز را ارسال کنید.'}).then(function(mr){alertBox((r.message||'')+' '+(mr.message||''),r.ok&&mr.ok);loadOrders();showDetail(id)})}else{alertBox(r.message||'خطا',false)}})}function actMsg(id){var t=prompt('متن پیام به کاربر:');if(t===null||!t.trim())return;var f=prompt('شناسه فایل اختیاری (file_id برای عکس/ویدیو/فایل — خالی بگذارید برای پیام متنی):','');if(f===null)f='';api('message',{orderId:id,text:t,fileId:f.trim(),fileType:f.trim()?'photo':''}).then(function(r){alertBox(r.message||'',r.ok)})}function actCancel(id){if(!confirm('لغو سفارش '+id+'؟'))return;api('set_status',{orderId:id,status:'CANCELLED'}).then(function(r){alertBox(r.message||'',r.ok);loadOrders();if(r.ok)showDetail(id)})}function userTabFor(uid,plat){setTab('user');el('u_id').value=uid;if(plat)el('u_platform').value=plat;userLoad()}function loadPkgs(){api('packages',{op:'list'}).then(function(r){if(!r||!r.ok){alertBox(r&&r.message?r.message:'خطا',false);return}var rows=r.packages||[];var h='<table><tr><th>شناسه</th><th>نام</th><th>سکه</th><th>قیمت</th><th>تخفیف</th><th>مبلغ نهایی</th><th>ترتیب</th><th>وضعیت</th><th>عملیات</th></tr>';for(var i=0;i<rows.length;i++){var p=rows[i];var final=Math.round(p.price*(100-p.discount)/100);h+='<tr><td><small>'+esc(p.id)+'</small></td><td>'+esc(p.name)+'</td><td>'+fmt(p.coins)+'</td><td>'+fmt(p.price)+'</td><td>'+fmt(p.discount)+'٪</td><td>'+fmt(final)+'</td><td>'+fmt(p.sort)+'</td><td>'+(p.active?'✅ فعال':'⛔ غیرفعال')+'</td><td><button onclick=\"pkgEdit(\''+esc(p.id)+'\')\">ویرایش</button> <button class=\"amber\" onclick=\"pkgToggle(\''+esc(p.id)+'\','+ (p.active?'0':'1') +')\">' +(p.active?'غیرفعال':'فعال')+ '</button> <button class=\"red\" onclick=\"pkgDel(\''+esc(p.id)+'\')\">حذف</button></td></tr>'}el('pkgBox').innerHTML=h+'</table>'})}function pkgEdit(id){api('packages',{op:'get',id:id}).then(function(r){if(!r||!r.ok)return;var p=r.pkg;el('pk_id').value=p.id;el('pk_name').value=p.name;el('pk_coins').value=p.coins;el('pk_price').value=p.price;el('pk_discount').value=p.discount;el('pk_sort').value=p.sort;el('pk_desc').value=p.description;el('pk_active').checked=!!p.active})}function pkgSave(){var b={op:'save',pkg:{id:el('pk_id').value.trim(),name:el('pk_name').value.trim(),coins:Number(el('pk_coins').value||0),price:Number(el('pk_price').value||0),discount:Number(el('pk_discount').value||0),sort:Number(el('pk_sort').value||0),description:el('pk_desc').value.trim(),active:el('pk_active').checked?1:0}};api('packages',b).then(function(r){alertBox(r.ok?'پکیج ذخیره شد.':(r&&r.message)||'خطا',r.ok);if(r.ok){pkgClear();loadPkgs()}})}function pkgToggle(id,v){api('packages',{op:'save',pkg:{id:id,active:v}}).then(function(r){alertBox(r.ok?'وضعیت پکیج تغییر کرد.':'خطا',r.ok);loadPkgs()})}function pkgDel(id){if(!confirm('حذف پکیج '+id+'؟'))return;api('packages',{op:'delete',id:id}).then(function(r){alertBox(r.ok?'پکیج حذف شد.':'خطا',r.ok);loadPkgs()})}function pkgClear(){['pk_id','pk_name','pk_coins','pk_price','pk_discount','pk_sort','pk_desc'].forEach(function(i){el(i).value=''});el('pk_active').checked=true}function userLoad(){var uid=el('u_id').value.trim();if(!uid){alertBox('شناسه کاربر را وارد کنید.',false);return}api('user',{userId:uid,platform:el('u_platform').value}).then(function(r){if(!r||!r.ok){alertBox(r&&r.message?r.message:'خطا',false);return}var p=r.user;var h='<div class=\"card\"><h2>👤 کاربر '+esc(p.userId)+' ('+esc(p.platform)+')</h2><div>💰 موجودی کیف پول: <b>'+fmt(p.wallet.balance)+' سکه</b>'+(p.profile&&p.profile.chats!==undefined?' | 💬 تعداد گفتگوها: '+fmt(p.profile.chats):'')+'</div><h2>🕘 تراکنش‌ها</h2><table><tr><th>شناسه تراکنش</th><th>نوع</th><th>سکه</th><th>مبلغ</th><th>سفارش</th><th>تاریخ</th><th>وضعیت</th></tr>';var txs=p.txs||[];if(txs.length===0)h+='<tr><td colspan=\"7\">تراکنشی ثبت نشده است.</td></tr>';for(var i=0;i<txs.length;i++){var t=txs[i];h+='<tr><td><small>'+esc(t.txId)+'</small></td><td>'+esc(t.typeFa||t.type)+'</td><td>'+fmt(t.coins)+'</td><td>'+(t.amount?fmt(t.amount):'-')+'</td><td><small>'+esc(t.orderId||'-')+'</small></td><td><small>'+esc((t.at||'').slice(0,16).replace('T',' '))+'</small></td><td>'+esc(t.status)+'</td></tr>'}h+='</table><h2>🧾 سفارش‌های کاربر</h2><table><tr><th>سفارش</th><th>پکیج</th><th>سکه</th><th>مبلغ</th><th>وضعیت</th></tr>';var ords=p.orders||[];if(ords.length===0)h+='<tr><td colspan=\"5\">سفارشی نیست.</td></tr>';for(var j=0;j<ords.length;j++){var o=ords[j];h+='<tr><td><small>'+esc(o.orderId)+'</small></td><td>'+esc(o.packageName)+'</td><td>'+fmt(o.coins)+'</td><td>'+fmt(o.amount)+'</td><td><span class=\"badge b-'+esc(o.status)+'\">'+esc(STFA[o.status]||o.status)+'</span></td></tr>'}h+='</table></div>';el('userBox').innerHTML=h})}function userAdjust(type){var uid=el('u_id').value.trim();var c=Number(el('u_coins').value||0);if(!uid||!c){alertBox('شناسه کاربر و مقدار سکه را وارد کنید.',false);return}var nt=prompt('یادداشت (دلیل این تغییر):','');if(nt===null)return;api('adjust',{userId:uid,platform:el('u_platform').value,coins:c,type:type,note:nt}).then(function(r){alertBox(r.ok?('انجام شد. موجودی جدید: '+fmt(r.balance)+' سکه'):(r&&r.message)||'خطا',r.ok);if(r.ok)userLoad()})}function loadOverview(){api('overview').then(function(r){if(!r||!r.ok)return;var c=r.counts||{};var h='<div><span class=\"kpi\"><b>'+fmt(c.NEW||0)+'</b>سفارش جدید</span><span class=\"kpi\"><b>'+fmt(c.REVIEW||0)+'</b>در انتظار بررسی</span><span class=\"kpi\"><b>'+fmt(c.PAID||0)+'</b>تأییدشده</span><span class=\"kpi\"><b>'+fmt(c.REJECTED||0)+'</b>ردشده</span><span class=\"kpi\"><b>'+fmt(c.COMPLETED||0)+'</b>تکمیل‌شده</span><span class=\"kpi\"><b>'+fmt(r.totalCreditedCoins)+'</b>مجموع سکه شارژشده</span><span class=\"kpi\"><b>'+esc(r.dbMode)+'</b>حالت مالی</span></div>';el('ovBox').innerHTML=h})}document.addEventListener('DOMContentLoaded',function(){el('admkey').value=key();loadAll()})</script></body></html>";

async function coinAdminPage(env, url) {
  const key = url.searchParams.get("key") || "";
  const expected = coinAdminKey(env);
  const botName = "$safeName";
  if (!expected) {
    return new Response("<!DOCTYPE html><html lang=\"fa\" dir=\"rtl\"><meta charset=\"utf-8\"><body style=\"font-family:Tahoma;background:#0f172a;color:#fca5a5;padding:30px\"><h2>پنل مدیریت خرید سکه</h2><p>کلید مدیریت (ADMIN_PANEL_KEY) هنوز تنظیم نشده است.</p><p style=\"color:#e2e8f0\">در استودیو مارگو، تنظیمات ربات → فیلد «کلید ورود پنل مدیریت» را مقداردهی کنید و Worker را دوباره منتشر کنید.</p></body></html>", { status: 503, headers: { "Content-Type": "text/html; charset=utf-8" } });
  }
  if (!coinAdminAuthorized(env, key)) {
    return new Response("<!DOCTYPE html><html lang=\"fa\" dir=\"rtl\"><meta charset=\"utf-8\"><body style=\"font-family:Tahoma;background:#0f172a;color:#e2e8f0;padding:30px\"><h2>دسترسی رد شد</h2><p>کلید مدیریت نامعتبر است. آدرس صحیح: /admin?key=کلید-مدیریت</p></body></html>", { status: 401, headers: { "Content-Type": "text/html; charset=utf-8" } });
  }
  const html = COIN_ADMIN_HTML.replace("BOTNAME", botName);
  return new Response(html, { status: 200, headers: { "Content-Type": "text/html; charset=utf-8" } });
}

async function coinAdminApi(env, request) {
  const url = new URL(request.url);
  const action = url.pathname.replace("/admin/api/", "").split("/")[0];
  const headerKey = request.headers.get("x-admin-key") || "";
  let body = {};
  try { body = await request.json(); } catch (e) { body = {}; }
  const adminKey = coinAdminAuthorized(env, headerKey) ? headerKey : (coinAdminAuthorized(env, body.key || "") ? String(body.key) : null);
  if (!adminKey) {
    return Response.json({ ok: false, message: "دسترسی رد شد؛ کلید مدیریت نامعتبر است." }, { status: 403 });
  }
  const adminTag = "admin:" + adminKey.slice(0, 4) + "***";
  try {
    if (action === "ping") {
      return Response.json({ ok: true, dbMode: coinDb(env) ? "D1" : "KV", bot: "$safeName" });
    }
    if (action === "overview") {
      const ov = await coinOverview(env);
      return Response.json({ ok: true, dbMode: ov.dbMode, counts: ov.counts, totalCreditedCoins: ov.totalCreditedCoins });
    }
    if (action === "orders") {
      const orders = await coinOrdersList(env, String(body.group || "ALL"), Number(body.limit) || 60);
      return Response.json({ ok: true, orders });
    }
    if (action === "order") {
      const order = await coinOrderGet(env, String(body.orderId || ""));
      if (!order) return Response.json({ ok: false, message: "سفارش یافت نشد." });
      const receipts = await coinReceiptsForOrder(env, order.orderId);
      const events = await coinEventsForOrder(env, order.orderId, 30);
      const wallet = await coinWalletGet(env, order.platform, order.userId);
      return Response.json({ ok: true, order, receipts, events, wallet });
    }
    if (action === "confirm") {
      const r = await coinConfirmAndCredit(env, String(body.orderId || ""), adminTag, String(body.note || ""));
      if (r.ok && r.order) {
        const o = r.order;
        const msg = "✅ پرداخت شما تأیید شد!\n\n📦 پکیج: " + o.packageName + "\n🪙 سکه‌های دریافتی: " + coinFmt(o.coins) + " سکه\n💰 موجودی فعلی کیف پول شما: " + coinFmt(r.balance) + " سکه\n\nاز خرید شما متشکریم! برای مشاهده موجودی و تاریخچه تراکنش‌ها، دکمه «کیف پول من 👛» را بزنید.";
        try {
          await sendToPlatform(env, o.platform, o.chatId, msg, [], null);
          await coinLog(env, "user_notified", o.orderId, "system", "success message delivered");
        } catch (e) {
          await coinLog(env, "user_notify_failed", o.orderId, "system", e && e.message ? e.message : String(e));
        }
      }
      return Response.json({ ok: r.ok, message: r.message || (r.ok ? "پرداخت تأیید و کیف پول کاربر شارژ شد." : ""), balance: r.balance, txId: r.txId });
    }
    if (action === "reject") {
      const r = await coinRejectReceipt(env, String(body.orderId || ""), String(body.reason || ""), adminTag);
      if (r.ok && r.order) {
        const msg = "❌ رسید پرداخت سفارش " + r.order.orderId + " رد شد.\n\n📌 دلیل: " + r.reason + "\n\nمی‌توانید تصویر رسید جدید را در همین ربات ارسال کنید. سفارش شما با همان شناسه قبلی دوباره بررسی می‌شود و سفارش جدیدی ساخته نخواهد شد.";
        try { await sendToPlatform(env, r.order.platform, r.order.chatId, msg, [], null); } catch (e) {}
      }
      return Response.json({ ok: r.ok, message: r.message || (r.ok ? "رسید رد شد و دلیل برای کاربر ارسال گردید." : "") });
    }
    if (action === "request_receipt") {
      const r = await coinRequestNewReceipt(env, String(body.orderId || ""), String(body.message || ""), adminTag);
      return Response.json({ ok: r.ok, message: r.message || (r.ok ? "وضعیت سفارش به «در انتظار رسید» بازگشت." : "") });
    }
    if (action === "message") {
      const r = await coinAdminMessageUser(env, String(body.orderId || ""), String(body.text || ""), String(body.fileId || ""), String(body.fileType || "photo"), adminTag);
      return Response.json({ ok: r.ok, message: r.message || "" });
    }
    if (action === "set_status") {
      const st = String(body.status || "");
      if (["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "PAID", "REJECTED", "CANCELLED", "COMPLETED"].indexOf(st) < 0) {
        return Response.json({ ok: false, message: "وضعیت نامعتبر است." });
      }
      const target = await coinOrderGet(env, String(body.orderId || ""));
      if (!target) return Response.json({ ok: false, message: "سفارش یافت نشد." });
      if (target.credited && st !== "COMPLETED") return Response.json({ ok: false, message: "سفارش شارژشده قابل تغییر به وضعیت دیگر نیست." });
      await coinOrderSetStatus(env, target.orderId, st, adminTag, String(body.note || "تغییر دستی وضعیت از پنل"));
      return Response.json({ ok: true, message: "وضعیت سفارش به " + st + " تغییر کرد." });
    }
    if (action === "packages") {
      const op = String(body.op || "list");
      if (op === "list") {
        const pkgs = await coinPackagesGet(env, true);
        return Response.json({ ok: true, packages: pkgs });
      }
      if (op === "get") {
        const pkgs = await coinPackagesGet(env, true);
        const found = pkgs.find(x => x.id === String(body.id || ""));
        return found ? Response.json({ ok: true, pkg: found }) : Response.json({ ok: false, message: "پکیج یافت نشد." });
      }
      if (op === "save") {
        let incoming = body.pkg || {};
        if (incoming.name === undefined || incoming.coins === undefined) {
          const pkgs = await coinPackagesGet(env, true);
          const existing = pkgs.find(x => x.id === String(incoming.id || ""));
          if (existing) incoming = Object.assign({}, existing, incoming);
        }
        const saved = await coinPackageSave(env, incoming);
        return Response.json({ ok: true, pkg: saved });
      }
      if (op === "delete") {
        await coinPackageDelete(env, String(body.id || ""));
        return Response.json({ ok: true, message: "پکیج حذف شد." });
      }
      return Response.json({ ok: false, message: "عملیات نامعتبر" });
    }
    if (action === "user") {
      const userId = String(body.userId || "").trim();
      if (!userId) return Response.json({ ok: false, message: "شناسه کاربر الزامی است." });
      const prof = await coinUserProfile(env, String(body.platform || "telegram"), userId);
      const txs = (prof.txs || []).map(t => Object.assign({}, t, { typeFa: coinTxTypeFa(t.type) }));
      return Response.json({ ok: true, user: { userId: prof.userId, platform: prof.platform, wallet: prof.wallet, txs, orders: prof.orders, profile: prof.profile } });
    }
    if (action === "adjust") {
      const type = String(body.type || "ADMIN_ADD");
      if (["ADMIN_ADD", "ADMIN_REMOVE", "REFUND"].indexOf(type) < 0) return Response.json({ ok: false, message: "نوع تراکنش نامعتبر است." });
      const r = await coinAdminAdjust(env, String(body.platform || "telegram"), String(body.userId || ""), Number(body.coins) || 0, type, adminTag, String(body.note || ""));
      return Response.json({ ok: r.ok, message: r.message || (r.ok ? "انجام شد." : ""), balance: r.balance, txId: r.txId });
    }
    return Response.json({ ok: false, message: "مسیر نامعتبر: " + action });
  } catch (e) {
    await appendLog(env, "error", "coin:admin_api", action + " :: " + (e && e.message ? e.message : String(e)));
    return Response.json({ ok: false, message: "خطای داخلی: " + (e && e.message ? e.message : String(e)) });
  }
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
            hasTgToken: Boolean(env?.TG_TOKEN),
            hasRubikaToken: Boolean(env?.RUBIKA_TOKEN),
            kvQuotaLimited: Date.now() < __margoKvQuotaBlockedUntil,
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
        if (url.pathname === "/admin") {
          return await coinAdminPage(env, url);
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

      if (url.pathname.startsWith("/admin/api/")) {
        return await coinAdminApi(env, request);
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
