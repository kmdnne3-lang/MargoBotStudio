package com.example.data.templates

import com.example.domain.model.BotCategory
import com.example.domain.model.BotConfigField
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotTemplate

object BotTemplateCatalog {

    val allTemplates: List<BotTemplate> = listOf(
        BotTemplate(
            id = "ai_assistant",
            titleFa = "ربات هوش مصنوعی متصل به توکن + اشتراک VIP",
            subtitleFa = "پاسخ‌گویی هوشمند با حافظه، سهمیه رایگان و فروش اشتراک",
            descriptionFa = "تشخیص خودکار کلید Gemini / OpenAI یا Workers AI کلادفلر، همراه با سیستم اشتراک VIP، سهمیه رایگان، دریافت رسید و تایید ادمین.",
            category = BotCategory.AI,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("تشخیص خودکار Gemini / OpenAI / Workers AI", "فروش اشتراک و اعتبار پیام", "دریافت رسید پرداخت و تایید ادمین", "حافظه مکالمه در KV"),
            configFields = listOf(
                BotConfigField("AI_PROVIDER", "سرویس هوش مصنوعی (auto / cf / gemini / openai)", "auto", defaultValue = "auto"),
                BotConfigField("AI_MODEL", "نام مدل هوش مصنوعی", "@cf/meta/llama-3.1-8b-instruct", defaultValue = "@cf/meta/llama-3.1-8b-instruct"),
                BotConfigField("FREE_QUOTA", "تعداد پیام رایگان هر کاربر", "10", defaultValue = "10"),
                BotConfigField("PAYMENT_CARD_INFO", "شماره کارت / اطلاعات پرداخت اشتراک VIP", "شماره کارت جهت خرید اشتراک پس از انتخاب بسته نمایش داده می‌شود.", defaultValue = "شماره کارت جهت خرید اشتراک پس از انتخاب بسته نمایش داده می‌شود.", isMultiline = true),
                BotConfigField("SYSTEM_PROMPT", "دستور شخصیت ربات (System Prompt)", "تو یک دستیار هوشمند فارسی‌زبان، دقیق و مودب هستی.", defaultValue = "تو یک دستیار هوشمند فارسی‌زبان، دقیق و مودب هستی.", isMultiline = true)
            ),
            usesAiBinding = true,
            isPopular = true
        ),
        BotTemplate(
            id = "anon_chat",
            titleFa = "ربات چت ناشناس حرفه‌ای",
            subtitleFa = "صف انتظار، اتصال تصادفی و گفتگو",
            descriptionFa = "کاربران را در صف KV به صورت ناشناس به هم متصل می‌کند؛ همراه با دکمه نفر بعدی، قطع مکالمه، پروفایل و گزارش تخلف.",
            category = BotCategory.SOCIAL,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("صف اتصال لحظه‌ای در KV", "ارسال ناشناس پیام و فایل", "قطع گفتگو و نفر بعدی", "پروفایل کاربر و آمار"),
            configFields = listOf(
                BotConfigField("WELCOME_TEXT", "پیام خوش‌آمدگویی چت ناشناس", "به ربات چت ناشناس خوش آمدی! برای شروع روی دکمه جستجو بزن.", defaultValue = "به ربات چت ناشناس خوش آمدی! برای شروع روی دکمه جستجو بزن.", isMultiline = true)
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "group_guard",
            titleFa = "ضد تبلیغات و مدیریت گروه",
            subtitleFa = "حذف لینک، ضدفحش، ضداسپم و پنل دکمه‌ای",
            descriptionFa = "حذف فوری لینک‌ها و آیدی‌ها، محدودیت اسپم (Anti-Flood)، سیستم اخطار سه‌مرحله‌ای با بن خودکار و پنل قفل دکمه‌ای برای ادمین گروه.",
            category = BotCategory.MODERATION,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("حذف خودکار لینک و آیدی", "ضد رگبار پیام (Anti-Flood)", "سیستم ۳ اخطار و اخراج", "پنل دکمه‌ای قفل و آمار"),
            configFields = listOf(
                BotConfigField("BAD_WORDS", "کلمات ممنوعه (با کاما جدا کنید)", "تبلیغ,فحش,قمار", defaultValue = "تبلیغ,قمار"),
                BotConfigField("WELCOME_GROUP", "متن خوش‌آمد عضو جدید گروه", "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست.", defaultValue = "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست.")
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "store_panel",
            titleFa = "ربات فروشگاهی با دریافت رسید و پنل مدیریت",
            subtitleFa = "کاتالوگ محصول، سبد خرید، رسید واریز و تایید سفارش",
            descriptionFa = "فروشگاه کامل در تلگرام و روبیکا با سبد خرید، ثبت سفارش، ارسال عکس/متن رسید پرداخت توسط مشتری و تایید سفارش در پنل مدیریت.",
            category = BotCategory.COMMERCE,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("ارسال رسید پرداخت توسط مشتری", "تایید/رد رسید در پنل اپ", "سبد خرید و ثبت نهایی", "افزودن و حذف محصول در KV"),
            configFields = listOf(
                BotConfigField("SHOP_NAME", "نام فروشگاه", "فروشگاه مارگو", defaultValue = "فروشگاه مارگو"),
                BotConfigField("PAYMENT_INFO", "اطلاعات پرداخت یا شماره کارت", "شماره کارت جهت واریز پس از ثبت سفارش ارسال می‌شود.", defaultValue = "شماره کارت جهت واریز پس از ثبت سفارش ارسال می‌شود.", isMultiline = true)
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "support_ticket",
            titleFa = "ربات پشتیبانی و تیکتینگ",
            subtitleFa = "ثبت تیکت کاربران و پاسخ مستقیم ادمین",
            descriptionFa = "پیام‌های کاربران با کد تیکت در KV ثبت و به ادمین فوروارد می‌شود. ادمین با دستور /reply مستقیماً به کاربر پاسخ می‌دهد.",
            category = BotCategory.COMMERCE,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("تخصیص کد رهگیری تیکت", "پاسخ مستقیم ادمین به کاربر", "لیست تیکت‌های باز", "ذخیره کامل در KV"),
            configFields = listOf(
                BotConfigField("SUPPORT_HEADER", "عنوان بخش پشتیبانی", "پشتیبانی ۲۴ ساعته — پیام خود را ارسال کنید تا تیکت ثبت شود.", defaultValue = "پشتیبانی ۲۴ ساعته — پیام خود را ارسال کنید تا تیکت ثبت شود.")
            )
        ),
        BotTemplate(
            id = "currency_crypto",
            titleFa = "ربات نمایش نرخ دلار، طلا و رمزارز",
            subtitleFa = "قیمت لحظه‌ای، اتصال API اختصاصی و مبدل ارز",
            descriptionFa = "دریافت زنده نرخ دلار، یورو، درهم، بیت‌کوین، اتریوم، تون‌کوین و طلا به همراه پشتیبانی واقعی از JSON API دلخواه کاربر و مبدل (/calc).",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("پشتیبانی واقعی از API اختصاصی", "نرخ لحظه‌ای ارز و رمزارز", "ماشین‌حساب تبدیل ارز", "دکمه بروزرسانی آنی"),
            configFields = listOf(
                BotConfigField("TOMAN_USD_FALLBACK", "نرخ مرجع دلار به تومان (اختیاری)", "70000", defaultValue = "70000"),
                BotConfigField("CUSTOM_RATE_API", "آدرس JSON نرخ دلخواه (اختیاری)", "", defaultValue = "")
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "file_uploader",
            titleFa = "ربات آپلودر و ساخت لینک دانلود",
            subtitleFa = "ساخت لینک مستقیم HTTPS و کد دانلود برای هر فایل",
            descriptionFa = "کاربر یا ادمین فایل، عکس، ویدیو یا سند را می‌فرستد و بلافاصله لینک مستقیم دانلود ورکر + کد دریافت فایل تحویل می‌گیرد.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("لینک دانلود مستقیم HTTPS", "پشتیبانی از عکس، ویدیو، موزیک و سند", "شمارنده دانلود در KV", "مدیریت فایل‌ها در پنل اپ"),
            configFields = listOf(
                BotConfigField("BOT_USERNAME_FOR_LINK", "آیدی ربات بدون @ (برای لینک تلگرام)", "my_uploader_bot", defaultValue = ""),
                BotConfigField("PUBLIC_UPLOAD", "اجازه آپلود به همه کاربران (true / false)", "true", defaultValue = "true")
            )
        ),
        BotTemplate(
            id = "temp_mail",
            titleFa = "ربات ساخت ایمیل موقت واقعی",
            subtitleFa = "ساخت آدرس ایمیل و دریافت صندوق ورودی",
            descriptionFa = "متصل به سرویس واقعی Mail.tm و Mail.gw؛ کاربران با یک کلیک ایمیل موقت واقعی می‌سازند و ایمیل‌های دریافتی را داخل ربات می‌خوانند.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("ایمیل واقعی با Mail.tm و Mail.gw", "مشاهده صندوق ورودی و متن ایمیل", "ساخت ایمیل جدید با یک کلیک", "ذخیره سشن کاربر در KV"),
            configFields = emptyList()
        ),
        BotTemplate(
            id = "music_finder",
            titleFa = "ربات پیدا کردن آهنگ و پیش‌نمایش",
            subtitleFa = "جستجوی فارسی و انگلیسی نام آهنگ و خواننده",
            descriptionFa = "جستجوی همزمان در Deezer و iTunes برای یافتن آهنگ‌ها، کاور، آلبوم و فایل پیش‌نمایش صوتی با دکمه پخش فوری.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("جستجوی همزمان Deezer و iTunes", "پشتیبانی بهتر از آهنگ‌های فارسی", "ارسال صوت پیش‌نمایش و لینک", "دکمه انتخاب ترک"),
            configFields = emptyList()
        ),
        BotTemplate(
            id = "media_info",
            titleFa = "ربات دانلود یوتیوب و اطلاعات رسانه",
            subtitleFa = "استخراج لینک دانلود ویدیو MP4، صوت و کاور",
            descriptionFa = "لینک یوتیوب، ویمیو، ساندکلود یا وب را دریافت کرده و لینک دانلود مستقیم ویدیو MP4، فایل صوتی، کاور و عنوان را استخراج می‌کند.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("استخراج لینک دانلود MP4 یوتیوب", "استخراج لینک صوت و تصویر کاور", "اتصال به سرور پردازش شخصی", "دکمه ارسال ویدیو/صوت"),
            configFields = listOf(
                BotConfigField("CUSTOM_MEDIA_API", "آدرس API پردازش لینک اختصاصی (اختیاری)", "https://...", defaultValue = "")
            )
        ),
        BotTemplate(
            id = "channel_broadcaster",
            titleFa = "ربات پاسخ‌گوی خودکار و مدیر کانال",
            subtitleFa = "پاسخ هوشمند کلیدواژه و ارسال همگانی",
            descriptionFa = "تعریف پاسخ‌های خودکار برای کلمات کلیدی (/addrule)، ارسال همگانی پیام برای تمام کاربران ربات (/broadcast) و آمار بازدید.",
            category = BotCategory.MODERATION,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("ثبت قانون کلیدواژه -> پاسخ خودکار", "ارسال همگانی (Broadcast) ادمین", "ثبت خودکار کاربران در KV", "مناسب مدیریت کانال و کسب‌وکار"),
            configFields = listOf(
                BotConfigField("TARGET_CHANNEL_ID", "آیدی کانال مقصد برای ارسال پست (اختیاری)", "@mychannel یا c0...", defaultValue = "")
            )
        ),
        BotTemplate(
            id = "entertainment_quiz",
            titleFa = "ربات سرگرمی، فال حافظ و مسابقه",
            subtitleFa = "فال حافظ واقعی، مسابقه ۴ گزینه‌ای و امتیاز",
            descriptionFa = "مجموعه‌ای از فال حافظ با تفسیر، کوییز اطلاعات عمومی با دکمه‌های شیشه‌ای، جدول برترین‌ها در KV و جملات انگیزشی.",
            category = BotCategory.SOCIAL,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("فال حافظ با غزل و تعبیر", "مسابقه ۴ گزینه‌ای با امتیاز KV", "جدول امتیازات برتر (/top)", "بازی جرات و حقیقت"),
            configFields = emptyList()
        ),
        BotTemplate(
            id = "force_join_referral",
            titleFa = "ربات زیرمجموعه‌گیری و جوین اجباری",
            subtitleFa = "بررسی عضویت کانال و لینک دعوت اختصاصی",
            descriptionFa = "ساخت لینک دعوت اختصاصی برای هر کاربر، شمارش زیرمجموعه‌ها در KV، بررسی عضویت در کانال تلگرام و نمایش رتبه کاربران.",
            category = BotCategory.COMMERCE,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("لینک دعوت اختصاصی هر کاربر", "بررسی عضویت کانال در تلگرام", "شمارش امتیاز دعوت و جدول رده‌بندی", "پنل آمار برای ادمین"),
            configFields = listOf(
                BotConfigField("REQUIRED_CHANNEL", "آیدی یا یوزرنیم کانال اجباری", "@mychannel", defaultValue = "")
            )
        ),
        BotTemplate(
            id = "custom_worker",
            titleFa = "ربات اختصاصی کد جاوااسکریپت",
            subtitleFa = "ویرایشگر کامل کد Cloudflare Worker",
            descriptionFa = "قالب آماده و تمیز با آداپتور همزمان تلگرام و روبیکا + KV برای برنامه‌نویسان جهت پیاده‌سازی هر ایده سفارشی.",
            category = BotCategory.AI,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("کد قابل ویرایش مستقیم در اپلیکیشن", "آداپتور آماده تلگرام و روبیکا", "دسترسی کامل به Cloudflare KV", "استقرار آنی روی workers.dev"),
            configFields = listOf(
                BotConfigField("CUSTOM_GREETING", "پیام پاسخ پیش‌فرض", "سلام! من ربات اختصاصی مارگو روی کلادفلر هستم.", defaultValue = "سلام! من ربات اختصاصی مارگو روی کلادفلر هستم.")
            )
        )
    )

    fun findById(id: String): BotTemplate {
        return allTemplates.firstOrNull { it.id == id } ?: allTemplates.first()
    }

    fun generateWorkerScript(
        templateId: String,
        botName: String
    ): String {
        val header = WorkerRuntimeHeader.buildHeader(botName, templateId)
        val handlerBody = when (templateId) {
            "ai_assistant" -> aiAssistantHandler()
            "anon_chat" -> anonChatHandler()
            "group_guard" -> groupGuardHandler()
            "store_panel" -> storePanelHandler()
            "support_ticket" -> supportTicketHandler()
            "currency_crypto" -> currencyCryptoHandler()
            "file_uploader" -> fileUploaderHandler()
            "temp_mail" -> tempMailHandler()
            "music_finder" -> musicFinderHandler()
            "media_info" -> mediaInfoHandler()
            "channel_broadcaster" -> channelBroadcasterHandler()
            "entertainment_quiz" -> entertainmentQuizHandler()
            "force_join_referral" -> forceJoinReferralHandler()
            else -> customWorkerHandler()
        }
        return "$header\n\n$handlerBody"
    }

    private fun aiAssistantHandler(): String = """
async function runAiCompletion(cfg, env, messages, systemPrompt) {
  const key = String(env.AI_API_KEY || "").trim();
  const pref = String(cfg.AI_PROVIDER || "auto").toLowerCase().trim();
  const rawModel = String(cfg.AI_MODEL || "").trim();

  let targetProvider = pref;
  if (targetProvider === "auto" || !targetProvider) {
    if (key.startsWith("AIza")) targetProvider = "gemini";
    else if (key.startsWith("sk-or-")) targetProvider = "openrouter";
    else if (key.startsWith("sk-")) targetProvider = "openai";
    else if (key) targetProvider = "gemini";
    else if (env.AI) targetProvider = "cf";
    else targetProvider = "free";
  }

  if (targetProvider === "gemini" && key) {
    const candidates = rawModel && !rawModel.startsWith("@cf") && !rawModel.startsWith("gpt")
      ? [rawModel, "gemini-2.5-flash", "gemini-2.0-flash"]
      : ["gemini-2.5-flash", "gemini-2.0-flash"];
    let lastErr = "نامشخص";
    for (const gm of candidates) {
      try {
        const gOpts = {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemPrompt }] },
            contents: messages.filter(m => m.role !== "system").map(m => ({
              role: m.role === "assistant" ? "model" : "user",
              parts: [{ text: String(m.content || "") }]
            }))
          })
        };
        if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
          gOpts.signal = AbortSignal.timeout(9000);
        }
        const res = await fetch(
          "https://generativelanguage.googleapis.com/v1beta/models/" + encodeURIComponent(gm) + ":generateContent?key=" + encodeURIComponent(key),
          gOpts
        );
        const data = await res.json().catch(() => null);
        const txt = data?.candidates?.[0]?.content?.parts?.[0]?.text;
        if (txt) return { ok: true, text: txt };
        lastErr = data?.error?.message || ("HTTP " + res.status);
      } catch (e) {
        lastErr = e?.message || String(e);
      }
    }
    if (!env.AI) return { ok: false, text: "⚠️ خطا از Gemini: " + lastErr };
  }

  if ((targetProvider === "openai" || targetProvider === "openrouter") && key) {
    const endpoint = targetProvider === "openrouter"
      ? "https://openrouter.ai/api/v1/chat/completions"
      : "https://api.openai.com/v1/chat/completions";
    const oaiModel = rawModel && !rawModel.startsWith("@cf") && !rawModel.startsWith("gemini")
      ? rawModel
      : (targetProvider === "openrouter" ? "openai/gpt-4o-mini" : "gpt-4o-mini");
    try {
      const oOpts = {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Authorization": "Bearer " + key
        },
        body: JSON.stringify({ model: oaiModel, messages })
      };
      if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
        oOpts.signal = AbortSignal.timeout(9000);
      }
      const res = await fetch(endpoint, oOpts);
      const data = await res.json().catch(() => null);
      const txt = data?.choices?.[0]?.message?.content;
      if (txt) return { ok: true, text: txt };
      return { ok: false, text: "⚠️ خطا از OpenAI: " + (data?.error?.message || ("HTTP " + res.status)) };
    } catch (e) {
      if (!env.AI) return { ok: false, text: "⚠️ خطای ارتباط با OpenAI: " + (e?.message || String(e)) };
    }
  }

  if (env.AI) {
    const cfModels = rawModel && rawModel.startsWith("@cf")
      ? [rawModel, "@cf/meta/llama-3.1-8b-instruct", "@cf/meta/llama-3-8b-instruct"]
      : ["@cf/meta/llama-3.1-8b-instruct", "@cf/meta/llama-3-8b-instruct"];
    for (const cm of cfModels) {
      try {
        const aiOut = await env.AI.run(cm, { messages });
        const txt = aiOut?.response || aiOut?.result?.response;
        if (txt) return { ok: true, text: txt };
      } catch {}
    }
  }

  try {
    const opts = {
      method: "POST",
      headers: { "Content-Type": "application/json", "Accept": "application/json" },
      body: JSON.stringify({ model: "openai", messages: messages.slice(-6) })
    };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      opts.signal = AbortSignal.timeout(12000);
    }
    const freeRes = await fetch("https://text.pollinations.ai/openai", opts);
    if (freeRes.ok) {
      const freeData = await freeRes.json().catch(() => null);
      const freeTxt = freeData?.choices?.[0]?.message?.content;
      if (freeTxt) return { ok: true, text: freeTxt };
    }
  } catch {}

  return {
    ok: false,
    text: "⚠️ هنوز توکن هوش مصنوعی (Gemini / OpenAI) یا Workers AI برای این ربات تنظیم نشده است. از بخش تنظیمات ربات در اپلیکیشن، کلید Gemini یا OpenAI خود را وارد کنید."
  };
}

async function getOrCreateAiUser(ctx, freeQuota) {
  const key = "ai_user_" + ctx.userId;
  let u = await ctx.kvGet(key, null);
  if (!u || typeof u !== "object") {
    u = {
      userId: ctx.userId,
      chatId: ctx.chatId,
      platform: ctx.platform,
      credits: freeQuota,
      isVip: false,
      vipUntil: 0,
      unlimited: false,
      usedCount: 0,
      updatedAt: new Date().toISOString()
    };
    await ctx.kvPut(key, u);
    const dir = await ctx.kvGet("ai_users_list", []);
    if (!dir.some(item => item.userId === ctx.userId)) {
      dir.unshift(u);
      await ctx.kvPut("ai_users_list", dir.slice(0, 150));
    }
  } else {
    u.chatId = ctx.chatId;
    u.platform = ctx.platform;
  }
  return u;
}

async function saveAiUser(ctx, u) {
  u.updatedAt = new Date().toISOString();
  await ctx.kvPut("ai_user_" + u.userId, u);
  const dir = await ctx.kvGet("ai_users_list", []);
  const idx = dir.findIndex(item => item.userId === u.userId);
  if (idx >= 0) dir[idx] = u;
  else dir.unshift(u);
  await ctx.kvPut("ai_users_list", dir.slice(0, 150));
}

async function handleBotEvent(ctx, env) {
  const cfg = ctx.config;
  const systemPrompt = cfg.SYSTEM_PROMPT || "تو یک دستیار هوشمند فارسی‌زبان، دقیق و مودب هستی.";
  const freeQuota = Math.max(0, Number(cfg.FREE_QUOTA || 10) || 10);
  const cardInfo = cfg.PAYMENT_CARD_INFO || "شماره کارت جهت واریز توسط ادمین در تنظیمات ربات ثبت می‌شود.";

  const defaultPlans = [
    { id: "vip_50", name: "بسته ۵۰ پیام هوشمند", price: "49000", credits: 50, days: 30, unlimited: false },
    { id: "vip_200", name: "بسته ۲۰۰ پیام حرفه‌ای", price: "129000", credits: 200, days: 30, unlimited: false },
    { id: "vip_unlim", name: "اشتراک VIP نامحدود ماهانه", price: "249000", credits: 99999, days: 30, unlimited: true }
  ];
  const plans = await ctx.kvGet("ai_plans", defaultPlans);
  const userRec = await getOrCreateAiUser(ctx, freeQuota);
  const hasActiveUnlimited = Boolean(userRec.unlimited && Number(userRec.vipUntil || 0) > Date.now());

  const mainButtons = [
    [{ id: "ai_shop", label: "خرید اشتراک VIP 💎" }, { id: "ai_status", label: "حساب و سهمیه من 📊" }],
    [{ id: "clear_chat", label: "شروع گفتگوی جدید 🧹" }]
  ];

  if (ctx.text.startsWith("/approve_ai ") && ctx.isAdmin()) {
    const oid = ctx.text.replace("/approve_ai ", "").trim();
    const orders = await ctx.kvGet("ai_orders", []);
    const ord = orders.find(o => o.id === oid);
    if (!ord) {
      await ctx.reply("سفارش اشتراک " + oid + " پیدا نشد.");
      return;
    }
    const targetUser = await ctx.kvGet("ai_user_" + ord.userId, {
      userId: ord.userId,
      chatId: ord.chatId,
      platform: ord.platform,
      credits: freeQuota,
      isVip: false,
      vipUntil: 0,
      unlimited: false,
      usedCount: 0
    });
    const addCredits = Number(ord.credits || 50);
    const days = Number(ord.days || 30);
    targetUser.credits = Number(targetUser.credits || 0) + addCredits;
    targetUser.isVip = true;
    targetUser.vipUntil = Math.max(Date.now(), Number(targetUser.vipUntil || 0)) + (days * 86400000);
    if (ord.unlimited) targetUser.unlimited = true;
    await saveAiUser(ctx, targetUser);
    ord.status = "تایید شد";
    await ctx.kvPut("ai_orders", orders);
    await ctx.reply("✅ اشتراک سفارش " + oid + " فعال شد.");
    await ctx.sendTo(ord.chatId, "🎉 پرداخت شما تایید و اشتراک «" + ord.planName + "» برای حساب شما فعال شد!", mainButtons);
    return;
  }

  if (ctx.buttonId === "ai_cancel_receipt" || ctx.text === "/cancel") {
    await ctx.kvDel("await_ai_receipt_" + ctx.userId);
    await ctx.reply("عملیات ارسال رسید لغو شد. سوال خود را بپرسید یا از منو انتخاب کنید:", mainButtons);
    return;
  }

  const awaitingPlan = await ctx.kvGet("await_ai_receipt_" + ctx.userId, null);
  if (awaitingPlan && (ctx.fileId || (ctx.text && !ctx.text.startsWith("/") && !ctx.buttonId))) {
    const oid = "AI-" + Math.floor(100000 + Math.random() * 900000);
    const orders = await ctx.kvGet("ai_orders", []);
    const newOrder = {
      id: oid,
      userId: ctx.userId,
      chatId: ctx.chatId,
      platform: ctx.platform,
      planId: awaitingPlan.id,
      planName: awaitingPlan.name,
      price: awaitingPlan.price,
      credits: awaitingPlan.credits,
      days: awaitingPlan.days || 30,
      unlimited: Boolean(awaitingPlan.unlimited),
      receiptText: ctx.text || (ctx.fileId ? "فیش تصویری/فایل ارسال شد" : ""),
      receiptFileId: ctx.fileId || "",
      receiptFileType: ctx.fileType || "",
      receiptPlatform: ctx.platform,
      status: "در انتظار تایید",
      createdAt: new Date().toISOString()
    };
    orders.unshift(newOrder);
    await ctx.kvPut("ai_orders", orders.slice(0, 120));
    await ctx.kvDel("await_ai_receipt_" + ctx.userId);

    await ctx.reply(
      "✅ رسید پرداخت شما با کد پیگیری " + oid + " ثبت شد و برای تایید به مدیریت ارسال گردید.\nپس از تایید، بسته به صورت خودکار فعال می‌شود.",
      mainButtons
    );
    if (ctx.env.ADMIN_CHAT_ID) {
      await ctx.sendTo(
        ctx.env.ADMIN_CHAT_ID,
        "💎 درخواست جدید اشتراک AI\nکد: " + oid + "\nبسته: " + awaitingPlan.name + " (" + awaitingPlan.price + " ت)\nکاربر: " + ctx.userId + " (" + ctx.platform + ")\nرسید: " + newOrder.receiptText + "\n\nتایید سریع:\n/approve_ai " + oid
      );
      if (ctx.fileId) {
        await ctx.sendFileTo(ctx.env.ADMIN_CHAT_ID, ctx.fileId, ctx.fileType || "photo", "🧾 تصویر رسید اشتراک " + oid);
      }
    }
    return;
  }

  if (ctx.buttonId === "clear_chat" || ctx.text === "/clear") {
    await ctx.kvDel("ai_hist_" + ctx.userId);
    await ctx.reply("🧹 حافظه مکالمه شما پاک شد! سوال جدیدتان را بپرسید.", mainButtons);
    return;
  }

  if (ctx.buttonId === "ai_status" || ctx.text === "/quota" || ctx.text === "/status") {
    const quotaText = ctx.isAdmin()
      ? "نامحدود (ادمین 👑)"
      : hasActiveUnlimited
        ? "نامحدود VIP تا " + new Date(userRec.vipUntil).toLocaleDateString("fa-IR")
        : (userRec.credits + " پیام باقی‌مانده");
    await ctx.reply(
      "📊 وضعیت حساب هوش مصنوعی شما:\n" +
      "🆔 شناسه کاربر: " + ctx.userId + "\n" +
      "💎 سطح اشتراک: " + (userRec.isVip ? "VIP ویژه ⭐" : "رایگان") + "\n" +
      "🔋 اعتبار باقی‌مانده: " + quotaText + "\n" +
      "💬 پیام‌های ارسال‌شده تاکنون: " + (userRec.usedCount || 0),
      mainButtons
    );
    return;
  }

  if (ctx.buttonId === "ai_shop" || ctx.text === "/buy" || ctx.text === "/vip") {
    const planButtons = plans.map(p => [
      { id: "buy_ai_" + p.id, label: "💎 " + p.name + " — " + p.price + " تومان" }
    ]);
    planButtons.push([{ id: "help_ai", label: "بازگشت به ربات 🔙" }]);
    const txt = plans.map((p, i) =>
      (i + 1) + ". " + p.name + "\n💰 قیمت: " + p.price + " تومان\n⚡ اعتبار: " + (p.unlimited ? "نامحدود (" + p.days + " روز)" : (p.credits + " پیام هوشمند"))
    ).join("\n\n");
    await ctx.reply("💎 بسته‌های اشتراک هوش مصنوعی:\n\n" + txt + "\n\nروی بسته دلخواه کلیک کنید:", planButtons);
    return;
  }

  if (ctx.buttonId.startsWith("buy_ai_")) {
    const pid = ctx.buttonId.replace("buy_ai_", "");
    const plan = plans.find(p => p.id === pid);
    if (!plan) {
      await ctx.reply("❌ بسته مورد نظر یافت نشد.", mainButtons);
      return;
    }
    await ctx.reply(
      "💳 خرید «" + plan.name + "»\n💰 مبلغ قابل پرداخت: " + plan.price + " تومان\n\n" +
      "📌 اطلاعات پرداخت:\n" + cardInfo + "\n\nپس از واریز، دکمه «ارسال رسید پرداخت» را بزنید:",
      [
        [{ id: "send_ai_receipt_" + plan.id, label: "ارسال رسید پرداخت 🧾" }],
        [{ id: "ai_shop", label: "بسته‌های دیگر 🔙" }]
      ]
    );
    return;
  }

  if (ctx.buttonId.startsWith("send_ai_receipt_")) {
    const pid = ctx.buttonId.replace("send_ai_receipt_", "");
    const plan = plans.find(p => p.id === pid);
    if (!plan) {
      await ctx.reply("❌ بسته یافت نشد.", mainButtons);
      return;
    }
    await ctx.kvPut("await_ai_receipt_" + ctx.userId, plan, 1800);
    await ctx.reply(
      "🧾 لطفاً تصویر فیش واریزی یا شماره پیگیری بانکی برای «" + plan.name + "» را همینجا ارسال کنید:",
      [[{ id: "ai_cancel_receipt", label: "انصراف ❌" }]]
    );
    return;
  }

  if (ctx.text === "/start" || ctx.text === "/help" || ctx.buttonId === "help_ai") {
    const rem = ctx.isAdmin() ? "نامحدود 👑" : (hasActiveUnlimited ? "VIP نامحدود 💎" : (userRec.credits + " پیام"));
    await ctx.reply(
      "🤖 سلام! من ربات هوش مصنوعی هستم.\nهر سوالی دارید بنویسید تا پاسخ دهم.\n\n🔋 سهمیه فعلی شما: " + rem +
      "\nدستور /clear حافظه گفتگو را پاک می‌کند و از دکمه زیر می‌توانید اشتراک VIP تهیه کنید.",
      mainButtons
    );
    return;
  }

  const prompt = ctx.text;
  if (!prompt) return;

  if (!ctx.isAdmin() && !hasActiveUnlimited && Number(userRec.credits || 0) <= 0) {
    await ctx.reply(
      "⏳ سهمیه پیام رایگان شما به پایان رسیده است!\nبرای ادامه استفاده از هوش مصنوعی، یکی از بسته‌های اشتراک VIP را تهیه کنید:",
      [
        [{ id: "ai_shop", label: "خرید اشتراک VIP 💎" }],
        [{ id: "ai_status", label: "وضعیت حساب 📊" }]
      ]
    );
    return;
  }

  const history = await ctx.kvGet("ai_hist_" + ctx.userId, []);
  const messages = [
    { role: "system", content: systemPrompt },
    ...history.slice(-8),
    { role: "user", content: prompt }
  ];

  const aiResult = await runAiCompletion(cfg, env, messages, systemPrompt);
  if (aiResult.ok) {
    if (!ctx.isAdmin() && !hasActiveUnlimited) {
      userRec.credits = Math.max(0, Number(userRec.credits || 0) - 1);
    }
    userRec.usedCount = Number(userRec.usedCount || 0) + 1;
    await saveAiUser(ctx, userRec);

    const nextHistory = [...history.slice(-8), { role: "user", content: prompt }, { role: "assistant", content: aiResult.text }];
    await ctx.kvPut("ai_hist_" + ctx.userId, nextHistory, 86400);
    await ctx.reply(aiResult.text, mainButtons);
  } else {
    await ctx.reply(aiResult.text, mainButtons);
  }
}
""".trimIndent()

    private fun anonChatHandler(): String = """
async function handleBotEvent(ctx) {
  const welcome = ctx.config.WELCOME_TEXT || "به ربات چت ناشناس خوش آمدی! برای پیدا کردن هم‌صحبت دکمه زیر را بزن.";
  const mainButtons = [
    [{ id: "anon_find", label: "جستجوی هم‌صحبت ناشناس 🔍" }],
    [{ id: "anon_profile", label: "پروفایل من 👤" }, { id: "anon_stop", label: "قطع گفتگو ❌" }]
  ];

  const myPair = await ctx.kvGet("pair_" + ctx.userId, null);

  if (ctx.text === "/start" || ctx.text === "/help") {
    await ctx.reply(welcome, mainButtons);
    return;
  }

  if (ctx.buttonId === "anon_profile" || ctx.text === "/profile") {
    const prof = await ctx.kvGet("prof_" + ctx.userId, { chats: 0 });
    await ctx.reply(
      "👤 پروفایل ناشناس شما:\n🆔 کد ناشناس: #" + ctx.userId.slice(-5) + "\n💬 تعداد گفتگوها: " + (prof.chats || 0) +
      "\nوضعیت فعلی: " + (myPair ? "در حال گفتگو ✅" : "آزاد ⚪"),
      mainButtons
    );
    return;
  }

  if (ctx.buttonId === "anon_stop" || ctx.text === "/stop") {
    let queue = await ctx.kvGet("anon_queue", []);
    queue = queue.filter(u => u.userId !== ctx.userId);
    await ctx.kvPut("anon_queue", queue);
    if (myPair) {
      await ctx.kvDel("pair_" + ctx.userId);
      await ctx.kvDel("pair_" + myPair.partnerId);
      await ctx.sendTo(myPair.partnerChatId, "❌ مخاطب ناشناس گفتگو را پایان داد.", mainButtons);
      await ctx.reply("✅ گفتگو با موفقیت پایان یافت.", mainButtons);
    } else {
      await ctx.reply("شما از صف انتظار خارج شدید.", mainButtons);
    }
    return;
  }

  if (ctx.buttonId === "anon_find" || ctx.buttonId === "anon_next" || ctx.text === "/find" || ctx.text === "/next") {
    if (myPair) {
      await ctx.kvDel("pair_" + ctx.userId);
      await ctx.kvDel("pair_" + myPair.partnerId);
      await ctx.sendTo(myPair.partnerChatId, "⏭️ مخاطب شما به گفتگوی جدید رفت.", mainButtons);
    }

    let queue = await ctx.kvGet("anon_queue", []);
    queue = queue.filter(u => u.userId !== ctx.userId);

    const candidate = queue.find(u => u.platform === ctx.platform) || queue[0];
    if (candidate) {
      queue = queue.filter(u => u.userId !== candidate.userId);
      await ctx.kvPut("anon_queue", queue);
      await ctx.kvPut("pair_" + ctx.userId, { partnerId: candidate.userId, partnerChatId: candidate.chatId });
      await ctx.kvPut("pair_" + candidate.userId, { partnerId: ctx.userId, partnerChatId: ctx.chatId });

      const p1 = await ctx.kvGet("prof_" + ctx.userId, { chats: 0 });
      await ctx.kvPut("prof_" + ctx.userId, { chats: (p1.chats || 0) + 1 });
      const p2 = await ctx.kvGet("prof_" + candidate.userId, { chats: 0 });
      await ctx.kvPut("prof_" + candidate.userId, { chats: (p2.chats || 0) + 1 });

      const chatControls = [[{ id: "anon_next", label: "نفر بعدی ⏭️" }, { id: "anon_stop", label: "قطع گفتگو ❌" }]];
      await ctx.reply("✅ یک مخاطب ناشناس پیدا شد! سلام کن:", chatControls);
      await ctx.sendTo(candidate.chatId, "✅ یک مخاطب ناشناس به شما متصل شد! سلام کن:", chatControls);
    } else {
      queue.push({ userId: ctx.userId, chatId: ctx.chatId, platform: ctx.platform, joinedAt: Date.now() });
      await ctx.kvPut("anon_queue", queue);
      await ctx.reply("⏳ در حال جستجوی مخاطب ناشناس... لطفاً منتظر بمانید.", [[{ id: "anon_stop", label: "لغو جستجو ❌" }]]);
    }
    return;
  }

  if (myPair) {
    if (ctx.fileId) {
      await ctx.sendFileTo(myPair.partnerChatId, ctx.fileId, ctx.fileType, ctx.text || "📎 فایل ناشناس");
    } else if (ctx.text) {
      await ctx.sendTo(myPair.partnerChatId, "💬 مخاطب: " + ctx.text);
    }
  } else {
    await ctx.reply("در حال حاضر به کسی متصل نیستید. برای شروع چت روی دکمه زیر بزنید:", mainButtons);
  }
}
""".trimIndent()

    private fun groupGuardHandler(): String = """
async function handleBotEvent(ctx) {
  const settingsKey = "guard_cfg_" + ctx.chatId;
  const settings = await ctx.kvGet(settingsKey, { lockLink: true, lockFlood: true, deletedCount: 0 });
  const badWords = String(ctx.config.BAD_WORDS || "").split(",").map(s => s.trim()).filter(Boolean);

  const guardButtons = [
    [{ id: "guard_lock_link", label: "قفل لینک 🔒" }, { id: "guard_unlock_link", label: "باز کردن لینک 🔓" }],
    [{ id: "guard_lock_flood", label: "قفل ضدرگبار 🌊" }, { id: "guard_unlock_flood", label: "باز کردن ضدرگبار ⚪" }],
    [{ id: "guard_stats", label: "آمار گروه 📊" }, { id: "guard_reset_warns", label: "ریست آمار 🧹" }]
  ];

  if (ctx.isNewMember) {
    const welcome = ctx.config.WELCOME_GROUP || "خوش آمدی! لطفاً قوانین گروه را رعایت کن.";
    await ctx.reply("👋 " + welcome);
    return;
  }

  const isGroupAdminHere = await ctx.isGroupAdmin();
  const canControlHere = isGroupAdminHere || (!ctx.isGroup && (ctx.isAdmin() || !String(ctx.env.ADMIN_CHAT_ID || "").trim()));

  if (ctx.text === "/start" || ctx.text === "/help" || ctx.text === "/panel" || ctx.buttonId === "guard_help") {
    const statusLine =
      "\n\n⚙️ وضعیت فعلی چت:\n🔗 قفل لینک: " + (settings.lockLink ? "فعال ✅" : "غیرفعال ❌") +
      "\n🌊 ضدرگبار پیام: " + (settings.lockFlood ? "فعال ✅" : "غیرفعال ❌") +
      "\n🗑️ پیام‌های حذف‌شده: " + (settings.deletedCount || 0);
    await ctx.reply(
      "🛡️ ربات ضد تبلیغات و مدیریت گروه فعال است!\nکافیست ربات را به گروه تلگرام یا روبیکا اضافه و ادمین کنید.\n\nدستورات ادمین:\n/panel — باز کردن پنل دکمه‌ای\n/lock link و /unlock link\n/lock flood و /unlock flood\n/stats — آمار پاک‌سازی" + statusLine,
      canControlHere ? guardButtons : [[{ id: "guard_stats", label: "آمار محافظت گروه 📊" }]]
    );
    return;
  }

  if (ctx.text === "/stats" || ctx.buttonId === "guard_stats") {
    await ctx.reply(
      "📊 آمار محافظت گروه:\n🔗 قفل لینک: " + (settings.lockLink ? "فعال ✅" : "غیرفعال ❌") +
      "\n🌊 ضدرگبار پیام: " + (settings.lockFlood ? "فعال ✅" : "غیرفعال ❌") +
      "\n🗑️ پیام‌های تبلیغاتی حذف‌شده: " + (settings.deletedCount || 0),
      canControlHere ? guardButtons : []
    );
    return;
  }

  if (canControlHere) {
    if (ctx.text === "/lock link" || ctx.buttonId === "guard_lock_link") {
      settings.lockLink = true;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔒 قفل ارسال لینک و آیدی فعال شد.", guardButtons);
      return;
    }
    if (ctx.text === "/unlock link" || ctx.buttonId === "guard_unlock_link") {
      settings.lockLink = false;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔓 قفل لینک غیرفعال شد.", guardButtons);
      return;
    }
    if (ctx.text === "/lock flood" || ctx.buttonId === "guard_lock_flood") {
      settings.lockFlood = true;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔒 قفل ضدرگبار پیام فعال شد.", guardButtons);
      return;
    }
    if (ctx.text === "/unlock flood" || ctx.buttonId === "guard_unlock_flood") {
      settings.lockFlood = false;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔓 قفل ضدرگبار غیرفعال شد.", guardButtons);
      return;
    }
    if (ctx.text === "/resetstats" || ctx.buttonId === "guard_reset_warns") {
      settings.deletedCount = 0;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🧹 شمارنده تخلفات این گروه صفر شد.", guardButtons);
      return;
    }
  } else if (ctx.buttonId && ctx.buttonId.startsWith("guard_")) {
    await ctx.reply("⛔ فقط مدیران گروه به دکمه‌های قفل دسترسی دارند.");
    return;
  }

  if (!ctx.isGroup || isGroupAdminHere) return;

  const textLower = (ctx.text || "").toLowerCase();
  const hasLink = /(https?:\/\/|www\.|t\.me\/|telegram\.me\/|rubika\.ir\/|@[a-z0-9_]{3,})/i.test(textLower);
  const hasBadWord = badWords.some(w => w.length > 1 && textLower.includes(w.toLowerCase()));

  let isFlood = false;
  if (settings.lockFlood) {
    const floodKey = "flood_" + ctx.chatId + "_" + ctx.userId;
    const f = await ctx.kvGet(floodKey, { count: 0, ts: Date.now() });
    const now = Date.now();
    const nextCount = (now - f.ts < 8000) ? f.count + 1 : 1;
    await ctx.kvPut(floodKey, { count: nextCount, ts: now }, 60);
    if (nextCount >= 5) isFlood = true;
  }

  if ((settings.lockLink && hasLink) || hasBadWord || isFlood) {
    await ctx.deleteMsg();
    settings.deletedCount = (settings.deletedCount || 0) + 1;
    await ctx.kvPut(settingsKey, settings);

    const warnKey = "warn_" + ctx.chatId + "_" + ctx.userId;
    const warns = (await ctx.kvGet(warnKey, 0)) + 1;
    await ctx.kvPut(warnKey, warns, 86400);

    if (warns >= 3) {
      await ctx.banUser(ctx.userId);
      await ctx.reply("⛔ کاربر به دلیل دریافت ۳ اخطار (تبلیغ/اسپم) از گروه اخراج شد.");
    } else {
      const reason = isFlood ? "ارسال پیام رگباری" : hasBadWord ? "استفاده از کلمه ممنوعه" : "ارسال لینک/تبلیغ";
      await ctx.reply("⚠️ پیام حذف شد (" + reason + "). اخطار " + warns + " از ۳");
    }
  }
}
""".trimIndent()

    private fun storePanelHandler(): String = """
async function handleBotEvent(ctx) {
  const shopName = ctx.config.SHOP_NAME || "فروشگاه مارگو";
  const paymentInfo = ctx.config.PAYMENT_INFO || "پس از ثبت سفارش با شما هماهنگ می‌شود.";
  const products = await ctx.kvGet("store_products", [
    { id: "p1", name: "پکیج ویژه ربات‌سازی", price: "250000", desc: "سورس و راه‌اندازی کامل" },
    { id: "p2", name: "اشتراک VIP ماهانه", price: "150000", desc: "پشتیبانی اختصاصی" }
  ]);
  const cartKey = "cart_" + ctx.userId;
  const cart = await ctx.kvGet(cartKey, []);

  const userMenu = [
    [{ id: "shop_list", label: "مشاهده محصولات 🛍️" }, { id: "shop_cart", label: "سبد خرید 🛒 (" + cart.length + ")" }],
    [{ id: "shop_orders", label: "سفارش‌های من 📦" }]
  ];
  if (ctx.isAdmin()) {
    userMenu.push([{ id: "admin_panel", label: "پنل مدیریت فروشگاه ⚙️" }]);
  }

  if (ctx.buttonId === "cancel_store_receipt" || ctx.text === "/cancel") {
    await ctx.kvDel("await_store_receipt_" + ctx.userId);
    await ctx.reply("ارسال رسید لغو شد.", userMenu);
    return;
  }

  const awaitingOrderId = await ctx.kvGet("await_store_receipt_" + ctx.userId, null);
  if (awaitingOrderId && (ctx.fileId || (ctx.text && !ctx.text.startsWith("/") && !ctx.buttonId))) {
    const orders = await ctx.kvGet("store_orders", []);
    const target = orders.find(o => o.id === awaitingOrderId);
    await ctx.kvDel("await_store_receipt_" + ctx.userId);
    if (!target) {
      await ctx.reply("❌ سفارش " + awaitingOrderId + " یافت نشد.", userMenu);
      return;
    }
    target.receiptText = ctx.text || (ctx.fileId ? "تصویر/فایل رسید پرداخت ارسال شد" : "");
    target.receiptFileId = ctx.fileId || "";
    target.receiptFileType = ctx.fileType || "";
    target.receiptPlatform = ctx.platform;
    target.receiptAt = new Date().toISOString();
    target.status = "در انتظار تایید رسید";
    await ctx.kvPut("store_orders", orders);

    await ctx.reply(
      "✅ رسید پرداخت برای سفارش " + target.id + " با موفقیت ثبت و به مدیریت ارسال شد!\nپس از بررسی و تایید، پیام تایید برای شما ارسال می‌شود.",
      userMenu
    );
    if (ctx.env.ADMIN_CHAT_ID) {
      await ctx.sendTo(
        ctx.env.ADMIN_CHAT_ID,
        "🧾 رسید پرداخت جدید برای سفارش " + target.id +
        "\n💰 مبلغ: " + target.total + " تومان" +
        "\n👤 مشتری: " + ctx.userId + " (" + ctx.platform + ")" +
        "\n📝 شرح رسید: " + target.receiptText +
        "\n\nبرای تایید سریع دستور زیر را بفرستید یا در اپلیکیشن تایید کنید:\n/setorder " + target.id + " تایید شد"
      );
      if (ctx.fileId) {
        await ctx.sendFileTo(ctx.env.ADMIN_CHAT_ID, ctx.fileId, ctx.fileType || "photo", "🧾 تصویر رسید سفارش " + target.id);
      }
    }
    return;
  }

  if (ctx.text === "/start" || ctx.buttonId === "shop_home") {
    await ctx.reply("🏪 به " + shopName + " خوش آمدید!\nاز منوی زیر خرید خود را شروع کنید:", userMenu);
    return;
  }

  if (ctx.buttonId === "shop_list" || ctx.text === "/products") {
    if (products.length === 0) {
      await ctx.reply("هنوز محصولی ثبت نشده است.", userMenu);
      return;
    }
    const rows = products.map(p => [{ id: "add_" + p.id, label: "➕ " + p.name + " (" + p.price + " ت)" }]);
    rows.push([{ id: "shop_cart", label: "تکمیل خرید 🛒" }, { id: "shop_home", label: "بازگشت 🔙" }]);
    const listText = products.map((p, i) => (i + 1) + ". " + p.name + "\n💰 قیمت: " + p.price + " تومان\n📝 " + (p.desc || "")).join("\n\n");
    await ctx.reply("🛍️ لیست محصولات:\n\n" + listText, rows);
    return;
  }

  if (ctx.buttonId.startsWith("add_")) {
    const pid = ctx.buttonId.replace("add_", "");
    const item = products.find(p => p.id === pid);
    if (!item) {
      await ctx.reply("محصول یافت نشد.", userMenu);
      return;
    }
    cart.push(item);
    await ctx.kvPut(cartKey, cart);
    await ctx.reply("✅ «" + item.name + "» به سبد خرید اضافه شد.", [
      [{ id: "shop_cart", label: "مشاهده سبد و ثبت سفارش 🛒 (" + cart.length + ")" }],
      [{ id: "shop_list", label: "ادامه خرید 🛍️" }]
    ]);
    return;
  }

  if (ctx.buttonId === "shop_cart" || ctx.text === "/cart") {
    if (cart.length === 0) {
      await ctx.reply("🛒 سبد خرید شما خالی است.", userMenu);
      return;
    }
    const total = cart.reduce((acc, it) => acc + (Number(it.price) || 0), 0);
    const summary = cart.map((it, idx) => (idx + 1) + ". " + it.name + " — " + it.price + " تومان").join("\n");
    await ctx.reply(
      "🛒 سبد خرید شما:\n\n" + summary + "\n\n💳 جمع کل: " + total + " تومان",
      [
        [{ id: "shop_checkout", label: "ثبت نهایی سفارش ✅" }],
        [{ id: "shop_clear_cart", label: "خالی کردن سبد 🗑️" }, { id: "shop_home", label: "منو 🔙" }]
      ]
    );
    return;
  }

  if (ctx.buttonId === "shop_clear_cart") {
    await ctx.kvDel(cartKey);
    await ctx.reply("🗑️ سبد خرید خالی شد.", userMenu);
    return;
  }

  if (ctx.buttonId === "shop_checkout") {
    if (cart.length === 0) {
      await ctx.reply("سبد خرید خالی است.", userMenu);
      return;
    }
    const orderId = "ORD-" + Math.floor(100000 + Math.random() * 900000);
    const total = cart.reduce((acc, it) => acc + (Number(it.price) || 0), 0);
    const order = {
      id: orderId,
      userId: ctx.userId,
      chatId: ctx.chatId,
      platform: ctx.platform,
      items: cart,
      total,
      status: "در انتظار پرداخت و رسید",
      receiptText: "",
      receiptFileId: "",
      receiptFileType: "",
      receiptPlatform: "",
      createdAt: new Date().toISOString()
    };
    const orders = await ctx.kvGet("store_orders", []);
    orders.unshift(order);
    await ctx.kvPut("store_orders", orders.slice(0, 100));
    await ctx.kvDel(cartKey);

    await ctx.reply(
      "🎉 سفارش شما با کد پیگیری " + orderId + " ثبت شد!\n💰 مبلغ قابل پرداخت: " + total + " تومان\n\n💳 اطلاعات واریز:\n" + paymentInfo +
      "\n\nپس از واریز، حتماً دکمه «ارسال رسید پرداخت» زیر را بزنید و تصویر یا کد پیگیری فیش را بفرستید:",
      [
        [{ id: "pay_receipt_" + orderId, label: "ارسال رسید پرداخت 🧾" }],
        [{ id: "shop_orders", label: "سفارش‌های من 📦" }, { id: "shop_home", label: "بازگشت 🔙" }]
      ]
    );
    if (ctx.env.ADMIN_CHAT_ID) {
      await ctx.sendTo(
        ctx.env.ADMIN_CHAT_ID,
        "🔔 سفارش جدید ثبت شد!\nکد: " + orderId + "\nمشتری: " + ctx.userId + " (" + ctx.platform + ")\nمبلغ: " + total + " تومان\nاقلام: " + cart.map(c => c.name).join("، ")
      );
    }
    return;
  }

  if (ctx.buttonId.startsWith("pay_receipt_")) {
    const orderId = ctx.buttonId.replace("pay_receipt_", "");
    await ctx.kvPut("await_store_receipt_" + ctx.userId, orderId, 1800);
    await ctx.reply(
      "🧾 لطفاً عکس فیش واریزی یا شماره پیگیری پرداخت برای سفارش " + orderId + " را همینجا ارسال کنید:",
      [[{ id: "cancel_store_receipt", label: "انصراف ❌" }]]
    );
    return;
  }

  if (ctx.buttonId === "shop_orders") {
    const orders = (await ctx.kvGet("store_orders", [])).filter(o => o.userId === ctx.userId);
    if (orders.length === 0) {
      await ctx.reply("شما هنوز سفارشی ثبت نکرده‌اید.", userMenu);
      return;
    }
    const text = orders.slice(0, 5).map(o =>
      "📦 " + o.id + " | " + o.total + " ت | " + o.status +
      (o.receiptText ? ("\n🧾 رسید: " + o.receiptText) : "")
    ).join("\n\n");
    const orderBtns = orders.slice(0, 3)
      .filter(o => !o.receiptText && !o.receiptFileId)
      .map(o => [{ id: "pay_receipt_" + o.id, label: "ارسال رسید " + o.id + " 🧾" }]);
    orderBtns.push([{ id: "shop_home", label: "بازگشت به فروشگاه 🔙" }]);
    await ctx.reply("سفارش‌های اخیر شما:\n\n" + text, orderBtns);
    return;
  }

  if ((ctx.buttonId === "admin_panel" || ctx.text === "/admin") && ctx.isAdmin()) {
    const orders = await ctx.kvGet("store_orders", []);
    await ctx.reply(
      "⚙️ پنل مدیریت فروشگاه " + shopName + "\n📦 تعداد کل سفارش‌ها: " + orders.length + "\n🛍️ تعداد محصولات: " + products.length +
      "\n\nدستورات سریع:\n• افزودن محصول:\n/addproduct نام محصول | 180000 | توضیحات\n• حذف محصول:\n/delproduct شناسه\n• تایید یا تغییر وضعیت سفارش:\n/setorder ORD-123456 تایید شد",
      [
        [{ id: "admin_orders", label: "آخرین سفارش‌ها و رسیدها 📋" }],
        [{ id: "shop_home", label: "خروج به فروشگاه 🔙" }]
      ]
    );
    return;
  }

  if (ctx.buttonId === "admin_orders" && ctx.isAdmin()) {
    const orders = await ctx.kvGet("store_orders", []);
    const txt = orders.length === 0 ? "سفارشی نیست." : orders.slice(0, 8).map(o =>
      "🔹 " + o.id + " | " + o.total + " ت | " + o.status +
      (o.receiptText ? ("\n   🧾 رسید: " + o.receiptText) : "") +
      "\n   تایید: /setorder " + o.id + " تایید شد"
    ).join("\n\n");
    await ctx.reply("📋 لیست آخرین سفارش‌ها:\n\n" + txt, [[{ id: "admin_panel", label: "بازگشت به پنل ⚙️" }]]);
    return;
  }

  if (ctx.text.startsWith("/addproduct ") && ctx.isAdmin()) {
    const parts = ctx.text.replace("/addproduct ", "").split("|").map(s => s.trim());
    if (parts.length < 2) {
      await ctx.reply("فرمت صحیح:\n/addproduct نام محصول | قیمت | توضیحات");
      return;
    }
    const newProd = { id: "p" + Date.now().toString().slice(-5), name: parts[0], price: parts[1], desc: parts[2] || "" };
    products.push(newProd);
    await ctx.kvPut("store_products", products);
    await ctx.reply("✅ محصول «" + newProd.name + "» با شناسه " + newProd.id + " اضافه شد.");
    return;
  }

  if (ctx.text.startsWith("/delproduct ") && ctx.isAdmin()) {
    const pid = ctx.text.replace("/delproduct ", "").trim();
    const next = products.filter(p => p.id !== pid);
    await ctx.kvPut("store_products", next);
    await ctx.reply("🗑️ محصول با شناسه " + pid + " حذف شد.");
    return;
  }

  if (ctx.text.startsWith("/setorder ") && ctx.isAdmin()) {
    const tokens = ctx.text.replace("/setorder ", "").trim().split(" ");
    const oid = tokens[0];
    const newStatus = tokens.slice(1).join(" ") || "تایید شد";
    const orders = await ctx.kvGet("store_orders", []);
    const target = orders.find(o => o.id === oid);
    if (!target) {
      await ctx.reply("سفارش یافت نشد.");
      return;
    }
    target.status = newStatus;
    await ctx.kvPut("store_orders", orders);
    await ctx.reply("✅ وضعیت سفارش " + oid + " به «" + newStatus + "» تغییر یافت.");
    await ctx.sendTo(target.chatId, "🔔 وضعیت سفارش " + oid + " بروزرسانی شد: " + newStatus);
    return;
  }

  await ctx.reply("از منوی زیر انتخاب کنید:", userMenu);
}
""".trimIndent()

    private fun supportTicketHandler(): String = """
async function handleBotEvent(ctx) {
  const header = ctx.config.SUPPORT_HEADER || "سلام! پیام یا سوال خود را بفرستید تا تیکت پشتیبانی ثبت شود.";

  if (ctx.text === "/start" || ctx.buttonId === "sup_home") {
    const buttons = [[{ id: "sup_my", label: "تیکت‌های من 🎫" }]];
    if (ctx.isAdmin()) buttons.push([{ id: "sup_admin_list", label: "مدیریت تیکت‌های باز 📋" }]);
    await ctx.reply("🎧 " + header, buttons);
    return;
  }

  if (ctx.buttonId === "sup_my") {
    const all = await ctx.kvGet("tickets_list", []);
    const mine = all.filter(t => t.userId === ctx.userId).slice(0, 6);
    if (mine.length === 0) {
      await ctx.reply("شما تیکتی ثبت نکرده‌اید.");
      return;
    }
    await ctx.reply(mine.map(t => "🎫 #" + t.id + " [" + t.status + "]\n" + t.message).join("\n\n"));
    return;
  }

  if ((ctx.buttonId === "sup_admin_list" || ctx.text === "/tickets") && ctx.isAdmin()) {
    const all = await ctx.kvGet("tickets_list", []);
    const open = all.filter(t => t.status === "باز").slice(0, 10);
    if (open.length === 0) {
      await ctx.reply("✅ هیچ تیکت بازی وجود ندارد.");
      return;
    }
    const text = open.map(t => "🎫 #" + t.id + " (" + t.platform + ")\nپیام: " + t.message + "\nپاسخ سریع: /reply " + t.id + " متن پاسخ").join("\n\n");
    await ctx.reply(text);
    return;
  }

  if (ctx.text.startsWith("/reply ") && ctx.isAdmin()) {
    const rest = ctx.text.replace("/reply ", "").trim();
    const spaceIdx = rest.indexOf(" ");
    if (spaceIdx <= 0) {
      await ctx.reply("فرمت صحیح:\n/reply کد_تیکت متن_پاسخ");
      return;
    }
    const tid = rest.slice(0, spaceIdx).replace("#", "").trim();
    const replyMsg = rest.slice(spaceIdx + 1).trim();
    const all = await ctx.kvGet("tickets_list", []);
    const ticket = all.find(t => t.id === tid);
    if (!ticket) {
      await ctx.reply("تیکت #" + tid + " یافت نشد.");
      return;
    }
    ticket.status = "پاسخ داده شد";
    await ctx.kvPut("tickets_list", all);
    await ctx.sendTo(ticket.chatId, "📩 پاسخ پشتیبانی برای تیکت #" + tid + ":\n\n" + replyMsg);
    await ctx.reply("✅ پاسخ برای کاربر تیکت #" + tid + " ارسال شد.");
    return;
  }

  if (ctx.text) {
    const tid = Math.floor(10000 + Math.random() * 90000).toString();
    const all = await ctx.kvGet("tickets_list", []);
    all.unshift({
      id: tid,
      userId: ctx.userId,
      chatId: ctx.chatId,
      platform: ctx.platform,
      message: ctx.text,
      status: "باز",
      createdAt: new Date().toISOString()
    });
    await ctx.kvPut("tickets_list", all.slice(0, 100));
    await ctx.reply("✅ تیکت شما با کد #" + tid + " ثبت شد. به زودی پاسخ داده می‌شود.");
    if (ctx.env.ADMIN_CHAT_ID) {
      await ctx.sendTo(
        ctx.env.ADMIN_CHAT_ID,
        "🆕 تیکت جدید #" + tid + "\nپلتفرم: " + ctx.platform + "\nکاربر: " + ctx.userId + "\nمتن:\n" + ctx.text + "\n\nبرای پاسخ بنویسید:\n/reply " + tid + " متن پاسخ"
      );
    }
  }
}
""".trimIndent()

    private fun currencyCryptoHandler(): String = """
function flattenCustomJson(obj, prefix = "", out = []) {
  if (!obj || typeof obj !== "object" || out.length >= 16) return out;
  if (Array.isArray(obj)) {
    obj.slice(0, 6).forEach((v, i) => flattenCustomJson(v, prefix ? (prefix + "[" + i + "]") : String(i), out));
    return out;
  }
  for (const [k, v] of Object.entries(obj)) {
    const path = prefix ? (prefix + "." + k) : k;
    if (typeof v === "number" || (typeof v === "string" && /^\d+(\.\d+)?$/.test(v.trim()))) {
      const num = Number(v);
      if (Number.isFinite(num) && num > 0) out.push({ key: k, path, value: num });
    } else if (v && typeof v === "object") {
      flattenCustomJson(v, path, out);
    }
  }
  return out;
}

async function fetchRates(cfg) {
  let usdToman = Number(cfg.TOMAN_USD_FALLBACK || 70000) || 70000;
  const fetchJson = async (u) => {
    const opts = { headers: { "Accept": "application/json", "User-Agent": "MargoBot/3.1" } };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      opts.signal = AbortSignal.timeout(6500);
    }
    const r = await fetch(u, opts);
    return r.ok ? await r.json().catch(() => null) : null;
  };

  const [fxRes, cgRes, binBtc, binEth, binTon] = await Promise.all([
    fetchJson("https://open.er-api.com/v6/latest/USD").catch(() => null),
    fetchJson("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,the-open-network,tether,pax-gold&vs_currencies=usd").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/BTC-USD/spot").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/ETH-USD/spot").catch(() => null),
    fetchJson("https://api.binance.com/api/v3/ticker/price?symbol=TONUSDT").catch(() => null)
  ]);

  let customNotice = "";
  let customLines = [];
  const customUrl = String(cfg.CUSTOM_RATE_API || "").trim();
  if (customUrl.startsWith("http")) {
    const customData = await fetchJson(customUrl).catch(() => null);
    if (customData) {
      const pairs = flattenCustomJson(customData);
      const usdMatch = pairs.find(p => {
        const lk = p.key.toLowerCase();
        return lk === "usd" || lk === "dollar" || lk === "usdt" || lk === "tether" || lk.includes("usd_toman") || lk.includes("usd_irr");
      });
      if (usdMatch) {
        let rate = usdMatch.value;
        if (rate > 350000 && usdMatch.key.toLowerCase().includes("irr")) rate = Math.round(rate / 10);
        usdToman = rate;
      }
      customLines = pairs.slice(0, 6).map(p => "• " + p.key + ": " + p.value.toLocaleString("en-US"));
      customNotice = customLines.length > 0
        ? ("\n━━━━━━━━━━━━━━━\n🔌 داده‌های API اختصاصی:\n" + customLines.join("\n"))
        : "\n🔌 منبع اختصاصی متصل شد";
    } else {
      customNotice = "\n⚠️ دریافت از API اختصاصی ناموفق بود (نرخ مرجع جایگزین شد)";
    }
  }

  const rates = fxRes?.rates || {};
  const eurPerUsd = rates.EUR || 0.92;
  const gbpPerUsd = rates.GBP || 0.78;
  const aedPerUsd = rates.AED || 3.6725;
  const tryPerUsd = rates.TRY || 34.5;

  const btc = cgRes?.bitcoin?.usd || Number(binBtc?.data?.amount || 0);
  const eth = cgRes?.ethereum?.usd || Number(binEth?.data?.amount || 0);
  const ton = cgRes?.["the-open-network"]?.usd || Number(binTon?.price || 0);
  const goldOz = cgRes?.["pax-gold"]?.usd || 0;

  return { usdToman, eurPerUsd, gbpPerUsd, aedPerUsd, tryPerUsd, btc, eth, ton, goldOz, customNotice };
}

async function handleBotEvent(ctx) {
  const buttons = [
    [{ id: "rate_refresh", label: "بروزرسانی نرخ لحظه‌ای 🔄" }, { id: "rate_crypto", label: "فقط رمزارزها ₿" }],
    [{ id: "rate_calc_help", label: "راهنمای تبدیل ارز 🧮" }]
  ];

  if (ctx.buttonId === "rate_calc_help") {
    await ctx.reply("🧮 برای محاسبه قیمت به تومان بنویسید:\n/calc 100\nیا مثلاً:\n/calc 0.5 BTC\n/calc 10 TON", buttons);
    return;
  }

  const r = await fetchRates(ctx.config);

  if (ctx.text.startsWith("/calc ")) {
    const parts = ctx.text.replace("/calc ", "").trim().split(" ");
    const amount = Number(parts[0]) || 1;
    const unit = (parts[1] || "USD").toUpperCase();
    let usdValue = amount;
    if (unit === "BTC" && r.btc) usdValue = amount * r.btc;
    else if (unit === "ETH" && r.eth) usdValue = amount * r.eth;
    else if (unit === "TON" && r.ton) usdValue = amount * r.ton;
    else if (unit === "EUR") usdValue = amount / r.eurPerUsd;
    const toman = Math.round(usdValue * r.usdToman).toLocaleString("en-US");
    await ctx.reply("🧮 نتیجه تبدیل " + amount + " " + unit + ":\n💵 معادل دلاری: $" + usdValue.toFixed(2) + "\n🇮🇷 معادل تومانی: " + toman + " تومان", buttons);
    return;
  }

  if (ctx.buttonId === "rate_crypto") {
    const cMsg =
      "₿ نرخ لحظه‌ای رمزارزها:\n━━━━━━━━━━━━━━━\n" +
      "₿ بیت‌کوین (BTC): $" + (r.btc ? r.btc.toLocaleString("en-US") : "نامشخص") + (r.btc ? (" (" + Math.round(r.btc * r.usdToman).toLocaleString("en-US") + " ت)") : "") + "\n" +
      "Ξ اتریوم (ETH): $" + (r.eth ? r.eth.toLocaleString("en-US") : "نامشخص") + (r.eth ? (" (" + Math.round(r.eth * r.usdToman).toLocaleString("en-US") + " ت)") : "") + "\n" +
      "💎 تون‌کوین (TON): $" + (r.ton ? r.ton.toFixed(2) : "نامشخص") + (r.ton ? (" (" + Math.round(r.ton * r.usdToman).toLocaleString("en-US") + " ت)") : "") + "\n" +
      "🪙 انس طلا (PAXG): $" + (r.goldOz ? r.goldOz.toLocaleString("en-US") : "نامشخص") + r.customNotice;
    await ctx.reply(cMsg, buttons);
    return;
  }

  const msg =
    "💱 نرخ لحظه‌ای ارز، طلا و رمزارز:\n" +
    "━━━━━━━━━━━━━━━\n" +
    "🇺🇸 دلار (نرخ مرجع): " + r.usdToman.toLocaleString("en-US") + " تومان\n" +
    "🇪🇺 یورو: " + Math.round((1 / r.eurPerUsd) * r.usdToman).toLocaleString("en-US") + " تومان (1 USD = " + r.eurPerUsd.toFixed(3) + " EUR)\n" +
    "🇦🇪 درهم امارات: " + Math.round((1 / r.aedPerUsd) * r.usdToman).toLocaleString("en-US") + " تومان\n" +
    "🇬🇧 پوند انگلیس: " + Math.round((1 / r.gbpPerUsd) * r.usdToman).toLocaleString("en-US") + " تومان\n" +
    "🇹🇷 لیر ترکیه: " + Math.round((1 / r.tryPerUsd) * r.usdToman).toLocaleString("en-US") + " تومان\n" +
    "━━━━━━━━━━━━━━━\n" +
    "₿ بیت‌کوین (BTC): $" + (r.btc ? r.btc.toLocaleString("en-US") : "نامشخص") + "\n" +
    "Ξ اتریوم (ETH): $" + (r.eth ? r.eth.toLocaleString("en-US") : "نامشخص") + "\n" +
    "💎 تون‌کوین (TON): $" + (r.ton ? r.ton.toFixed(2) : "نامشخص") + "\n" +
    "🪙 انس طلا (PAXG): $" + (r.goldOz ? r.goldOz.toLocaleString("en-US") : "نامشخص") + r.customNotice + "\n\n" +
    "🕒 بروزرسانی: " + new Date().toLocaleTimeString("en-GB", { timeZone: "Asia/Tehran" }) + " (تهران)";

  await ctx.reply(msg, buttons);
}
""".trimIndent()

    private fun fileUploaderHandler(): String = """
async function sendSavedFileByCode(ctx, code) {
  const cleanCode = String(code || "").trim().toUpperCase();
  const record = await ctx.kvGet("file_" + cleanCode, null);
  if (!record) {
    await ctx.reply("❌ فایل با کد " + cleanCode + " یافت نشد یا حذف شده است.");
    return;
  }
  record.downloads = (record.downloads || 0) + 1;
  await ctx.kvPut("file_" + cleanCode, record);
  const directUrl = ctx.workerOrigin ? (ctx.workerOrigin + "/download/" + cleanCode) : "";
  await ctx.sendFile(record.fileId, record.fileType, "📁 " + (record.name || "فایل") + "\n⬇️ تعداد دریافت: " + record.downloads + (directUrl ? ("\n🌐 لینک مستقیم: " + directUrl) : ""));
}

async function handleBotEvent(ctx) {
  const botUser = String(ctx.config.BOT_USERNAME_FOR_LINK || "").replace("@", "").trim();
  const publicUpload = String(ctx.config.PUBLIC_UPLOAD || "true").toLowerCase() !== "false";

  if (ctx.text.startsWith("/start file_")) {
    await sendSavedFileByCode(ctx, ctx.text.replace("/start file_", ""));
    return;
  }

  if (ctx.text.startsWith("/get ")) {
    await sendSavedFileByCode(ctx, ctx.text.replace("/get ", ""));
    return;
  }

  if (ctx.buttonId.startsWith("dl_")) {
    await sendSavedFileByCode(ctx, ctx.buttonId.replace("dl_", ""));
    return;
  }

  if (ctx.buttonId === "my_uploaded_files" || ctx.text === "/files") {
    const list = await ctx.kvGet("uploaded_files_list", []);
    if (!Array.isArray(list) || list.length === 0) {
      await ctx.reply("📂 هنوز فایلی آپلود نشده است. همین الان یک فایل، عکس یا ویدیو بفرستید!");
      return;
    }
    const mine = ctx.isAdmin() ? list : list.filter(f => f.uploaderId === ctx.userId);
    const show = (mine.length > 0 ? mine : list).slice(0, 6);
    const txt = show.map(f =>
      "📁 " + (f.name || f.code) + "\n🔑 کد: /get " + f.code +
      (ctx.workerOrigin ? ("\n🔗 " + ctx.workerOrigin + "/download/" + f.code) : "")
    ).join("\n\n");
    const btns = show.slice(0, 3).map(f => [{ id: "dl_" + f.code, label: "دریافت " + (f.name || f.code) + " 📥" }]);
    await ctx.reply("📂 فایل‌های اخیر:\n\n" + txt, btns);
    return;
  }

  if (ctx.fileId) {
    if (!publicUpload && !ctx.isAdmin() && ctx.env.ADMIN_CHAT_ID) {
      await ctx.reply("⛔ آپلود فایل در این ربات فقط برای ادمین فعال است.");
      return;
    }
    const code = Math.random().toString(36).substring(2, 8).toUpperCase();
    const record = {
      code,
      fileId: ctx.fileId,
      fileType: ctx.fileType || "document",
      name: ctx.fileName || ("file_" + code),
      platform: ctx.platform,
      uploaderId: ctx.userId,
      downloads: 0,
      uploadedAt: Date.now()
    };
    await ctx.kvPut("file_" + code, record);
    const list = await ctx.kvGet("uploaded_files_list", []);
    const nextList = [record, ...(Array.isArray(list) ? list.filter(i => i.code !== code) : [])].slice(0, 80);
    await ctx.kvPut("uploaded_files_list", nextList);

    const directUrl = ctx.workerOrigin ? (ctx.workerOrigin + "/download/" + code) : "";
    const tgLink = botUser ? ("\n🤖 لینک تلگرام:\nhttps://t.me/" + botUser + "?start=file_" + code) : "";
    const btns = [
      [{ id: "dl_" + code, label: "دریافت مجدد فایل 📥" }, { id: "my_uploaded_files", label: "فایل‌های اخیر 📂" }]
    ];
    if (directUrl) {
      btns.unshift([{ id: "open_dl_" + code, label: "لینک دانلود مستقیم 🌐", url: directUrl }]);
    }
    await ctx.reply(
      "✅ فایل با موفقیت آپلود و ذخیره شد!\n" +
      "📁 نام فایل: " + record.name + "\n" +
      "🔑 کد دریافت: " + code + "\n" +
      "💬 دریافت در ربات: /get " + code +
      (directUrl ? ("\n\n🌐 لینک دانلود مستقیم:\n" + directUrl) : "") +
      tgLink,
      btns
    );
    return;
  }

  if (ctx.text.startsWith("/delfile ") && ctx.isAdmin()) {
    const code = ctx.text.replace("/delfile ", "").trim().toUpperCase();
    await ctx.kvDel("file_" + code);
    const list = await ctx.kvGet("uploaded_files_list", []);
    if (Array.isArray(list)) {
      await ctx.kvPut("uploaded_files_list", list.filter(i => i.code !== code));
    }
    await ctx.reply("🗑️ فایل " + code + " حذف شد.");
    return;
  }

  await ctx.reply(
    "📤 ربات آپلودر و ساخت لینک دانلود\n" +
    "• هر فایل، عکس، موزیک یا ویدیویی بفرستید تا بلافاصله لینک مستقیم دانلود و کد اختصاصی بسازد.\n" +
    "• برای دریافت فایل قبلی دستور /get CODE را بفرستید.",
    [[{ id: "my_uploaded_files", label: "مشاهده فایل‌های اخیر 📂" }]]
  );
}
""".trimIndent()

    private fun tempMailHandler(): String = """
async function createTempMailAccount() {
  const providers = ["https://api.mail.tm", "https://api.mail.gw"];
  let lastError = "سرویس ایمیل موقت موقتاً در دسترس نیست";
  for (const base of providers) {
    try {
      const headers = {
        "Accept": "application/json",
        "Content-Type": "application/json",
        "User-Agent": "Mozilla/5.0 (compatible; MargoBot/3.1)"
      };
      const withSig = (o) => {
        if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
          o.signal = AbortSignal.timeout(7000);
        }
        return o;
      };
      const domRes = await fetch(base + "/domains", withSig({ headers }));
      if (!domRes.ok) {
        lastError = base + " HTTP " + domRes.status;
        continue;
      }
      const domData = await domRes.json().catch(() => null);
      const list = domData?.["hydra:member"] || [];
      const activeDom = list.find(d => d && d.isActive !== false && d.domain) || list[0];
      const domain = activeDom?.domain;
      if (!domain) continue;

      const rand = Math.random().toString(36).substring(2, 10);
      const address = "margo_" + rand + "@" + domain;
      const password = "Mg!" + rand + "99";

      const accRes = await fetch(base + "/accounts", withSig({
        method: "POST",
        headers,
        body: JSON.stringify({ address, password })
      }));
      if (!accRes.ok) {
        lastError = "ساخت حساب ناموفق (" + accRes.status + ")";
        continue;
      }

      const tokRes = await fetch(base + "/token", withSig({
        method: "POST",
        headers,
        body: JSON.stringify({ address, password })
      }));
      const tokData = await tokRes.json().catch(() => null);
      if (tokData && tokData.token) {
        return { address, token: tokData.token, baseUrl: base };
      }
    } catch (e) {
      lastError = e?.message || String(e);
    }
  }
  throw new Error(lastError);
}

async function handleBotEvent(ctx) {
  const buttons = [
    [{ id: "mail_new", label: "ساخت ایمیل موقت جدید 📧" }],
    [{ id: "mail_inbox", label: "بررسی صندوق ورودی 📥" }, { id: "mail_delete", label: "حذف ایمیل 🗑️" }]
  ];

  if (ctx.buttonId === "mail_delete" || ctx.text === "/delmail") {
    await ctx.kvDel("mail_" + ctx.userId);
    await ctx.reply("🗑️ آدرس ایمیل موقت فعلی پاک شد. برای ساخت آدرس جدید روی دکمه زیر بزنید:", [
      [{ id: "mail_new", label: "ساخت ایمیل موقت جدید 📧" }]
    ]);
    return;
  }

  if (ctx.buttonId === "mail_new" || ctx.text === "/newmail") {
    try {
      const acc = await createTempMailAccount();
      await ctx.kvPut("mail_" + ctx.userId, acc, 86400);
      await ctx.reply(
        "✅ ایمیل موقت واقعی شما ساخته شد:\n\n" + acc.address + "\n\nبرای دیدن پیام‌ها و کدهای تایید روی «بررسی صندوق ورودی» بزنید.",
        buttons
      );
    } catch (err) {
      await ctx.reply("⚠️ خطا در ساخت ایمیل موقت: " + (err?.message || String(err)) + "\nلطفاً چند ثانیه بعد دوباره تلاش کنید.", buttons);
    }
    return;
  }

  if (ctx.buttonId === "mail_inbox" || ctx.text === "/inbox") {
    const acc = await ctx.kvGet("mail_" + ctx.userId, null);
    if (!acc || !acc.token) {
      await ctx.reply("ابتدا یک ایمیل موقت بسازید:", buttons);
      return;
    }
    const base = acc.baseUrl || "https://api.mail.tm";
    const withSig = (o) => {
      if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
        o.signal = AbortSignal.timeout(7000);
      }
      return o;
    };
    const msgRes = await fetch(base + "/messages", withSig({
      headers: {
        "Authorization": "Bearer " + acc.token,
        "Accept": "application/json",
        "User-Agent": "Mozilla/5.0 (compatible; MargoBot/3.1)"
      }
    })).catch(() => null);
    if (!msgRes || !msgRes.ok) {
      await ctx.reply("⚠️ اتصال به صندوق ورودی برقرار نشد. می‌توانید یک ایمیل جدید بسازید:", buttons);
      return;
    }
    const msgData = await msgRes.json().catch(() => ({}));
    const list = msgData?.["hydra:member"] || [];
    if (list.length === 0) {
      await ctx.reply("📭 صندوق ورودی (" + acc.address + ") هنوز خالی است.", buttons);
      return;
    }
    const first = list[0];
    const detail = await fetch(base + "/messages/" + first.id, withSig({
      headers: {
        "Authorization": "Bearer " + acc.token,
        "Accept": "application/json"
      }
    })).then(r => r.json()).catch(() => first);

    const preview = list.slice(0, 4).map((m, i) => (i + 1) + ". از: " + (m.from?.address || "نامشخص") + "\nموضوع: " + (m.subject || "(بدون عنوان)")).join("\n\n");
    const rawHtml = Array.isArray(detail.html) ? detail.html.join(" ") : String(detail.html || "");
    const cleanFromHtml = rawHtml.replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
    const bodyText = (detail.text || cleanFromHtml || first.intro || "").slice(0, 1200);
    await ctx.reply(
      "📬 صندوق ایمیل: " + acc.address + "\n\n" + preview + "\n\n📄 متن آخرین ایمیل:\n" + (bodyText || "(محتوای متنی ندارد)"),
      buttons
    );
    return;
  }

  const existing = await ctx.kvGet("mail_" + ctx.userId, null);
  const currentInfo = existing ? ("\n\n📩 ایمیل فعلی شما:\n" + existing.address) : "";
  await ctx.reply("📧 ربات ایمیل موقت واقعی (Mail.tm / Mail.gw)" + currentInfo, buttons);
}
""".trimIndent()

    private fun musicFinderHandler(): String = """
function normalizeSearchText(q) {
  return String(q || "").replace(/ي/g, "ی").replace(/ك/g, "ک").trim();
}

async function searchMusicTracks(query) {
  const clean = normalizeSearchText(query);
  const headers = { "Accept": "application/json", "User-Agent": "Mozilla/5.0 (compatible; MargoBot/3.1)" };
  const safeFetch = async (url) => {
    const opts = { headers };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      opts.signal = AbortSignal.timeout(6500);
    }
    const r = await fetch(url, opts);
    return r.ok ? await r.json().catch(() => null) : null;
  };

  const [dzData, itData] = await Promise.all([
    safeFetch("https://api.deezer.com/search?q=" + encodeURIComponent(clean) + "&limit=5").catch(() => null),
    safeFetch("https://itunes.apple.com/search?term=" + encodeURIComponent(clean) + "&media=music&limit=5").catch(() => null)
  ]);

  const merged = [];
  const seen = new Set();

  for (const t of (dzData?.data || [])) {
    const title = t?.title || t?.title_short;
    const artist = t?.artist?.name || "نامشخص";
    if (!title) continue;
    const key = (title + "_" + artist).toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    merged.push({
      title,
      artist,
      album: t?.album?.title || "-",
      previewUrl: t?.preview || "",
      linkUrl: t?.link || "",
      coverUrl: t?.album?.cover_medium || t?.album?.cover || "",
      source: "Deezer"
    });
  }

  for (const t of (itData?.results || [])) {
    const title = t?.trackName;
    const artist = t?.artistName || "نامشخص";
    if (!title) continue;
    const key = (title + "_" + artist).toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    merged.push({
      title,
      artist,
      album: t?.collectionName || "-",
      previewUrl: t?.previewUrl || "",
      linkUrl: t?.trackViewUrl || "",
      coverUrl: t?.artworkUrl100 || "",
      source: "Apple Music"
    });
  }

  return merged.slice(0, 5);
}

async function handleBotEvent(ctx) {
  if (ctx.buttonId.startsWith("music_pick_")) {
    const idx = Number(ctx.buttonId.replace("music_pick_", ""));
    const list = await ctx.kvGet("music_res_" + ctx.userId, []);
    const item = Array.isArray(list) ? list[idx] : null;
    if (!item) {
      await ctx.reply("نتایج جستجو منقضی شده است. نام آهنگ را دوباره بفرستید.");
      return;
    }
    if (ctx.platform === "telegram" && item.previewUrl) {
      await ctx.sendFile(item.previewUrl, "audio", "🎵 " + item.title + " — " + item.artist);
    }
    const btns = item.linkUrl ? [[{ id: "open_trk", label: "باز کردن در " + item.source + " 🔗", url: item.linkUrl }]] : [];
    await ctx.reply(
      "🎶 " + item.title + "\n👤 خواننده: " + item.artist + "\n💿 آلبوم: " + item.album +
      (item.previewUrl ? ("\n\n🎧 فایل پیش‌نمایش صوتی:\n" + item.previewUrl) : "") +
      (item.coverUrl ? ("\n🖼️ کاور:\n" + item.coverUrl) : ""),
      btns
    );
    return;
  }

  if (ctx.text === "/start" || ctx.text === "/help") {
    await ctx.reply("🎵 به ربات موزیک‌یاب خوش آمدید!\nنام آهنگ یا خواننده (فارسی یا انگلیسی) را ارسال کنید تا از Deezer و Apple Music پیدا کنم و پیش‌نمایش آن را بفرستم.");
    return;
  }

  const query = ctx.text.replace(/^\/music\s*/i, "").trim();
  if (!query) return;

  const items = await searchMusicTracks(query);
  if (items.length === 0) {
    await ctx.reply("😕 نتیجه‌ای برای «" + query + "» پیدا نشد. نام آهنگ یا خواننده را بدون علائم اضافی بفرستید.");
    return;
  }

  await ctx.kvPut("music_res_" + ctx.userId, items, 1800);
  const text = items.map((t, i) =>
    (i + 1) + ". 🎶 " + t.title +
    "\n👤 خواننده: " + t.artist +
    "\n💿 آلبوم: " + t.album +
    (t.previewUrl ? ("\n🎧 پیش‌نمایش: " + t.previewUrl) : "")
  ).join("\n\n");

  const buttons = items.map((t, i) => [
    { id: "music_pick_" + i, label: "🎵 پخش/جزئیات " + (i + 1) + ". " + t.title.slice(0, 22) }
  ]);
  await ctx.reply("🎧 نتایج جستجو برای «" + query + "»:\n\n" + text, buttons);
}
""".trimIndent()

    private fun mediaInfoHandler(): String = """
function extractYoutubeId(rawUrl) {
  const m = String(rawUrl || "").match(/(?:youtube\.com\/(?:watch\?v=|shorts\/|embed\/)|youtu\.be\/)([A-Za-z0-9_-]{11})/i);
  return m ? m[1] : "";
}

async function fetchYoutubeDirectStreams(videoId) {
  if (!videoId) return null;
  const clients = [
    { clientName: "ANDROID", clientVersion: "19.09.37", androidSdkVersion: 30, hl: "fa" },
    { clientName: "IOS", clientVersion: "19.09.3", deviceModel: "iPhone14,3", hl: "fa" }
  ];
  for (const client of clients) {
    try {
      const opts = {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "User-Agent": client.clientName === "ANDROID" ? "com.google.android.youtube/19.09.37 (Linux; U; Android 11) gzip" : "com.google.ios.youtube/19.09.3 (iPhone14,3; U; CPU iOS 15_6 like Mac OS X)"
        },
        body: JSON.stringify({ videoId, context: { client } })
      };
      if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
        opts.signal = AbortSignal.timeout(7000);
      }
      const res = await fetch("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", opts);
      if (!res.ok) continue;
      const data = await res.json().catch(() => null);
      const details = data?.videoDetails || {};
      const sd = data?.streamingData || {};
      const allFormats = [...(sd.formats || []), ...(sd.adaptiveFormats || [])].filter(f => f && f.url);
      const muxedMp4 = (sd.formats || []).filter(f => f.url && String(f.mimeType || "").includes("video/mp4"))
        .sort((a, b) => Number(b.height || 0) - Number(a.height || 0));
      const audioOnly = (sd.adaptiveFormats || []).filter(f => f.url && String(f.mimeType || "").includes("audio/"))
        .sort((a, b) => Number(b.bitrate || 0) - Number(a.bitrate || 0));
      const videoUrl = muxedMp4[0]?.url || allFormats.find(f => String(f.mimeType || "").includes("video/"))?.url || "";
      const audioUrl = audioOnly[0]?.url || "";
      if (videoUrl || audioUrl || details.title) {
        return {
          title: details.title || "",
          author: details.author || "",
          thumbnail: "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg",
          videoUrl,
          audioUrl,
          qualityLabel: muxedMp4[0]?.qualityLabel || (muxedMp4[0]?.height ? (muxedMp4[0].height + "p") : "MP4")
        };
      }
    } catch {}
  }

  try {
    const pipedOpts = { headers: { "Accept": "application/json", "User-Agent": "MargoBot/3.1" } };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      pipedOpts.signal = AbortSignal.timeout(7000);
    }
    const pipedRes = await fetch("https://pipedapi.kavin.rocks/streams/" + encodeURIComponent(videoId), pipedOpts);
    if (pipedRes.ok) {
      const p = await pipedRes.json().catch(() => null);
      const mp4 = (p?.videoStreams || []).find(v => !v.videoOnly && v.url) || (p?.videoStreams || [])[0];
      const aud = (p?.audioStreams || [])[0];
      if (mp4?.url || aud?.url) {
        return {
          title: p?.title || "",
          author: p?.uploader || "",
          thumbnail: p?.thumbnailUrl || ("https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg"),
          videoUrl: mp4?.url || "",
          audioUrl: aud?.url || "",
          qualityLabel: mp4?.quality || "MP4"
        };
      }
    }
  } catch {}
  return null;
}

async function handleBotEvent(ctx) {
  if (ctx.buttonId === "dl_media_video" || ctx.buttonId === "dl_media_audio") {
    const saved = await ctx.kvGet("media_res_" + ctx.userId, null);
    if (!saved) {
      await ctx.reply("اطلاعات لینک منقضی شده است. لینک را دوباره بفرستید.");
      return;
    }
    const isAudio = ctx.buttonId === "dl_media_audio";
    const fileLink = isAudio ? (saved.audioUrl || saved.videoUrl) : (saved.videoUrl || saved.audioUrl);
    if (!fileLink) {
      await ctx.reply("⚠️ لینک دانلود مستقیم برای این ویدیو استخراج نشد. از لینک اصلی یا API اختصاصی استفاده کنید.");
      return;
    }
    if (ctx.platform === "telegram") {
      await ctx.sendFile(fileLink, isAudio ? "audio" : "video", "🎬 " + (saved.title || "رسانه"));
    }
    await ctx.reply(
      (isAudio ? "🎧 لینک دانلود فایل صوتی:\n" : "🎬 لینک دانلود ویدیو (" + (saved.qualityLabel || "MP4") + "):\n") + fileLink,
      [[{ id: "open_dl_media", label: "دانلود مستقیم 🌐", url: fileLink }]]
    );
    return;
  }

  if (ctx.text === "/start" || ctx.text === "/help") {
    await ctx.reply("🎬 ربات دانلود یوتیوب و اطلاعات رسانه\nلینک یوتیوب، ویمیو یا ساندکلود را بفرستید تا لینک دانلود مستقیم ویدیو (MP4) و فایل صوتی استخراج شود.");
    return;
  }

  const match = (ctx.text || "").match(/https?:\/\/[^\s]+/i);
  if (!match) {
    await ctx.reply("لطفاً یک لینک معتبر (شروع شده با https://) ارسال کنید.");
    return;
  }
  const targetUrl = match[0];

  if (ctx.config.CUSTOM_MEDIA_API && ctx.config.CUSTOM_MEDIA_API.startsWith("http")) {
    const cOpts = {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url: targetUrl })
    };
    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
      cOpts.signal = AbortSignal.timeout(8000);
    }
    const custom = await fetch(ctx.config.CUSTOM_MEDIA_API, cOpts).then(r => r.json()).catch(() => null);
    if (custom && (custom.url || custom.videoUrl)) {
      const dl = custom.videoUrl || custom.url;
      await ctx.reply(
        "🎬 " + (custom.title || "رسانه آماده دانلود است") + "\n🔗 لینک دانلود مستقیم:\n" + dl,
        [[{ id: "open_custom_dl", label: "دانلود مستقیم 🌐", url: dl }]]
      );
      return;
    }
  }

  const ytId = extractYoutubeId(targetUrl);
  const oembedOpts = {};
  if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
    oembedOpts.signal = AbortSignal.timeout(6000);
  }
  const [oembedData, ytInfo] = await Promise.all([
    fetch("https://noembed.com/embed?url=" + encodeURIComponent(targetUrl), oembedOpts).then(r => r.json()).catch(() => ({})),
    ytId ? fetchYoutubeDirectStreams(ytId) : Promise.resolve(null)
  ]);

  const title = ytInfo?.title || oembedData.title || (ytId ? ("YouTube Video " + ytId) : "");
  const author = ytInfo?.author || oembedData.author_name || "";
  const thumbnail = ytInfo?.thumbnail || oembedData.thumbnail_url || "";
  const videoUrl = ytInfo?.videoUrl || "";
  const audioUrl = ytInfo?.audioUrl || "";

  if (!title && !videoUrl) {
    await ctx.reply("⚠️ اطلاعات این لینک قابل استخراج نبود. در صورت نیاز آدرس API پردازش لینک اختصاصی را در تنظیمات ربات ثبت کنید.");
    return;
  }

  await ctx.kvPut("media_res_" + ctx.userId, {
    targetUrl,
    title,
    author,
    thumbnail,
    videoUrl,
    audioUrl,
    qualityLabel: ytInfo?.qualityLabel || "MP4"
  }, 1800);

  const buttons = [];
  if (videoUrl) {
    buttons.push([{ id: "dl_media_video", label: "دریافت ویدیو (" + (ytInfo?.qualityLabel || "MP4") + ") 🎬" }]);
  }
  if (audioUrl) {
    buttons.push([{ id: "dl_media_audio", label: "دریافت فایل صوتی 🎧" }]);
  }
  buttons.push([{ id: "open_src", label: "باز کردن لینک اصلی 🔗", url: targetUrl }]);

  const summary =
    "🎬 " + title + "\n" +
    (author ? ("👤 سازنده: " + author + "\n") : "") +
    (thumbnail ? ("🖼️ کاور: " + thumbnail + "\n") : "") +
    (videoUrl ? ("\n📥 لینک دانلود MP4 آماده است (روی دکمه زیر بزنید)") : "\nℹ️ برای این لینک استریم مستقیم محدود بود؛ از دکمه لینک اصلی یا API اختصاصی استفاده کنید.");
  await ctx.reply(summary, buttons);
}
""".trimIndent()

    private fun channelBroadcasterHandler(): String = """
async function handleBotEvent(ctx) {
  let users = await ctx.kvGet("bc_users", []);
  if (!users.some(u => u.chatId === ctx.chatId)) {
    users.push({ chatId: ctx.chatId, platform: ctx.platform });
    await ctx.kvPut("bc_users", users.slice(-500));
  }

  const rules = await ctx.kvGet("auto_rules", { "سلام": "سلام! چطور می‌تونم کمکتون کنم؟" });

  if (ctx.text === "/start" || ctx.text === "/help") {
    const msg = "📢 ربات مدیریت کانال و پاسخ‌گوی خودکار آماده است!" +
      (ctx.isAdmin() ? "\n\nدستورات ادمین:\n/addrule کلیدواژه | پاسخ\n/rules — لیست قوانین\n/delrule کلیدواژه\n/broadcast متن — ارسال همگانی (" + users.length + " کاربر)\n/post متن — ارسال به کانال تنظیم‌شده" : "");
    await ctx.reply(msg);
    return;
  }

  if (ctx.isAdmin()) {
    if (ctx.text.startsWith("/addrule ")) {
      const parts = ctx.text.replace("/addrule ", "").split("|").map(s => s.trim());
      if (parts.length < 2) {
        await ctx.reply("فرمت: /addrule کلمه | متن پاسخ");
        return;
      }
      rules[parts[0]] = parts[1];
      await ctx.kvPut("auto_rules", rules);
      await ctx.reply("✅ قانون پاسخ خودکار برای «" + parts[0] + "» ذخیره شد.");
      return;
    }
    if (ctx.text === "/rules") {
      const txt = Object.entries(rules).map(([k, v]) => "• " + k + " ⬅️ " + v).join("\n");
      await ctx.reply("📋 قوانین پاسخ خودکار:\n\n" + (txt || "خالی"));
      return;
    }
    if (ctx.text.startsWith("/delrule ")) {
      const key = ctx.text.replace("/delrule ", "").trim();
      delete rules[key];
      await ctx.kvPut("auto_rules", rules);
      await ctx.reply("🗑️ قانون «" + key + "» حذف شد.");
      return;
    }
    if (ctx.text.startsWith("/broadcast ")) {
      const msg = ctx.text.replace("/broadcast ", "").trim();
      let sent = 0;
      for (const u of users.slice(0, 45)) {
        await sendToPlatform(ctx.env, u.platform, u.chatId, "📢 پیام همگانی:\n\n" + msg, [], ctx._outbox);
        sent++;
      }
      await ctx.reply("✅ پیام همگانی برای " + sent + " کاربر ارسال شد.");
      return;
    }
    if (ctx.text.startsWith("/post ")) {
      const target = String(ctx.config.TARGET_CHANNEL_ID || "").trim();
      if (!target) {
        await ctx.reply("⚠️ شناسه کانال مقصد در تنظیمات ربات وارد نشده است.");
        return;
      }
      await ctx.sendTo(target, ctx.text.replace("/post ", "").trim());
      await ctx.reply("✅ پست با موفقیت به کانال " + target + " ارسال شد.");
      return;
    }
  }

  for (const [keyword, replyText] of Object.entries(rules)) {
    if (ctx.text.includes(keyword)) {
      await ctx.reply(replyText);
      return;
    }
  }
}
""".trimIndent()

    private fun entertainmentQuizHandler(): String = """
const HAFEZ_LIST = [
  { poem: "الا یا ایها الساقی ادر کاسا و ناولها / که عشق آسان نمود اول ولی افتاد مشکل‌ها", mean: "در آغاز مسیر ممکن است سختی ببینی، اما با صبر و توکل گشایش بزرگی در راه است." },
  { poem: "یوسف گمگشته بازآید به کنعان غم مخور / کلبه احزان شود روزی گلستان غم مخور", mean: "خبر خوشی در راه است و نگرانی‌هایت به زودی به آرامش و شادی تبدیل می‌شود." },
  { poem: "درخت دوستی بنشان که کام دل به بار آرد / نهال دشمنی برکن که رنج بیشمار آرد", mean: "محبت و بخشش بهترین کلید حل مسئله پیش روی توست." },
  { poem: "شب تاریک و بیم موج و گردابی چنین هایل / کجا دانند حال ما سبکباران ساحل‌ها", mean: "همراهی و همدلی افراد باتجربه مسیر را برایت روشن می‌کند." }
];

const QUIZZES = [
  { q: "پایتخت کشور استرالیا کدام شهر است؟", opts: ["سیدنی", "کانبرا", "ملبورن"], ans: 1 },
  { q: "سیاره سرخ منظومه شمسی کدام است؟", opts: ["مریخ", "زهره", "مشتری"], ans: 0 },
  { q: "کدام زبان برنامه‌نویسی در کلادفلر ورکرز اجرا می‌شود؟", opts: ["جاوااسکریپت", "سوئیفت", "پی‌اچ‌پی"], ans: 0 },
  { q: "بزرگ‌ترین اقیانوس کره زمین کدام است؟", opts: ["اطلس", "هند", "آرام"], ans: 2 }
];

async function handleBotEvent(ctx) {
  const menu = [
    [{ id: "ent_fal", label: "فال حافظ 🌙" }, { id: "ent_quiz", label: "مسابقه اطلاعات عمومی 🧠" }],
    [{ id: "ent_top", label: "جدول امتیازات 🏆" }, { id: "ent_dice", label: "شانس امروز 🎲" }]
  ];

  if (ctx.buttonId === "ent_fal" || ctx.text === "/fal") {
    const f = HAFEZ_LIST[Math.floor(Math.random() * HAFEZ_LIST.length)];
    await ctx.reply("🌙 فال حافظ شما:\n\n«" + f.poem + "»\n\n✨ تعبیر:\n" + f.mean, menu);
    return;
  }

  if (ctx.buttonId === "ent_dice") {
    const num = Math.floor(Math.random() * 100) + 1;
    await ctx.reply("🎲 عدد شانس امروز شما: " + num + " از ۱۰۰!", menu);
    return;
  }

  if (ctx.buttonId === "ent_quiz" || ctx.text === "/quiz") {
    const idx = Math.floor(Math.random() * QUIZZES.length);
    const q = QUIZZES[idx];
    const qButtons = q.opts.map((opt, oi) => [{ id: "qans_" + idx + "_" + oi, label: opt }]);
    await ctx.reply("🧠 سوال مسابقه:\n\n" + q.q, qButtons);
    return;
  }

  if (ctx.buttonId.startsWith("qans_")) {
    const parts = ctx.buttonId.split("_");
    const qIdx = Number(parts[1]);
    const optIdx = Number(parts[2]);
    const q = QUIZZES[qIdx];
    const board = await ctx.kvGet("quiz_board", {});
    const currentScore = board[ctx.userId] || 0;
    if (q && q.ans === optIdx) {
      board[ctx.userId] = currentScore + 10;
      await ctx.kvPut("quiz_board", board);
      await ctx.reply("🎉 آفرین! پاسخ کاملاً درست بود (+۱۰ امتیاز).\nامتیاز کل شما: " + board[ctx.userId], menu);
    } else {
      await ctx.reply("❌ پاسخ نادرست بود! جواب صحیح: " + (q ? q.opts[q.ans] : "-"), menu);
    }
    return;
  }

  if (ctx.buttonId === "ent_top" || ctx.text === "/top") {
    const board = await ctx.kvGet("quiz_board", {});
    const sorted = Object.entries(board).sort((a, b) => b[1] - a[1]).slice(0, 8);
    const txt = sorted.length === 0 ? "هنوز امتیازی ثبت نشده است." : sorted.map(([uid, sc], i) => (i + 1) + ". کاربر " + uid.slice(-4) + " — " + sc + " امتیاز").join("\n");
    await ctx.reply("🏆 جدول برترین‌های مسابقه:\n\n" + txt, menu);
    return;
  }

  await ctx.reply("🎭 به ربات سرگرمی، فال و مسابقه خوش آمدید!", menu);
}
""".trimIndent()

    private fun forceJoinReferralHandler(): String = """
async function checkTelegramMembership(env, channel, userId) {
  if (!env.TG_TOKEN || !channel) return true;
  const res = await tgCall(env.TG_TOKEN, "getChatMember", { chat_id: channel, user_id: Number(userId) });
  const status = res?.result?.status;
  return ["creator", "administrator", "member", "restricted"].includes(status);
}

async function handleBotEvent(ctx) {
  const channel = String(ctx.config.REQUIRED_CHANNEL || "").trim();

  if (ctx.text.startsWith("/start ref_")) {
    const referrerId = ctx.text.replace("/start ref_", "").trim();
    if (referrerId && referrerId !== ctx.userId) {
      const invitedKey = "invited_" + ctx.userId;
      const already = await ctx.kvGet(invitedKey, false);
      if (!already) {
        await ctx.kvPut(invitedKey, true);
        const refs = await ctx.kvGet("refs_" + referrerId, 0);
        await ctx.kvPut("refs_" + referrerId, refs + 1);
        await ctx.sendTo(referrerId, "🎉 یک کاربر جدید با لینک دعوت شما وارد ربات شد! تعداد دعوت‌های شما: " + (refs + 1));
      }
    }
  }

  if (ctx.platform === "telegram" && channel) {
    const joined = await checkTelegramMembership(ctx.env, channel, ctx.userId);
    if (!joined) {
      const cleanChan = channel.replace("@", "");
      await ctx.reply(
        "🔒 برای استفاده از ربات، ابتدا در کانال زیر عضو شوید و سپس دکمه «عضو شدم» را بزنید:",
        [
          [{ id: "open_chan", label: "عضویت در کانال 📢", url: "https://t.me/" + cleanChan }],
          [{ id: "verify_join", label: "عضو شدم ✅" }]
        ]
      );
      return;
    }
  }

  const myRefs = await ctx.kvGet("refs_" + ctx.userId, 0);
  await ctx.reply(
    "✅ دسترسی شما تایید شد!\n\n👥 تعداد دعوت‌های موفق شما: " + myRefs +
    "\n🔗 کد دعوت شما: /start ref_" + ctx.userId,
    [[{ id: "refresh_ref", label: "بروزرسانی آمار دعوت 🔄" }]]
  );
}
""".trimIndent()

    private fun customWorkerHandler(): String = """
async function handleBotEvent(ctx) {
  const greeting = ctx.config.CUSTOM_GREETING || "سلام! من ربات اختصاصی مارگو روی کلادفلر هستم.";

  if (ctx.text === "/start" || ctx.text === "/help" || ctx.buttonId === "btn_home") {
    await ctx.reply(greeting, [
      [{ id: "btn_ping", label: "تست سرعت کلادفلر ⚡" }],
      [{ id: "btn_info", label: "اطلاعات چت من ℹ️" }]
    ]);
    return;
  }

  if (ctx.buttonId === "btn_ping") {
    await ctx.reply("⚡ پونگ! ربات از شبکه لبه کلادفلر با موفقیت پاسخ داد.");
    return;
  }

  if (ctx.buttonId === "btn_info") {
    await ctx.reply("🆔 شناسه چت: " + ctx.chatId + "\n👤 شناسه کاربر: " + ctx.userId + "\n🌐 پلتفرم: " + ctx.platform);
    return;
  }

  await ctx.reply("پیام شما دریافت شد:\n" + ctx.text);
}
""".trimIndent()
}
