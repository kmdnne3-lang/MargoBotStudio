package com.example.data.templates

object WorkerRuntimeHeader {
    fun buildHeader(botName: String, templateId: String): String {
        val safeName = botName.replace("\"", "\\\"").replace("\n", " ")
        return """
// ============================================================
// Margo Bot Studio — Unified Worker Runtime v2 (Professional 2026)
// Bot: $safeName | Template: $templateId
// Platforms: Telegram Bot API & Rubika Bot API v3
// Systems: User Registry | Finance Ledger | Receipt Review |
//          Coin Wallet | Ticket Center | Admin Panel (RTL/Dark)
// KV Namespace: margo:bot:{BOT_ID}:...
// ============================================================

function safeJsonParse(raw, fallback) {
  try { return raw ? JSON.parse(raw) : fallback; } catch (e) { return fallback; }
}

// ---------- KV core: namespaced, JSON-safe ----------
function nsOf(env) {
  var rawBotId = String(env.BOT_ID || "default").replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 40);
  if (!rawBotId) rawBotId = "default";
  return "margo:bot:" + rawBotId + ":";
}

function kKey(env, key) { return nsOf(env) + String(key); }

async function kvGetJson(env, key, fallback) {
  if (!env.BOT_KV) return fallback;
  var raw = await env.BOT_KV.get(kKey(env, key));
  if (raw === null || raw === undefined) return fallback;
  return safeJsonParse(raw, fallback);
}

async function kvPutJson(env, key, value, ttlSeconds) {
  if (!env.BOT_KV) return;
  var options = ttlSeconds ? { expirationTtl: ttlSeconds } : undefined;
  await env.BOT_KV.put(kKey(env, key), JSON.stringify(value), options);
}

async function kvDel(env, key) {
  if (!env.BOT_KV) return;
  await env.BOT_KV.delete(kKey(env, key));
}

function getConfig(env) {
  return safeJsonParse(env.EXTRA_CONFIG, {});
}

function newId(prefix) {
  var t = Date.now().toString(36).toUpperCase();
  var r = Math.floor(Math.random() * 1679616).toString(36).toUpperCase();
  return prefix + "-" + t + (r.length < 4 ? ("000" + r).slice(-4) : r);
}

function nowIso() { return new Date().toISOString(); }

function faDate(iso) {
  try {
    return new Date(iso).toLocaleString("fa-IR", { dateStyle: "short", timeStyle: "short" });
  } catch (e) { return iso || ""; }
}

// ---------- Unified Transaction Engine ----------
// KV is not atomic: mark-before-apply (write-ahead idempotency marker)
// guarantees a transaction_id is never applied twice (no double credit/debit).
async function txAlreadyApplied(env, txId) {
  var v = await kvGetJson(env, "txapplied:" + txId, null);
  return Boolean(v);
}

async function applyTx(env, def) {
  def = def || {};
  var txId = def.transactionId || newId("TXN");
  if (await txAlreadyApplied(env, txId)) {
    return { ok: false, duplicate: true, transactionId: txId };
  }
  // 1) write-ahead marker (permanent audit)
  await kvPutJson(env, "txapplied:" + txId, { txId: txId, appliedAt: nowIso(), type: def.type || "generic" });
  // 2) full ledger record
  var rec = {
    transaction_id: txId,
    bot_id: String(env.BOT_ID || "default"),
    user_id: def.userId || "",
    platform: def.platform || "",
    order_id: def.orderId || "",
    receipt_id: def.receiptId || "",
    ticket_id: def.ticketId || "",
    type: def.type || "generic",
    amount: Number(def.amount || 0),
    coins: Number(def.coins || 0),
    currency: def.currency || "IRT",
    status: def.status || "done",
    note: def.note || "",
    created_at: nowIso()
  };
  await kvPutJson(env, "tx:" + txId, rec);
  var fin = await kvGetJson(env, "finance", []);
  fin.unshift({
    transaction_id: txId, type: rec.type, user_id: rec.user_id,
    order_id: rec.order_id, receipt_id: rec.receipt_id,
    amount: rec.amount, coins: rec.coins, status: rec.status, created_at: rec.created_at
  });
  await kvPutJson(env, "finance", fin.slice(0, 500));
  // 3) wallet effect (coins delta; negative = spend)
  if (rec.coins && rec.user_id) {
    var wKey = "wallet:" + rec.user_id;
    var w = await kvGetJson(env, wKey, { balance: 0, updated_at: nowIso() });
    w.balance = Number(w.balance || 0) + rec.coins;
    w.updated_at = nowIso();
    await kvPutJson(env, wKey, w);
    var u = await kvGetJson(env, "user:" + rec.user_id, null);
    if (u) { u.coins = w.balance; u.last_seen = nowIso(); await kvPutJson(env, "user:" + rec.user_id, u); }
  }
  return { ok: true, duplicate: false, transactionId: txId, record: rec };
}

async function getWallet(env, uid) {
  var w = await kvGetJson(env, "wallet:" + uid, null);
  if (!w) w = { balance: 0, updated_at: nowIso() };
  return w;
}

// ---------- User Registry (platform-aware IDs) ----------
// Stable ID = platform + ":" + rawId  (tg:123 / ru:abc) so Telegram and
// Rubika IDs never collide even when numerically identical.
function uidOf(event) { return event.platform + ":" + event.userId; }

async function registerUser(env, event) {
  if (!env.BOT_KV) return null;
  var uid = uidOf(event);
  var now = nowIso();
  var key = "user:" + uid;
  var u = await kvGetJson(env, key, null);
  if (!u) {
    u = {
      user_id: uid,
      raw_id: event.userId,
      platform: event.platform,
      chat_id: event.chatId,
      name: event.firstName || "کاربر",
      username: event.username || "",
      joined_at: now,
      last_seen: now,
      banned: false,
      coins: 0,
      msg_count: 1
    };
    await kvPutJson(env, key, u);
    var idx = await kvGetJson(env, "users", []);
    idx.unshift({ user_id: uid, name: u.name, platform: u.platform, coins: 0, banned: false, joined_at: now });
    await kvPutJson(env, "users", idx.slice(0, 3000));
    return u;
  }
  u.last_seen = now;
  u.msg_count = Number(u.msg_count || 0) + 1;
  u.chat_id = event.chatId;
  if (event.firstName && event.firstName !== "کاربر") u.name = event.firstName;
  if (event.username) u.username = event.username;
  await kvPutJson(env, key, u);
  // keep the index fresh at most once per 6h per user (limits KV writes)
  var stale = !u.last_index_sync || (Date.now() - new Date(u.last_index_sync).getTime() > 21600000);
  if (stale) {
    u.last_index_sync = now;
    var idx2 = await kvGetJson(env, "users", []);
    var row = idx2.find(function (x) { return x.user_id === uid; });
    if (row) {
      row.name = u.name; row.coins = Number(u.coins || 0); row.banned = Boolean(u.banned);
    } else {
      idx2.unshift({ user_id: uid, name: u.name, platform: u.platform, coins: Number(u.coins || 0), banned: Boolean(u.banned), joined_at: u.joined_at });
    }
    await kvPutJson(env, "users", idx2.slice(0, 3000));
    await kvPutJson(env, key, u);
  }
  return u;
}

// ---------- Platform senders ----------
async function tgCall(token, method, payload) {
  if (!token) return null;
  var res = await fetch("https://api.telegram.org/bot" + token + "/" + method, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  return res.json().catch(function () { return null; });
}

async function rubikaCall(token, method, payload) {
  if (!token) return null;
  var res = await fetch("https://botapi.rubika.ir/v3/" + token + "/" + method, {
    method: "POST",
    headers: { "Content-Type": "application/json", "Accept": "application/json" },
    body: JSON.stringify(payload || {})
  });
  return res.json().catch(function () { return null; });
}

function toTgKeyboard(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  return {
    inline_keyboard: buttonsGrid.map(function (row) {
      return row.map(function (btn) {
        return btn.url
          ? { text: String(btn.label), url: String(btn.url) }
          : { text: String(btn.label), callback_data: String(btn.id).slice(0, 64) };
      });
    })
  };
}

function toRubikaKeypad(buttonsGrid) {
  if (!Array.isArray(buttonsGrid) || buttonsGrid.length === 0) return undefined;
  return {
    rows: buttonsGrid.map(function (row) {
      return {
        buttons: row.map(function (btn) {
          return {
            id: String(btn.id).slice(0, 64),
            type: "Simple",
            button_text: btn.url ? (String(btn.label) + " ↗") : String(btn.label)
          };
        })
      };
    })
  };
}

async function sendToPlatform(env, platform, chatId, text, buttonsGrid) {
  var safeText = String(text || "").slice(0, 4000);
  if (!safeText) return null;
  if (platform === "telegram" && env.TG_TOKEN) {
    var body1 = { chat_id: chatId, text: safeText };
    var kb = toTgKeyboard(buttonsGrid);
    if (kb) body1.reply_markup = kb;
    return tgCall(env.TG_TOKEN, "sendMessage", body1);
  }
  if (platform === "rubika" && env.RUBIKA_TOKEN) {
    var body2 = { chat_id: String(chatId), text: safeText };
    var kp = toRubikaKeypad(buttonsGrid);
    if (kp) body2.inline_keypad = kp;
    return rubikaCall(env.RUBIKA_TOKEN, "sendMessage", body2);
  }
  return null;
}

async function sendFileToPlatform(env, platform, chatId, fileId, fileType, caption) {
  if (platform === "telegram" && env.TG_TOKEN) {
    var methodMap = { photo: "sendPhoto", video: "sendVideo", audio: "sendAudio", document: "sendDocument" };
    var fieldMap = { photo: "photo", video: "video", audio: "audio", document: "document" };
    var method = methodMap[fileType] || "sendDocument";
    var field = fieldMap[fileType] || "document";
    var body = { chat_id: chatId, caption: caption || "" };
    body[field] = fileId;
    return tgCall(env.TG_TOKEN, method, body);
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

async function unbanUserOnPlatform(env, platform, chatId, userId) {
  if (!userId) return;
  if (platform === "telegram" && env.TG_TOKEN) {
    await tgCall(env.TG_TOKEN, "unbanChatMember", { chat_id: chatId, user_id: Number(userId) });
  }
}

// notify admin on the platform of the current event, fallback: both platforms
async function notifyAdmin(env, platform, text, buttonsGrid) {
  var adminId = String(env.ADMIN_CHAT_ID || "").trim();
  if (!adminId) return null;
  var r = await sendToPlatform(env, platform || "telegram", adminId, text, buttonsGrid);
  if (!r && platform !== "rubika") {
    r = await sendToPlatform(env, "rubika", adminId, text, buttonsGrid);
  }
  return r;
}

async function sendToUserRecord(env, user, text, buttonsGrid) {
  if (!user) return null;
  return sendToPlatform(env, user.platform, user.chat_id, text, buttonsGrid);
}

// ---------- Receipt (Payment Proof) Review System ----------
// User uploads receipt -> status "pending" -> admin approves/rejects
// manually. Coins/orders are granted ONLY inside approve handler via
// applyTx (idempotent). Nothing is ever auto-confirmed.
async function startReceiptFlow(ctx, purpose, amount, note) {
  await ctx.kvPut("awaiting_receipt:" + ctx.uid, {
    purpose: purpose,
    amount: Number(amount || 0),
    note: note || "",
    created_at: nowIso()
  }, 7200);
  var lines = ["💳 " + (note || "ارسال رسید پرداخت"), ""];
  if (Number(amount || 0) > 0) lines.push("💰 مبلغ: " + amount + " تومان");
  lines.push("");
  lines.push("لطفاً تصویر یا فایل رسید پرداخت را در همین چت ارسال کنید.");
  lines.push("برای انصراف دستور /cancel را بفرستید.");
  lines.push("⚠️ رسید پس از بررسی دستی ادمین تایید می‌شود؛ هیچ پرداختی به‌صورت خودکار تایید نمی‌شود.");
  await ctx.reply(lines.join("\n"), [[{ id: "rcpt_cancel", label: "انصراف ❌" }]]);
}

async function submitReceipt(ctx, state) {
  var rid = newId("RCP");
  var rec = {
    receipt_id: rid,
    user_id: ctx.uid,
    raw_id: ctx.userId,
    name: ctx.firstName,
    platform: ctx.platform,
    chat_id: ctx.chatId,
    file_id: ctx.fileId || "",
    file_type: ctx.fileType || "",
    amount: Number(state.amount || 0),
    purpose: state.purpose || { type: "generic" },
    note: state.note || "",
    status: "pending",
    created_at: nowIso(),
    decided_at: "",
    admin_note: ""
  };
  await ctx.kvPut("receipt:" + rid, rec);
  var idx = await ctx.kvGet("receipts", []);
  idx.unshift({ receipt_id: rid, user_id: ctx.uid, name: rec.name, amount: rec.amount, status: "pending", created_at: rec.created_at, purpose_type: rec.purpose.type });
  await ctx.kvPut("receipts", idx.slice(0, 300));
  await ctx.kvDel("awaiting_receipt:" + ctx.uid);
  var purposeLine = "عمومی";
  if (rec.purpose.type === "order") purposeLine = "پرداخت سفارش " + rec.purpose.orderId;
  if (rec.purpose.type === "coins") purposeLine = "خرید " + rec.purpose.coins + " سکه";
  await ctx.reply(
    "✅ رسید شما با کد " + rid + " ثبت شد.\n" +
    "📌 موضوع: " + purposeLine + "\n" +
    "⏳ وضعیت: در انتظار بررسی ادمین\n\nنتیجه بررسی از همین ربات اعلام می‌شود.",
    [[{ id: "rcpt_status", label: "رسیدهای من 🧾" }]]
  );
  var btns = [[
    { id: "rcy:" + rid + ":ok", label: "تایید ✅" },
    { id: "rcy:" + rid + ":no", label: "رد ❌" }
  ]];
  await notifyAdmin(ctx.env, ctx.platform,
    "🧾 رسید جدید در انتظار بررسی\n" +
    "کد: " + rid + "\n" +
    "کاربر: " + rec.name + " (" + rec.user_id + ")\n" +
    "موضوع: " + purposeLine + "\n" +
    "مبلغ: " + rec.amount + " تومان\n" +
    (rec.note ? "یادداشت: " + rec.note + "\n" : "") +
    "برای بررسی، فایل رسید را در پنل مدیریت یا با دکمه‌های زیر تایید/رد کنید.", btns);
  return rid;
}

async function decideReceipt(ctx, rid, approve) {
  var rec = await ctx.kvGet("receipt:" + rid, null);
  if (!rec) { await ctx.reply("رسید یافت نشد: " + rid); return; }
  if (rec.status !== "pending") {
    await ctx.reply("⚠️ این رسید قبلاً بررسی شده است (وضعیت: " + rec.status + ").");
    return;
  }
  rec.status = approve ? "approved" : "rejected";
  rec.decided_at = nowIso();
  await ctx.kvPut("receipt:" + rid, rec);
  var idx = await ctx.kvGet("receipts", []);
  var row = idx.find(function (x) { return x.receipt_id === rid; });
  if (row) { row.status = rec.status; await ctx.kvPut("receipts", idx); }

  var txResult = null;
  if (approve && rec.purpose.type === "coins") {
    // idempotent: transactionId bound to receipt => double-approve is safe
    txResult = await applyTx(ctx.env, {
      transactionId: "RCP:" + rid,
      type: "coin_purchase",
      userId: rec.user_id,
      platform: rec.platform,
      coins: Number(rec.purpose.coins || 0),
      amount: rec.amount,
      receiptId: rid,
      note: "خرید سکه - تایید رسید"
    });
  }
  if (approve && rec.purpose.type === "order") {
    var order = await ctx.kvGet("order:" + rec.purpose.orderId, null);
    if (order && order.status === "awaiting_payment") {
      order.status = "paid";
      order.paid_at = nowIso();
      order.receipt_id = rid;
      await ctx.kvPut("order:" + order.order_id, order);
      var oidx = await ctx.kvGet("orders", []);
      var orow = oidx.find(function (x) { return x.order_id === order.order_id; });
      if (orow) { orow.status = "paid"; await ctx.kvPut("orders", oidx); }
      txResult = await applyTx(ctx.env, {
        transactionId: "ORDPAY:" + rid,
        type: "order_payment",
        userId: rec.user_id,
        platform: rec.platform,
        amount: rec.amount,
        orderId: order.order_id,
        receiptId: rid,
        note: "پرداخت سفارش با تایید رسید"
      });
      await notifyAdmin(ctx.env, ctx.platform,
        "📦 سفارش " + order.order_id + " پرداخت شد.\nبرای ارسال، دکمه زیر را بزنید.",
        [[{ id: "ord:" + order.order_id + ":ship", label: "ارسال شد 🚚" }, { id: "ord:" + order.order_id + ":cancel", label: "لغو سفارش ⛔" }]]);
    }
  }

  if (approve) {
    var okLine = "✅ رسید " + rid + " توسط ادمین تایید شد.";
    if (rec.purpose.type === "coins") okLine = "✅ پرداخت شما تایید شد! " + rec.purpose.coins + " سکه به کیف پول شما اضافه شد.\nموجودی جدید را با /wallet ببینید.";
    if (rec.purpose.type === "order") okLine = "✅ پرداخت سفارش " + rec.purpose.orderId + " تایید شد! به‌زودی ارسال می‌شود.";
    if (txResult && txResult.duplicate) okLine += "\n(این رسید قبلاً اعمال شده و موجودی دوباره شارژ نشد)";
    await sendToUserRecord(ctx.env, { platform: rec.platform, chat_id: rec.chat_id }, okLine);
    await ctx.reply("✅ رسید " + rid + " تایید شد.");
  } else {
    rec.admin_note = "بررسی نشد";
    await ctx.kvPut("receipt:" + rid, rec);
    await sendToUserRecord(ctx.env, { platform: rec.platform, chat_id: rec.chat_id },
      "❌ رسید " + rid + " تایید نشد.\nدر صورت تمایل دوباره رسید صحیح را ارسال کنید یا با /support به پشتیبانی پیام دهید.");
    await ctx.reply("❌ رسید " + rid + " رد شد.");
  }
}

// ---------- Ticket (Support) Center ----------
async function ticketCreate(ctx, text) {
  var seq = await ctx.kvGet("ticket_seq", 0);
  seq = Number(seq) + 1;
  await ctx.kvPut("ticket_seq", seq);
  var tid = "TICKET-" + String(seq).padStart(5, "0");
  var rec = {
    ticket_id: tid,
    seq: seq,
    user_id: ctx.uid,
    name: ctx.firstName,
    platform: ctx.platform,
    chat_id: ctx.chatId,
    status: "open",
    messages: [{ from: "user", text: String(text || "").slice(0, 2000), at: nowIso() }],
    created_at: nowIso(),
    updated_at: nowIso()
  };
  await ctx.kvPut("ticket:" + tid, rec);
  var idx = await ctx.kvGet("tickets", []);
  idx.unshift({ ticket_id: tid, user_id: ctx.uid, name: rec.name, status: "open", created_at: rec.created_at, snippet: String(text || "").slice(0, 60) });
  await ctx.kvPut("tickets", idx.slice(0, 300));
  await notifyAdmin(ctx.env, ctx.platform,
    "🎫 تیکت جدید: " + tid + "\nاز: " + rec.name + " (" + rec.user_id + ")\nمتن:\n" + String(text || "").slice(0, 500),
    [[{ id: "tkt:" + tid + ":close", label: "بستن تیکت 🔒" }]]);
  return tid;
}

async function ticketAdminReply(env, tid, text) {
  var rec = await kvGetJson(env, "ticket:" + tid, null);
  if (!rec) return { ok: false, error: "ticket_not_found" };
  rec.messages.push({ from: "admin", text: String(text || "").slice(0, 2000), at: nowIso() });
  rec.status = "answered";
  rec.updated_at = nowIso();
  await kvPutJson(env, "ticket:" + tid, rec);
  var idx = await kvGetJson(env, "tickets", []);
  var row = idx.find(function (x) { return x.ticket_id === tid; });
  if (row) { row.status = "answered"; await kvPutJson(env, "tickets", idx); }
  await sendToPlatform(env, rec.platform, rec.chat_id,
    "📬 پاسخ پشتیبانی به تیکت " + tid + ":\n\n" + text,
    [[{ id: "tktu:" + tid + ":close", label: "مشکل حل شد، بستن تیکت ✅" }]]);
  return { ok: true };
}

// ---------- Incoming update normalizer ----------
function normalizeIncoming(pathname, body) {
  if (!body || typeof body !== "object") return null;

  // Telegram Callback Query
  if (body.callback_query) {
    var cq = body.callback_query;
    var msg = cq.message || {};
    var chat = msg.chat || {};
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
    var m = body.message || body.edited_message;
    var chat2 = m.chat || {};
    var from = m.from || {};
    var bestPhoto = Array.isArray(m.photo) && m.photo.length > 0 ? m.photo[m.photo.length - 1] : null;
    var fileId = (m.document && m.document.file_id) || (m.video && m.video.file_id) || (m.audio && m.audio.file_id) || (bestPhoto && bestPhoto.file_id) || "";
    var fileType = m.document ? "document" : m.video ? "video" : m.audio ? "audio" : bestPhoto ? "photo" : "";
    var fileName = (m.document && m.document.file_name) || (m.audio && m.audio.file_name) || "";
    return {
      platform: "telegram",
      isCallback: false,
      callbackQueryId: "",
      chatId: String(chat2.id),
      userId: String(from.id || chat2.id),
      firstName: from.first_name || "کاربر",
      username: from.username || "",
      text: (m.text || m.caption || "").trim(),
      buttonId: "",
      messageId: String(m.message_id || ""),
      isGroup: chat2.type === "group" || chat2.type === "supergroup",
      isNewMember: Array.isArray(m.new_chat_members) && m.new_chat_members.length > 0,
      fileId: fileId,
      fileType: fileType,
      fileName: fileName
    };
  }

  // Rubika v3 Inline Keypad Click (receiveInlineMessage)
  if (body.inline_message) {
    var im = body.inline_message;
    var chatId3 = String(im.chat_id || "");
    var buttonId3 = (im.aux_data && im.aux_data.button_id) || "";
    return {
      platform: "rubika",
      isCallback: true,
      callbackQueryId: "",
      chatId: chatId3,
      userId: String(im.sender_id || chatId3),
      firstName: "کاربر روبیکا",
      username: "",
      text: (im.text || "").trim(),
      buttonId: buttonId3,
      messageId: im.message_id ? String(im.message_id) : "",
      isGroup: chatId3.indexOf("g") === 0,
      isNewMember: false,
      fileId: "",
      fileType: "",
      fileName: ""
    };
  }

  // Rubika v3 Standard Update (receiveUpdate)
  if (body.update) {
    var upd = body.update;
    var chatId4 = String(upd.chat_id || "");
    var nm = upd.new_message || {};
    var buttonId4 = (nm.aux_data && nm.aux_data.button_id) || "";
    var file = nm.file || {};
    var eventType = String(upd.type || "NewMessage");
    return {
      platform: "rubika",
      isCallback: Boolean(buttonId4),
      callbackQueryId: "",
      chatId: chatId4,
      userId: String(nm.sender_id || chatId4),
      firstName: "کاربر روبیکا",
      username: "",
      text: eventType === "StartedBot" && !nm.text ? "/start" : String(nm.text || "").trim(),
      buttonId: buttonId4,
      messageId: nm.message_id ? String(nm.message_id) : "",
      isGroup: chatId4.indexOf("g") === 0,
      isNewMember: eventType === "AddedToGroup",
      fileId: file.file_id || "",
      fileType: file.file_id ? "document" : "",
      fileName: file.file_name || ""
    };
  }

  return null;
}

// ---------- Admin Panel auth ----------
function panelToken(env) {
  return String(env.ADMIN_PANEL_TOKEN || env.ADMIN_CHAT_ID || "").trim();
}

function checkPanelAuth(request, url, env) {
  var expected = panelToken(env);
  if (!expected) return "setup";
  var key = url.searchParams.get("key") || request.headers.get("x-admin-key") || "";
  return key === expected ? "ok" : "denied";
}

function panelJson(obj, status) {
  return new Response(JSON.stringify(obj), {
    status: status || 200,
    headers: { "Content-Type": "application/json; charset=utf-8", "Access-Control-Allow-Origin": "*" }
  });
}

// ---------- Admin Panel Web API ----------
async function handleAdminApi(request, url, env) {
  var auth = checkPanelAuth(request, url, env);
  if (auth === "setup") return panelJson({ ok: false, error: "setup", message: "متغیر ADMIN_PANEL_TOKEN را در تنظیمات ورکر ست کنید." }, 403);
  if (auth === "denied") return panelJson({ ok: false, error: "unauthorized" }, 401);

  var route = url.pathname.replace(/\/+$/, "");
  var method = request.method;
  var q = function (name, fallback) { return url.searchParams.get(name) || fallback || ""; };
  var body = {};
  if (method === "POST") {
    try { body = await request.json(); } catch (e) { body = {}; }
  }

  // stats
  if (route.endsWith("/api/stats") && method === "GET") {
    var users = await kvGetJson(env, "users", []);
    var fin = await kvGetJson(env, "finance", []);
    var rcts = await kvGetJson(env, "receipts", []);
    var ords = await kvGetJson(env, "orders", []);
    var tkts = await kvGetJson(env, "tickets", []);
    var totalCoinsSold = 0;
    for (var i = 0; i < fin.length; i++) {
      if (fin[i].type === "coin_purchase" && fin[i].status === "done") totalCoinsSold += Number(fin[i].coins || 0);
    }
    var revenue = 0;
    for (var j = 0; j < fin.length; j++) {
      if ((fin[j].type === "order_payment" || fin[j].type === "coin_purchase") && fin[j].status === "done") revenue += Number(fin[j].amount || 0);
    }
    return panelJson({
      ok: true,
      users: users.length,
      banned: users.filter(function (u) { return u.banned; }).length,
      receipts_pending: rcts.filter(function (r) { return r.status === "pending"; }).length,
      orders: ords.length,
      orders_pending: ords.filter(function (o) { return o.status === "awaiting_payment"; }).length,
      tickets_open: tkts.filter(function (t) { return t.status === "open" || t.status === "answered"; }).length,
      transactions: fin.length,
      revenue: revenue,
      coins_sold: totalCoinsSold
    });
  }

  // users
  if (route.endsWith("/api/users") && method === "GET") {
    var list = await kvGetJson(env, "users", []);
    var term = String(q("q", "")).toLowerCase();
    if (term) {
      list = list.filter(function (u) {
        return String(u.user_id || "").toLowerCase().indexOf(term) >= 0 ||
               String(u.name || "").toLowerCase().indexOf(term) >= 0 ||
               String(u.platform || "").toLowerCase().indexOf(term) >= 0;
      });
    }
    var page = Math.max(1, Number(q("page", "1")) || 1);
    var per = 20;
    var total = list.length;
    var slice = list.slice((page - 1) * per, page * per);
    var detailed = [];
    for (var k = 0; k < slice.length; k++) {
      var full = await kvGetJson(env, "user:" + slice[k].user_id, slice[k]);
      detailed.push({
        user_id: full.user_id, raw_id: full.raw_id, name: full.name, username: full.username || "",
        platform: full.platform, coins: Number(full.coins || 0), banned: Boolean(full.banned),
        msg_count: Number(full.msg_count || 0), joined_at: full.joined_at, last_seen: full.last_seen
      });
    }
    return panelJson({ ok: true, page: page, per: per, total: total, pages: Math.ceil(total / per) || 1, users: detailed });
  }

  if (route.endsWith("/api/user/ban") && method === "POST") {
    var bId = String(body.id || "");
    var bu = await kvGetJson(env, "user:" + bId, null);
    if (!bu) return panelJson({ ok: false, error: "user_not_found" }, 404);
    bu.banned = Boolean(body.banned);
    await kvPutJson(env, "user:" + bId, bu);
    var bidx = await kvGetJson(env, "users", []);
    var brow = bidx.find(function (x) { return x.user_id === bId; });
    if (brow) { brow.banned = bu.banned; await kvPutJson(env, "users", bidx); }
    if (bu.banned) {
      var rawId = String(bu.raw_id || "");
      await banUserOnPlatform(env, bu.platform, bu.chat_id, rawId);
    } else {
      await unbanUserOnPlatform(env, bu.platform, bu.chat_id, String(bu.raw_id || ""));
    }
    return panelJson({ ok: true, user_id: bId, banned: bu.banned });
  }

  if (route.endsWith("/api/user/message") && method === "POST") {
    var mId = String(body.id || "");
    var mu = await kvGetJson(env, "user:" + mId, null);
    if (!mu) return panelJson({ ok: false, error: "user_not_found" }, 404);
    var text = String(body.text || "").slice(0, 3000);
    if (!text) return panelJson({ ok: false, error: "empty_text" }, 400);
    var r = await sendToPlatform(env, mu.platform, mu.chat_id, "📩 پیام از پشتیبانی:\n\n" + text);
    return panelJson({ ok: true, delivered: Boolean(r) });
  }

  if (route.endsWith("/api/user/coins") && method === "POST") {
    var cId = String(body.id || "");
    var amt = Number(body.amount || 0);
    if (!cId || !amt) return panelJson({ ok: false, error: "bad_request" }, 400);
    var tx = await applyTx(env, {
      type: amt > 0 ? "admin_credit" : "admin_debit",
      userId: cId,
      coins: amt,
      note: String(body.reason || "تنظیم دستی ادمین")
    });
    return panelJson({ ok: tx.ok, duplicate: tx.duplicate, transaction_id: tx.transactionId });
  }

  if (route.endsWith("/api/broadcast") && method === "POST") {
    var bText = String(body.text || "").slice(0, 3000);
    if (!bText) return panelJson({ ok: false, error: "empty_text" }, 400);
    var blist = await kvGetJson(env, "users", []);
    var sent = 0, failed = 0;
    var limit = Math.min(blist.length, 200);
    for (var bi = 0; bi < limit; bi++) {
      var bu2 = await kvGetJson(env, "user:" + blist[bi].user_id, blist[bi]);
      if (!bu2 || bu2.banned) continue;
      try {
        var bres = await sendToPlatform(env, bu2.platform, bu2.chat_id, "📣 پیام همگانی:\n\n" + bText);
        if (bres) sent++; else failed++;
      } catch (e2) { failed++; }
    }
    return panelJson({ ok: true, sent: sent, failed: failed, total: limit, note: limit < blist.length ? "به دلیل محدودیت اجرای ورکر، این فراخوان به ۲۰۰ کاربر اول محدود است؛ دوباره اجرا کنید." : "" });
  }

  // receipts
  if (route.endsWith("/api/receipts") && method === "GET") {
    var st = q("status", "");
    var rlist = await kvGetJson(env, "receipts", []);
    if (st) rlist = rlist.filter(function (r) { return r.status === st; });
    var rOut = [];
    for (var ri = 0; ri < Math.min(rlist.length, 50); ri++) {
      var rfull = await kvGetJson(env, "receipt:" + rlist[ri].receipt_id, rlist[ri]);
      rOut.push(rfull);
    }
    return panelJson({ ok: true, receipts: rOut });
  }

  if (route.endsWith("/api/receipt/decide") && method === "POST") {
    var rid = String(body.id || "");
    var approve = Boolean(body.approve);
    var rrec = await kvGetJson(env, "receipt:" + rid, null);
    if (!rrec) return panelJson({ ok: false, error: "not_found" }, 404);
    if (rrec.status !== "pending") return panelJson({ ok: false, error: "already_decided", status: rrec.status }, 409);
    rrec.status = approve ? "approved" : "rejected";
    rrec.decided_at = nowIso();
    if (body.note) rrec.admin_note = String(body.note).slice(0, 500);
    await kvPutJson(env, "receipt:" + rid, rrec);
    var ridx = await kvGetJson(env, "receipts", []);
    var rrow = ridx.find(function (x) { return x.receipt_id === rid; });
    if (rrow) { rrow.status = rrec.status; await kvPutJson(env, "receipts", ridx); }

    if (approve && rrec.purpose.type === "coins") {
      await applyTx(env, {
        transactionId: "RCP:" + rid, type: "coin_purchase", userId: rrec.user_id, platform: rrec.platform,
        coins: Number(rrec.purpose.coins || 0), amount: rrec.amount, receiptId: rid, note: "خرید سکه - تایید از پنل"
      });
    }
    if (approve && rrec.purpose.type === "order") {
      var ord2 = await kvGetJson(env, "order:" + rrec.purpose.orderId, null);
      if (ord2 && ord2.status === "awaiting_payment") {
        ord2.status = "paid"; ord2.paid_at = nowIso(); ord2.receipt_id = rid;
        await kvPutJson(env, "order:" + ord2.order_id, ord2);
        var oidx2 = await kvGetJson(env, "orders", []);
        var orow2 = oidx2.find(function (x) { return x.order_id === ord2.order_id; });
        if (orow2) { orow2.status = "paid"; await kvPutJson(env, "orders", oidx2); }
        await applyTx(env, {
          transactionId: "ORDPAY:" + rid, type: "order_payment", userId: rrec.user_id, platform: rrec.platform,
          amount: rrec.amount, orderId: ord2.order_id, receiptId: rid, note: "پرداخت سفارش - تایید از پنل"
        });
      }
    }
    var userLine = approve
      ? (rrec.purpose.type === "coins"
        ? "✅ پرداخت شما تایید شد! " + rrec.purpose.coins + " سکه به کیف پول شما اضافه شد.\nموجودی: /wallet"
        : "✅ پرداخت سفارش " + rrec.purpose.orderId + " تایید شد! به‌زودی ارسال می‌شود.")
      : "❌ رسید " + rid + " تایید نشد." + (rrec.admin_note ? "\nدلیل: " + rrec.admin_note : "");
    await sendToPlatform(env, rrec.platform, rrec.chat_id, userLine);
    return panelJson({ ok: true, receipt_id: rid, status: rrec.status });
  }

  // orders
  if (route.endsWith("/api/orders") && method === "GET") {
    var olist = await kvGetJson(env, "orders", []);
    var oOut = [];
    for (var oi = 0; oi < Math.min(olist.length, 50); oi++) {
      oOut.push(await kvGetJson(env, "order:" + olist[oi].order_id, olist[oi]));
    }
    return panelJson({ ok: true, orders: oOut });
  }

  if (route.endsWith("/api/order/status") && method === "POST") {
    var oid = String(body.id || "");
    var status = String(body.status || "");
    var allowed = ["awaiting_payment", "paid", "shipped", "cancelled"];
    if (allowed.indexOf(status) < 0) return panelJson({ ok: false, error: "bad_status" }, 400);
    var ord3 = await kvGetJson(env, "order:" + oid, null);
    if (!ord3) return panelJson({ ok: false, error: "not_found" }, 404);
    ord3.status = status;
    ord3.updated_at = nowIso();
    await kvPutJson(env, "order:" + oid, ord3);
    var oidx3 = await kvGetJson(env, "orders", []);
    var orow3 = oidx3.find(function (x) { return x.order_id === oid; });
    if (orow3) { orow3.status = status; await kvPutJson(env, "orders", oidx3); }
    var userLine3 = status === "shipped" ? "🚚 سفارش " + oid + " ارسال شد!" : status === "cancelled" ? "⛔ سفارش " + oid + " لغو شد." : "📦 وضعیت سفارش " + oid + ": " + status;
    await sendToPlatform(env, ord3.platform, ord3.chat_id, userLine3);
    return panelJson({ ok: true, order_id: oid, status: status });
  }

  // products CRUD
  if (route.endsWith("/api/products") && method === "GET") {
    return panelJson({ ok: true, products: await kvGetJson(env, "store_products", []) });
  }
  if (route.endsWith("/api/products") && method === "POST") {
    var prods = await kvGetJson(env, "store_products", []);
    var pName = String(body.name || "").trim();
    var pPrice = Number(body.price || 0);
    if (!pName || !pPrice) return panelJson({ ok: false, error: "bad_request" }, 400);
    var pid = body.id || newId("PRD");
    var existing = prods.findIndex(function (p) { return p.id === pid; });
    var prod = { id: pid, name: pName, price: pPrice, desc: String(body.desc || ""), active: body.active === false ? false : true };
    if (existing >= 0) prods[existing] = prod; else prods.push(prod);
    await kvPutJson(env, "store_products", prods);
    return panelJson({ ok: true, product: prod });
  }
  if (route.endsWith("/api/products") && method === "DELETE") {
    var pid2 = String(q("id", ""));
    var prods2 = await kvGetJson(env, "store_products", []);
    var next = prods2.filter(function (p) { return p.id !== pid2; });
    await kvPutJson(env, "store_products", next);
    return panelJson({ ok: true, removed: pid2, remaining: next.length });
  }

  // tickets
  if (route.endsWith("/api/tickets") && method === "GET") {
    var tlist = await kvGetJson(env, "tickets", []);
    var tOut = [];
    for (var ti = 0; ti < Math.min(tlist.length, 50); ti++) {
      tOut.push(await kvGetJson(env, "ticket:" + tlist[ti].ticket_id, tlist[ti]));
    }
    return panelJson({ ok: true, tickets: tOut });
  }
  if (route.endsWith("/api/ticket/reply") && method === "POST") {
    var res = await ticketAdminReply(env, String(body.id || ""), String(body.text || ""));
    if (!res.ok) return panelJson(res, 404);
    return panelJson(res);
  }
  if (route.endsWith("/api/ticket/status") && method === "POST") {
    var tid2 = String(body.id || "");
    var tStatus = String(body.status || "closed");
    var trec = await kvGetJson(env, "ticket:" + tid2, null);
    if (!trec) return panelJson({ ok: false, error: "not_found" }, 404);
    trec.status = tStatus;
    trec.updated_at = nowIso();
    await kvPutJson(env, "ticket:" + tid2, trec);
    var tidx = await kvGetJson(env, "tickets", []);
    var trow = tidx.find(function (x) { return x.ticket_id === tid2; });
    if (trow) { trow.status = tStatus; await kvPutJson(env, "tickets", tidx); }
    if (tStatus === "closed") {
      await sendToPlatform(env, trec.platform, trec.chat_id, "🔒 تیکت " + tid2 + " توسط پشتیبانی بسته شد.");
    }
    return panelJson({ ok: true, ticket_id: tid2, status: tStatus });
  }

  // finance ledger
  if (route.endsWith("/api/finance") && method === "GET") {
    var flist = await kvGetJson(env, "finance", []);
    return panelJson({ ok: true, transactions: flist.slice(0, 100) });
  }

  return panelJson({ ok: false, error: "unknown_route", route: route }, 404);
}

// ---------- Admin Panel HTML (dark, RTL, responsive) ----------
function buildAdminPanelHtml() {
  var parts = [
    '<!DOCTYPE html>',
    '<html lang="fa" dir="rtl">',
    '<head>',
    '<meta charset="UTF-8">',
    '<meta name="viewport" content="width=device-width, initial-scale=1">',
    '<title>پنل مدیریت مارگو</title>',
    '<style>',
    ':root{--bg:#0d1117;--card:#161b22;--card2:#1c2330;--line:#2d3748;--txt:#e6edf3;--mut:#8b949e;--acc:#4f8cff;--ok:#3fb950;--warn:#d29922;--bad:#f85149;}',
    '*{box-sizing:border-box;margin:0;padding:0;font-family:Vazirmatn,Tahoma,'+ "'Segoe UI'" + ',sans-serif;}',
    'body{background:var(--bg);color:var(--txt);min-height:100vh;}',
    '.top{background:var(--card);border-bottom:1px solid var(--line);padding:14px 18px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;}',
    '.top h1{font-size:17px;font-weight:700;}.top h1 span{color:var(--acc);}',
    '.badge{background:var(--card2);border:1px solid var(--line);color:var(--mut);border-radius:8px;padding:4px 10px;font-size:12px;}',
    '.tabs{display:flex;flex-wrap:wrap;gap:6px;padding:12px 18px 0;}',
    '.tabs button{background:var(--card);border:1px solid var(--line);color:var(--txt);padding:8px 14px;border-radius:10px 10px 0 0;cursor:pointer;font-size:13px;}',
    '.tabs button.on{background:var(--acc);border-color:var(--acc);color:#fff;font-weight:700;}',
    '.wrap{padding:14px 18px 40px;}',
    '.cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;margin-bottom:16px;}',
    '.card{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:14px;}',
    '.card .n{font-size:22px;font-weight:800;color:var(--acc);}.card .t{font-size:12px;color:var(--mut);margin-top:4px;}',
    'table{width:100%;border-collapse:collapse;background:var(--card);border:1px solid var(--line);border-radius:12px;overflow:hidden;font-size:13px;}',
    'th{background:var(--card2);padding:10px 8px;text-align:right;color:var(--mut);font-weight:600;white-space:nowrap;}',
    'td{padding:9px 8px;border-top:1px solid var(--line);vertical-align:top;}',
    'tr:hover td{background:var(--card2);}',
    'input,select,textarea{background:var(--card2);border:1px solid var(--line);color:var(--txt);border-radius:8px;padding:8px 10px;font-size:13px;width:100%;}',
    '.bar{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px;}',
    '.bar>*{width:auto;flex:0 1 auto;}.bar input[type=text],.bar input[type=number]{min-width:170px;}',
    '.btn{background:var(--acc);border:none;color:#fff;padding:8px 12px;border-radius:8px;cursor:pointer;font-size:12.5px;white-space:nowrap;}',
    '.btn.gray{background:var(--card2);border:1px solid var(--line);color:var(--txt);}',
    '.btn.ok{background:var(--ok);}.btn.warn{background:var(--warn);}.btn.bad{background:var(--bad);}',
    '.tag{display:inline-block;padding:2px 8px;border-radius:99px;font-size:11px;border:1px solid var(--line);}',
    '.tag.pending{color:var(--warn);border-color:var(--warn);}.tag.approved,.tag.paid,.tag.done,.tag.open{color:var(--ok);border-color:var(--ok);}',
    '.tag.rejected,.tag.cancelled{color:var(--bad);border-color:var(--bad);}.tag.shipped,.tag.answered{color:var(--acc);border-color:var(--acc);}',
    '.box{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:14px;margin-bottom:14px;}',
    '.box h3{font-size:14px;margin-bottom:10px;color:var(--acc);}',
    '.msg{display:none;background:var(--card2);border:1px solid var(--line);border-radius:8px;padding:10px;margin-bottom:10px;font-size:13px;}',
    '.msg.show{display:block;}',
    '.thread{max-height:260px;overflow:auto;background:var(--card2);border-radius:8px;padding:10px;margin-bottom:10px;}',
    '.thread p{padding:6px 10px;border-radius:8px;margin-bottom:6px;font-size:12.5px;max-width:85%;}',
    '.thread p.user{background:#21262d;margin-left:auto;}.thread p.admin{background:#1a3a5c;margin-right:auto;}',
    '.thread small{display:block;color:var(--mut);font-size:10px;}',
    '.muted{color:var(--mut);font-size:11.5px;}',
    '@media(max-width:640px){th,td{padding:7px 5px;font-size:11.5px;}.tabs button{padding:6px 9px;font-size:12px;}}',
    '</style>',
    '</head>',
    '<body>',
    '<div class="top"><h1>پنل مدیریت <span>مارگو</span></h1><div class="badge" id="botName"></div></div>',
    '<div class="msg" id="msg"></div>',
    '<div class="tabs" id="tabs"></div>',
    '<div class="wrap" id="view"></div>',
    '<script>',
    "var KEY=new URLSearchParams(location.search).get('key')||localStorage.getItem('margoKey')||'';",
    "if(!KEY){KEY=prompt('توکن پنل مدیریت را وارد کنید (ADMIN_PANEL_TOKEN):');}",
    "if(KEY)localStorage.setItem('margoKey',KEY);",
    "var TABS=[['dash','داشبورد'],['users','کاربران'],['receipts','رسیدها'],['orders','سفارشات'],['products','محصولات'],['tickets','تیکت‌ها'],['finance','مالی'],['broadcast','پیام همگانی']];",
    "var cur='dash';",
    "function el(h){var d=document.createElement('div');d.innerHTML=h;return d;}",
    "function esc(s){return String(s==null?'':s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');}",
    "function showMsg(t){var m=document.getElementById('msg');m.textContent=t;m.classList.add('show');setTimeout(function(){m.classList.remove('show');},4000);}",
    "function api(path,opt){opt=opt||{};opt.headers=Object.assign({'x-admin-key':KEY,'Content-Type':'application/json'},opt.headers||{});return fetch('/admin/api/'+path,opt).then(function(r){return r.json();}).then(function(j){if(j&&j.error==='unauthorized'){localStorage.removeItem('margoKey');location.reload();}return j;});}",
    "function tag(s){return '<span class=\"tag '+esc(s)+'\">'+esc(s)+'</span>';}",
    "function fmt(n){return String(n==null?'':n);}",
    "function buildTabs(){var t=document.getElementById('tabs');t.innerHTML='';TABS.forEach(function(p){var b=document.createElement('button');b.textContent=p[1];if(cur===p[0])b.className='on';b.onclick=function(){cur=p[0];buildTabs();render();};t.appendChild(b);});}",
    "function render(){var v=document.getElementById('view');v.innerHTML='در حال بارگذاری...';",
    "if(cur==='dash')return loadDash(v);if(cur==='users')return loadUsers(v);if(cur==='receipts')return loadReceipts(v);",
    "if(cur==='orders')return loadOrders(v);if(cur==='products')return loadProducts(v);if(cur==='tickets')return loadTickets(v);",
    "if(cur==='finance')return loadFinance(v);if(cur==='broadcast')return loadBroadcast(v);}",
    "function loadDash(v){api('stats').then(function(j){if(!j.ok){v.textContent='خطا در دریافت آمار';return;}",
    "v.innerHTML='<div class=\"cards\">'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.users)+'</div><div class=\"t\">کاربران</div></div>'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.receipts_pending)+'</div><div class=\"t\">رسید در انتظار</div></div>'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.tickets_open)+'</div><div class=\"t\">تیکت فعال</div></div>'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.orders)+'</div><div class=\"t\">سفارشات</div></div>'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.revenue)+'</div><div class=\"t\">درآمد (تومان)</div></div>'+",
    "'<div class=\"card\"><div class=\"n\">'+fmt(j.coins_sold)+'</div><div class=\"t\">سکه فروخته‌شده</div></div>'+",
    "'</div><button class=\"btn gray\" onclick=\"render()\">بروزرسانی 🔄</button>';});}",
    "function loadUsers(v,q,p){q=q||'';p=p||1;",
    "v.innerHTML='<div class=\"bar\"><input type=\"text\" id=\"uq\" placeholder=\"جستجو: نام یا آیدی...\" value=\"'+esc(q)+'\"><button class=\"btn\" onclick=\"loadUsers(document.getElementById(\\'view\\'),document.getElementById(\\'uq\\').value,1)\">جستجو 🔍</button></div><div id=\"ulist\">...</div>';",
    "api('users?q='+encodeURIComponent(q)+'&page='+p).then(function(j){if(!j.ok)return;",
    "var h='<table><tr><th>نام</th><th>آیدی یکتا</th><th>پلتفرم</th><th>سکه</th><th>پیام‌ها</th><th>وضعیت</th><th>عملیات</th></tr>';",
    "j.users.forEach(function(u){h+='<tr><td>'+esc(u.name)+(u.username?'<div class=\"muted\">@'+esc(u.username)+'</div>':'')+'</td><td><code>'+esc(u.user_id)+'</code></td><td>'+esc(u.platform)+'</td><td>'+fmt(u.coins)+'</td><td>'+fmt(u.msg_count)+'</td><td>'+(u.banned?'<span class=\"tag rejected\">بن</span>':'<span class=\"tag approved\">فعال</span>')+'</td>'+",
    "'<td><button class=\"btn\" onclick=\"uMsg(\\''+esc(u.user_id)+'\\')\">پیام</button> <button class=\"btn warn\" onclick=\"uCoins(\\''+esc(u.user_id)+'\\')\">سکه</button> '+(u.banned?'<button class=\"btn ok\" onclick=\"uBan(\\''+esc(u.user_id)+'\\',false)\">رفع بن</button>':'<button class=\"btn bad\" onclick=\"uBan(\\''+esc(u.user_id)+'\\',true)\">بن</button>')+'</td></tr>';});",
    "h+='</table><div class=\"muted\" style=\"margin-top:8px\">صفحه '+j.page+' از '+j.pages+' — کل: '+j.total;",
    "if(j.pages>1){h+=' <button class=\"btn gray\" onclick=\"loadUsers(document.getElementById(\\'view\\'),\\''+esc(q)+'\\','+Math.max(1,j.page-1)+')\">قبلی</button> <button class=\"btn gray\" onclick=\"loadUsers(document.getElementById(\\'view\\'),\\''+esc(q)+'\\','+Math.min(j.pages,j.page+1)+')\">بعدی</button>';}h+='</div>';",
    "document.getElementById('ulist').innerHTML=h;});}",
    "function uMsg(id){var t=prompt('متن پیام به کاربر:');if(!t)return;api('user/message',{method:'POST',body:JSON.stringify({id:id,text:t})}).then(function(j){showMsg(j.ok?'پیام ارسال شد ✅':'خطا در ارسال');});}",
    "function uCoins(id){var a=prompt('تغییر موجودی سکه (مثلا 100 یا -50):');if(!a)return;var r=prompt('دلیل (اختیاری):')||'';api('user/coins',{method:'POST',body:JSON.stringify({id:id,amount:Number(a),reason:r})}).then(function(j){showMsg(j.ok?'اعمال شد. شناسه تراکنش: '+j.transaction_id:(j.duplicate?'تراکنش تکراری بود':'خطا'));render();});}",
    "function uBan(id,b){api('user/ban',{method:'POST',body:JSON.stringify({id:id,banned:b})}).then(function(j){showMsg(j.ok?'انجام شد':'خطا');render();});}",
    "function loadReceipts(v,st){st=st||'pending';",
    "v.innerHTML='<div class=\"bar\"><select id=\"rst\"><option value=\"pending\"'+(st==='pending'?' selected':'')+'>در انتظار</option><option value=\"approved\"'+(st==='approved'?' selected':'')+'>تاییدشده</option><option value=\"rejected\"'+(st==='rejected'?' selected':'')+'>ردشده</option><option value=\"\"'+(st===''?' selected':'')+'>همه</option></select><button class=\"btn\" onclick=\"loadReceipts(document.getElementById(\\'view\\'),document.getElementById(\\'rst\\').value)\">نمایش</button></div><div id=\"rlist\">...</div>';",
    "api('receipts'+(st?('?status='+st):'')).then(function(j){if(!j.ok)return;",
    "var h='<table><tr><th>کد</th><th>کاربر</th><th>مبلغ</th><th>موضوع</th><th>وضعیت</th><th>تاریخ</th><th>عملیات</th></tr>';",
    "(j.receipts||[]).forEach(function(r){h+='<tr><td><code>'+esc(r.receipt_id)+'</code></td><td>'+esc(r.name)+'<div class=\"muted\">'+esc(r.user_id)+'</div></td><td>'+fmt(r.amount)+'</td><td>'+(r.purpose&&r.purpose.type==='coins'?('خرید '+fmt(r.purpose.coins)+' سکه'):(r.purpose&&r.purpose.type==='order'?('سفارش '+esc(r.purpose.orderId)):'عمومی'))+'</td><td>'+tag(r.status)+'</td><td class=\"muted\">'+esc(r.created_at)+'</td><td>'+(r.status==='pending'?'<button class=\"btn ok\" onclick=\"rDecide(\\''+esc(r.receipt_id)+'\\',true)\">تایید</button> <button class=\"btn bad\" onclick=\"rDecide(\\''+esc(r.receipt_id)+'\\',false)\">رد</button>':'—')+'</td></tr>';});",
    "h+='</table>';if(!(j.receipts||[]).length)h='<div class=\"box\">رسیدی با این وضعیت نیست.</div>';document.getElementById('rlist').innerHTML=h;});}",
    "function rDecide(id,ok){var note=ok?'':(prompt('دلیل رد (اختیاری):')||'');api('receipt/decide',{method:'POST',body:JSON.stringify({id:id,approve:ok,note:note})}).then(function(j){showMsg(j.ok?'انجام شد ✅':'خطا: '+esc(j.error||''));render();});}",
    "function loadOrders(v){api('orders').then(function(j){if(!j.ok)return;",
    "var h='<table><tr><th>کد سفارش</th><th>کاربر</th><th>اقلام</th><th>مبلغ</th><th>وضعیت</th><th>عملیات</th></tr>';",
    "(j.orders||[]).forEach(function(o){h+='<tr><td><code>'+esc(o.order_id)+'</code></td><td>'+esc(o.name||o.user_id)+'</td><td>'+esc((o.items||[]).map(function(i){return i.name;}).join('، '))+'</td><td>'+fmt(o.total)+'</td><td>'+tag(o.status)+'</td><td>'+",
    "(o.status==='paid'?'<button class=\"btn ok\" onclick=\"oSt(\\''+esc(o.order_id)+'\\',\\'shipped\\')\">ارسال شد</button> ':'')+(o.status!=='cancelled'&&o.status!=='shipped'?'<button class=\"btn bad\" onclick=\"oSt(\\''+esc(o.order_id)+'\\',\\'cancelled\\')\">لغو</button>':'')+'</td></tr>';});",
    "h+='</table>';if(!(j.orders||[]).length)h='<div class=\"box\">سفارشی ثبت نشده است.</div>';v.innerHTML=h;});}",
    "function oSt(id,s){api('order/status',{method:'POST',body:JSON.stringify({id:id,status:s})}).then(function(j){showMsg(j.ok?'بروزرسانی شد':'خطا');render();});}",
    "function loadProducts(v){api('products').then(function(j){if(!j.ok)return;",
    "v.innerHTML='<div class=\"box\"><h3>افزودن / ویرایش محصول</h3><div class=\"bar\"><input type=\"text\" id=\"pName\" placeholder=\"نام محصول\" style=\"min-width:200px\"><input type=\"number\" id=\"pPrice\" placeholder=\"قیمت (تومان)\" style=\"min-width:130px\"><input type=\"text\" id=\"pDesc\" placeholder=\"توضیح\" style=\"min-width:200px\"><button class=\"btn\" onclick=\"pSave()\">ذخیره</button></div></div>'+'<div id=\"plist\"></div>';",
    "var h='<table><tr><th>کد</th><th>نام</th><th>قیمت</th><th>توضیح</th><th>عملیات</th></tr>';",
    "(j.products||[]).forEach(function(p){h+='<tr><td><code>'+esc(p.id)+'</code></td><td>'+esc(p.name)+'</td><td>'+fmt(p.price)+'</td><td>'+esc(p.desc||'')+'</td><td><button class=\"btn gray\" onclick=\"pEdit(\\''+esc(p.id)+'\\',\\''+esc(p.name)+'\\','+fmt(p.price)+',\\''+esc(p.desc||'')+'\\')\">ویرایش</button> <button class=\"btn bad\" onclick=\"pDel(\\''+esc(p.id)+'\\')\">حذف</button></td></tr>';});",
    "h+='</table>';if(!(j.products||[]).length)h='<div class=\"box\">محصولی ثبت نشده؛ فرم بالا را پر کنید.</div>';document.getElementById('plist').innerHTML=h;});}",
    "function pSave(){var n=document.getElementById('pName').value,pr=Number(document.getElementById('pPrice').value),d=document.getElementById('pDesc').value;if(!n||!pr){showMsg('نام و قیمت الزامی است');return;}api('products',{method:'POST',body:JSON.stringify({name:n,price:pr,desc:d})}).then(function(j){showMsg(j.ok?'ذخیره شد ✅':'خطا');render();});}",
    "function pEdit(id,n,pr,d){document.getElementById('pName').value=n;document.getElementById('pPrice').value=pr;document.getElementById('pDesc').value=d;var b=document.createElement('input');b.type='hidden';b.id='pEditId';b.value=id;document.querySelector('.box .bar').appendChild(b);}",
    "function pDel(id){if(!confirm('حذف محصول؟'))return;api('products?id='+encodeURIComponent(id),{method:'DELETE'}).then(function(j){showMsg(j.ok?'حذف شد':'خطا');render();});}",
    "function loadTickets(v){api('tickets').then(function(j){if(!j.ok)return;",
    "var h='<table><tr><th>کد تیکت</th><th>کاربر</th><th>وضعیت</th><th>تاریخ</th><th>عملیات</th></tr>';",
    "(j.tickets||[]).forEach(function(t){h+='<tr><td><code>'+esc(t.ticket_id)+'</code></td><td>'+esc(t.name)+'<div class=\"muted\">'+esc(t.user_id)+'</div></td><td>'+tag(t.status)+'</td><td class=\"muted\">'+esc(t.created_at)+'</td><td><button class=\"btn\" onclick=\"tView(\\''+esc(t.ticket_id)+'\\')\">مشاهده و پاسخ</button></td></tr>';});",
    "h+='</table><div id=\"tview\"></div>';if(!(j.tickets||[]).length)h='<div class=\"box\">تیکتی ثبت نشده است.</div>';v.innerHTML=h;});}",
    "function tView(id){api('tickets').then(function(){window._tid=id;api('tickets').then(function(j2){});",
    "fetch('/admin/api/tickets',{headers:{'x-admin-key':KEY}}).then(function(r){return r.json();}).then(function(j){var t=(j.tickets||[]).find(function(x){return x.ticket_id===id;});if(!t)return;",
    "var h='<div class=\"box\"><h3>تیکت '+esc(t.ticket_id)+' — '+tag(t.status)+'</h3><div class=\"thread\">';",
    "(t.messages||[]).forEach(function(m){h+='<p class=\"'+(m.from==='admin'?'admin':'user')+'\">'+esc(m.text)+'<small>'+(m.from==='admin'?'پشتیبانی':'کاربر')+' — '+esc(m.at)+'</small></p>';});",
    "h+='</div><div class=\"bar\"><input type=\"text\" id=\"tReply\" placeholder=\"متن پاسخ...\"><button class=\"btn\" onclick=\"tReply(\\''+esc(t.ticket_id)+'\\')\">ارسال پاسخ</button>'+(t.status!=='closed'?'<button class=\"btn gray\" onclick=\"tClose(\\''+esc(t.ticket_id)+'\\')\">بستن تیکت</button>':'')+'</div></div>';",
    "document.getElementById('tview').innerHTML=h;});});}",
    "function tReply(id){var t=document.getElementById('tReply').value;if(!t)return;api('ticket/reply',{method:'POST',body:JSON.stringify({id:id,text:t})}).then(function(j){showMsg(j.ok?'پاسخ ارسال شد ✅':'خطا');render();});}",
    "function tClose(id){api('ticket/status',{method:'POST',body:JSON.stringify({id:id,status:'closed'})}).then(function(j){showMsg(j.ok?'تیکت بسته شد':'خطا');render();});}",
    "function loadFinance(v){api('finance').then(function(j){if(!j.ok)return;",
    "var h='<table><tr><th>شناسه تراکنش</th><th>نوع</th><th>کاربر</th><th>سفارش</th><th>مبلغ</th><th>سکه</th><th>تاریخ</th></tr>';",
    "(j.transactions||[]).forEach(function(x){h+='<tr><td><code>'+esc(x.transaction_id)+'</code></td><td>'+esc(x.type)+'</td><td class=\"muted\">'+esc(x.user_id)+'</td><td class=\"muted\">'+esc(x.order_id||'—')+'</td><td>'+fmt(x.amount)+'</td><td>'+fmt(x.coins)+'</td><td class=\"muted\">'+esc(x.created_at)+'</td></tr>';});",
    "h+='</table>';if(!(j.transactions||[]).length)h='<div class=\"box\">تراکنشی ثبت نشده است.</div>';v.innerHTML=h;});}",
    "function loadBroadcast(v){v.innerHTML='<div class=\"box\"><h3>ارسال پیام همگانی</h3><textarea id=\"bcTxt\" rows=\"5\" placeholder=\"متن پیام...\"></textarea><div style=\"margin-top:10px\"><button class=\"btn\" onclick=\"bcSend()\">ارسال به همه (حداکثر ۲۰۰ نفر در هر فراخوان)</button></div></div>';}",
    "function bcSend(){var t=document.getElementById('bcTxt').value;if(!t)return;if(!confirm('ارسال به همه کاربران؟'))return;api('broadcast',{method:'POST',body:JSON.stringify({text:t})}).then(function(j){showMsg(j.ok?('ارسال‌شده: '+j.sent+' — ناموفق: '+j.failed+(j.note?(' — '+j.note):'')):'خطا');});}",
    "document.getElementById('botName').textContent='ورکر مارگو — پنل ادمین';",
    "buildTabs();render();",
    '<\/script>',
    '</body>',
    '</html>'
  ];
  return parts.join("");
}

// ---------- Global runtime interceptors ----------
function ticketMenuButtons() {
  return [
    [{ id: "tkt_new", label: "ایجاد تیکت جدید 🎫" }],
    [{ id: "tkt_list", label: "تیکت‌های من 📋" }],
    [{ id: "msg_admin", label: "پیام مستقیم به مدیر ✉️" }]
  ];
}

async function handleAdminCallback(ctx) {
  var b = ctx.buttonId || "";
  if (b.indexOf("rcy:") === 0) {
    var seg = b.split(":");
    await decideReceipt(ctx, seg[1], seg[2] === "ok");
    return true;
  }
  if (b.indexOf("ord:") === 0) {
    var seg2 = b.split(":");
    var oid = seg2[1], action = seg2[2];
    var order = await ctx.kvGet("order:" + oid, null);
    if (!order) { await ctx.reply("سفارش یافت نشد: " + oid); return true; }
    if (action === "ship" && order.status === "paid") {
      order.status = "shipped";
      order.shipped_at = nowIso();
      await ctx.kvPut("order:" + oid, order);
      var oidx = await ctx.kvGet("orders", []);
      var orow = oidx.find(function (x) { return x.order_id === oid; });
      if (orow) { orow.status = "shipped"; await ctx.kvPut("orders", oidx); }
      await sendToUserRecord(ctx.env, { platform: order.platform, chat_id: order.chat_id }, "🚚 سفارش " + oid + " ارسال شد! ممنون از خرید شما.");
      await ctx.reply("✅ سفارش " + oid + " به وضعیت «ارسال‌شده» تغییر کرد.");
    } else if (action === "cancel") {
      order.status = "cancelled";
      order.updated_at = nowIso();
      await ctx.kvPut("order:" + oid, order);
      var oidx2 = await ctx.kvGet("orders", []);
      var orow2 = oidx2.find(function (x) { return x.order_id === oid; });
      if (orow2) { orow2.status = "cancelled"; await ctx.kvPut("orders", oidx2); }
      await sendToUserRecord(ctx.env, { platform: order.platform, chat_id: order.chat_id }, "⛔ سفارش " + oid + " توسط مدیر لغو شد. در صورت پرداخت، مبلغ بازگردانده می‌شود.");
      await ctx.reply("⛔ سفارش " + oid + " لغو شد.");
    } else {
      await ctx.reply("⚠️ این تغییر وضعیت برای سفارش «" + order.status + "» مجاز نیست.");
    }
    return true;
  }
  if (b.indexOf("tkt:") === 0) {
    var seg3 = b.split(":");
    var tid = seg3[1];
    var trec = await ctx.kvGet("ticket:" + tid, null);
    if (!trec) { await ctx.reply("تیکت یافت نشد: " + tid); return true; }
    if (trec.status !== "closed") {
      trec.status = "closed";
      trec.updated_at = nowIso();
      await ctx.kvPut("ticket:" + tid, trec);
      var tidx = await ctx.kvGet("tickets", []);
      var trow = tidx.find(function (x) { return x.ticket_id === tid; });
      if (trow) { trow.status = "closed"; await ctx.kvPut("tickets", tidx); }
      await sendToUserRecord(ctx.env, { platform: trec.platform, chat_id: trec.chat_id }, "🔒 تیکت " + tid + " بسته شد. در صورت نیاز تیکت جدید بسازید.");
    }
    await ctx.reply("🔒 تیکت " + tid + " بسته شد.");
    return true;
  }
  return false;
}

async function handleUserTicketCallback(ctx) {
  var b = ctx.buttonId || "";
  if (b.indexOf("tktu:") === 0) {
    var seg = b.split(":");
    var tid = seg[1];
    var trec = await ctx.kvGet("ticket:" + tid, null);
    if (!trec) { await ctx.reply("تیکت یافت نشد."); return true; }
    if (trec.user_id !== ctx.uid) { await ctx.reply("⛔ این تیکت متعلق به شما نیست."); return true; }
    trec.status = "closed";
    trec.updated_at = nowIso();
    await ctx.kvPut("ticket:" + tid, trec);
    var tidx = await ctx.kvGet("tickets", []);
    var trow = tidx.find(function (x) { return x.ticket_id === tid; });
    if (trow) { trow.status = "closed"; await ctx.kvPut("tickets", tidx); }
    await ctx.reply("✅ تیکت " + tid + " توسط شما بسته شد. ممنون از بازخوردتان!", ticketMenuButtons());
    return true;
  }
  return false;
}

async function showTicketMenu(ctx) {
  await ctx.reply(
    "🎫 مرکز پشتیبانی\n\n" +
    "• برای طرح مشکل یا سوال، تیکت جدید بسازید.\n" +
    "• پاسخ پشتیبانی در همین ربات ارسال می‌شود.\n" +
    "• یا با دکمه «پیام مستقیم به مدیر» پیام بدهید.",
    ticketMenuButtons()
  );
}

async function showMyTickets(ctx) {
  var idx = await ctx.kvGet("tickets", []);
  var mine = idx.filter(function (t) { return t.user_id === ctx.uid; }).slice(0, 10);
  if (mine.length === 0) {
    await ctx.reply("هنوز تیکتی ثبت نکرده‌اید.", ticketMenuButtons());
    return true;
  }
  var lines = mine.map(function (t) { return "🎫 " + t.ticket_id + " | " + t.status + " | " + faDate(t.created_at); });
  var rows = mine.filter(function (t) { return t.status !== "closed"; }).map(function (t) {
    return [{ id: "tktu:" + t.ticket_id + ":close", label: "بستن " + t.ticket_id + " ✅" }];
  });
  rows.push([{ id: "tkt_new", label: "تیکت جدید ➕" }]);
  await ctx.reply("📋 تیکت‌های شما:\n\n" + lines.join("\n"), rows);
  return true;
}

// returns true if the event was consumed by a global runtime feature
async function runtimeIntercept(ctx, isAdmin) {
  var b = ctx.buttonId || "";
  var t = ctx.text || "";

  // 1) admin-only callback buttons
  if (isAdmin && (b.indexOf("rcy:") === 0 || b.indexOf("ord:") === 0 || b.indexOf("tkt:") === 0)) {
    return handleAdminCallback(ctx);
  }
  if (!isAdmin && (b.indexOf("rcy:") === 0 || b.indexOf("ord:") === 0 || b.indexOf("tkt:") === 0)) {
    await ctx.reply("⛔ این عملیات فقط برای ادمین مجاز است.");
    return true;
  }

  // 2) user ticket close
  if (await handleUserTicketCallback(ctx)) return true;

  // 3) receipt pending state (has priority: user must send payment proof)
  var rState = await ctx.kvGet("awaiting_receipt:" + ctx.uid, null);
  if (rState) {
    if (t === "/cancel" || b === "rcpt_cancel") {
      await ctx.kvDel("awaiting_receipt:" + ctx.uid);
      await ctx.reply("انصراف داده شد. می‌توانید بعداً دوباره تلاش کنید.");
      return true;
    }
    if (ctx.fileId) {
      await submitReceipt(ctx, rState);
      return true;
    }
    await ctx.reply("⏳ منتظر تصویر/فایل رسید هستم. برای انصراف /cancel را بفرستید.");
    return true;
  }
  if (b === "rcpt_cancel") {
    await ctx.kvDel("awaiting_receipt:" + ctx.uid);
    await ctx.reply("انصراف داده شد.");
    return true;
  }
  if (b === "rcpt_status") {
    var idx = await ctx.kvGet("receipts", []);
    var mine = idx.filter(function (r) { return r.user_id === ctx.uid; }).slice(0, 8);
    if (mine.length === 0) {
      await ctx.reply("رسیدی ثبت نکرده‌اید.");
    } else {
      var lines = mine.map(function (r) { return "🧾 " + r.receipt_id + " | " + r.status + " | " + faDate(r.created_at); });
      await ctx.reply("🧾 رسیدهای اخیر شما:\n\n" + lines.join("\n"));
    }
    return true;
  }

  // 4) ticket / customer messaging flow
  var tState = await ctx.kvGet("awaiting_ticket:" + ctx.uid, null);
  if (tState) {
    if (t === "/cancel" || b === "tkt_cancel") {
      await ctx.kvDel("awaiting_ticket:" + ctx.uid);
      await ctx.reply("انصراف داده شد.", ticketMenuButtons());
      return true;
    }
    if (t && !b) {
      var tid = await ticketCreate(ctx, t);
      await ctx.kvDel("awaiting_ticket:" + ctx.uid);
      await ctx.reply(
        "✅ تیکت شما با شماره " + tid + " ثبت شد.\n" +
        "پاسخ پشتیبانی در همین چت ارسال می‌شود.\nوضعیت: open",
        [[{ id: "tktu:" + tid + ":close", label: "بستن تیکت ✅" }]]
      );
      return true;
    }
  }
  var mState = await ctx.kvGet("awaiting_admin_msg:" + ctx.uid, null);
  if (mState) {
    if (t === "/cancel" || b === "tkt_cancel") {
      await ctx.kvDel("awaiting_admin_msg:" + ctx.uid);
      await ctx.reply("انصراف داده شد.", ticketMenuButtons());
      return true;
    }
    if (t && !b) {
      await ctx.kvDel("awaiting_admin_msg:" + ctx.uid);
      await notifyAdmin(ctx.env, ctx.platform,
        "✉️ پیام مستقیم کاربر\nاز: " + ctx.firstName + " (" + ctx.uid + ")\nپلتفرم: " + ctx.platform + "\n\nمتن:\n" + String(t).slice(0, 1000),
        [[{ id: "tkt_new", label: "پاسخ از پنل مدیریت 💬" }]]);
      await ctx.reply("✅ پیام شما به مدیر ارسال شد. پاسخ در همین چت دریافت می‌کند.", ticketMenuButtons());
      return true;
    }
  }
  if (b === "tkt_new" || t === "/support" || t === "/ticket") {
    await ctx.kvPut("awaiting_ticket:" + ctx.uid, { created_at: nowIso() }, 7200);
    await ctx.reply("📝 مشکل یا سوال خود را در یک پیام بنویسید.\nبرای انصراف /cancel را بفرستید.", [[{ id: "tkt_cancel", label: "انصراف ❌" }]]);
    return true;
  }
  if (b === "tkt_list" || t === "/mytickets") {
    return showMyTickets(ctx);
  }
  if (b === "msg_admin") {
    await ctx.kvPut("awaiting_admin_msg:" + ctx.uid, { created_at: nowIso() }, 7200);
    await ctx.reply("✉️ پیام خود را برای مدیر بنویسید.\nبرای انصراف /cancel را بفرستید.", [[{ id: "tkt_cancel", label: "انصراف ❌" }]]);
    return true;
  }
  if (b === "tkt_cancel") {
    await ctx.kvDel("awaiting_ticket:" + ctx.uid);
    await ctx.kvDel("awaiting_admin_msg:" + ctx.uid);
    await ctx.reply("انصراف داده شد.", ticketMenuButtons());
    return true;
  }

  // 5) wallet (available in every template)
  if (t === "/wallet" || t === "/coins" || b === "wlt_show") {
    var w = await getWallet(ctx.env, ctx.uid);
    await ctx.reply(
      "👛 کیف پول شما\n" +
      "🪙 موجودی سکه: " + w.balance + "\n" +
      "⏱ آخرین بروزرسانی: " + faDate(w.updated_at) + "\n\n" +
      "برای افزایش موجودی، از بخش خرید سکه استفاده کنید یا رسید پرداخت را برای ادمین ارسال کنید.",
      [[{ id: "coin_shop", label: "خرید سکه 🛒" }]]
    );
    return true;
  }

  // 6) cancel helper
  if (t === "/cancel") {
    await ctx.kvDel("awaiting_receipt:" + ctx.uid);
    await ctx.kvDel("awaiting_ticket:" + ctx.uid);
    await ctx.kvDel("awaiting_admin_msg:" + ctx.uid);
    await ctx.reply("همه عملیات در جریان لغو شد.");
    return true;
  }

  // 7) admin panel link (admins only)
  if (isAdmin && (t === "/panel" || b === "adm_panel")) {
    var token = panelToken(ctx.env);
    if (!token) {
      await ctx.reply("⚠️ برای فعال‌سازی پنل، متغیر ADMIN_PANEL_TOKEN را در تنظیمات ورکر ست کنید.");
      return true;
    }
    var link = ctx.workerUrl + "/admin?key=" + token;
    await ctx.reply("⚙️ پنل مدیریت مارگو:\nکاربران، رسیدها، سفارشات، محصولات، تیکت‌ها و گزارش مالی در پنل وب در دسترس است.", [[{ id: "adm_open", label: "باز کردن پنل 🌐", url: link }]]);
    return true;
  }
  if (b === "coin_shop") {
    await ctx.reply(
      "🛒 خرید سکه\n\nبرای شارژ کیف پول، بسته سکه را از ربات فروشگاه انتخاب کنید یا با /support درخواست خود را ثبت کنید.\nموجودی فعلی: " + (await getWallet(ctx.env, ctx.uid)).balance + " سکه",
      [[{ id: "wlt_show", label: "نمایش کیف پول 👛" }]]
    );
    return true;
  }

  return false;
}

export default {
  async fetch(request, env, ctx) {
    var url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS",
          "Access-Control-Allow-Headers": "Content-Type,x-admin-key"
        }
      });
    }

    // admin API must be routed for every HTTP method before webhook handling
    if (url.pathname.indexOf("/admin/api") === 0) {
      return handleAdminApi(request, url, env);
    }

    if (request.method === "GET") {
      if (url.pathname === "/admin") {
        var auth = checkPanelAuth(request, url, env);
        if (auth === "denied") {
          return new Response("<!DOCTYPE html><html lang='fa' dir='rtl'><body style='background:#0d1117;color:#e6edf3;font-family:Tahoma;text-align:center;padding-top:80px'><h2>⛔ دسترسی نامعتبر</h2><p>توکن پنل را با پارامتر ?key= وارد کنید.</p></body></html>", { headers: { "Content-Type": "text/html; charset=utf-8" } });
        }
        return new Response(buildAdminPanelHtml(), { headers: { "Content-Type": "text/html; charset=utf-8" } });
      }
      return Response.json({
        ok: true,
        studio: "Margo Bot Studio",
        runtime: "v2-professional-2026",
        bot: "$safeName",
        template: "$templateId",
        platform: env.BOT_PLATFORM || "DUAL",
        kvConnected: Boolean(env.BOT_KV),
        aiConnected: Boolean(env.AI),
        adminPanel: url.origin + "/admin",
        timestamp: new Date().toISOString()
      });
    }

    if (request.method !== "POST") {
      return Response.json({ status: "OK", message: "Method ignored" });
    }

    var body = {};
    try {
      body = await request.json();
    } catch (e) {
      return Response.json({ status: "OK", error: "Invalid JSON" });
    }

    var event = normalizeIncoming(url.pathname, body);
    if (!event || !event.chatId) {
      return Response.json({ status: "OK", ignored: true });
    }

    var isAdmin = (function () {
      var adminId = String(env.ADMIN_CHAT_ID || "").trim();
      return adminId.length > 0 && (adminId === event.userId || adminId === event.chatId);
    })();

    var user = await registerUser(env, event);

    // banned users (private chats only) are blocked before anything else
    if (user && user.banned && !isAdmin && !event.isGroup) {
      await sendToPlatform(env, event.platform, event.chatId, "⛔ دسترسی شما به این ربات توسط مدیر محدود شده است.");
      return Response.json({ status: "OK", banned: true });
    }

    var botCtx = {
      platform: event.platform,
      isCallback: event.isCallback,
      chatId: event.chatId,
      userId: event.userId,
      uid: uidOf(event),
      user: user,
      firstName: event.firstName,
      username: event.username,
      text: event.text,
      buttonId: event.buttonId,
      messageId: event.messageId,
      isGroup: event.isGroup,
      isNewMember: event.isNewMember,
      fileId: event.fileId,
      fileType: event.fileType,
      fileName: event.fileName,
      env: env,
      workerUrl: url.origin,
      config: getConfig(env),
      isAdmin: function () { return isAdmin; },
      reply: function (text, buttons) { return sendToPlatform(env, event.platform, event.chatId, text, buttons); },
      sendTo: function (targetChatId, text, buttons) { return sendToPlatform(env, event.platform, targetChatId, text, buttons); },
      sendToUser: function (uid, text, buttons) {
        return kvGetJson(env, "user:" + uid, null).then(function (u) {
          if (!u) return null;
          return sendToPlatform(env, u.platform, u.chat_id, text, buttons);
        });
      },
      sendFile: function (fileId, fileType, caption) { return sendFileToPlatform(env, event.platform, event.chatId, fileId, fileType, caption); },
      deleteMsg: function (msgId) { return deleteMessageOnPlatform(env, event.platform, event.chatId, msgId || event.messageId); },
      banUser: function (targetUserId) { return banUserOnPlatform(env, event.platform, event.chatId, targetUserId || event.userId); },
      notifyAdmin: function (text, buttons) { return notifyAdmin(env, event.platform, text, buttons); },
      startReceipt: function (purpose, amount, note) { return startReceiptFlow(botCtx, purpose, amount, note); },
      ticketCreate: function (text) { return ticketCreate(botCtx, text); },
      applyTx: function (def) { return applyTx(env, def); },
      kvGet: function (key, fallback) { return kvGetJson(env, key, fallback); },
      kvPut: function (key, val, ttl) { return kvPutJson(env, key, val, ttl); },
      kvDel: function (key) { return kvDel(env, key); }
    };

    var work = (async function () {
      try {
        if (event.platform === "telegram" && event.callbackQueryId && env.TG_TOKEN) {
          await tgCall(env.TG_TOKEN, "answerCallbackQuery", { callback_query_id: event.callbackQueryId });
        }
        var consumed = await runtimeIntercept(botCtx, isAdmin);
        if (!consumed) {
          await handleBotEvent(botCtx, env);
        }
      } catch (err) {
        var msg = "⚠️ خطای داخلی ربات: " + (err && err.message ? err.message : String(err));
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
