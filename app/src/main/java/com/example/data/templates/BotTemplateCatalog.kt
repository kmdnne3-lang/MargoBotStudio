package com.example.data.templates

import com.example.domain.model.BotCategory
import com.example.domain.model.BotConfigField
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotTemplate

object BotTemplateCatalog {

    val allTemplates: List<BotTemplate> = listOf(
        BotTemplate(
            id = "ai_assistant",
            titleFa = "ربات هوش مصنوعی متصل به توکن",
            subtitleFa = "پاسخ‌گویی هوشمند با حافظه گفتگو",
            descriptionFa = "پشتیبانی از Workers AI کلادفلر (بدون نیاز به کلید اضافه)، Gemini API یا OpenAI با ذخیره تاریخچه چت هر کاربر در KV.",
            category = BotCategory.AI,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("حافظه مکالمه در KV", "Workers AI رایگان کلادفلر", "پشتیبانی از Gemini و OpenAI", "دکمه پاک‌سازی گفتگو"),
            configFields = listOf(
                BotConfigField("AI_PROVIDER", "سرویس هوش مصنوعی (cf / gemini / openai)", "cf", defaultValue = "cf"),
                BotConfigField("AI_MODEL", "نام مدل هوش مصنوعی", "@cf/meta/llama-3.1-8b-instruct", defaultValue = "@cf/meta/llama-3.1-8b-instruct"),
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
            subtitleFa = "حذف لینک، ضدفحش و ضداسپم خودکار",
            descriptionFa = "حذف فوری لینک‌ها و آیدی‌ها، محدودیت اسپم (Anti-Flood)، سیستم اخطار سه‌مرحله‌ای با بن خودکار و پنل قفل ادمین.",
            category = BotCategory.MODERATION,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("حذف خودکار لینک و آیدی", "ضد رگبار پیام (Anti-Flood)", "سیستم ۳ اخطار و اخراج", "دستورات /lock و /unlock"),
            configFields = listOf(
                BotConfigField("BAD_WORDS", "کلمات ممنوعه (با کاما جدا کنید)", "تبلیغ,فحش,قمار", defaultValue = "تبلیغ,قمار"),
                BotConfigField("WELCOME_GROUP", "متن خوش‌آمد عضو جدید گروه", "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست.", defaultValue = "خوش آمدی! لطفاً قوانین گروه را رعایت کن و لینک نفرست.")
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "store_panel",
            titleFa = "ربات فروشگاهی با پنل مدیریت کامل",
            subtitleFa = "کاتالوگ محصول، سبد خرید و سفارشات",
            descriptionFa = "فروشگاه کامل در تلگرام و روبیکا با پنل مدیریت ادمین (/admin)، افزودن محصول، سبد خرید، ثبت سفارش و پیگیری کد سفارش.",
            category = BotCategory.COMMERCE,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("پنل مدیریت ادمین داخل ربات", "افزودن و حذف محصول در KV", "سبد خرید و ثبت نهایی", "ارسال سفارش برای ادمین"),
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
            id = "coin_shop",
            titleFa = "ربات فروش سکه و اشتراک با تایید رسید",
            subtitleFa = "کیف پول، بسته‌های خرید و بررسی دستی رسید پرداخت",
            descriptionFa = "کاربر بسته سکه را انتخاب، مبلغ را واریز و رسید را ارسال می‌کند؛ سکه‌ها فقط پس از تایید دستی ادمین و به‌صورت تراکنش یکتا به کیف پول اضافه می‌شود. سیستم ضد شارژ تکراری با شناسه تراکنش.",
            category = BotCategory.COMMERCE,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("کیف پول سکه اختصاصی هر کاربر", "بسته‌های خرید کاملاً قابل تنظیم", "بررسی دستی رسید توسط ادمین (هیچ تایید خودکاری وجود ندارد)", "ضد شارژ تکراری با شناسه یکتای تراکنش", "پنل مدیریت رسیدها و گزارش مالی"),
            configFields = listOf(
                BotConfigField("SHOP_TITLE", "عنوان فروشگاه", "فروشگاه سکه مارگو", defaultValue = "فروشگاه سکه مارگو"),
                BotConfigField("COIN_NAME", "نام واحد ارزش", "سکه", defaultValue = "سکه"),
                BotConfigField("COIN_PACKAGES", "بسته‌های سکه (JSON)", "[{\"id\":\"p1\",\"title\":\"۱۰۰ سکه\",\"coins\":100,\"price\":90000}]", defaultValue = "", isMultiline = true),
                BotConfigField("PAYMENT_INFO", "اطلاعات پرداخت (شماره کارت و...)", "شماره کارت و راهنمای واریز را اینجا بنویسید", defaultValue = "", isMultiline = true)
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "currency_crypto",
            titleFa = "ربات نمایش نرخ دلار، طلا و رمزارز",
            subtitleFa = "قیمت لحظه‌ای ارزها و ماشین‌حساب تبدیل",
            descriptionFa = "دریافت زنده نرخ دلار، یورو، درهم، بیت‌کوین، اتریوم، تون‌کوین و طلا از APIهای معتبر به همراه مبدل ارز (/calc).",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("نرخ لحظه‌ای دلار و ارزهای جهانی", "قیمت زنده بیت‌کوین، TON و طلا", "ماشین‌حساب تبدیل ارز", "دکمه بروزرسانی آنی"),
            configFields = listOf(
                BotConfigField("TOMAN_USD_FALLBACK", "نرخ مرجع دلار به تومان (اختیاری)", "70000", defaultValue = "70000"),
                BotConfigField("CUSTOM_RATE_API", "آدرس JSON نرخ دلخواه (اختیاری)", "", defaultValue = "")
            ),
            isPopular = true
        ),
        BotTemplate(
            id = "file_uploader",
            titleFa = "ربات آپلودر و اشتراک فایل",
            subtitleFa = "ساخت لینک اختصاصی دانلود برای هر فایل",
            descriptionFa = "ادمین فایل، ویدیو، عکس یا سند را برای ربات ارسال می‌کند و لینک اختصاصی دریافت می‌گیرد. کاربران با لینک یا کد، فایل را دانلود می‌کنند.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("ساخت کد و لینک دانلود اختصاصی", "شمارنده تعداد دانلودها", "پشتیبانی از عکس، ویدیو، موزیک و سند", "مدیریت و حذف فایل توسط ادمین"),
            configFields = listOf(
                BotConfigField("BOT_USERNAME_FOR_LINK", "آیدی ربات بدون @ (برای لینک تلگرام)", "my_uploader_bot", defaultValue = "")
            )
        ),
        BotTemplate(
            id = "temp_mail",
            titleFa = "ربات ساخت ایمیل موقت واقعی",
            subtitleFa = "ساخت آدرس ایمیل و دریافت صندوق ورودی",
            descriptionFa = "متصل به سرویس واقعی Mail.tm؛ کاربران با یک کلیک ایمیل موقت واقعی می‌سازند و ایمیل‌های دریافتی را داخل ربات می‌خوانند.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("ایمیل واقعی با Mail.tm API", "مشاهده صندوق ورودی و متن ایمیل", "ساخت ایمیل جدید با یک کلیک", "ذخیره سشن کاربر در KV"),
            configFields = emptyList()
        ),
        BotTemplate(
            id = "music_finder",
            titleFa = "ربات پیدا کردن آهنگ و پیش‌نمایش",
            subtitleFa = "جستجوی نام آهنگ، خواننده و لینک",
            descriptionFa = "با ارسال نام آهنگ یا خواننده (فارسی یا انگلیسی)، مشخصات کامل ترک، آلبوم، کاور و لینک پیش‌نمایش صوتی را پیدا می‌کند.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("جستجوی زنده در iTunes API", "نمایش نام خواننده، آلبوم و سال انتشار", "ارسال لینک پیش‌نمایش آهنگ", "پیشنهاد خودکار نتایج مشابه"),
            configFields = emptyList()
        ),
        BotTemplate(
            id = "media_info",
            titleFa = "ربات تحلیل لینک یوتیوب و رسانه",
            subtitleFa = "استخراج عنوان، کاور و مشخصات لینک",
            descriptionFa = "لینک یوتیوب، ویمیو، ساندکلود یا وب را دریافت کرده و عنوان، سازنده، تصویر کاور و لینک‌های متادیتا را با OEmbed نمایش می‌دهد.",
            category = BotCategory.UTILITY,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("استخراج اطلاعات لینک یوتیوب و ویمیو", "دریافت تصویر کاور با کیفیت", "قابلیت اتصال به سرور پردازش شخصی", "بدون خطا روی لینک‌های کوتاه"),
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
            "coin_shop" -> coinShopHandler()
            else -> customWorkerHandler()
        }
        return "$header\n\n$handlerBody"
    }

    private fun aiAssistantHandler(): String = """
async function handleBotEvent(ctx, env) {
  const cfg = ctx.config;
  const provider = (cfg.AI_PROVIDER || "cf").toLowerCase();
  const model = cfg.AI_MODEL || "@cf/meta/llama-3.1-8b-instruct";
  const systemPrompt = cfg.SYSTEM_PROMPT || "تو یک دستیار هوشمند فارسی‌زبان، دقیق و مودب هستی.";

  if (ctx.buttonId === "clear_chat" || ctx.text === "/clear") {
    await ctx.kvDel("ai_hist_" + ctx.userId);
    await ctx.reply("🧹 حافظه مکالمه شما پاک شد! سوال جدیدتان را بپرسید.", [
      [{ id: "help_ai", label: "راهنما ℹ️" }]
    ]);
    return;
  }

  if (ctx.text === "/start" || ctx.buttonId === "help_ai") {
    await ctx.reply(
      "🤖 سلام! من ربات هوش مصنوعی هستم.\nهر سوالی دارید بنویسید تا پاسخ دهم.\n\nدستور /clear حافظه گفتگو را پاک می‌کند.",
      [[{ id: "clear_chat", label: "شروع گفتگوی جدید 🧹" }]]
    );
    return;
  }

  const prompt = ctx.text;
  if (!prompt) return;

  const history = await ctx.kvGet("ai_hist_" + ctx.userId, []);
  const messages = [
    { role: "system", content: systemPrompt },
    ...history.slice(-8),
    { role: "user", content: prompt }
  ];

  let answer = "";
  if (provider === "gemini" && env.AI_API_KEY) {
    const geminiModel = model.startsWith("@cf") ? "gemini-2.0-flash" : model;
    const res = await fetch(
      "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + env.AI_API_KEY,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemPrompt }] },
          contents: messages.filter(m => m.role !== "system").map(m => ({
            role: m.role === "assistant" ? "model" : "user",
            parts: [{ text: m.content }]
          }))
        })
      }
    );
    const data = await res.json();
    answer = data?.candidates?.[0]?.content?.parts?.[0]?.text || ("خطا از Gemini: " + JSON.stringify(data?.error?.message || "نامشخص"));
  } else if (provider === "openai" && env.AI_API_KEY) {
    const oaiModel = model.startsWith("@cf") ? "gpt-4o-mini" : model;
    const res = await fetch("https://api.openai.com/v1/chat/completions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": "Bearer " + env.AI_API_KEY
      },
      body: JSON.stringify({ model: oaiModel, messages })
    });
    const data = await res.json();
    answer = data?.choices?.[0]?.message?.content || ("خطا از OpenAI: " + JSON.stringify(data?.error?.message || "نامشخص"));
  } else if (env.AI) {
    const aiOut = await env.AI.run(model, { messages });
    answer = aiOut?.response || aiOut?.result?.response || JSON.stringify(aiOut);
  } else {
    answer = "⚠️ سرویس AI کلادفلر متصل نیست یا کلید AI_API_KEY تنظیم نشده است.";
  }

  const nextHistory = [...history.slice(-8), { role: "user", content: prompt }, { role: "assistant", content: answer }];
  await ctx.kvPut("ai_hist_" + ctx.userId, nextHistory, 86400);
  await ctx.reply(answer, [[{ id: "clear_chat", label: "پاک کردن حافظه 🧹" }]]);
}
""".trimIndent()

    private fun anonChatHandler(): String = """
async function handleBotEvent(ctx) {
  var welcome = ctx.config.CHAT_WELCOME || "به ربات چت ناشناس مارگو خوش آمدی! برای پیدا کردن هم‌صحبت دکمه زیر را بزن.";
  var feeCfg = ctx.config.CHAT_JOIN_FEE;
  var joinFee = (feeCfg === undefined || feeCfg === "" || feeCfg === null) ? 1 : Number(feeCfg);
  if (isNaN(joinFee) || joinFee < 0) joinFee = 1;
  var mainButtons = [
    [{ id: "anon_find", label: "جستجوی هم‌صحبت ناشناس 🔍" }],
    [{ id: "anon_profile", label: "پروفایل من 👤" }, { id: "anon_stop", label: "قطع گفتگو ❌" }]
  ];
  var state = await ctx.kvGet("anon_state:" + ctx.uid, null);

  function statusLine() {
    if (state && state.s === "paired") return "وضعیت: در حال گفتگو ✅";
    if (state && state.s === "queued") return "وضعیت: در صف انتظار ⏳";
    return "وضعیت: آزاد ⚪";
  }

  if (ctx.text === "/start" || ctx.buttonId === "anon_home") {
    await ctx.reply(welcome + "\n\n" + (joinFee > 0 ? ("🪙 هزینه شروع هر گفتگوی جدید: " + joinFee + " سکه\n") : "") + statusLine(), mainButtons);
    return;
  }

  if (ctx.buttonId === "anon_profile" || ctx.text === "/profile") {
    var prof = await ctx.kvGet("prof:" + ctx.uid, { chats: 0 });
    var w = await getWallet(ctx.env, ctx.uid);
    await ctx.reply(
      "👤 پروفایل ناشناس شما:\n" +
      "🆔 کد ناشناس: #" + ctx.userId.slice(-5) + "\n" +
      "💬 تعداد گفتگوها: " + (prof.chats || 0) + "\n" +
      "🪙 موجودی سکه: " + w.balance + "\n" +
      statusLine(),
      mainButtons
    );
    return;
  }

  if (ctx.buttonId === "anon_stop" || ctx.text === "/stop") {
    if (state && state.s === "paired") {
      await ctx.kvDel("anon_state:" + ctx.uid);
      await ctx.kvDel("anon_state:" + state.partnerUid);
      var prof1 = await ctx.kvGet("prof:" + ctx.uid, { chats: 0 });
      await ctx.kvPut("prof:" + ctx.uid, { chats: (prof1.chats || 0) + 1 });
      await ctx.sendToUser(state.partnerUid, "❌ مخاطب ناشناس گفتگو را پایان داد.", mainButtons);
      await ctx.reply("✅ گفتگو با موفقیت پایان یافت.", mainButtons);
      return;
    }
    if (state && state.s === "queued") {
      await ctx.kvDel("anon_state:" + ctx.uid);
      var q = await ctx.kvGet("anon_queue", []);
      q = q.filter(function (u) { return u.uid !== ctx.uid; });
      await ctx.kvPut("anon_queue", q);
      await ctx.reply("شما از صف انتظار خارج شدید.", mainButtons);
      return;
    }
    await ctx.reply("شما به کسی متصل نیستید و در صف هم نیستید.", mainButtons);
    return;
  }

  if (ctx.buttonId === "anon_cancel") {
    await ctx.kvDel("anon_state:" + ctx.uid);
    var q2 = await ctx.kvGet("anon_queue", []);
    q2 = q2.filter(function (u) { return u.uid !== ctx.uid; });
    await ctx.kvPut("anon_queue", q2);
    await ctx.reply("جستجو لغو شد.", mainButtons);
    return;
  }

  if (ctx.buttonId === "anon_find" || ctx.text === "/find" || ctx.text === "/next") {
    // prevent multiple simultaneous connections / duplicate queue entries
    if (state && state.s === "paired") {
      await ctx.reply("⚠️ شما هم‌اکنون در یک گفتگو هستید. اول با «قطع گفتگو» آن را تمام کنید.", [
        [{ id: "anon_stop", label: "قطع گفتگو ❌" }]
      ]);
      return;
    }
    if (state && state.s === "queued") {
      await ctx.reply("⏳ شما از قبل در صف انتظار هستید؛ لطفاً کمی صبر کنید.", [
        [{ id: "anon_cancel", label: "لغو جستجو ❌" }]
      ]);
      return;
    }

    var myWallet = await getWallet(ctx.env, ctx.uid);
    if (joinFee > 0 && myWallet.balance < joinFee) {
      await ctx.reply(
        "🪙 برای شروع گفتگوی ناشناس به " + joinFee + " سکه نیاز دارید.\n" +
        "موجودی شما: " + myWallet.balance + " سکه\n\n" +
        "برای شارژ با /support به پشتیبانی پیام دهید یا رسید پرداخت ارسال کنید.",
        [[{ id: "wlt_show", label: "کیف پول من 👛" }, { id: "msg_admin", label: "پشتیبانی ✉️" }]]
      );
      return;
    }

    var queue = await ctx.kvGet("anon_queue", []);
    queue = queue.filter(function (u) { return u.uid !== ctx.uid; });

    var matched = null;
    var candidateIdx = -1;
    for (var i = 0; i < queue.length; i++) {
      var cand = queue[i];
      var candState = await ctx.kvGet("anon_state:" + cand.uid, null);
      if (!candState || candState.s !== "queued") continue; // stale queue entry
      if (joinFee > 0) {
        var candWallet = await getWallet(ctx.env, cand.uid);
        if (candWallet.balance < joinFee) continue; // partner cannot pay the fee
      }
      if (cand.platform === ctx.platform) { matched = cand; candidateIdx = i; break; }
      if (candidateIdx < 0) { matched = cand; candidateIdx = i; }
    }

    if (matched) {
      queue.splice(candidateIdx, 1);
      await ctx.kvPut("anon_queue", queue);
      var sessionId = newId("SES");
      // lock both sides first (write candidate before self)
      await ctx.kvPut("anon_state:" + matched.uid, {
        s: "paired", partnerUid: ctx.uid, partnerChatId: ctx.chatId,
        partnerPlatform: ctx.platform, sessionId: sessionId
      });
      await ctx.kvPut("anon_state:" + ctx.uid, {
        s: "paired", partnerUid: matched.uid, partnerChatId: matched.chatId,
        partnerPlatform: matched.platform, sessionId: sessionId
      });

      // coin fee per side; idempotent transactionId prevents double deduction
      var feeNote = "";
      if (joinFee > 0) {
        var tx1 = await applyTx(ctx.env, {
          transactionId: "CHATFEE:" + ctx.uid + ":" + sessionId,
          type: "chat_fee", userId: ctx.uid, platform: ctx.platform,
          coins: -joinFee, note: "هزینه شروع گفتگوی ناشناس"
        });
        var tx2 = await applyTx(ctx.env, {
          transactionId: "CHATFEE:" + matched.uid + ":" + sessionId,
          type: "chat_fee", userId: matched.uid, platform: matched.platform,
          coins: -joinFee, note: "هزینه شروع گفتگوی ناشناس"
        });
        feeNote = "\n🪙 " + joinFee + " سکه از حساب شما کسر شد.";
        if (tx1.duplicate) feeNote = "";
      }

      var p1 = await ctx.kvGet("prof:" + ctx.uid, { chats: 0 });
      await ctx.kvPut("prof:" + ctx.uid, { chats: (p1.chats || 0) + 1 });
      var p2 = await ctx.kvGet("prof:" + matched.uid, { chats: 0 });
      await ctx.kvPut("prof:" + matched.uid, { chats: (p2.chats || 0) + 1 });

      var chatControls = [
        [{ id: "anon_next", label: "نفر بعدی ⏭️" }, { id: "anon_stop", label: "قطع گفتگو ❌" }],
        [{ id: "anon_profile", label: "پروفایل 👤" }]
      ];
      await ctx.reply("✅ یک مخاطب ناشناس پیدا شد! سلام کن." + feeNote, chatControls);
      await sendToPlatform(ctx.env, matched.platform, matched.chatId, "✅ یک مخاطب ناشناس به شما متصل شد! سلام کن." + (joinFee > 0 ? "\n🪙 " + joinFee + " سکه از حساب شما کسر شد." : ""), chatControls);
      return;
    }

    queue.push({ uid: ctx.uid, chatId: ctx.chatId, platform: ctx.platform, name: ctx.firstName, joinedAt: nowIso() });
    await ctx.kvPut("anon_queue", queue);
    await ctx.kvPut("anon_state:" + ctx.uid, { s: "queued", joinedAt: nowIso() });
    await ctx.reply("⏳ در حال جستجوی مخاطب ناشناس... لطفاً منتظر بمانید.", [[{ id: "anon_cancel", label: "لغو جستجو ❌" }]]);
    return;
  }

  if (state && state.s === "paired") {
    if (ctx.buttonId === "anon_next" || ctx.text === "/next") return; // handled above on next click
    if (ctx.fileId) {
      await sendFileToPlatform(ctx.env, state.partnerPlatform, state.partnerChatId, ctx.fileId, ctx.fileType, ctx.text || "📎 فایل ناشناس");
    } else if (ctx.text) {
      await sendToPlatform(ctx.env, state.partnerPlatform, state.partnerChatId, "💬 مخاطب: " + ctx.text);
    }
    return;
  }

  await ctx.reply("در حال حاضر به کسی متصل نیستید. برای شروع چت روی دکمه زیر بزنید:", mainButtons);
}
""".trimIndent()

    private fun groupGuardHandler(): String = """
async function handleBotEvent(ctx) {
  const settingsKey = "guard_cfg_" + ctx.chatId;
  const settings = await ctx.kvGet(settingsKey, { lockLink: true, lockFlood: true, deletedCount: 0 });
  const badWords = String(ctx.config.BAD_WORDS || "").split(",").map(s => s.trim()).filter(Boolean);

  if (ctx.isNewMember) {
    const welcome = ctx.config.WELCOME_GROUP || "خوش آمدی! لطفاً قوانین گروه را رعایت کن.";
    await ctx.reply("👋 " + welcome);
    return;
  }

  if (!ctx.isGroup && (ctx.text === "/start" || ctx.buttonId === "guard_help")) {
    await ctx.reply(
      "🛡️ ربات ضد تبلیغات و مدیریت گروه فعال است!\n\nکافیست ربات را به گروه تلگرام یا روبیکا اضافه و ادمین کنید.\n\nدستورات ادمین در گروه:\n/lock link — قفل لینک و آیدی\n/unlock link — باز کردن لینک\n/lock flood — قفل رگبار پیام\n/stats — آمار پاک‌سازی گروه"
    );
    return;
  }

  if (ctx.text === "/stats" || ctx.buttonId === "guard_stats") {
    await ctx.reply(
      "📊 آمار محافظت گروه:\n🔗 قفل لینک: " + (settings.lockLink ? "فعال ✅" : "غیرفعال ❌") +
      "\n🌊 ضدرگبار پیام: " + (settings.lockFlood ? "فعال ✅" : "غیرفعال ❌") +
      "\n🗑️ پیام‌های تبلیغاتی حذف‌شده: " + (settings.deletedCount || 0)
    );
    return;
  }

  if (ctx.isAdmin() || ctx.text.startsWith("/lock") || ctx.text.startsWith("/unlock")) {
    if (ctx.text === "/lock link") {
      settings.lockLink = true;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔒 قفل ارسال لینک و آیدی در گروه فعال شد.");
      return;
    }
    if (ctx.text === "/unlock link") {
      settings.lockLink = false;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔓 قفل لینک غیرفعال شد.");
      return;
    }
    if (ctx.text === "/lock flood") {
      settings.lockFlood = true;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔒 قفل ضدرگبار پیام فعال شد.");
      return;
    }
    if (ctx.text === "/unlock flood") {
      settings.lockFlood = false;
      await ctx.kvPut(settingsKey, settings);
      await ctx.reply("🔓 قفل ضدرگبار غیرفعال شد.");
      return;
    }
  }

  if (!ctx.isGroup || ctx.isAdmin()) return;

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
  var shopName = ctx.config.SHOP_NAME || "فروشگاه مارگو";
  var paymentInfo = ctx.config.PAYMENT_INFO || "پس از ثبت سفارش، مبلغ را واریز کرده و تصویر رسید را در همین ربات ارسال کنید. سفارش شما فقط پس از تایید دستی ادمین پردازش و ارسال می‌شود.";
  var products = await ctx.kvGet("store_products", []);
  var cart = await ctx.kvGet("cart:" + ctx.uid, []);

  var userMenu = [
    [{ id: "shop_list", label: "محصولات 🛍️" }, { id: "shop_cart", label: "سبد خرید 🛒 (" + cart.length + ")" }],
    [{ id: "shop_orders", label: "سفارش‌های من 📦" }, { id: "wlt_show", label: "کیف پول 👛" }],
    [{ id: "msg_admin", label: "تماس با ما ✉️" }]
  ];
  if (ctx.isAdmin()) userMenu.push([{ id: "adm_panel", label: "پنل مدیریت 🌐" }]);

  var statusFa = {
    awaiting_payment: "در انتظار پرداخت",
    paid: "پرداخت شد ✅",
    shipped: "ارسال شد 🚚",
    cancelled: "لغو شده ⛔"
  };

  if (ctx.text === "/start" || ctx.buttonId === "shop_home") {
    var startText = "🏪 به " + shopName + " خوش آمدید!\nسبد خرید یا لیست محصولات را از منوی زیر انتخاب کنید.";
    if (ctx.isAdmin() && products.length === 0) {
      startText += "\n\n⚙️ مدیر گرامی: هنوز محصولی ثبت نشده. با دستور زیر اولین محصول را بسازید:\n/addproduct نام محصول | قیمت | توضیحات";
    }
    await ctx.reply(startText, userMenu);
    return;
  }

  if (ctx.buttonId === "shop_list" || ctx.text === "/products") {
    if (products.length === 0) {
      await ctx.reply("هنوز محصولی ثبت نشده است. به‌زودی محصولات اضافه می‌شوند.", userMenu);
      return;
    }
    var rows = products.map(function (p) {
      return [{ id: "buy:" + p.id, label: "🛍️ " + p.name + " — " + p.price + " تومان" }];
    });
    rows.push([{ id: "shop_cart", label: "سبد خرید 🛒 (" + cart.length + ")" }, { id: "shop_home", label: "بازگشت 🔙" }]);
    var listText = products.map(function (p, i) {
      return (i + 1) + ". " + p.name + "\n💰 قیمت: " + p.price + " تومان" + (p.desc ? "\n📝 " + p.desc : "");
    }).join("\n\n");
    await ctx.reply("🛍️ لیست محصولات:\n\n" + listText, rows);
    return;
  }

  if (ctx.buttonId.indexOf("buy:") === 0) {
    var pid = ctx.buttonId.slice(4);
    var item = products.find(function (p) { return p.id === pid; });
    if (!item) {
      await ctx.reply("محصول یافت نشد؛ شاید حذف شده باشد.", userMenu);
      return;
    }
    cart.push({ id: item.id, name: item.name, price: Number(item.price) || 0 });
    await ctx.kvPut("cart:" + ctx.uid, cart);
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
    var total = cart.reduce(function (acc, it) { return acc + (Number(it.price) || 0); }, 0);
    var summary = cart.map(function (it, idx) { return (idx + 1) + ". " + it.name + " — " + it.price + " تومان"; }).join("\n");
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
    await ctx.kvDel("cart:" + ctx.uid);
    await ctx.reply("🗑️ سبد خرید خالی شد.", userMenu);
    return;
  }

  if (ctx.buttonId === "shop_checkout") {
    if (cart.length === 0) {
      await ctx.reply("سبد خرید خالی است.", userMenu);
      return;
    }
    var total2 = cart.reduce(function (acc, it) { return acc + (Number(it.price) || 0); }, 0);
    var oid = newId("ORD");
    var order = {
      order_id: oid,
      user_id: ctx.uid,
      name: ctx.firstName,
      platform: ctx.platform,
      chat_id: ctx.chatId,
      items: cart,
      total: total2,
      status: "awaiting_payment",
      created_at: nowIso()
    };
    await ctx.kvPut("order:" + oid, order);
    var oidx = await ctx.kvGet("orders", []);
    oidx.unshift({ order_id: oid, user_id: ctx.uid, name: ctx.firstName, total: total2, status: "awaiting_payment", created_at: order.created_at });
    await ctx.kvPut("orders", oidx.slice(0, 300));
    await ctx.kvDel("cart:" + ctx.uid);

    var itemNames = cart.map(function (c) { return c.name; }).join("، ");
    await ctx.reply(
      "🎉 سفارش شما با کد " + oid + " ثبت شد!\n" +
      "📦 اقلام: " + itemNames + "\n💰 مبلغ: " + total2 + " تومان\n\n" + paymentInfo,
      [
        [{ id: "pay:" + oid, label: "ارسال رسید پرداخت 💳" }],
        [{ id: "shop_orders", label: "سفارش‌های من 📦" }]
      ]
    );
    await ctx.notifyAdmin(
      "🔔 سفارش جدید ثبت شد (در انتظار پرداخت)\n" +
      "کد: " + oid + "\nمشتری: " + ctx.firstName + " (" + ctx.uid + ")\n" +
      "مبلغ: " + total2 + " تومان\nاقلام: " + itemNames
    );
    return;
  }

  if (ctx.buttonId.indexOf("pay:") === 0) {
    var oid2 = ctx.buttonId.slice(4);
    var order2 = await ctx.kvGet("order:" + oid2, null);
    if (!order2 || order2.user_id !== ctx.uid) {
      await ctx.reply("سفارش یافت نشد یا متعلق به شما نیست.", userMenu);
      return;
    }
    if (order2.status !== "awaiting_payment") {
      await ctx.reply("وضعیت فعلی این سفارش: " + (statusFa[order2.status] || order2.status), userMenu);
      return;
    }
    await ctx.startReceipt({ type: "order", orderId: oid2 }, order2.total, "ارسال رسید پرداخت سفارش " + oid2);
    return;
  }

  if (ctx.buttonId === "shop_orders" || ctx.text === "/myorders") {
    var oidx2 = await ctx.kvGet("orders", []);
    var mine = oidx2.filter(function (o) { return o.user_id === ctx.uid; }).slice(0, 8);
    if (mine.length === 0) {
      await ctx.reply("شما هنوز سفارشی ثبت نکرده‌اید.", userMenu);
      return;
    }
    var lines = mine.map(function (o) { return "📦 " + o.order_id + " | " + o.total + " تومان | " + (statusFa[o.status] || o.status); });
    var payRows = mine.filter(function (o) { return o.status === "awaiting_payment"; }).map(function (o) {
      return [{ id: "pay:" + o.order_id, label: "💳 ارسال رسید " + o.order_id }];
    });
    payRows.push([{ id: "shop_home", label: "منو 🔙" }]);
    await ctx.reply("سفارش‌های اخیر شما:\n\n" + lines.join("\n"), payRows);
    return;
  }

  // ---------- admin commands ----------
  if (ctx.text.startsWith("/addproduct ") && ctx.isAdmin()) {
    var parts = ctx.text.replace("/addproduct ", "").split("|").map(function (s) { return s.trim(); });
    if (parts.length < 2 || !parts[0] || !Number(parts[1])) {
      await ctx.reply("فرمت صحیح:\n/addproduct نام محصول | قیمت (تومان) | توضیحات");
      return;
    }
    var np = { id: newId("PRD"), name: parts[0], price: Number(parts[1]), desc: parts[2] || "" };
    products.push(np);
    await ctx.kvPut("store_products", products);
    await ctx.reply("✅ محصول «" + np.name + "» با کد " + np.id + " و قیمت " + np.price + " تومان اضافه شد.", userMenu);
    return;
  }

  if (ctx.text.startsWith("/delproduct ") && ctx.isAdmin()) {
    var pid2 = ctx.text.replace("/delproduct ", "").trim();
    var next = products.filter(function (p) { return p.id !== pid2; });
    if (next.length === products.length) {
      await ctx.reply("محصولی با این کد پیدا نشد.");
      return;
    }
    await ctx.kvPut("store_products", next);
    await ctx.reply("🗑️ محصول " + pid2 + " حذف شد.", userMenu);
    return;
  }

  if ((ctx.text === "/orders" || ctx.buttonId === "admin_orders") && ctx.isAdmin()) {
    var oidx3 = await ctx.kvGet("orders", []);
    if (oidx3.length === 0) {
      await ctx.reply("هنوز سفارشی ثبت نشده است.", userMenu);
      return;
    }
    var adminLines = oidx3.slice(0, 10).map(function (o) {
      return "🔹 " + o.order_id + " | " + o.total + " ت | " + (statusFa[o.status] || o.status) + " | " + (o.name || o.user_id);
    });
    var adminRows = oidx3.filter(function (o) { return o.status === "paid"; }).slice(0, 5).map(function (o) {
      return [{ id: "ord:" + o.order_id + ":ship", label: "🚚 ارسال " + o.order_id }];
    });
    adminRows.push([{ id: "adm_panel", label: "پنل مدیریت 🌐" }]);
    await ctx.reply("📋 آخرین سفارش‌ها:\n\n" + adminLines.join("\n") + "\n\nسفارش‌های «پرداخت‌شده» را با دکمه زیر ارسال‌شده علامت بزنید:", adminRows);
    return;
  }

  if (ctx.text === "/help" && ctx.isAdmin()) {
    await ctx.reply(
      "⚙️ راهنمای مدیر فروشگاه:\n" +
      "/addproduct نام | قیمت | توضیح — افزودن محصول\n" +
      "/delproduct کد — حذف محصول\n" +
      "/orders — لیست سفارش‌ها و علامت ارسال\n" +
      "/panel — باز کردن پنل وب مدیریت",
      userMenu
    );
    return;
  }

  await ctx.reply("از منوی زیر انتخاب کنید:", userMenu);
}
""".trimIndent()

    private fun supportTicketHandler(): String = """
async function handleBotEvent(ctx) {
  var header = ctx.config.SUPPORT_HEADER || "به مرکز پشتیبانی خوش آمدید. مشکل یا سوال خود را ثبت کنید تا به‌سرعت پاسخ داده شود.";

  if (ctx.text === "/start" || ctx.buttonId === "sup_home") {
    var buttons = ticketMenuButtons();
    if (ctx.isAdmin()) buttons.push([{ id: "sup_admin_list", label: "مدیریت تیکت‌ها 🛠️" }]);
    await ctx.reply("🎧 " + header + "\n\nهر تیکت یک شماره یکتا (TICKET-XXXXX) می‌گیرد و پاسخ پشتیبانی در همین چت ارسال می‌شود.", buttons);
    return;
  }

  if ((ctx.buttonId === "sup_admin_list" || ctx.text === "/tickets") && ctx.isAdmin()) {
    var idx = await ctx.kvGet("tickets", []);
    var active = idx.filter(function (t) { return t.status !== "closed"; }).slice(0, 10);
    if (active.length === 0) {
      await ctx.reply("✅ هیچ تیکت بازی وجود ندارد.");
      return;
    }
    var detail = [];
    for (var i = 0; i < active.length; i++) {
      var t = await ctx.kvGet("ticket:" + active[i].ticket_id, active[i]);
      var lastMsg = (t.messages && t.messages.length) ? t.messages[t.messages.length - 1].text : "";
      detail.push("🎫 " + t.ticket_id + " [" + t.status + "] — " + (t.name || t.user_id) + "\n" + String(lastMsg).slice(0, 120));
    }
    await ctx.reply(
      "📋 تیکت‌های فعال:\n\n" + detail.join("\n\n") +
      "\n\nبرای پاسخ از پنل مدیریت (/panel) استفاده کنید یا بنویسید:\n/reply TICKET-00001 متن پاسخ",
      [[{ id: "adm_panel", label: "پنل مدیریت 🌐" }]]
    );
    return;
  }

  if (ctx.text.startsWith("/reply ") && ctx.isAdmin()) {
    var rest = ctx.text.replace("/reply ", "").trim();
    var spaceIdx = rest.indexOf(" ");
    if (spaceIdx <= 0) {
      await ctx.reply("فرمت صحیح:\n/reply TICKET-00001 متن پاسخ");
      return;
    }
    var tid = rest.slice(0, spaceIdx).trim();
    var replyMsg = rest.slice(spaceIdx + 1).trim();
    var res = await ticketAdminReply(ctx.env, tid, replyMsg);
    if (res.ok) {
      await ctx.reply("✅ پاسخ برای تیکت " + tid + " ثبت و به کاربر ارسال شد.");
    } else {
      await ctx.reply("تیکت " + tid + " یافت نشد.");
    }
    return;
  }

  if (ctx.text && !ctx.buttonId) {
    var newTid = await ctx.ticketCreate(ctx.text);
    await ctx.reply(
      "✅ تیکت شما با شماره " + newTid + " ثبت شد.\n" +
      "وضعیت: open\nپاسخ پشتیبانی در همین چت ارسال می‌شود.",
      [[{ id: "tktu:" + newTid + ":close", label: "بستن تیکت ✅" }]]
    );
    return;
  }

  await ctx.reply("برای ثبت درخواست، پیام خود را بنویسید یا از منوی زیر استفاده کنید:", ticketMenuButtons());
}
""".trimIndent()

    private fun currencyCryptoHandler(): String = """
async function fetchRates(cfg) {
  const usdToman = Number(cfg.TOMAN_USD_FALLBACK || 70000);
  const [fxRes, cgRes] = await Promise.all([
    fetch("https://open.er-api.com/v6/latest/USD").then(r => r.json()).catch(() => null),
    fetch("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,the-open-network,tether,pax-gold&vs_currencies=usd").then(r => r.json()).catch(() => null)
  ]);

  let customNotice = "";
  if (cfg.CUSTOM_RATE_API && cfg.CUSTOM_RATE_API.startsWith("http")) {
    const customData = await fetch(cfg.CUSTOM_RATE_API).then(r => r.json()).catch(() => null);
    if (customData) customNotice = "\n🔌 منبع اختصاصی متصل است";
  }

  const rates = fxRes?.rates || {};
  const eurPerUsd = rates.EUR || 0.92;
  const gbpPerUsd = rates.GBP || 0.78;
  const aedPerUsd = rates.AED || 3.6725;
  const tryPerUsd = rates.TRY || 34.5;

  const btc = cgRes?.bitcoin?.usd || 0;
  const eth = cgRes?.ethereum?.usd || 0;
  const ton = cgRes?.["the-open-network"]?.usd || 0;
  const goldOz = cgRes?.["pax-gold"]?.usd || 0;

  return { usdToman, eurPerUsd, gbpPerUsd, aedPerUsd, tryPerUsd, btc, eth, ton, goldOz, customNotice };
}

async function handleBotEvent(ctx) {
  const buttons = [
    [{ id: "rate_refresh", label: "بروزرسانی نرخ لحظه‌ای 🔄" }],
    [{ id: "rate_calc_help", label: "راهنمای تبدیل ارز 🧮" }]
  ];

  if (ctx.buttonId === "rate_calc_help") {
    await ctx.reply("🧮 برای محاسبه قیمت به تومان بنویسید:\n/calc 100\nیا مثلاً:\n/calc 0.5 BTC", buttons);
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
async function handleBotEvent(ctx) {
  const botUser = String(ctx.config.BOT_USERNAME_FOR_LINK || "").replace("@", "").trim();

  if (ctx.text.startsWith("/start file_")) {
    const code = ctx.text.replace("/start file_", "").trim();
    const record = await ctx.kvGet("file_" + code, null);
    if (!record) {
      await ctx.reply("❌ فایل مورد نظر یافت نشد یا حذف شده است.");
      return;
    }
    record.downloads = (record.downloads || 0) + 1;
    await ctx.kvPut("file_" + code, record);
    await ctx.sendFile(record.fileId, record.fileType, "📁 " + (record.name || "فایل") + "\n⬇️ تعداد دریافت: " + record.downloads);
    return;
  }

  if (ctx.text.startsWith("/get ")) {
    const code = ctx.text.replace("/get ", "").trim();
    const record = await ctx.kvGet("file_" + code, null);
    if (!record) {
      await ctx.reply("❌ فایلی با کد " + code + " پیدا نشد.");
      return;
    }
    record.downloads = (record.downloads || 0) + 1;
    await ctx.kvPut("file_" + code, record);
    await ctx.sendFile(record.fileId, record.fileType, "📁 " + (record.name || "فایل") + "\n⬇️ تعداد دریافت: " + record.downloads);
    return;
  }

  if (ctx.fileId && (ctx.isAdmin() || !ctx.env.ADMIN_CHAT_ID)) {
    const code = Math.random().toString(36).substring(2, 8).toUpperCase();
    await ctx.kvPut("file_" + code, {
      fileId: ctx.fileId,
      fileType: ctx.fileType || "document",
      name: ctx.fileName || "فایل آپلودی",
      downloads: 0,
      uploadedAt: Date.now()
    });
    const tgLink = botUser ? "\n🔗 لینک تلگرام:\nhttps://t.me/" + botUser + "?start=file_" + code : "";
    await ctx.reply("✅ فایل ذخیره شد!\n🔑 کد دریافت فایل: " + code + "\nدستور دریافت: /get " + code + tgLink);
    return;
  }

  if (ctx.text.startsWith("/delfile ") && ctx.isAdmin()) {
    const code = ctx.text.replace("/delfile ", "").trim();
    await ctx.kvDel("file_" + code);
    await ctx.reply("🗑️ فایل " + code + " حذف شد.");
    return;
  }

  await ctx.reply(
    "📤 ربات آپلودر و اشتراک فایل\n" +
    "• ادمین کافیست هر فایل، عکس یا ویدیویی بفرستد تا لینک/کد دانلود بسازد.\n" +
    "• برای دریافت فایل دستور زیر را بفرستید:\n/get CODE"
  );
}
""".trimIndent()

    private fun tempMailHandler(): String = """
async function createMailTmAccount() {
  const domRes = await fetch("https://api.mail.tm/domains");
  const domData = await domRes.json();
  const domain = domData?.["hydra:member"]?.[0]?.domain;
  if (!domain) throw new Error("دامنه ایمیل در دسترس نیست");

  const rand = Math.random().toString(36).substring(2, 10);
  const address = "margo_" + rand + "@" + domain;
  const password = "Mg!" + rand + "99";

  const accRes = await fetch("https://api.mail.tm/accounts", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ address, password })
  });
  if (!accRes.ok) throw new Error("ساخت حساب ایمیل ناموفق بود");

  const tokRes = await fetch("https://api.mail.tm/token", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ address, password })
  });
  const tokData = await tokRes.json();
  return { address, token: tokData.token };
}

async function handleBotEvent(ctx) {
  const buttons = [
    [{ id: "mail_new", label: "ساخت ایمیل موقت جدید 📧" }],
    [{ id: "mail_inbox", label: "بررسی صندوق ورودی 📥" }]
  ];

  if (ctx.buttonId === "mail_new" || ctx.text === "/newmail") {
    const acc = await createMailTmAccount();
    await ctx.kvPut("mail_" + ctx.userId, acc, 86400);
    await ctx.reply("✅ ایمیل موقت واقعی شما ساخته شد:\n\n" + acc.address + "\n\nبرای دیدن پیام‌های دریافتی روی «بررسی صندوق ورودی» بزنید.", buttons);
    return;
  }

  if (ctx.buttonId === "mail_inbox" || ctx.text === "/inbox") {
    const acc = await ctx.kvGet("mail_" + ctx.userId, null);
    if (!acc || !acc.token) {
      await ctx.reply("ابتدا یک ایمیل موقت بسازید:", buttons);
      return;
    }
    const msgRes = await fetch("https://api.mail.tm/messages", {
      headers: { "Authorization": "Bearer " + acc.token }
    });
    const msgData = await msgRes.json();
    const list = msgData?.["hydra:member"] || [];
    if (list.length === 0) {
      await ctx.reply("📭 صندوق ورودی (" + acc.address + ") هنوز خالی است.", buttons);
      return;
    }
    const first = list[0];
    const detail = await fetch("https://api.mail.tm/messages/" + first.id, {
      headers: { "Authorization": "Bearer " + acc.token }
    }).then(r => r.json()).catch(() => first);

    const preview = list.slice(0, 4).map((m, i) => (i + 1) + ". از: " + (m.from?.address || "نامشخص") + "\nموضوع: " + (m.subject || "(بدون عنوان)")).join("\n\n");
    const bodyText = (detail.text || "").slice(0, 1200);
    await ctx.reply(
      "📬 صندوق ایمیل: " + acc.address + "\n\n" + preview + "\n\n📄 متن آخرین ایمیل:\n" + (bodyText || "(محتوای متنی ندارد)"),
      buttons
    );
    return;
  }

  const existing = await ctx.kvGet("mail_" + ctx.userId, null);
  const currentInfo = existing ? ("\n\nایمیل فعلی شما:\n" + existing.address) : "";
  await ctx.reply("📧 ربات ایمیل موقت واقعی (Mail.tm)" + currentInfo, buttons);
}
""".trimIndent()

    private fun musicFinderHandler(): String = """
async function handleBotEvent(ctx) {
  if (ctx.text === "/start") {
    await ctx.reply("🎵 به ربات موزیک‌یاب خوش آمدید!\nنام آهنگ یا خواننده (فارسی یا انگلیسی) را ارسال کنید تا مشخصات و پیش‌نمایش آن را پیدا کنم.");
    return;
  }

  const query = ctx.text.replace(/^\/music\s*/i, "").trim();
  if (!query) return;

  const url = "https://itunes.apple.com/search?term=" + encodeURIComponent(query) + "&media=music&limit=5";
  const res = await fetch(url);
  const data = await res.json().catch(() => ({ results: [] }));
  const items = data.results || [];

  if (items.length === 0) {
    await ctx.reply("😕 نتیجه‌ای برای «" + query + "» پیدا نشد. نام خواننده یا ترک را دقیق‌تر بنویسید.");
    return;
  }

  const text = items.map((t, i) =>
    (i + 1) + ". 🎶 " + (t.trackName || "Unknown") +
    "\n👤 خواننده: " + (t.artistName || "Unknown") +
    "\n💿 آلبوم: " + (t.collectionName || "-") +
    (t.previewUrl ? ("\n🎧 پیش‌نمایش صوتی:\n" + t.previewUrl) : "")
  ).join("\n\n");

  const buttons = items[0]?.trackViewUrl
    ? [[{ id: "open_track", label: "مشاهده در Apple Music 🔗", url: items[0].trackViewUrl }]]
    : [];
  await ctx.reply("🎧 نتایج جستجو برای «" + query + "»:\n\n" + text, buttons);
}
""".trimIndent()

    private fun mediaInfoHandler(): String = """
async function handleBotEvent(ctx) {
  if (ctx.text === "/start") {
    await ctx.reply("🎬 ربات تحلیل و اطلاعات لینک رسانه\nلینک یوتیوب، ویمیو، ساندکلود یا هر صفحه وب را ارسال کنید تا عنوان، نویسنده، کاور و اطلاعات آن استخراج شود.");
    return;
  }

  const match = (ctx.text || "").match(/https?:\/\/[^\s]+/i);
  if (!match) {
    await ctx.reply("لطفاً یک لینک معتبر (شروع شده با https://) ارسال کنید.");
    return;
  }
  const targetUrl = match[0];

  const oembedRes = await fetch("https://noembed.com/embed?url=" + encodeURIComponent(targetUrl));
  const data = await oembedRes.json().catch(() => ({}));

  if (ctx.config.CUSTOM_MEDIA_API && ctx.config.CUSTOM_MEDIA_API.startsWith("http")) {
    const custom = await fetch(ctx.config.CUSTOM_MEDIA_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url: targetUrl })
    }).then(r => r.json()).catch(() => null);
    if (custom && custom.url) {
      await ctx.reply("🎬 " + (data.title || "رسانه آماده است") + "\n🔗 لینک پردازش‌شده:\n" + custom.url);
      return;
    }
  }

  if (data.title) {
    const summary =
      "🎬 اطلاعات لینک شناسایی‌شده:\n" +
      "📌 عنوان: " + data.title + "\n" +
      (data.author_name ? ("👤 سازنده: " + data.author_name + "\n") : "") +
      (data.provider_name ? ("🌐 پلتفرم: " + data.provider_name + "\n") : "") +
      (data.thumbnail_url ? ("🖼️ تصویر کاور:\n" + data.thumbnail_url + "\n") : "");
    await ctx.reply(summary, [[{ id: "open_src", label: "باز کردن لینک اصلی 🔗", url: targetUrl }]]);
  } else {
    await ctx.reply("⚠️ متادیتای OEmbed برای این لینک در دسترس نبود. در صورت نیاز می‌توانید آدرس API اختصاصی خود را در تنظیمات ربات ثبت کنید.");
  }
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

  if (ctx.text === "/start") {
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
        await sendToPlatform(ctx.env, u.platform, u.chatId, "📢 پیام همگانی:\n\n" + msg);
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

  if (ctx.text === "/start" || ctx.buttonId === "btn_home") {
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

    private fun coinShopHandler(): String = """
async function handleBotEvent(ctx) {
  var title = ctx.config.SHOP_TITLE || "فروشگاه سکه مارگو";
  var coinName = ctx.config.COIN_NAME || "سکه";
  var payInfo = String(ctx.config.PAYMENT_INFO || "").trim();
  var packages = [];
  try {
    packages = JSON.parse(String(ctx.config.COIN_PACKAGES || "[]"));
  } catch (e) {
    packages = [];
  }
  if (!Array.isArray(packages)) packages = [];
  packages = packages.filter(function (p) { return p && p.id && Number(p.coins) > 0 && Number(p.price) > 0; });

  var menu = [
    [{ id: "pkg_list", label: "بسته‌های " + coinName + " 🪙" }],
    [{ id: "wlt_show", label: "کیف پول من 👛" }],
    [{ id: "msg_admin", label: "پشتیبانی ✉️" }]
  ];
  if (ctx.isAdmin()) menu.push([{ id: "adm_panel", label: "پنل مدیریت 🌐" }]);

  if (ctx.text === "/start" || ctx.buttonId === "shop_home") {
    var w = await getWallet(ctx.env, ctx.uid);
    await ctx.reply(
      "🪙 به " + title + " خوش آمدید!\n" +
      "موجودی فعلی شما: " + w.balance + " " + coinName + "\n\n" +
      "یک بسته را انتخاب کنید، مبلغ را واریز کنید و رسید را در ربات ارسال کنید. " + coinName + "ها فقط پس از تایید دستی ادمین به کیف پول شما اضافه می‌شود.",
      menu
    );
    return;
  }

  if (packages.length === 0) {
    if (ctx.isAdmin()) {
      await ctx.reply(
        "⚙️ مدیر گرامی: هنوز بسته‌ای تعریف نشده است.\n" +
        "در تنظیمات ورکر، متغیر COIN_PACKAGES را با ساختار زیر پر کنید:\n\n" +
        '[{"id":"p1","title":"۱۰۰ سکه","coins":100,"price":90000}]',
        menu
      );
    } else {
      await ctx.reply("⏳ فروشگاه به‌زودی راه‌اندازی می‌شود.", menu);
    }
    return;
  }

  if (ctx.buttonId === "pkg_list" || ctx.text === "/packages") {
    var rows = packages.map(function (p) {
      return [{ id: "buypkg:" + p.id, label: "🪙 " + p.title + " — " + p.price + " تومان" }];
    });
    rows.push([{ id: "wlt_show", label: "کیف پول من 👛" }, { id: "shop_home", label: "منو 🔙" }]);
    var list = packages.map(function (p) {
      return "• " + p.title + "\n  تعداد: " + p.coins + " " + coinName + " | قیمت: " + p.price + " تومان";
    }).join("\n\n");
    await ctx.reply("🪙 بسته‌های موجود:\n\n" + list, rows);
    return;
  }

  if (ctx.buttonId.indexOf("buypkg:") === 0) {
    var pkg = packages.find(function (p) { return p.id === ctx.buttonId.slice(7); });
    if (!pkg) {
      await ctx.reply("بسته یافت نشد؛ شاید تغییر کرده باشد.", menu);
      return;
    }
    var payText = payInfo ? payInfo : "⚠️ راهنمای پرداخت هنوز توسط مدیر تنظیم نشده است؛ با پشتیبانی تماس بگیرید.";
    await ctx.reply(
      "🧾 بسته انتخابی: " + pkg.title + "\n" +
      "تعداد: " + pkg.coins + " " + coinName + "\n" +
      "💰 مبلغ: " + pkg.price + " تومان\n\n" +
      "روش پرداخت:\n" + payText,
      [[{ id: "paypkg:" + pkg.id, label: "ارسال رسید پرداخت 💳" }], [{ id: "pkg_list", label: "بسته‌های دیگر 🔙" }]]
    );
    return;
  }

  if (ctx.buttonId.indexOf("paypkg:") === 0) {
    var pkg2 = packages.find(function (p) { return p.id === ctx.buttonId.slice(7); });
    if (!pkg2) {
      await ctx.reply("بسته یافت نشد.", menu);
      return;
    }
    await ctx.startReceipt({ type: "coins", coins: Number(pkg2.coins), packageId: pkg2.id }, Number(pkg2.price), "خرید بسته «" + pkg2.title + "»");
    return;
  }

  await ctx.reply("از منوی زیر انتخاب کنید:", menu);
}
""".trimIndent()
}
