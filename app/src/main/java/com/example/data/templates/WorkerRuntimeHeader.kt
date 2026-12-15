package com.example.data.templates

object WorkerRuntimeHeader {
    fun buildHeader(botName: String, templateId: String): String {
        val safeName = botName.replace("\"", "\\\"").replace("\n", " ")
        return """
// ============================================================
// Margo Bot Studio — Unified Cloudflare Worker Runtime
// MARGO_RT_VER=6 (Professional 2026: namespaced KV, user registry, wallet, applyTx,
// receipt manual approval, tickets, admin panel)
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
    const nk = nsKey(env, key);
    let raw = await env.BOT_KV.get(nk);
    if ((raw === null || raw === undefined) && nk !== key) {
      // pre-v6 legacy location: read then migrate once
      raw = await env.BOT_KV.get(key);
      if (raw !== null && raw !== undefined) {
        try { await env.BOT_KV.put(nk, raw); } catch {}
      }
    }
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
    await env.BOT_KV.put(nsKey(env, key), raw, options);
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
    await env.BOT_KV.delete(nsKey(env, key));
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

// ---- Professional 2026: namespaced KV keys -------------------------------
// Every logical key is stored under "margo:bot:{BOT_ID}:{key}" so several bots
// can share one KV namespace without colliding. Legacy (pre-v6) keys are read
// as a fallback and transparently migrated on first access.
function botIdOf(env) {
  return String((env && env.BOT_ID) || "default").replace(/[^\w.-]/g, "").slice(0, 60) || "default";
}

function nsKey(env, key) {
  const k = String(key || "");
  if (k.indexOf("margo:") === 0) return k;
  return "margo:bot:" + botIdOf(env) + ":" + k;
}

// ===========================================================================
// Professional 2026 systems — user registry, wallet, applyTx transaction
// engine, manual receipt approval, tickets, admin notifications.
// All keys go through kvGetJson/kvPutJson so they are namespaced + quota safe.
// ===========================================================================

function uidOf(platform, userId) {
  return String(platform || "unk") + ":" + String(userId || "");
}

async function registerUser(env, event) {
  try {
    const uid = uidOf(event.platform, event.userId);
    const nowIso = new Date().toISOString();
    const existing = await kvGetJson(env, "user:" + uid, null);
    const changed = !existing ||
      existing.chat_id !== String(event.chatId) ||
      existing.first_name !== String(event.firstName || "") ||
      existing.username !== String(event.username || "");
    const rec = {
      uid: uid,
      platform: String(event.platform || "unk"),
      user_id: String(event.userId || ""),
      chat_id: String(event.chatId || ""),
      first_name: String(event.firstName || ""),
      username: String(event.username || ""),
      is_admin: matchesAdminId(env.ADMIN_CHAT_ID, event.userId, event.chatId),
      banned: Boolean(existing && existing.banned),
      coins: Number(existing && existing.coins) || 0,
      interactions: ((existing && existing.interactions) || 0) + 1,
      created_at: (existing && existing.created_at) || nowIso,
      last_seen: changed ? nowIso : (existing.last_seen || nowIso)
    };
    // Respect KV write quota: full write only when profile changed or hourly heartbeat
    const staleSeen = !existing || !existing.last_seen ||
      (Date.now() - Date.parse(existing.last_seen) > 3600000);
    if (changed || staleSeen || rec.interactions % 50 === 0) {
      await kvPutJson(env, "user:" + uid, rec);
    } else {
      __margoKvMem.set("user:" + uid, JSON.stringify(rec));
    }
    if (!existing) {
      const idx = await kvGetJson(env, "users", []);
      if (Array.isArray(idx) && idx.indexOf(uid) === -1) {
        idx.push(uid);
        await kvPutJson(env, "users", idx.slice(-2000));
      }
    }
    return rec;
  } catch {
    return null;
  }
}

async function getUserRecord(env, uid) {
  return kvGetJson(env, "user:" + String(uid || ""), null);
}

async function walletGet(env, uid) {
  const rec = await getUserRecord(env, uid);
  const w = await kvGetJson(env, "wallet:" + String(uid || ""), null);
  let coins = 0;
  if (w && w.coins !== undefined && w.coins !== null) coins = Number(w.coins) || 0;
  else if (rec && rec.coins !== undefined && rec.coins !== null) coins = Number(rec.coins) || 0;
  if (isNaN(coins)) coins = 0;
  return { uid: String(uid || ""), coins: Math.max(0, coins), updated_at: (w && w.updated_at) || "" };
}

async function setWalletCoins(env, uid, coins) {
  const safeCoins = Math.max(0, Number(coins) || 0);
  await kvPutJson(env, "wallet:" + String(uid), { uid: String(uid), coins: safeCoins, updated_at: new Date().toISOString() });
  const rec = await getUserRecord(env, uid);
  if (rec) {
    rec.coins = safeCoins;
    await kvPutJson(env, "user:" + String(uid), rec);
  }
  return safeCoins;
}

// Transaction engine: KV has no atomic counter, so we use a write-ahead marker.
// The marker "txapplied:{id}" is written BEFORE the effect; if the same
// transactionId arrives again the effect is never re-applied.
async function applyTx(env, def) {
  try {
    const txId = String((def && def.transactionId) || "").trim();
    if (!txId) return { ok: false, error: "transactionId الزامی است" };
    const applied = await kvGetJson(env, "txapplied:" + txId, null);
    if (applied) {
      const prev = await kvGetJson(env, "tx:" + txId, null);
      return { ok: true, idempotent: true, skipped: true, tx: prev };
    }
    await kvPutJson(env, "txapplied:" + txId, { appliedAt: new Date().toISOString() });
    const uid = String((def && def.uid) || "");
    let balance = null;
    const coinsDelta = Number(def && def.coins) || 0;
    if (uid && coinsDelta !== 0) {
      const w = await walletGet(env, uid);
      balance = await setWalletCoins(env, uid, w.coins + coinsDelta);
    }
    const tx = {
      transaction_id: txId,
      bot_id: botIdOf(env),
      uid: uid,
      platform: String((def && def.platform) || ""),
      order_id: String((def && def.orderId) || ""),
      receipt_id: String((def && def.receiptId) || ""),
      ticket_id: String((def && def.ticketId) || ""),
      type: String((def && def.type) || "other"),
      amount: Number(def && def.amount) || 0,
      coins: coinsDelta,
      status: String((def && def.status) || "done"),
      note: String((def && def.note) || ""),
      balance_after: balance,
      created_at: new Date().toISOString()
    };
    await kvPutJson(env, "tx:" + txId, tx);
    const fin = await kvGetJson(env, "finance", []);
    const list = Array.isArray(fin) ? fin : [];
    list.unshift(txId);
    await kvPutJson(env, "finance", list.slice(0, 500));
    return { ok: true, idempotent: false, tx: tx };
  } catch (err) {
    return { ok: false, error: (err && err.message) || String(err) };
  }
}

async function notifyAdmin(env, outbox, text, buttons) {
  const adminRaw = String((env && env.ADMIN_CHAT_ID) || "").trim();
  if (!adminRaw) return null;
  const first = adminRaw.split(/[\s,;|]+/)[0];
  return sendToPlatform(env, String((env && env.BOT_PLATFORM) || "telegram").toLowerCase() === "rubika" ? "rubika" : "telegram", first, text, buttons || [], outbox);
}

async function sendToUserByUid(env, outbox, uid, text, buttons) {
  const rec = await getUserRecord(env, uid);
  if (!rec || !rec.chat_id) return { ok: false, error: "کاربر یافت نشد" };
  const res = await sendToPlatform(env, rec.platform, rec.chat_id, text, buttons || [], outbox);
  return { ok: true, res: res };
}

async function ticketCreate(env, outbox, ctx) {
  const text = String((ctx && ctx.text) || "").trim() || "بدون متن";
  const seq = (Number(await kvGetJson(env, "ticket_seq", 0)) || 0) + 1;
  await kvPutJson(env, "ticket_seq", seq);
  const id = "TICKET-" + String(seq).padStart(5, "0");
  const ticket = {
    id: id,
    uid: ctx.uid,
    platform: ctx.platform,
    chat_id: String(ctx.chatId || ""),
    user_id: String(ctx.userId || ""),
    text: text.slice(0, 2000),
    status: "open",
    replies: [],
    created_at: new Date().toISOString()
  };
  await kvPutJson(env, "ticket:" + id, ticket);
  const idx = await kvGetJson(env, "tickets", []);
  const list = Array.isArray(idx) ? idx : [];
  list.unshift(id);
  await kvPutJson(env, "tickets", list.slice(0, 500));
  await notifyAdmin(env, outbox, "🎫 تیکت جدید " + id + "\n👤 " + (ctx.uid || "") + "\n📝 " + text.slice(0, 300), [
    [{ id: "tk_reply_" + id, label: "پاسخ به تیکت ✏️" }, { id: "tk_close_" + id, label: "بستن تیکت ✅" }]
  ]);
  return id;
}

async function ticketReply(env, outbox, id, replyText) {
  const t = await kvGetJson(env, "ticket:" + String(id || ""), null);
  if (!t) return { ok: false, error: "تیکت یافت نشد" };
  t.replies.push({ by: "admin", text: String(replyText || "").slice(0, 2000), at: new Date().toISOString() });
  t.status = "answered";
  t.answered_at = new Date().toISOString();
  await kvPutJson(env, "ticket:" + String(id), t);
  const sent = await sendToUserByUid(env, outbox, t.uid, "📬 پاسخ پشتیبانی برای تیکت " + t.id + ":\n\n" + String(replyText || ""));
  return { ok: true, delivered: sent.ok, ticket: t };
}

async function ticketClose(env, outbox, id) {
  const t = await kvGetJson(env, "ticket:" + String(id || ""), null);
  if (!t) return { ok: false, error: "تیکت یافت نشد" };
  t.status = "closed";
  t.closed_at = new Date().toISOString();
  await kvPutJson(env, "ticket:" + String(id), t);
  await sendToUserByUid(env, outbox, t.uid, "✅ تیکت " + t.id + " بسته شد. اگر موضوع دیگری دارید تیکت جدید بسازید.");
  return { ok: true, ticket: t };
}

// Manual receipt approval — the ONLY path that grants coins or marks an order
// paid. Nothing here is automatic.
async function approveReceipt(env, outbox, rid) {
  const r = await kvGetJson(env, "receipt:" + String(rid || ""), null);
  if (!r) return { ok: false, error: "رسید یافت نشد" };
  if (r.status !== "pending") return { ok: false, error: "این رسید قبلاً پردازش شده است (" + r.status + ")", already: true };
  const txRes = await applyTx(env, {
    transactionId: "RCPT:" + r.id,
    type: r.purpose === "coin_purchase" ? "coin_purchase" : "order_payment",
    uid: r.uid,
    platform: r.platform,
    amount: r.amount,
    coins: Number(r.coins) || 0,
    orderId: r.orderId || "",
    receiptId: r.id,
    status: "approved",
    note: "تایید دستی رسید توسط مدیر"
  });
  if (!txRes.ok) return txRes;
  if (txRes.idempotent) {
    r.status = "approved";
    await kvPutJson(env, "receipt:" + r.id, r);
    return { ok: true, idempotent: true, tx: txRes.tx };
  }
  r.status = "approved";
  r.approved_at = new Date().toISOString();
  r.transaction_id = r.transactionId || "RCPT:" + r.id;
  await kvPutJson(env, "receipt:" + r.id, r);
  if (r.orderId) {
    const orders = await kvGetJson(env, "store_orders", []);
    if (Array.isArray(orders)) {
      const target = orders.find(function (o) { return o && o.id === r.orderId; });
      if (target && target.status !== "paid" && target.status !== "shipped") {
        target.status = "paid";
        target.paid_at = new Date().toISOString();
        target.receiptId = r.id;
        await kvPutJson(env, "store_orders", orders);
      }
    }
  }
  let msg = "✅ رسید " + r.id + " توسط مدیریت تایید شد.";
  if (Number(r.coins) > 0) msg += "\n🪙 " + r.coins + " سکه به کیف پول شما اضافه شد.";
  if (r.orderId) msg += "\n📦 سفارش " + r.orderId + " پرداخت شد و در حال آماده‌سازی است.";
  await sendToUserByUid(env, outbox, r.uid, msg);
  return { ok: true, idempotent: false, tx: txRes.tx };
}

async function rejectReceipt(env, outbox, rid, reason) {
  const r = await kvGetJson(env, "receipt:" + String(rid || ""), null);
  if (!r) return { ok: false, error: "رسید یافت نشد" };
  if (r.status !== "pending") return { ok: false, error: "این رسید قبلاً پردازش شده است", already: true };
  r.status = "rejected";
  r.rejected_at = new Date().toISOString();
  r.reject_reason = String(reason || "نامشخص").slice(0, 300);
  await kvPutJson(env, "receipt:" + r.id, r);
  let msg = "❌ رسید " + r.id + " توسط مدیریت رد شد.\nدلیل: " + r.reject_reason;
  if (r.orderId) {
    msg += "\n📦 سفارش " + r.orderId + " همچنان در انتظار پرداخت است؛ می‌توانید رسید جدید بفرستید.";
    const orders = await kvGetJson(env, "store_orders", []);
    if (Array.isArray(orders)) {
      const target = orders.find(function (o) { return o && o.id === r.orderId; });
      if (target && target.status !== "paid") {
        target.status = "awaiting_payment";
        await kvPutJson(env, "store_orders", orders);
      }
    }
  }
  await sendToUserByUid(env, outbox, r.uid, msg);
  return { ok: true };
}

async function receiptIndexAdd(env, rid) {
  const idx = await kvGetJson(env, "receipts", []);
  const list = Array.isArray(idx) ? idx : [];
  list.unshift(String(rid));
  await kvPutJson(env, "receipts", list.slice(0, 500));
}

// Opens a manual receipt flow: the user's next photo/text becomes a pending
// receipt that ONLY an admin can approve or reject.
async function startReceiptImpl(env, outbox, actor, purpose, amount, note, orderId, coins) {
  await kvPutJson(env, "await_receipt:" + actor.uid, {
    purpose: String(purpose || "payment"),
    amount: Number(amount) || 0,
    coins: Number(coins) || 0,
    note: String(note || ""),
    orderId: String(orderId || ""),
    startedAt: new Date().toISOString()
  }, 7200);
  await sendToPlatform(env, actor.platform, actor.chatId,
    "🧾 لطفاً عکس فیش واریز یا کد پیگیری پرداخت را همین‌جا ارسال کنید." +
    (Number(amount) > 0 ? ("\n💰 مبلغ: " + amount + " تومان") : "") +
    (Number(coins) > 0 ? ("\n🪙 پس از تایید دستی مدیریت: " + coins + " سکه") : ""),
    [[{ id: "cancel_receipt", label: "انصراف ❌" }]], outbox);
  return { ok: true };
}

// Intercepts events that belong to runtime-level systems BEFORE the template
// handler runs. Returns true when the event was fully consumed.
async function runtimeIntercept(env, event, outbox, botCtx) {
  const isAdmin = matchesAdminId(env.ADMIN_CHAT_ID, event.userId, event.chatId);

  // admin replies to a ticket from the inline button (next plain message = reply)
  if (isAdmin && event.buttonId && event.buttonId.indexOf("tk_reply_") === 0) {
    await kvPutJson(env, "await_ticket_reply:" + uidOf(event.platform, event.userId), event.buttonId.replace("tk_reply_", ""), 3600);
    await sendToPlatform(env, event.platform, event.chatId, "✏️ متن پاسخ برای این تیکت را همین‌جا بفرستید:", [[{ id: "cancel_ticket_reply", label: "انصراف ❌" }]], outbox);
    return true;
  }

  // 1) admin receipt decisions (inline buttons)
  if (isAdmin && event.buttonId && event.buttonId.indexOf("receipt_ok_") === 0) {
    const rid = event.buttonId.replace("receipt_ok_", "");
    const res = await approveReceipt(env, outbox, rid);
    await sendToPlatform(env, event.platform, event.chatId, res.ok
      ? (res.idempotent ? "⚠️ این رسید قبلاً تایید و پردازش شده بود؛ تغییری اعمال نشد." : "✅ رسید " + rid + " تایید شد و تراکنش با شناسه " + (res.tx && res.tx.transaction_id ? res.tx.transaction_id : rid) + " در دفتر مالی ثبت شد.")
      : ("⛔ " + (res.error || "خطا در تایید رسید")), []);
    return true;
  }
  if (isAdmin && event.buttonId && event.buttonId.indexOf("receipt_no_") === 0) {
    const rid = event.buttonId.replace("receipt_no_", "");
    const res = await rejectReceipt(env, outbox, rid, "تایید نشد توسط مدیر");
    await sendToPlatform(env, event.platform, event.chatId, res.ok ? "❌ رسید " + rid + " رد شد و کاربر مطلع گردید." : ("⛔ " + (res.error || "خطا")), []);
    return true;
  }
  // admin closes ticket from inline button
  if (isAdmin && event.buttonId && event.buttonId.indexOf("tk_close_") === 0) {
    const res = await ticketClose(env, outbox, event.buttonId.replace("tk_close_", ""));
    await sendToPlatform(env, event.platform, event.chatId, res.ok ? "✅ تیکت بسته شد." : ("⛔ " + (res.error || "خطا")), []);
    return true;
  }

  const adminAwaitReply = isAdmin ? await kvGetJson(env, "await_ticket_reply:" + uidOf(event.platform, event.userId), null) : null;
  if (adminAwaitReply && (event.text || event.buttonId === "cancel_ticket_reply")) {
    await kvDel(env, "await_ticket_reply:" + uidOf(event.platform, event.userId));
    if (event.buttonId === "cancel_ticket_reply" || (event.text && event.text.startsWith("/"))) {
      await sendToPlatform(env, event.platform, event.chatId, "پاسخ به تیکت لغو شد.", [], outbox);
      return true;
    }
    const res = await ticketReply(env, outbox, adminAwaitReply, event.text);
    await sendToPlatform(env, event.platform, event.chatId, res.ok ? "✅ پاسخ برای تیکت " + adminAwaitReply + " ارسال شد." : ("⛔ " + (res.error || "خطا")), [], outbox);
    return true;
  }

  // cancel a pending receipt submission
  if (event.buttonId === "cancel_receipt") {
    await kvDel(env, "await_receipt:" + uidOf(event.platform, event.userId));
    await sendToPlatform(env, event.platform, event.chatId, "ارسال رسید لغو شد.", [], outbox);
    return true;
  }

  // 2) pending receipt submission (user sends proof photo / tracking text)
  const awaiting = await kvGetJson(env, "await_receipt:" + uidOf(event.platform, event.userId), null);
  if (awaiting && (event.fileId || (event.text && !event.text.startsWith("/") && !event.buttonId))) {
    const nowIso = new Date().toISOString();
    const seq = (Number(await kvGetJson(env, "receipt_seq", 0)) || 0) + 1;
    await kvPutJson(env, "receipt_seq", seq);
    const rid = "RC-" + String(seq).padStart(5, "0");
    const receipt = {
      id: rid,
      uid: uidOf(event.platform, event.userId),
      platform: event.platform,
      chat_id: String(event.chatId || ""),
      purpose: String(awaiting.purpose || "payment"),
      amount: Number(awaiting.amount) || 0,
      coins: Number(awaiting.coins) || 0,
      note: String(awaiting.note || ""),
      orderId: String(awaiting.orderId || ""),
      fileId: String(event.fileId || ""),
      fileType: String(event.fileType || ""),
      text: String(event.text || ""),
      status: "pending",
      created_at: nowIso
    };
    await kvPutJson(env, "receipt:" + rid, receipt);
    await receiptIndexAdd(env, rid);
    await kvDel(env, "await_receipt:" + uidOf(event.platform, event.userId));
    // link receipt to order when applicable
    if (receipt.orderId) {
      const orders = await kvGetJson(env, "store_orders", []);
      if (Array.isArray(orders)) {
        const target = orders.find(function (o) { return o && o.id === receipt.orderId; });
        if (target && target.status !== "paid") {
          target.status = "receipt_pending";
          target.receiptId = rid;
          await kvPutJson(env, "store_orders", orders);
        }
      }
    }
    await sendToPlatform(env, event.platform, event.chatId,
      "🧾 رسید شما با کد " + rid + " ثبت شد و در انتظار بررسی دستی مدیریت است.\nپس از تایید، نتیجه از طریق همین ربات به شما اطلاع داده می‌شود.", []);
    await notifyAdmin(env, outbox,
      "🧾 رسید جدید " + rid + " در انتظار تایید دستی" +
      "\n purpose: " + receipt.purpose +
      (receipt.amount ? ("\n💰 مبلغ: " + receipt.amount + " تومان") : "") +
      (receipt.coins ? ("\n🪙 سکه: " + receipt.coins) : "") +
      (receipt.orderId ? ("\n📦 سفارش: " + receipt.orderId) : "") +
      "\n👤 کاربر: " + receipt.uid +
      (receipt.text ? ("\n📝 متن: " + receipt.text.slice(0, 200)) : ""),
      [
        [{ id: "receipt_ok_" + rid, label: "تایید رسید ✅" }, { id: "receipt_no_" + rid, label: "رد رسید ❌" }]
      ]);
    if (event.fileId) {
      const adminChat = String((env && env.ADMIN_CHAT_ID) || "").split(/[\s,;|]+/)[0] || "";
      if (adminChat) {
        await sendFileToPlatform(env, event.platform, adminChat, event.fileId, event.fileType, "🧾 تصویر رسید " + rid, outbox);
      }
    }
    return true;
  }

  // 3) ticket admin commands typed in chat: /reply TICKET-00001 متن
  if (isAdmin && event.text && event.text.indexOf("/reply ") === 0) {
    const parts = event.text.slice(7).trim().split(/\s+/);
    const tid = parts[0] || "";
    const body = parts.slice(1).join(" ");
    if (/^TICKET-\d+$/i.test(tid) && body) {
      const res = await ticketReply(env, outbox, tid.toUpperCase(), body);
      await sendToPlatform(env, event.platform, event.chatId, res.ok ? "✅ پاسخ برای " + tid + " ارسال شد." : ("⛔ " + (res.error || "خطا")), []);
      return true;
    }
  }

  // 4) /tickets for admins — quick open tickets list
  if (isAdmin && (event.text === "/tickets" || event.buttonId === "rt_tickets")) {
    const idx = await kvGetJson(env, "tickets", []);
    const ids = Array.isArray(idx) ? idx.slice(0, 8) : [];
    const rows = [];
    let body = "🎫 تیکت‌های اخیر:\n\n";
    if (ids.length === 0) body += "تیکتی ثبت نشده است.";
    for (const tid of ids) {
      const t = await kvGetJson(env, "ticket:" + tid, null);
      if (!t) continue;
      body += "• " + t.id + " | " + t.status + " | " + (t.text || "").slice(0, 40) + "\n";
      rows.push([{ id: "tk_close_" + t.id, label: "بستن " + t.id + " ✅" }]);
    }
    await sendToPlatform(env, event.platform, event.chatId, body, rows);
    return true;
  }

  return false;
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
  const user = await registerUser(env, event);
  const isAdminNow = matchesAdminId(env.ADMIN_CHAT_ID, event.userId, event.chatId);
  const myUid = uidOf(event.platform, event.userId);
  // banned users are blocked in private chats before anything else runs
  if (user && user.banned && !isAdminNow && !event.isGroup) {
    await sendToPlatform(env, event.platform, event.chatId, "⛔ دسترسی شما به این ربات توسط مدیریت محدود شده است.", [], outbox);
    return { handled: true, banned: true, pendingActions: outbox || [] };
  }
  const botCtx = {
    ...event,
    env,
    workerOrigin,
    uid: myUid,
    user: user,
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
    // ---- Professional 2026 extensions ----
    sendToUser: (targetUid, text, buttons = []) => sendToUserByUid(env, outbox, targetUid, text, buttons),
    notifyAdmin: (text, buttons = []) => notifyAdmin(env, outbox, text, buttons),
    startReceipt: (purpose, amount, note = "", orderId = "", coins = 0) =>
      startReceiptImpl(env, outbox, { platform: event.platform, chatId: event.chatId, uid: myUid }, purpose, amount, note, orderId, coins),
    ticketCreate: (text = "") => ticketCreate(env, outbox, { uid: myUid, platform: event.platform, chatId: event.chatId, userId: event.userId, text: text || event.text || "" }),
    wallet: () => walletGet(env, myUid),
    applyTx: (def) => applyTx(env, Object.assign({ uid: myUid, platform: event.platform }, def || {}))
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
    const consumed = await runtimeIntercept(env, event, outbox, botCtx);
    if (!consumed) {
      await handleBotEvent(botCtx, env);
    }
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

// ===========================================================================
// Professional 2026 — Web admin panel (/admin) + JSON API (/admin/api/*)
// Auth: ADMIN_PANEL_TOKEN (preferred) or ADMIN_CHAT_ID as fallback token.
// ===========================================================================

function panelToken(env) {
  const t = String((env && env.ADMIN_PANEL_TOKEN) || "").trim();
  if (t) return t;
  const adminRaw = String((env && env.ADMIN_CHAT_ID) || "").trim();
  if (adminRaw) return adminRaw.split(/[\s,;|]+/)[0];
  return "";
}

function checkPanelAuth(request, url, env) {
  const token = panelToken(env);
  if (!token) return "panel-disabled";
  const provided = String(url.searchParams.get("key") || request.headers.get("x-admin-key") || "").trim();
  return provided === token ? true : "denied";
}

function adminJson(obj, status) {
  return new Response(JSON.stringify(obj), {
    status: status || 200,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type,x-admin-key"
    }
  });
}

async function readJsonBody(request) {
  try { return await request.json(); } catch { return {}; }
}

function paginate(list, pageRaw, perRaw) {
  const per = Math.min(100, Math.max(5, Number(perRaw) || 20));
  const page = Math.max(1, Number(pageRaw) || 1);
  const start = (page - 1) * per;
  return { items: list.slice(start, start + per), page: page, per: per, total: list.length, pages: Math.max(1, Math.ceil(list.length / per)) };
}

async function handleAdminApi(request, url, env) {
  const auth = checkPanelAuth(request, url, env);
  if (auth === "panel-disabled") {
    return adminJson({ ok: false, error: "پنل مدیریت فعال نیست. متغیر ADMIN_PANEL_TOKEN یا ADMIN_CHAT_ID را تنظیم کنید." }, 404);
  }
  if (auth !== true) {
    return adminJson({ ok: false, error: "دسترسی نامعتبر" }, 403);
  }
  if (request.method === "OPTIONS") {
    return new Response(null, {
      headers: {
        "Access-Control-Allow-Origin": "*",
        "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS",
        "Access-Control-Allow-Headers": "Content-Type,x-admin-key"
      }
    });
  }

  const route = url.pathname.replace(/\/+$/, "").replace("/admin/api", "");
  const method = request.method;
  try {
    // ---------- meta / stats ----------
    if (route === "" || route === "/info" || route === "/stats") {
      const userIdx = await kvGetJson(env, "users", []);
      const receiptIdx = await kvGetJson(env, "receipts", []);
      const ticketIdx = await kvGetJson(env, "tickets", []);
      const orders = await kvGetJson(env, "store_orders", []);
      const products = await kvGetJson(env, "store_products", []);
      const finIdx = await kvGetJson(env, "finance", []);
      let revenue = 0;
      const finIds = Array.isArray(finIdx) ? finIdx : [];
      const txs = [];
      for (const tid of finIds.slice(0, 120)) {
        const tx = await kvGetJson(env, "tx:" + tid, null);
        if (tx) {
          txs.push(tx);
          if (Number(tx.amount) > 0 && (tx.type === "order_payment" || tx.type === "coin_purchase")) {
            revenue += Number(tx.amount);
          }
        }
      }
      const openTickets = [];
      for (const tid of (Array.isArray(ticketIdx) ? ticketIdx : []).slice(0, 100)) {
        const t = await kvGetJson(env, "ticket:" + tid, null);
        if (t && t.status !== "closed") openTickets.push(t.id);
      }
      const pendingReceipts = [];
      for (const rid of (Array.isArray(receiptIdx) ? receiptIdx : []).slice(0, 100)) {
        const r = await kvGetJson(env, "receipt:" + rid, null);
        if (r && r.status === "pending") pendingReceipts.push(rid);
      }
      const bannedCount = [];
      for (const uid of (Array.isArray(userIdx) ? userIdx : []).slice(0, 300)) {
        const u = await kvGetJson(env, "user:" + uid, null);
        if (u && u.banned) bannedCount.push(uid);
      }
      return adminJson({
        ok: true,
        bot: "$safeName",
        template: "$templateId",
        runtime: 6,
        users: Array.isArray(userIdx) ? userIdx.length : 0,
        banned: bannedCount.length,
        receipts_pending: pendingReceipts.length,
        tickets_open: openTickets.length,
        orders: Array.isArray(orders) ? orders.length : 0,
        products: Array.isArray(products) ? products.length : 0,
        transactions: finIds.length,
        revenue: revenue,
        kv_connected: Boolean(env && env.BOT_KV),
        quota_limited: Date.now() < __margoKvQuotaBlockedUntil
      });
    }

    // ---------- users ----------
    if (route === "/users" && method === "GET") {
      const userIdx = await kvGetJson(env, "users", []);
      const query = String(url.searchParams.get("query") || "").trim().toLowerCase();
      const needBanned = url.searchParams.get("banned") === "1";
      const all = [];
      for (const uid of (Array.isArray(userIdx) ? userIdx : [])) {
        const u = await kvGetJson(env, "user:" + uid, null);
        if (!u) continue;
        if (needBanned && !u.banned) continue;
        if (query) {
          const hay = (u.uid + " " + (u.first_name || "") + " " + (u.username || "") + " " + (u.chat_id || "")).toLowerCase();
          if (hay.indexOf(query) === -1) continue;
        }
        all.push(u);
      }
      all.sort(function (a, b) { return String(b.last_seen || "").localeCompare(String(a.last_seen || "")); });
      const pg = paginate(all, url.searchParams.get("page"), url.searchParams.get("per"));
      return adminJson({ ok: true, users: pg.items, page: pg.page, per: pg.per, total: pg.total, pages: pg.pages });
    }
    if (route === "/users/ban" && method === "POST") {
      const body = await readJsonBody(request);
      const uid = String(body.uid || "").trim();
      if (!uid) return adminJson({ ok: false, error: "uid الزامی است" }, 400);
      const rec = await getUserRecord(env, uid);
      if (!rec) return adminJson({ ok: false, error: "کاربر یافت نشد" }, 404);
      rec.banned = body.banned === undefined ? true : Boolean(body.banned);
      rec.banned_at = rec.banned ? new Date().toISOString() : "";
      await kvPutJson(env, "user:" + uid, rec);
      if (rec.banned) {
        await banUserOnPlatform(env, rec.platform, rec.chat_id, rec.user_id, null);
        await sendToPlatform(env, rec.platform, rec.chat_id, "⛔ دسترسی شما به این ربات توسط مدیریت محدود شد.", [], null);
      } else {
        await sendToPlatform(env, rec.platform, rec.chat_id, "✅ محدودیت دسترسی شما برداشته شد.", [], null);
      }
      return adminJson({ ok: true, uid: uid, banned: rec.banned });
    }
    if (route === "/users/message" && method === "POST") {
      const body = await readJsonBody(request);
      const uid = String(body.uid || "").trim();
      const text = String(body.text || "").trim();
      if (!uid || !text) return adminJson({ ok: false, error: "uid و متن الزامی است" }, 400);
      const res = await sendToUserByUid(env, null, uid, "📬 پیام از مدیریت:\n\n" + text.slice(0, 3500));
      return adminJson(res.ok ? { ok: true } : { ok: false, error: res.error }, res.ok ? 200 : 404);
    }
    if (route === "/broadcast" && method === "POST") {
      const body = await readJsonBody(request);
      const text = String(body.text || "").trim();
      if (!text) return adminJson({ ok: false, error: "متن الزامی است" }, 400);
      const offset = Math.max(0, Number(body.offset) || 0);
      const userIdx = await kvGetJson(env, "users", []);
      const batch = (Array.isArray(userIdx) ? userIdx : []).slice(offset, offset + 200);
      let sent = 0, failed = 0;
      for (let i = 0; i < batch.length; i += 20) {
        const chunk = batch.slice(i, i + 20);
        const results = await Promise.allSettled(chunk.map(function (uid) {
          return sendToUserByUid(env, null, uid, "📣 پیام همگانی مدیریت:\n\n" + text.slice(0, 3500));
        }));
        for (const r of results) {
          if (r.status === "fulfilled" && r.value && r.value.ok) sent++; else failed++;
        }
      }
      const nextOffset = offset + batch.length;
      return adminJson({ ok: true, sent: sent, failed: failed, next_offset: nextOffset, done: nextOffset >= userIdx.length, total: userIdx.length });
    }

    // ---------- receipts (manual approval ONLY) ----------
    if (route === "/receipts" && method === "GET") {
      const statusFilter = String(url.searchParams.get("status") || "all");
      const receiptIdx = await kvGetJson(env, "receipts", []);
      const all = [];
      for (const rid of (Array.isArray(receiptIdx) ? receiptIdx : [])) {
        const r = await kvGetJson(env, "receipt:" + rid, null);
        if (!r) continue;
        if (statusFilter !== "all" && r.status !== statusFilter) continue;
        all.push(r);
      }
      const pg = paginate(all, url.searchParams.get("page"), url.searchParams.get("per"));
      return adminJson({ ok: true, receipts: pg.items, page: pg.page, per: pg.per, total: pg.total, pages: pg.pages });
    }
    if (route === "/receipts/approve" && method === "POST") {
      const body = await readJsonBody(request);
      const res = await approveReceipt(env, null, String(body.id || ""));
      return adminJson(res.ok ? { ok: true, idempotent: Boolean(res.idempotent), tx: res.tx } : { ok: false, error: res.error }, res.ok ? 200 : 400);
    }
    if (route === "/receipts/reject" && method === "POST") {
      const body = await readJsonBody(request);
      const res = await rejectReceipt(env, null, String(body.id || ""), String(body.reason || ""));
      return adminJson(res.ok ? { ok: true } : { ok: false, error: res.error }, res.ok ? 200 : 400);
    }

    // ---------- tickets ----------
    if (route === "/tickets" && method === "GET") {
      const ticketIdx = await kvGetJson(env, "tickets", []);
      const all = [];
      for (const tid of (Array.isArray(ticketIdx) ? ticketIdx : [])) {
        const t = await kvGetJson(env, "ticket:" + tid, null);
        if (t) all.push(t);
      }
      const pg = paginate(all, url.searchParams.get("page"), url.searchParams.get("per"));
      return adminJson({ ok: true, tickets: pg.items, page: pg.page, per: pg.per, total: pg.total, pages: pg.pages });
    }
    if (route === "/tickets/reply" && method === "POST") {
      const body = await readJsonBody(request);
      const res = await ticketReply(env, null, String(body.id || ""), String(body.text || ""));
      return adminJson(res.ok ? { ok: true, delivered: res.delivered } : { ok: false, error: res.error }, res.ok ? 200 : 400);
    }
    if (route === "/tickets/close" && method === "POST") {
      const body = await readJsonBody(request);
      const res = await ticketClose(env, null, String(body.id || ""));
      return adminJson(res.ok ? { ok: true } : { ok: false, error: res.error }, res.ok ? 200 : 400);
    }

    // ---------- finance ledger ----------
    if (route === "/finance" && method === "GET") {
      const finIdx = await kvGetJson(env, "finance", []);
      const all = [];
      for (const tid of (Array.isArray(finIdx) ? finIdx : [])) {
        const tx = await kvGetJson(env, "tx:" + tid, null);
        if (tx) all.push(tx);
      }
      const pg = paginate(all, url.searchParams.get("page"), url.searchParams.get("per"));
      return adminJson({ ok: true, transactions: pg.items, page: pg.page, per: pg.per, total: pg.total, pages: pg.pages });
    }

    // ---------- wallet ----------
    if (route === "/wallet" && method === "GET") {
      const uid = String(url.searchParams.get("uid") || "").trim();
      if (!uid) return adminJson({ ok: false, error: "uid الزامی است" }, 400);
      const w = await walletGet(env, uid);
      return adminJson({ ok: true, wallet: w });
    }
    if ((route === "/wallet/credit" || route === "/wallet/debit") && method === "POST") {
      const body = await readJsonBody(request);
      const uid = String(body.uid || "").trim();
      const coins = Math.abs(Number(body.coins) || 0);
      if (!uid || coins <= 0) return adminJson({ ok: false, error: "uid و تعداد سکه الزامی است" }, 400);
      const w = await walletGet(env, uid);
      const delta = route === "/wallet/credit" ? coins : -coins;
      if (route === "/wallet/debit" && w.coins < coins) {
        return adminJson({ ok: false, error: "موجودی کاربر کافی نیست (" + w.coins + " سکه)" }, 400);
      }
      const txRes = await applyTx(env, {
        transactionId: "ADM:" + Date.now().toString(36) + ":" + Math.random().toString(36).slice(2, 7),
        type: route === "/wallet/credit" ? "admin_credit" : "admin_debit",
        uid: uid,
        coins: delta,
        note: String(body.note || "تنظیم دستی توسط مدیر")
      });
      if (!txRes.ok) return adminJson({ ok: false, error: txRes.error }, 500);
      const after = await walletGet(env, uid);
      return adminJson({ ok: true, balance: after.coins, tx: txRes.tx });
    }

    // ---------- store: orders + products ----------
    if (route === "/orders" && method === "GET") {
      const orders = await kvGetJson(env, "store_orders", []);
      const pg = paginate(Array.isArray(orders) ? orders : [], url.searchParams.get("page"), url.searchParams.get("per"));
      return adminJson({ ok: true, orders: pg.items, page: pg.page, per: pg.per, total: pg.total, pages: pg.pages });
    }
    if (route === "/orders/status" && method === "POST") {
      const body = await readJsonBody(request);
      const id = String(body.id || "");
      const status = String(body.status || "");
      const allowed = ["awaiting_payment", "receipt_pending", "paid", "shipped", "cancelled"];
      if (allowed.indexOf(status) === -1) return adminJson({ ok: false, error: "وضعیت نامعتبر" }, 400);
      const orders = await kvGetJson(env, "store_orders", []);
      const arr = Array.isArray(orders) ? orders : [];
      const target = arr.find(function (o) { return o && o.id === id; });
      if (!target) return adminJson({ ok: false, error: "سفارش یافت نشد" }, 404);
      target.status = status;
      target.updated_at = new Date().toISOString();
      await kvPutJson(env, "store_orders", arr);
      await sendToUserByUid(env, null, target.userId || target.uid || "", "🔔 وضعیت سفارش " + target.id + " به «" + status + "» تغییر کرد.");
      return adminJson({ ok: true });
    }
    if (route === "/products" && method === "GET") {
      const products = await kvGetJson(env, "store_products", []);
      return adminJson({ ok: true, products: Array.isArray(products) ? products : [] });
    }
    if (route === "/products" && method === "POST") {
      const body = await readJsonBody(request);
      const name = String(body.name || "").trim();
      const price = Number(body.price) || 0;
      if (!name || price <= 0) return adminJson({ ok: false, error: "نام و قیمت معتبر الزامی است" }, 400);
      const products = await kvGetJson(env, "store_products", []);
      const arr = Array.isArray(products) ? products : [];
      const prod = { id: "p" + Date.now().toString().slice(-6), name: name, price: price, desc: String(body.desc || ""), coins: Number(body.coins) || 0 };
      arr.push(prod);
      await kvPutJson(env, "store_products", arr);
      return adminJson({ ok: true, product: prod });
    }
    if (route.indexOf("/products/") === 0 && method === "DELETE") {
      const pid = route.replace("/products/", "");
      const products = await kvGetJson(env, "store_products", []);
      const arr = (Array.isArray(products) ? products : []).filter(function (p) { return p && p.id !== pid; });
      await kvPutJson(env, "store_products", arr);
      return adminJson({ ok: true, removed: pid });
    }

    return adminJson({ ok: false, error: "مسیر یافت نشد: " + route }, 404);
  } catch (err) {
    return adminJson({ ok: false, error: (err && err.message) || String(err) }, 500);
  }
}

function buildAdminPanelHtml() {
  return "<!DOCTYPE html><html lang=\"fa\" dir=\"rtl\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>پنل مدیریت مارگو</title><style>" +
    "*{box-sizing:border-box}body{margin:0;background:#0d1117;color:#e6edf3;font-family:Tahoma,Vazirmatn,sans-serif;font-size:14px}" +
    "header{background:#161b22;padding:14px 20px;border-bottom:1px solid #30363d;display:flex;align-items:center;gap:10px;flex-wrap:wrap}" +
    "header h1{font-size:17px;margin:0;color:#58a6ff}" +
    ".pill{background:#21262d;border:1px solid #30363d;border-radius:20px;padding:3px 12px;font-size:12px}" +
    "nav{display:flex;gap:6px;padding:10px 20px;background:#0d1117;overflow-x:auto;border-bottom:1px solid #30363d}" +
    "nav button{background:#21262d;color:#e6edf3;border:1px solid #30363d;border-radius:8px;padding:8px 16px;cursor:pointer;font-family:inherit;font-size:13px;white-space:nowrap}" +
    "nav button.active{background:#1f6feb;border-color:#1f6feb;color:#fff}" +
    "main{padding:18px 20px;max-width:1100px;margin:0 auto}" +
    ".cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;margin-bottom:16px}" +
    ".card{background:#161b22;border:1px solid #30363d;border-radius:10px;padding:14px;text-align:center}" +
    ".card b{display:block;font-size:22px;color:#58a6ff;margin-top:4px}" +
    "table{width:100%;border-collapse:collapse;background:#161b22;border-radius:10px;overflow:hidden}" +
    "th,td{padding:9px 10px;border-bottom:1px solid #21262d;text-align:right;font-size:13px;vertical-align:top}" +
    "th{background:#21262d;color:#8b949e;font-weight:600}" +
    "button.act{background:#238636;color:#fff;border:0;border-radius:6px;padding:6px 12px;cursor:pointer;font-family:inherit;font-size:12px;margin:2px}" +
    "button.danger{background:#da3633}button.warn{background:#9e6a03}button.neutral{background:#30363d}" +
    "input,textarea{background:#0d1117;color:#e6edf3;border:1px solid #30363d;border-radius:8px;padding:8px 10px;font-family:inherit;font-size:13px}" +
    ".row{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:10px 0}" +
    ".status{padding:2px 10px;border-radius:10px;font-size:11px;background:#21262d;display:inline-block}" +
    ".st-pending{background:#9e6a03;color:#fff}.st-approved,.st-paid,.st-open{background:#238636;color:#fff}" +
    ".st-rejected,.st-closed,.st-cancelled{background:#da3633;color:#fff}.st-answered,.st-shipped{background:#1f6feb;color:#fff}" +
    ".msg{padding:10px 14px;border-radius:8px;margin:8px 0;display:none}" +
    ".msg.ok{display:block;background:#0f2e1c;border:1px solid #238636}.msg.err{display:block;background:#3d1417;border:1px solid #da3633}" +
    ".muted{color:#8b949e;font-size:12px}.tl{direction:ltr;text-align:left;font-family:monospace;font-size:12px}" +
    "</style></head><body><header><h1>⚙️ پنل مدیریت مارگو</h1><span class=\"pill\" id=\"botName\">...</span><span class=\"pill\" id=\"kvState\">...</span><span class=\"pill\" id=\"rtState\">Runtime 6</span></header>" +
    "<nav id=\"tabs\"></nav><main id=\"view\"></main>" +
    "<div id=\"msg\" class=\"msg\"></div>" +
    "<script>" +
    "var KEY=(new URLSearchParams(location.search)).get('key')||localStorage.getItem('margo_admin_key')||'';" +
    "if(KEY){localStorage.setItem('margo_admin_key',KEY);}" +
    "function api(path,opts){opts=opts||{};opts.headers=Object.assign({'x-admin-key':KEY},opts.headers||{});if(opts.body&&!opts.headers['Content-Type']){opts.headers['Content-Type']='application/json';}return fetch('/admin/api'+path,opts).then(function(r){return r.json().then(function(j){if(j&&!j.ok&&r.status===403){location.href='/admin';}return j;});});}" +
    "function msg(t,ok){var el=document.getElementById('msg');el.textContent=t;el.className='msg '+(ok?'ok':'err');setTimeout(function(){el.className='msg';},6000);}" +
    "function esc(s){return String(s==null?'':s).replace(/[&<>\"]/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','\"':'&quot;'}[c];});}" +
    "function stBadge(s){return '<span class=\"status st-'+esc(s)+'\">'+esc(s)+'</span>';}" +
    "function btn(act,label,extra,cls){return '<button class=\"act '+(cls||'')+'\" data-act=\"'+act+'\" '+extra+'>'+label+'</button>';}" +
    "var TABS=['stats','users','receipts','tickets','finance','store','messaging'];" +
    "var TABL={stats:'داشبورد',users:'کاربران',receipts:'رسیدها',tickets:'تیکت‌ها',finance:'دفتر مالی',store:'فروشگاه',messaging:'پیام‌ها'};" +
    "var cur='stats';var usersPage=1,receiptsPage=1,ticketsPage=1,financePage=1,bcOffset=0;" +
    "document.getElementById('tabs').innerHTML=TABS.map(function(t){return '<button id=\"tab-'+t+'\" data-act=\"show\" data-tab=\"'+t+'\">'+TABL[t]+'</button>';}).join('');" +
    "function show(t){cur=t;TABS.forEach(function(x){document.getElementById('tab-'+x).className=(x===t?'active':'');});render();}" +
    "function pagerHtml(d,fn){var h='';if(d.page>1){h+=btn('page','قبلی','data-fn=\"'+fn+'\" data-page=\"'+(d.page-1)+'\"','neutral');}if(d.page<d.pages){h+=btn('page','بعدی','data-fn=\"'+fn+'\" data-page=\"'+(d.page+1)+'\"','neutral');}return h+'<span class=\"muted\"> صفحه '+d.page+' از '+d.pages+' (کل '+d.total+')</span>';}" +
    "function render(){if(cur==='stats')renderStats();else if(cur==='users')renderUsers(usersPage);else if(cur==='receipts')renderReceipts(receiptsPage);else if(cur==='tickets')renderTickets(ticketsPage);else if(cur==='finance')renderFinance(financePage);else if(cur==='store')renderStore();else if(cur==='messaging')renderMessaging();}" +
    "function renderStats(){api('/stats').then(function(d){document.getElementById('botName').textContent=d.bot||'';document.getElementById('kvState').textContent=d.kv_connected?'KV متصل':'KV قطع';" +
    "document.getElementById('view').innerHTML='<div class=\"cards\">'+card('کاربران',d.users)+card('بن‌شده',d.banned)+card('رسید در انتظار',d.receipts_pending)+card('تیکت باز',d.tickets_open)+card('سفارش‌ها',d.orders)+card('محصولات',d.products)+card('تراکنش‌ها',d.transactions)+card('درآمد (تومان)',d.revenue)+'</div><p class=\"muted\">تایید رسیدها همیشه دستی است؛ هیچ تراکنشی به‌صورت خودکار تایید نمی‌شود.</p>';});}" +
    "function card(l,v){return '<div class=\"card\">'+l+'<b>'+esc(v)+'</b></div>';}" +
    "function renderUsers(p){usersPage=p;var q=document.getElementById('uq')?document.getElementById('uq').value:'';api('/users?query='+encodeURIComponent(q)+'&page='+p+'&per=20').then(function(d){var rows=d.users.map(function(u){var ops=u.banned?btn('unban','رفع بن','data-uid=\"'+esc(u.uid)+'\"','warn'):btn('ban','بن','data-uid=\"'+esc(u.uid)+'\"','danger');" +
    "ops+=' '+btn('dm','پیام','data-uid=\"'+esc(u.uid)+'\"')+' '+btn('wallet','کیف پول','data-uid=\"'+esc(u.uid)+'\"','neutral');" +
    "return '<tr><td class=\"tl\">'+esc(u.uid)+'</td><td>'+esc(u.first_name)+' '+(u.username?'@'+esc(u.username):'')+'</td><td class=\"tl\">'+esc(u.chat_id)+'</td><td>'+stBadge(u.banned?'banned':'active')+'</td><td class=\"tl\">'+(u.coins||0)+' سکه</td><td>'+ops+'</td></tr>';}).join('');" +
    "document.getElementById('view').innerHTML='<div class=\"row\"><input id=\"uq\" placeholder=\"جستجوی کاربر...\" value=\"'+esc(q)+'\"><button class=\"act\" data-act=\"usearch\">جستجو</button></div><table><tr><th>شناسه</th><th>نام</th><th>چت</th><th>وضعیت</th><th>سکه</th><th>عملیات</th></tr>'+(rows||'<tr><td colspan=\"6\" class=\"muted\">کاربری ثبت نشده است.</td></tr>')+'</table><div class=\"row\" id=\"upag\">'+pagerHtml(d,'renderUsers')+'</div>';});}" +
    "function renderReceipts(p){receiptsPage=p;api('/receipts?page='+p+'&per=20').then(function(d){var rows=d.receipts.map(function(r){var ops=r.status==='pending'?(btn('appr','تایید ✅','data-id=\"'+esc(r.id)+'\"')+' '+btn('rej','رد ❌','data-id=\"'+esc(r.id)+'\"','danger')):'—';" +
    "return '<tr><td class=\"tl\">'+esc(r.id)+'</td><td class=\"tl\">'+esc(r.uid)+'</td><td>'+esc(r.purpose)+(r.amount?'<br>'+r.amount+' ت':'')+(r.coins?'<br>'+r.coins+' سکه':'')+'</td><td>'+(r.orderId?esc(r.orderId):'—')+'</td><td>'+stBadge(r.status)+'</td><td class=\"tl\">'+esc((r.text||'').slice(0,60))+(r.fileId?'<br>📎 فایل ضمیمه':'')+'</td><td>'+ops+'</td></tr>';}).join('');" +
    "document.getElementById('view').innerHTML='<table><tr><th>کد</th><th>کاربر</th><th>مبلغ</th><th>سفارش</th><th>وضعیت</th><th>محتوا</th><th>عملیات</th></tr>'+(rows||'<tr><td colspan=\"7\" class=\"muted\">رسیدی نیست.</td></tr>')+'</table><div class=\"row\" id=\"rpag\">'+pagerHtml(d,'renderReceipts')+'</div>';});}" +
    "function renderTickets(p){ticketsPage=p;api('/tickets?page='+p+'&per=20').then(function(d){var rows=d.tickets.map(function(t){var ops=t.status!=='closed'?(btn('treply','پاسخ','data-id=\"'+esc(t.id)+'\"')+' '+btn('tclose','بستن','data-id=\"'+esc(t.id)+'\"','warn')):'—';" +
    "return '<tr><td class=\"tl\">'+esc(t.id)+'</td><td class=\"tl\">'+esc(t.uid)+'</td><td>'+esc(t.text)+'</td><td>'+stBadge(t.status)+'</td><td>'+ops+'</td></tr>';}).join('');" +
    "document.getElementById('view').innerHTML='<table><tr><th>شماره</th><th>کاربر</th><th>متن</th><th>وضعیت</th><th>عملیات</th></tr>'+(rows||'<tr><td colspan=\"5\" class=\"muted\">تیکتی نیست.</td></tr>')+'</table><div class=\"row\" id=\"tpag\">'+pagerHtml(d,'renderTickets')+'</div>';});}" +
    "function renderFinance(p){financePage=p;api('/finance?page='+p+'&per=25').then(function(d){var rows=d.transactions.map(function(t){return '<tr><td class=\"tl\">'+esc(t.transaction_id)+'</td><td>'+esc(t.type)+'</td><td class=\"tl\">'+esc(t.uid)+'</td><td>'+(t.amount?t.amount+' ت':'')+'</td><td>'+(t.coins?t.coins+' سکه':'')+'</td><td class=\"tl\">'+(t.order_id||'')+'</td><td class=\"tl\">'+esc(t.receipt_id||'')+'</td><td>'+stBadge(t.status)+'</td><td class=\"muted\">'+esc(t.created_at)+'</td></tr>';}).join('');" +
    "document.getElementById('view').innerHTML='<table><tr><th>شناسه تراکنش</th><th>نوع</th><th>کاربر</th><th>مبلغ</th><th>سکه</th><th>سفارش</th><th>رسید</th><th>وضعیت</th><th>زمان</th></tr>'+(rows||'<tr><td colspan=\"9\" class=\"muted\">تراکنشی ثبت نشده است.</td></tr>')+'</table><div class=\"row\" id=\"fpag\">'+pagerHtml(d,'renderFinance')+'</div>';});}" +
    "function renderStore(){api('/products').then(function(pd){api('/orders?per=15').then(function(d){var prows=pd.products.map(function(p){return '<tr><td class=\"tl\">'+esc(p.id)+'</td><td>'+esc(p.name)+'</td><td>'+p.price+' ت</td><td>'+esc(p.desc||'')+'</td><td>'+btn('delprod','حذف','data-id=\"'+esc(p.id)+'\"','danger')+'</td></tr>';}).join('');" +
    "var orows=d.orders.map(function(o){var ops='';if(o.status==='paid'){ops+=btn('ost','ارسال شد','data-id=\"'+esc(o.id)+'\" data-st=\"shipped\"');}if(o.status!=='shipped'&&o.status!=='cancelled'){ops+=btn('ost','لغو','data-id=\"'+esc(o.id)+'\" data-st=\"cancelled\"','danger');}if(!ops){ops='—';}" +
    "return '<tr><td class=\"tl\">'+esc(o.id)+'</td><td class=\"tl\">'+esc(o.userId||'')+'</td><td>'+(o.total||0)+' ت</td><td>'+stBadge(o.status)+'</td><td>'+ops+'</td></tr>';}).join('');" +
    "document.getElementById('view').innerHTML='<h3>محصولات</h3><div class=\"row\"><input id=\"pn\" placeholder=\"نام محصول\"><input id=\"pp\" placeholder=\"قیمت (تومان)\" style=\"width:130px\"><input id=\"pdesc\" placeholder=\"توضیح\"><button class=\"act\" data-act=\"addprod\">افزودن</button></div><table><tr><th>کد</th><th>نام</th><th>قیمت</th><th>توضیح</th><th></th></tr>'+(prows||'<tr><td colspan=\"5\" class=\"muted\">محصولی نیست؛ فروشگاه خالی است.</td></tr>')+'</table><h3>سفارش‌ها</h3><table><tr><th>کد</th><th>کاربر</th><th>مبلغ</th><th>وضعیت</th><th>عملیات</th></tr>'+(orows||'<tr><td colspan=\"5\" class=\"muted\">سفارشی نیست.</td></tr>')+'</table>';});});}" +
    "function renderMessaging(){document.getElementById('view').innerHTML='<h3>پیام به یک کاربر</h3><div class=\"row\"><input id=\"muid\" placeholder=\"شناسه کاربر مثل telegram:123\" style=\"min-width:260px\"><input id=\"mtext\" placeholder=\"متن پیام\" style=\"min-width:300px\"><button class=\"act\" data-act=\"senddm\">ارسال</button></div><h3>پیام همگانی</h3><div class=\"row\"><textarea id=\"btext\" rows=\"3\" style=\"min-width:400px\">سلام! خبر جدید داریم...</textarea><button class=\"act warn\" data-act=\"sendbc\">ارسال همگانی (هر بار ۲۰۰ نفر)</button></div><p class=\"muted\">برای کاربران بیشتر، دکمه را چند بار بزنید؛ هر فراخوان ۲۰۰ نفر بعدی را ارسال می‌کند.</p>';}" +
    "document.addEventListener('click',function(ev){var el=ev.target.closest('[data-act]')||ev.target.closest('[data-id]')||null;if(!el)return;var act=el.getAttribute('data-act');var uid=el.getAttribute('data-uid');var id=el.getAttribute('data-id');" +
    "if(act==='show'){show(el.getAttribute('data-tab'));}" +
    "else if(act==='page'){var fn=el.getAttribute('data-fn');var pg=Number(el.getAttribute('data-page'))||1;if(fn==='renderUsers')renderUsers(pg);else if(fn==='renderReceipts')renderReceipts(pg);else if(fn==='renderTickets')renderTickets(pg);else if(fn==='renderFinance')renderFinance(pg);}" +
    "else if(act==='usearch'){renderUsers(1);}" +
    "else if(act==='ban'){if(confirm('بن کردن '+uid+'؟')){api('/users/ban',{method:'POST',body:JSON.stringify({uid:uid,banned:true})}).then(function(d){msg(d.ok?'کاربر بن شد':'خطا: '+(d.error||''),d.ok);renderUsers(usersPage);});}}" +
    "else if(act==='unban'){api('/users/ban',{method:'POST',body:JSON.stringify({uid:uid,banned:false})}).then(function(d){msg(d.ok?'بن برداشته شد':'خطا: '+(d.error||''),d.ok);renderUsers(usersPage);});}" +
    "else if(act==='dm'){var t=prompt('متن پیام به '+uid+':');if(!t)return;api('/users/message',{method:'POST',body:JSON.stringify({uid:uid,text:t})}).then(function(d){msg(d.ok?'پیام ارسال شد':'خطا: '+(d.error||''),d.ok);});}" +
    "else if(act==='wallet'){api('/wallet?uid='+encodeURIComponent(uid)).then(function(d){var c=prompt('موجودی فعلی: '+(d.wallet?d.wallet.coins:0)+' سکه - تعداد سکه برای اعمال (+ اعتبار / - برداشت):','+10');if(!c)return;var n=parseInt(c,10);if(!n)return;api(n>0?'/wallet/credit':'/wallet/debit',{method:'POST',body:JSON.stringify({uid:uid,coins:Math.abs(n),note:'تنظیم از پنل'})}).then(function(r){msg(r.ok?('موجودی جدید: '+r.balance+' سکه'):'خطا: '+(r.error||''),r.ok);render();});});}" +
    "else if(act==='appr'){if(confirm('تایید دستی رسید '+id+'؟ سکه/سفارش فقط یک‌بار اعمال می‌شود.')){api('/receipts/approve',{method:'POST',body:JSON.stringify({id:id})}).then(function(d){msg(d.ok?(d.idempotent?'این رسید قبلاً پردازش شده بود':'رسید تایید و در دفتر مالی ثبت شد'):'خطا: '+(d.error||''),d.ok);render();});}}" +
    "else if(act==='rej'){var rs=prompt('دلیل رد رسید '+id+':','رسید نامعتبر است');if(rs===null)return;api('/receipts/reject',{method:'POST',body:JSON.stringify({id:id,reason:rs})}).then(function(d){msg(d.ok?'رسید رد شد':'خطا: '+(d.error||''),d.ok);render();});}" +
    "else if(act==='treply'){var rt=prompt('پاسخ به '+id+':');if(!rt)return;api('/tickets/reply',{method:'POST',body:JSON.stringify({id:id,text:rt})}).then(function(d){msg(d.ok?(d.delivered?'پاسخ به کاربر تحویل شد':'پاسخ ثبت شد اما تحویل ناموفق بود'):'خطا: '+(d.error||''),d.ok);render();});}" +
    "else if(act==='tclose'){if(confirm('بستن '+id+'؟')){api('/tickets/close',{method:'POST',body:JSON.stringify({id:id})}).then(function(d){msg(d.ok?'تیکت بسته شد':'خطا: '+(d.error||''),d.ok);render();});}}" +
    "else if(act==='addprod'){var n=document.getElementById('pn').value,pp=document.getElementById('pp').value,e=document.getElementById('pdesc').value;if(!n||!pp){msg('نام و قیمت لازم است',false);return;}api('/products',{method:'POST',body:JSON.stringify({name:n,price:Number(pp),desc:e})}).then(function(d){msg(d.ok?'محصول اضافه شد':'خطا: '+(d.error||''),d.ok);renderStore();});}" +
    "else if(act==='delprod'){if(confirm('حذف '+id+'؟')){api('/products/'+id,{method:'DELETE'}).then(function(d){msg(d.ok?'حذف شد':'خطا',d.ok);renderStore();});}}" +
    "else if(act==='ost'){api('/orders/status',{method:'POST',body:JSON.stringify({id:id,status:el.getAttribute('data-st')})}).then(function(d){msg(d.ok?'وضعیت سفارش تغییر کرد':'خطا: '+(d.error||''),d.ok);renderStore();});}" +
    "else if(act==='senddm'){var u=document.getElementById('muid').value,mt=document.getElementById('mtext').value;if(!u||!mt){msg('شناسه و متن لازم است',false);return;}api('/users/message',{method:'POST',body:JSON.stringify({uid:u,text:mt})}).then(function(d){msg(d.ok?'ارسال شد':'خطا: '+(d.error||''),d.ok);});}" +
    "else if(act==='sendbc'){var bt=document.getElementById('btext').value;if(!bt){msg('متن لازم است',false);return;}api('/broadcast',{method:'POST',body:JSON.stringify({text:bt,offset:bcOffset})}).then(function(d){if(d.ok){bcOffset=d.next_offset||0;msg('ارسال شد: '+d.sent+' | ناموفق: '+d.failed+(d.done?' | همه کاربران پیام را دریافت کردند':' | ادامه با زدن مجدد دکمه ('+(d.total-d.next_offset)+' نفر باقی مانده)'),true);}});}" +
    "});" +
    "show('stats');" +
    "</script></body></html>";
}

export default {
  async fetch(request, env, ctx) {
    try {
      const url = new URL(request.url);

      // ---- Professional 2026: web admin panel + API ----
      if (url.pathname.indexOf("/admin/api") === 0) {
        return handleAdminApi(request, url, env);
      }
      if (url.pathname === "/admin" || url.pathname.indexOf("/admin/") === 0) {
        if (request.method === "OPTIONS") {
          return new Response(null, {
            headers: {
              "Access-Control-Allow-Origin": "*",
              "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS",
              "Access-Control-Allow-Headers": "Content-Type,x-admin-key"
            }
          });
        }
        if (checkPanelAuth(request, url, env) !== true) {
          return new Response("<!DOCTYPE html><html lang=\"fa\" dir=\"rtl\"><body style=\"background:#0d1117;color:#e6edf3;font-family:Tahoma;text-align:center;padding-top:80px\"><h2>⛔ دسترسی نامعتبر</h2><p>توکن پنل را با پارامتر ?key= وارد کنید.</p></body></html>", { headers: { "Content-Type": "text/html; charset=utf-8" } });
        }
        return new Response(buildAdminPanelHtml(), { headers: { "Content-Type": "text/html; charset=utf-8" } });
      }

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
