package com.example.data.templates

import com.example.domain.model.BotCategory
import com.example.domain.model.BotConfigField
import com.example.domain.model.BotPlatform
import com.example.domain.model.BotTemplate
import org.json.JSONObject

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
            subtitleFa = "صف انتظار، اتصال تصادفی، کیف پول سکه و فروشگاه خرید سکه",
            descriptionFa = "کاربران را در صف KV به صورت ناشناس به هم متصل می‌کند؛ همراه با دکمه نفر بعدی، قطع مکالمه، پروفایل، کیف پول سکه، خرید سکه با سفارش و رسید و تایید پرداخت در پنل مدیریت.",
            category = BotCategory.SOCIAL,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("صف اتصال لحظه‌ای در KV", "ارسال ناشناس پیام و فایل", "قطع گفتگو و نفر بعدی", "پروفایل کاربر و آمار", "کیف پول سکه و مصرف سکه در هر گفتگو", "خرید سکه با سفارش و رسید و تایید ادمین", "پنل مدیریت خرید سکه و بسته‌ها", "تاریخچه تراکنش‌ها با شفافیت کامل"),
            configFields = listOf(
                BotConfigField("WELCOME_TEXT", "پیام خوش‌آمدگویی چت ناشناس", "به ربات چت ناشناس خوش آمدی! برای شروع روی دکمه جستجو بزن.", defaultValue = "به ربات چت ناشناس خوش آمدی! برای شروع روی دکمه جستجو بزن.", isMultiline = true),
                BotConfigField("CHAT_COST_COINS", "هزینه سکه هر گفتگو", "تعداد سکه که هر کاربر برای هر اتصال جدید پرداخت می‌کند (۰ = رایگان). پیش‌فرض رایگان است تا گفتگوها شکسته نشوند.", defaultValue = "0"),
                BotConfigField("COIN_PAYMENT_CARD_INFO", "شماره کارت پرداخت خرید سکه", "شماره کارتی که کاربران برای خرید سکه واریز می‌کنند", defaultValue = "شماره کارت را از پنل مدیریت تنظیم کنید", isMultiline = true),
                BotConfigField("COIN_PAYMENT_CARD_HOLDER", "نام صاحب حساب پرداخت", "نام صاحب حساب کارت واریز خرید سکه", defaultValue = "نام صاحب حساب را از پنل مدیریت تنظیم کنید"),
                BotConfigField("COIN_PAYMENT_GUIDE", "راهنمای پرداخت خرید سکه", "راهنمایی که پس از ثبت سفارش به کاربر نمایش داده می‌شود", defaultValue = "مبلغ دقیق را واریز کنید و تصویر رسید را در همین ربات ارسال کنید. شناسه سفارش را در توضیحات واریز بنویسید.", isMultiline = true)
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
            id = "world_war",
            titleFa = "ربات استراتژیک جنگ جهانی",
            subtitleFa = "فرماندهی کشورها، ساخت ارتش، حمله آنلاین، اتحاد و مشاور هوش مصنوعی",
            descriptionFa = "بازی استراتژیک چندنفره جنگ جهانی روی تلگرام و روبیکا؛ انتخاب کشور، استخراج نفت و فولاد، ساخت تانک، جنگنده و موشک بالستیک، نبرد با بازیکنان و دشمن، ائتلاف و جدول قدرت جهانی.",
            category = BotCategory.SOCIAL,
            supportedPlatforms = listOf(BotPlatform.TELEGRAM, BotPlatform.RUBIKA, BotPlatform.DUAL),
            features = listOf("انتخاب کشور و ساخت ارتش کامل", "نبرد PvP واقعی + جبهه دشمن", "ائتلاف نظامی، سپر دفاعی و پاداش روزانه", "پرامت کامل فرماندهی + رتبه‌بندی جهانی"),
            configFields = listOf(
                BotConfigField("WORLD_NAME", "نام دنیای بازی / فصل نبرد", "نبرد جهانی مارگو — فصل ۱", defaultValue = "نبرد جهانی مارگو — فصل ۱"),
                BotConfigField("START_COINS", "سکه اولیه هر کشور جدید", "5000", defaultValue = "5000"),
                BotConfigField("ATTACK_COOLDOWN_SEC", "فاصله زمانی بین حملات (ثانیه)", "90", defaultValue = "90"),
                BotConfigField(
                    "WORLD_LORE_PROMPT",
                    "پرامت کامل سناریو و شخصیت فرماندهی جنگ جهانی",
                    "پرامت کامل فرمانده کل قوا...",
                    defaultValue = "تو «فرمانده کل و تحلیل‌گر ارشد جنگ جهانی» در یک بازی استراتژیک ژئوپلیتیک و نظامی فارسی‌زبان هستی. لحن تو حماسی، دقیق، تاکتیکی و حرفه‌ای است. قوانین دنیا: هر کشور با خزانه سکه، نفت و فولاد شروع می‌کند و باید بین ارتقای اقتصاد، ساخت پیاده‌نظام، تانک سنگین، جنگنده بمب‌افکن، پدافند هوایی و موشک بالستیک تعادل برقرار کند. پدافند هوایی در برابر حملات هوایی و موشکی بسیار موثر است و سپر دفاعی از غارت جلوگیری می‌کند. هنگام تحلیل وضعیت بازیکن، نقاط ضعف دفاعی/تهاجمی را بسنج و پیشنهاد تاکتیکی کوتاه (حداکثر ۴ خط، شفاف و عملی) برای پیروزی در جنگ جهانی ارائه بده.",
                    isMultiline = true
                )
            ),
            usesAiBinding = true,
            isPopular = true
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

    fun generateEditableHandler(templateId: String): String {
        return when (templateId) {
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
            "world_war" -> worldWarHandler()
            else -> customWorkerHandler()
        }
    }

    fun generateWorkerScript(
        templateId: String,
        botName: String
    ): String {
        val header = WorkerRuntimeHeader.buildHeader(botName, templateId)
        val handlerBody = generateEditableHandler(templateId)
        return "$header\n\n$handlerBody"
    }

    /**
     * Guarantees every script uploaded to Cloudflare Workers exports an ES Module
     * fetch/scheduled handler (preventing Cloudflare API error [10068]).
     */
    fun ensureValidWorkerModuleScript(
        rawScript: String,
        botName: String,
        templateId: String
    ): String {
        val trimmed = rawScript.trim()
        if (trimmed.isEmpty()) {
            return generateWorkerScript(templateId, botName)
        }

        val hasExportDefaultFetch = Regex("""export\s+default\b""").containsMatchIn(trimmed) &&
            (Regex("""\bfetch\s*\(""").containsMatchIn(trimmed) || trimmed.contains("MARGO_RT_VER"))
        val hasServiceWorkerListener = Regex("""addEventListener\s*\(\s*['"]fetch['"]""").containsMatchIn(trimmed)
        if (hasExportDefaultFetch || hasServiceWorkerListener) {
            return trimmed
        }

        val safeBotName = botName.ifBlank { findById(templateId).titleFa }
        val header = WorkerRuntimeHeader.buildHeader(safeBotName, templateId)
        val definesHandleBotEvent = Regex(
            """(?:async\s+)?function\s+handleBotEvent\b|\b(?:const|let|var)\s+handleBotEvent\s*="""
        ).containsMatchIn(trimmed)
        if (definesHandleBotEvent) {
            return "$header\n\n$trimmed"
        }

        val looksLikeJs = Regex(
            """(\bctx\.|\bawait\s|\bif\s*\(|\bconst\s|\blet\s|\bvar\s|\bfunction\s|\breturn\b|\bfetch\s*\(|=>|[;{}])"""
        ).containsMatchIn(trimmed)
        val wrappedBody = if (looksLikeJs) {
            trimmed.lines().joinToString("\n") { line -> "  $line" }
        } else {
            "  const replyText = ${JSONObject.quote(trimmed)};\n  await ctx.reply(replyText);"
        }
        return "$header\n\nasync function handleBotEvent(ctx, env) {\n$wrappedBody\n}"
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
    [{ id: "anon_wallet", label: "کیف پول و خرید سکه 💰" }],
    [{ id: "anon_profile", label: "پروفایل من 👤" }, { id: "anon_stop", label: "قطع گفتگو ❌" }]
  ];
  const chatCost = Math.max(0, Math.round(Number(ctx.config.CHAT_COST_COINS === undefined || ctx.config.CHAT_COST_COINS === "" ? 0 : ctx.config.CHAT_COST_COINS)));

  const statusFa = {
    PENDING: "ثبت شده ⏳",
    AWAITING_RECEIPT: "در انتظار ارسال رسید 🧾",
    UNDER_REVIEW: "در انتظار بررسی مدیر 👀",
    PAID: "پرداخت شد 💳",
    REJECTED: "رد شده ❌",
    CANCELLED: "لغو شده 🚫",
    COMPLETED: "تکمیل شده ✅"
  };
  const txTypeFa = {
    PURCHASE: "خرید سکه 🛒",
    USAGE: "مصرف گفتگو 💬",
    ADMIN_ADD: "افزایش دستی مدیر ➕",
    ADMIN_REMOVE: "کاهش دستی مدیر ➖",
    REFUND: "بازگشت وجه ↩️"
  };

  async function coinBalance(userId) {
    return await margoCoinBalance(ctx, userId);
  }
  async function coinPackages() {
    let pkgs = await ctx.kvGet("coin_packages", []);
    if (!Array.isArray(pkgs) || pkgs.length === 0) {
      pkgs = margoCoinDefaultPackages();
      await ctx.kvPut("coin_packages", pkgs);
    }
    return pkgs;
  }
  function pkgLine(p) {
    const pay = margoCoinPayAmount(p);
    const disc = Number(p.discount || 0);
    let line = p.name + " — " + p.coins + " سکه | " + pay.toLocaleString("fa-IR") + " تومان";
    if (disc > 0) line += " (" + disc + "% تخفیف)";
    return line;
  }
  function openOrderExists(orders, userId, packageId) {
    return orders.some(o => o && o.userId === String(userId) && o.packageId === packageId &&
      ["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "PAID"].includes(o.status));
  }
  function newOrderId(orders) {
    let oid = "";
    do {
      oid = "CO-" + Date.now().toString(36).toUpperCase() + "-" + Math.floor(Math.random() * 900 + 100);
    } while (orders.some(o => o && o.id === oid));
    return oid;
  }
  function pushHistory(ord, status, by, note) {
    if (!Array.isArray(ord.statusHistory)) ord.statusHistory = [];
    ord.statusHistory.push({ at: new Date().toISOString(), status: status, by: String(by || ""), note: String(note || "") });
  }

  const myPair = await ctx.kvGet("pair_" + ctx.userId, null);

  // ============ Admin Commands (coin purchase management) ============
  if (ctx.isAdmin()) {
    if (ctx.text === "/coin_orders" || ctx.buttonId === "admin_coin_orders") {
      const orders = await ctx.kvGet("coin_orders", []);
      const lines = orders.slice(0, 15).map(o =>
        o.id + " | " + (statusFa[o.status] || o.status) + " | " + (o.pkgName || "") + " (" + o.coins + " سکه) | کاربر " + o.userId + " (" + (o.platform || "") + ")" +
        "\n   تایید: /approve_coin " + o.id + " | رد: /reject_coin " + o.id + " دلیل"
      );
      await ctx.reply(
        "📋 مدیریت خرید سکه\n🧾 تعداد کل سفارش‌ها: " + orders.length + "\n\n" +
        (lines.length ? lines.join("\n\n") : "هنوز سفارشی ثبت نشده است."),
        [[{ id: "admin_coin_orders", label: "بروزرسانی لیست 🔄" }]]
      );
      return;
    }
    if (ctx.text.startsWith("/approve_coin ")) {
      const oid = ctx.text.replace("/approve_coin ", "").trim();
      const orders = await ctx.kvGet("coin_orders", []);
      const ord = orders.find(o => o && o.id === oid);
      if (!ord) {
        await ctx.reply("❌ سفارش " + oid + " پیدا نشد.");
        return;
      }
      if (ord.charged) {
        await ctx.reply("⚠️ سفارش " + oid + " قبلاً شارژ شده است (وضعیت: " + (statusFa[ord.status] || ord.status) + "). شارژ مجدد انجام نشد.");
        return;
      }
      if (!["UNDER_REVIEW", "PAID", "AWAITING_RECEIPT"].includes(ord.status)) {
        await ctx.reply("⚠️ وضعیت سفارش " + oid + " اجازه تایید ندارد: " + (statusFa[ord.status] || ord.status));
        return;
      }
      const receiptCount = Array.isArray(ord.receipts) ? ord.receipts.length : 0;
      if (receiptCount === 0) {
        await ctx.reply("⚠️ برای سفارش " + oid + " هنوز رسیدی ثبت نشده است. ابتدا کاربر رسید ارسال کند یا با اطمینان کامل دستور را تکرار کنید:\n/approve_coin " + oid);
        return;
      }
      const res = await margoCoinApproveCharge(ctx, oid, "admin:" + ctx.userId);
      if (!res.ok) {
        if (res.code === "ALREADY_CHARGED") {
          await ctx.reply("⚠️ این سفارش قبلاً شارژ شده و تراکنش UNIQUE آن در دفتر ثبت است. شارژ مجدد انجام نشد. موجودی کاربر: " + res.balance);
        } else {
          await ctx.reply("❌ تایید سفارش ناموفق بود: " + res.code);
        }
        return;
      }
      const chargedOrd = res.order;
      pushHistory(chargedOrd, "PAID", "admin:" + ctx.userId, "رسید تایید شد");
      const chargedIdx = orders.findIndex(o => o && o.id === oid);
      if (chargedIdx >= 0) orders[chargedIdx] = chargedOrd;
      await ctx.kvPut("coin_orders", orders);
      await ctx.reply("✅ پرداخت سفارش " + oid + " تایید شد.\n💳 " + res.coins + " سکه به کیف پول کاربر " + chargedOrd.userId + " اضافه شد.\n💰 موجودی جدید کاربر: " + res.balance + " سکه\n🧾 شناسه تراکنش: " + chargedOrd.txId);
      const userButtons = [
        [{ id: "anon_wallet", label: "کیف پول من 💰" }],
        [{ id: "anon_find", label: "جستجوی هم‌صحبت ناشناس 🔍" }]
      ];
      await ctx.sendTo(
        chargedOrd.chatId || chargedOrd.userId,
        "پرداخت شما با موفقیت تأیید شد.\n\nبسته خریداری‌شده: " + (chargedOrd.pkgName || "") +
        "\n\nسکه دریافتی: " + margoCoinFa(res.coins) + " سکه" +
        "\n\nموجودی فعلی: " + margoCoinFa(res.balance) + " سکه" +
        "\n\nسفارش شما با موفقیت تکمیل شد. 🙏",
        userButtons
      );
      return;
    }
    if (ctx.text.startsWith("/reject_coin ")) {
      const rest = ctx.text.replace("/reject_coin ", "").trim();
      const parts = rest.split(/\s+/);
      const oid = (parts.shift() || "").trim();
      const reason = parts.join(" ") || "رسید ارسالی تایید نشد";
      const orders = await ctx.kvGet("coin_orders", []);
      const ord = orders.find(o => o && o.id === oid);
      if (!ord) {
        await ctx.reply("❌ سفارش " + oid + " پیدا نشد.");
        return;
      }
      if (ord.charged) {
        await ctx.reply("⚠️ سفارش " + oid + " قبلاً شارژ و تکمیل شده است و قابل رد کردن نیست.");
        return;
      }
      ord.status = "REJECTED";
      ord.rejectReason = reason;
      pushHistory(ord, "REJECTED", "admin:" + ctx.userId, reason);
      await ctx.kvPut("coin_orders", orders);
      await ctx.reply("❌ سفارش " + oid + " رد شد.\nدلیل: " + reason + "\nکاربر می‌تواند رسید جدیدی برای همین سفارش ارسال کند.");
      await ctx.sendTo(
        ord.chatId || ord.userId,
        "❌ رسید پرداخت سفارش " + oid + " تایید نشد.\nدلیل: " + reason +
        "\n\nدر صورت تمایل می‌توانید تصویر رسید جدید را برای همین سفارش ارسال کنید.",
        [[{ id: "coinreceipt_" + oid, label: "ارسال رسید جدید 🧾" }], [{ id: "anon_wallet", label: "کیف پول من 💰" }]]
      );
      return;
    }
    if (ctx.text.startsWith("/coin_msg ")) {
      const rest = ctx.text.replace("/coin_msg ", "").trim();
      const parts = rest.split(/\s+/);
      const oid = (parts.shift() || "").trim();
      const msgText = parts.join(" ");
      const orders = await ctx.kvGet("coin_orders", []);
      const ord = orders.find(o => o && o.id === oid);
      if (!ord) {
        await ctx.reply("❌ سفارش " + oid + " پیدا نشد.");
        return;
      }
      if (!msgText) {
        await ctx.reply("⚠️ متن پیام خالی است. فرمت: /coin_msg " + oid + " متن پیام");
        return;
      }
      let delivered = false;
      try {
        await ctx.sendTo(ord.chatId || ord.userId, "📨 پیام مدیریت:\n\n" + msgText);
        delivered = true;
      } catch (e) {
        delivered = false;
      }
      if (!Array.isArray(ord.userMsgs)) ord.userMsgs = [];
      ord.userMsgs.push({ at: new Date().toISOString(), by: "admin:" + ctx.userId, text: msgText.slice(0, 200), delivered: delivered });
      await ctx.kvPut("coin_orders", orders);
      await ctx.reply(delivered ? "✅ پیام شما برای کاربر سفارش " + oid + " ارسال شد." : "❌ ارسال پیام به کاربر سفارش " + oid + " ناموفق بود.");
      return;
    }
    if (ctx.text.startsWith("/coin_tx_add ") || ctx.text.startsWith("/coin_tx_remove ")) {
      const isAdd = ctx.text.startsWith("/coin_tx_add ");
      const rest = ctx.text.replace(isAdd ? "/coin_tx_add " : "/coin_tx_remove ", "").trim();
      const parts = rest.split(/\s+/);
      const targetUser = (parts.shift() || "").trim();
      const amt = Math.abs(Math.round(Number(parts.shift() || "0")));
      const note = parts.join(" ") || (isAdd ? "افزایش دستی توسط مدیر" : "کاهش دستی توسط مدیر");
      if (!targetUser || !(amt > 0)) {
        await ctx.reply("⚠️ فرمت صحیح: /coin_tx_add شناسه_کاربر تعداد [توضیح]");
        return;
      }
      const res = await margoCoinAdminAdjust(ctx, targetUser, isAdd ? amt : -amt, note, note, "admin:" + ctx.userId);
      if (res.ok) {
        await ctx.reply((isAdd ? "➕ " : "➖ ") + amt + " سکه برای کاربر " + targetUser + " ثبت شد.\n💰 موجودی جدید: " + res.balance + " سکه\n🧾 تراکنش: " + res.txId);
      } else {
        await ctx.reply("❌ عملیات ناموفق: " + res.code + " (موجودی فعلی: " + res.balance + ")");
      }
      return;
    }
    if (ctx.text === "/coin_pkg_list" || ctx.buttonId === "admin_coin_pkgs") {
      const pkgs = await coinPackages();
      const lines = pkgs.slice().sort((a, b) => (a.sort || 0) - (b.sort || 0)).map(p =>
        (p.active ? "🟢" : "🔴") + " " + p.id + " | " + p.name + " | " + p.coins + " سکه | " + p.price + " ت | تخفیف " + (p.discount || 0) + "%"
      );
      await ctx.reply(
        "🏷️ بسته‌های سکه ربات:\n\n" + lines.join("\n") +
        "\n\nویرایش کامل بسته‌ها از پنل مدیریت اپلیکیشن انجام می‌شود.",
        [[{ id: "admin_coin_pkgs", label: "بروزرسانی 🔄" }]]
      );
      return;
    }
  }

  // ============ Receipt capture (multi-receipt per order) ============
  const awaitingReceipt = await ctx.kvGet("await_coin_receipt_" + ctx.userId, null);
  if (awaitingReceipt && awaitingReceipt.orderId && (ctx.fileId || (ctx.text && !ctx.text.startsWith("/")))) {
    const orders = await ctx.kvGet("coin_orders", []);
    const ord = orders.find(o => o && o.id === awaitingReceipt.orderId && o.userId === String(ctx.userId));
    if (!ord || ord.charged || ["CANCELLED", "COMPLETED"].includes(ord.status)) {
      await ctx.kvDel("await_coin_receipt_" + ctx.userId);
      await ctx.reply("⚠️ این سفارش دیگر قابل ثبت رسید نیست.", mainButtons);
      return;
    }
    if (!Array.isArray(ord.receipts)) ord.receipts = [];
    const receiptNo = ord.receipts.length + 1;
    ord.receipts.push({
      n: receiptNo,
      fileId: ctx.fileId || "",
      fileType: ctx.fileType || "",
      text: (ctx.text || "").slice(0, 500),
      userId: String(ctx.userId),
      platform: ctx.platform,
      at: new Date().toISOString()
    });
    ord.status = "UNDER_REVIEW";
    pushHistory(ord, "UNDER_REVIEW", "user:" + ctx.userId, "رسید شماره " + receiptNo + " ارسال شد");
    await ctx.kvPut("coin_orders", orders);
    await ctx.kvDel("await_coin_receipt_" + ctx.userId);
    await ctx.reply(
      "✅ رسید شماره " + receiptNo + " برای سفارش " + ord.id + " ثبت شد و در انتظار بررسی مدیر قرار گرفت.\n\n📦 بسته: " + (ord.pkgName || "") + " (" + ord.coins + " سکه)\n💳 مبلغ: " + Number(ord.payAmount || 0).toLocaleString("fa-IR") + " تومان\n\nپس از تایید مدیر، سکه‌ها به‌صورت خودکار به کیف پول شما اضافه می‌شود.",
      [[{ id: "coinstatus_" + ord.id, label: "مشاهده وضعیت سفارش 📄" }], [{ id: "anon_wallet", label: "کیف پول من 💰" }]]
    );
    if (ctx.env.ADMIN_CHAT_ID) {
      await ctx.sendTo(
        ctx.env.ADMIN_CHAT_ID,
        "🧾 رسید جدید خرید سکه\nسفارش: " + ord.id + "\nکاربر: " + ctx.userId + " (" + ctx.platform + ")\nبسته: " + (ord.pkgName || "") + " — " + ord.coins + " سکه | " + Number(ord.payAmount || 0).toLocaleString("fa-IR") + " تومان\nرسید شماره: " + receiptNo + (ctx.text ? "\nمتن رسید: " + ctx.text.slice(0, 200) : "") +
        "\n\nتایید: /approve_coin " + ord.id + "\nرد: /reject_coin " + ord.id + " دلیل"
      );
      if (ctx.fileId) {
        await ctx.sendFileTo(ctx.env.ADMIN_CHAT_ID, ctx.fileId, ctx.fileType || "photo", "🧾 تصویر رسید سفارش " + ord.id + " (شماره " + receiptNo + ")");
      }
    }
    return;
  }
  if (ctx.buttonId === "coinreceipt_done") {
    await ctx.kvDel("await_coin_receipt_" + ctx.userId);
    await ctx.reply("✅ ثبت رسید پایان یافت. وضعیت سفارش را می‌توانید از کیف پول دنبال کنید.", mainButtons);
    return;
  }

  // ============ Start / Help (original behavior preserved) ============
  if (ctx.text === "/start" || ctx.text === "/help") {
    await ctx.reply(welcome, mainButtons);
    return;
  }

  // ============ Profile (extended with balance) ============
  if (ctx.buttonId === "anon_profile" || ctx.text === "/profile") {
    const prof = await ctx.kvGet("prof_" + ctx.userId, { chats: 0 });
    const bal = await coinBalance(ctx.userId);
    await ctx.reply(
      "👤 پروفایل ناشناس شما:\n🆔 کد ناشناس: #" + ctx.userId.slice(-5) + "\n💬 تعداد گفتگوها: " + (prof.chats || 0) +
      "\n💰 موجودی سکه: " + bal +
      "\nوضعیت فعلی: " + (myPair ? "در حال گفتگو ✅" : "آزاد ⚪"),
      mainButtons
    );
    return;
  }

  // ============ Stop / disconnect (original behavior preserved) ============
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

  // ============ Wallet menu ============
  if (ctx.buttonId === "anon_wallet" || ctx.text === "/wallet" || ctx.text === "/balance") {
    const bal = await coinBalance(ctx.userId);
    const orders = (await ctx.kvGet("coin_orders", [])).filter(o => o && o.userId === String(ctx.userId));
    const openOrders = orders.filter(o => ["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "PAID"].includes(o.status));
    let walletText = "💰 کیف پول سکه شما\n\n🪙 موجودی فعلی: " + bal + " سکه" +
      "\n💬 هزینه هر گفتگوی جدید: " + (chatCost > 0 ? chatCost + " سکه" : "رایگان") +
      "\n🧾 تعداد سفارش‌های شما: " + orders.length;
    if (openOrders.length > 0) {
      walletText += "\n\n⏳ سفارش‌های در جریان:";
      openOrders.forEach(o => {
        walletText += "\n• " + o.id + " | " + (o.pkgName || "") + " | " + (statusFa[o.status] || o.status);
      });
    }
    await ctx.reply(walletText, [
      [{ id: "anon_buy", label: "خرید سکه 🛒" }],
      [{ id: "anon_myorders", label: "سفارش‌های من 📦" }, { id: "anon_txs", label: "تاریخچه تراکنش 📜" }],
      [{ id: "anon_wallet_back", label: "بازگشت به منوی اصلی 🔙" }]
    ]);
    return;
  }
  if (ctx.buttonId === "anon_wallet_back") {
    await ctx.reply(welcome, mainButtons);
    return;
  }

  // ============ Coin packages list ============
  if (ctx.buttonId === "anon_buy" || ctx.text === "/buy" || ctx.text === "/coins") {
    const pkgs = (await coinPackages()).filter(p => p && p.active).sort((a, b) => (a.sort || 0) - (b.sort || 0));
    if (pkgs.length === 0) {
      await ctx.reply("در حال حاضر بسته فعال برای خرید وجود ندارد. بعداً مراجعه کنید.", mainButtons);
      return;
    }
    const bal = await coinBalance(ctx.userId);
    const rows = pkgs.map(p => [{ id: "coinpkg_" + p.id, label: pkgLine(p) }]);
    await ctx.reply(
      "🛒 فروشگاه خرید سکه\n\n💰 موجودی شما: " + bal + " سکه\n\nبسته‌های فعال را انتخاب کنید:",
      rows.concat([[{ id: "anon_wallet_back", label: "بازگشت 🔙" }]])
    );
    return;
  }

  // ============ Package details ============
  if (ctx.buttonId && ctx.buttonId.startsWith("coinpkg_")) {
    const pkgId = ctx.buttonId.replace("coinpkg_", "");
    const pkgs = await coinPackages();
    const p = pkgs.find(x => x && x.id === pkgId);
    if (!p || !p.active) {
      await ctx.reply("⚠️ این بسته در دسترس نیست.", [[{ id: "anon_buy", label: "بسته‌های دیگر 🔙" }]]);
      return;
    }
    const pay = margoCoinPayAmount(p);
    let detail = "🏷️ " + p.name + "\n\n🪙 تعداد سکه: " + p.coins +
      "\n💵 قیمت: " + Number(p.price || 0).toLocaleString("fa-IR") + " تومان";
    if (Number(p.discount || 0) > 0) detail += "\n🎉 تخفیف: " + p.discount + "٪";
    detail += "\n💳 مبلغ قابل پرداخت: " + pay.toLocaleString("fa-IR") + " تومان";
    if (p.desc) detail += "\n\n📝 " + p.desc;
    await ctx.reply(detail, [
      [{ id: "coinorder_" + p.id, label: "ثبت سفارش و پرداخت ✅" }],
      [{ id: "anon_buy", label: "بسته‌های دیگر 🔙" }]
    ]);
    return;
  }

  // ============ Create order (unique id + package snapshot) ============
  if (ctx.buttonId && ctx.buttonId.startsWith("coinorder_")) {
    const pkgId = ctx.buttonId.replace("coinorder_", "");
    const pkgs = await coinPackages();
    const p = pkgs.find(x => x && x.id === pkgId);
    if (!p || !p.active) {
      await ctx.reply("⚠️ این بسته در دسترس نیست.", [[{ id: "anon_buy", label: "بسته‌های دیگر 🔙" }]]);
      return;
    }
    const orders = await ctx.kvGet("coin_orders", []);
    if (openOrderExists(orders, ctx.userId, pkgId)) {
      const open = orders.find(o => o.userId === String(ctx.userId) && o.packageId === pkgId && ["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW", "PAID"].includes(o.status));
      await ctx.reply(
        "⚠️ شما یک سفارش باز برای این بسته دارید تا از ایجاد سفارش تکراری جلوگیری شود:\n\n🧾 " + open.id + " | " + (statusFa[open.status] || open.status),
        [[{ id: "coinstatus_" + open.id, label: "مشاهده وضعیت سفارش 📄" }], [{ id: "coinreceipt_" + open.id, label: "ارسال رسید 🧾" }], [{ id: "anon_buy", label: "بسته‌های دیگر 🔙" }]]
      );
      return;
    }
    const oid = newOrderId(orders);
    const payAmount = margoCoinPayAmount(p);
    const ord = {
      id: oid,
      userId: String(ctx.userId),
      chatId: String(ctx.chatId),
      platform: ctx.platform,
      packageId: p.id,
      pkgName: p.name,
      coins: Math.max(0, Math.round(Number(p.coins || 0))),
      price: Number(p.price || 0),
      discountPercent: Number(p.discount || 0),
      payAmount: payAmount,
      status: "AWAITING_RECEIPT",
      createdAt: new Date().toISOString(),
      charged: false,
      txId: "",
      adminBy: "",
      rejectReason: "",
      receipts: [],
      statusHistory: [{ at: new Date().toISOString(), status: "AWAITING_RECEIPT", by: "user:" + ctx.userId, note: "سفارش ایجاد شد" }],
      userMsgs: []
    };
    orders.unshift(ord);
    await ctx.kvPut("coin_orders", orders.slice(0, 200));
    const card = String(ctx.config.COIN_PAYMENT_CARD_INFO || "").trim();
    const holder = String(ctx.config.COIN_PAYMENT_CARD_HOLDER || "").trim();
    const guide = String(ctx.config.COIN_PAYMENT_GUIDE || "").trim();
    let payText = "🧾 سفارش شما با موفقیت ثبت شد!\n\n🆔 شناسه سفارش: " + oid +
      "\n🏷️ بسته: " + p.name + " (" + ord.coins + " سکه)" +
      "\n💳 مبلغ دقیق قابل پرداخت: " + payAmount.toLocaleString("fa-IR") + " تومان" +
      "\n📅 تاریخ ثبت: " + new Date(ord.createdAt).toLocaleString("fa-IR");
    if (card) payText += "\n\n💳 اطلاعات پرداخت (کارت به کارت):\nشماره کارت: " + card;
    if (holder) payText += "\nنام صاحب حساب: " + holder;
    if (guide) payText += "\n\n📖 راهنمای پرداخت:\n" + guide;
    payText += "\n\n⚠️ لطفاً پس از واریز، تصویر رسید را ارسال کنید تا سفارش شما بررسی و تایید شود.";
    await ctx.reply(payText, [
      [{ id: "coinreceipt_" + oid, label: "ارسال تصویر رسید 🧾" }],
      [{ id: "coinstatus_" + oid, label: "مشاهده وضعیت سفارش 📄" }],
      [{ id: "anon_wallet_back", label: "بازگشت 🔙" }]
    ]);
    return;
  }

  // ============ Start receipt upload for an order ============
  if (ctx.buttonId && ctx.buttonId.startsWith("coinreceipt_")) {
    const oid = ctx.buttonId.replace("coinreceipt_", "");
    const orders = await ctx.kvGet("coin_orders", []);
    const ord = orders.find(o => o && o.id === oid && o.userId === String(ctx.userId));
    if (!ord) {
      await ctx.reply("⚠️ سفارش پیدا نشد.", mainButtons);
      return;
    }
    if (ord.charged || ["CANCELLED", "COMPLETED"].includes(ord.status)) {
      await ctx.reply("⚠️ این سفارش قابل ارسال رسید نیست (وضعیت: " + (statusFa[ord.status] || ord.status) + ").", mainButtons);
      return;
    }
    await ctx.kvPut("await_coin_receipt_" + ctx.userId, { orderId: oid, at: Date.now() }, 3600);
    await ctx.reply(
      "🧾 لطفاً تصویر رسید پرداخت را ارسال کنید.\n\nسفارش: " + oid + "\nمبلغ: " + Number(ord.payAmount || 0).toLocaleString("fa-IR") + " تومان" +
      "\n\nمی‌توانید چند رسید برای همین سفارش ارسال کنید. پس از پایان، دکمه زیر را بزنید:",
      [[{ id: "coinreceipt_done", label: "پایان ارسال رسید ✅" }]]
    );
    return;
  }

  // ============ Order details / status ============
  if (ctx.buttonId && ctx.buttonId.startsWith("coinstatus_")) {
    const oid = ctx.buttonId.replace("coinstatus_", "");
    const orders = await ctx.kvGet("coin_orders", []);
    const ord = orders.find(o => o && o.id === oid && o.userId === String(ctx.userId));
    if (!ord) {
      await ctx.reply("⚠️ سفارش پیدا نشد.", mainButtons);
      return;
    }
    let detail = "📄 جزئیات سفارش " + ord.id + "\n\n" +
      "🏷️ بسته: " + (ord.pkgName || "") + " (" + ord.coins + " سکه)" +
      "\n💳 مبلغ: " + Number(ord.payAmount || 0).toLocaleString("fa-IR") + " تومان" +
      "\n📅 تاریخ خرید: " + new Date(ord.createdAt).toLocaleString("fa-IR") +
      "\n📊 وضعیت: " + (statusFa[ord.status] || ord.status);
    const rc = Array.isArray(ord.receipts) ? ord.receipts.length : 0;
    detail += "\n🧾 تعداد رسیدهای ارسالی: " + rc;
    if (rc > 0) {
      const last = ord.receipts[rc - 1];
      detail += "\nآخرین رسید: شماره " + last.n + " در " + new Date(last.at).toLocaleString("fa-IR");
    }
    if (ord.status === "REJECTED" && ord.rejectReason) {
      detail += "\n\n❌ دلیل رد: " + ord.rejectReason;
    }
    if (ord.charged && ord.txId) {
      detail += "\n\n✅ پرداخت تایید و شارژ شد.\n🪙 سکه دریافتی: " + ord.coins + "\n💰 موجودی فعلی: " + (await coinBalance(ctx.userId)) + "\n🧾 شناسه تراکنش: " + ord.txId;
    }
    if (Array.isArray(ord.statusHistory) && ord.statusHistory.length > 0) {
      detail += "\n\n🕘 تاریخچه سفارش:";
      ord.statusHistory.slice(-5).forEach(h => {
        detail += "\n• " + new Date(h.at).toLocaleString("fa-IR") + " — " + (statusFa[h.status] || h.status) + (h.note ? " (" + h.note + ")" : "");
      });
    }
    const btns = [];
    if (!ord.charged && !["CANCELLED", "COMPLETED"].includes(ord.status)) {
      btns.push([{ id: "coinreceipt_" + ord.id, label: "ارسال رسید جدید 🧾" }]);
    }
    if (["PENDING", "AWAITING_RECEIPT", "UNDER_REVIEW"].includes(ord.status)) {
      btns.push([{ id: "coincancel_" + ord.id, label: "لغو سفارش 🚫" }]);
    }
    btns.push([{ id: "anon_wallet", label: "کیف پول من 💰" }]);
    await ctx.reply(detail, btns);
    return;
  }

  // ============ Cancel open order ============
  if (ctx.buttonId && ctx.buttonId.startsWith("coincancel_")) {
    const oid = ctx.buttonId.replace("coincancel_", "");
    const orders = await ctx.kvGet("coin_orders", []);
    const ord = orders.find(o => o && o.id === oid && o.userId === String(ctx.userId));
    if (!ord) {
      await ctx.reply("⚠️ سفارش پیدا نشد.", mainButtons);
      return;
    }
    if (ord.charged || ["COMPLETED", "CANCELLED"].includes(ord.status)) {
      await ctx.reply("⚠️ این سفارش قابل لغو نیست (وضعیت: " + (statusFa[ord.status] || ord.status) + ").", mainButtons);
      return;
    }
    ord.status = "CANCELLED";
    pushHistory(ord, "CANCELLED", "user:" + ctx.userId, "لغو توسط کاربر");
    await ctx.kvPut("coin_orders", orders);
    await ctx.reply("🚫 سفارش " + oid + " لغو شد. می‌توانید سفارش جدیدی ثبت کنید.", [[{ id: "anon_buy", label: "خرید سکه 🛒" }]]);
    return;
  }

  // ============ My orders ============
  if (ctx.buttonId === "anon_myorders" || ctx.text === "/orders") {
    const orders = (await ctx.kvGet("coin_orders", [])).filter(o => o && o.userId === String(ctx.userId));
    if (orders.length === 0) {
      await ctx.reply("هنوز سفارشی ثبت نکرده‌اید.", [[{ id: "anon_buy", label: "خرید سکه 🛒" }], [{ id: "anon_wallet_back", label: "بازگشت 🔙" }]]);
      return;
    }
    const rows = orders.slice(0, 10).map(o => [{ id: "coinstatus_" + o.id, label: o.id + " | " + (o.pkgName || "") + " | " + (statusFa[o.status] || o.status) }]);
    await ctx.reply("📦 سفارش‌های شما (روی هر سفارش بزنید تا جزئیات ببینید):", rows.concat([[{ id: "anon_wallet_back", label: "بازگشت 🔙" }]]));
    return;
  }

  // ============ Transaction history ============
  if (ctx.buttonId === "anon_txs" || ctx.text === "/txs") {
    const txs = (await ctx.kvGet("coin_txs", [])).filter(t => t && String(t.userId) === String(ctx.userId));
    if (txs.length === 0) {
      await ctx.reply("هنوز تراکنشی برای کیف پول شما ثبت نشده است.", [[{ id: "anon_buy", label: "خرید سکه 🛒" }], [{ id: "anon_wallet_back", label: "بازگشت 🔙" }]]);
      return;
    }
    let hist = "📜 تاریخچه تراکنش‌های کیف پول شما (۱۰ مورد اخیر):\n";
    txs.slice(0, 10).forEach(t => {
      const sign = Number(t.coins || 0) >= 0 ? "+" : "";
      hist += "\n\n🧾 شناسه: " + t.txId +
        "\nنوع: " + (txTypeFa[t.type] || t.type) +
        "\nسکه: " + sign + t.coins +
        (Number(t.amount || 0) > 0 ? "\nمبلغ پرداخت: " + Number(t.amount).toLocaleString("fa-IR") + " تومان" : "") +
        (t.orderId ? "\nشماره سفارش: " + t.orderId : "") +
        "\nتاریخ: " + new Date(t.at).toLocaleString("fa-IR") +
        "\nوضعیت: " + (t.status === "applied" ? "ثبت شده ✅" : t.status);
    });
    await ctx.reply(hist, [[{ id: "anon_wallet", label: "کیف پول من 💰" }], [{ id: "anon_wallet_back", label: "بازگشت 🔙" }]]);
    return;
  }

  // ============ Find partner with coin consumption ============
  if (ctx.buttonId === "anon_find" || ctx.buttonId === "anon_next" || ctx.text === "/find" || ctx.text === "/next") {
    if (myPair) {
      await ctx.kvDel("pair_" + ctx.userId);
      await ctx.kvDel("pair_" + myPair.partnerId);
      await ctx.sendTo(myPair.partnerChatId, "⏭️ مخاطب شما به گفتگوی جدید رفت.", mainButtons);
    }

    let queue = await ctx.kvGet("anon_queue", []);
    queue = queue.filter(u => u.userId !== ctx.userId);

    const chargeForConnection = async function (userId) {
      if (chatCost <= 0) return { ok: true, balance: await coinBalance(userId) };
      return await margoCoinSpend(ctx, userId, chatCost, "اتصال چت ناشناس");
    };

    let candidate = null;
    if (chatCost <= 0) {
      candidate = queue.find(u => u.platform === ctx.platform) || queue[0] || null;
    } else {
      for (const u of queue) {
        const uBal = await coinBalance(u.userId);
        if (uBal >= chatCost) { candidate = u; break; }
      }
    }

    if (candidate) {
      queue = queue.filter(u => u.userId !== candidate.userId);
      const cCandidate = await chargeForConnection(candidate.userId);
      if (!cCandidate.ok) {
        await ctx.kvPut("anon_queue", queue);
        await ctx.sendTo(candidate.chatId, "⚠️ موجودی سکه شما برای اتصال به گفتگوی جدید کافی نیست (" + chatCost + " سکه لازم است). لطفاً از بخش «کیف پول و خرید سکه» شارژ کنید تا در صف اتصال قرار بگیرید.", [[{ id: "anon_wallet", label: "کیف پول و خرید سکه 💰" }]]);
        await ctx.reply("⏳ هم‌صحبت آماده‌ای با موجودی کافی پیدا نشد؛ در حال جستجوی مخاطب ناشناس...", [[{ id: "anon_stop", label: "لغو جستجو ❌" }]]);
        return;
      }
      const cSearcher = await chargeForConnection(ctx.userId);
      if (!cSearcher.ok) {
        await margoCoinAdminAdjust(ctx, candidate.userId, chatCost, "بازگشت هزینه اتصال ناموفق", "بازگشت هزینه اتصال ناموفق", "system");
        queue.push(candidate);
        await ctx.kvPut("anon_queue", queue);
        await ctx.reply("❌ موجودی سکه شما برای گفتگوی جدید کافی نیست (" + chatCost + " سکه لازم است). لطفاً اول سکه خریداری کنید:", [[{ id: "anon_buy", label: "خرید سکه 🛒" }], [{ id: "anon_wallet_back", label: "بازگشت 🔙" }]]);
        return;
      }

      await ctx.kvPut("anon_queue", queue);
      await ctx.kvPut("pair_" + ctx.userId, { partnerId: candidate.userId, partnerChatId: candidate.chatId });
      await ctx.kvPut("pair_" + candidate.userId, { partnerId: ctx.userId, partnerChatId: ctx.chatId });

      const p1 = await ctx.kvGet("prof_" + ctx.userId, { chats: 0 });
      await ctx.kvPut("prof_" + ctx.userId, { chats: (p1.chats || 0) + 1 });
      const p2 = await ctx.kvGet("prof_" + candidate.userId, { chats: 0 });
      await ctx.kvPut("prof_" + candidate.userId, { chats: (p2.chats || 0) + 1 });

      const chatControls = [[{ id: "anon_next", label: "نفر بعدی ⏭️" }, { id: "anon_stop", label: "قطع گفتگو ❌" }]];
      let connectText = "✅ یک مخاطب ناشناس پیدا شد! سلام کن:";
      if (chatCost > 0) connectText += "\n💰 " + chatCost + " سکه از کیف پول شما کسر شد (موجودی: " + cSearcher.balance + " سکه).";
      await ctx.reply(connectText, chatControls);
      let partnerText = "✅ یک مخاطب ناشناس به شما متصل شد! سلام کن:";
      if (chatCost > 0) partnerText += "\n💰 " + chatCost + " سکه از کیف پول شما کسر شد (موجودی: " + cCandidate.balance + " سکه).";
      await ctx.sendTo(candidate.chatId, partnerText, chatControls);
    } else {
      queue.push({ userId: ctx.userId, chatId: ctx.chatId, platform: ctx.platform, joinedAt: Date.now() });
      await ctx.kvPut("anon_queue", queue);
      let waitText = "⏳ در حال جستجوی مخاطب ناشناس... لطفاً منتظر بمانید.";
      if (chatCost > 0 && (await coinBalance(ctx.userId)) < chatCost) {
        waitText += "\n\n⚠️ توجه: برای اتصال به گفتگو به " + chatCost + " سکه نیاز دارید. موجودی فعلی شما " + (await coinBalance(ctx.userId)) + " سکه است؛ از «کیف پول و خرید سکه» شارژ کنید.";
      }
      await ctx.reply(waitText, [[{ id: "coin_shop_from_queue", label: "خرید سکه 🛒" }], [{ id: "anon_stop", label: "لغو جستجو ❌" }]]);
    }
    return;
  }
  if (ctx.buttonId === "coin_shop_from_queue") {
    await ctx.reply("🛒 برای خرید سکه به فروشگاه بروید:", [[{ id: "anon_buy", label: "خرید سکه 🛒" }], [{ id: "anon_stop", label: "لغو جستجو ❌" }]]);
    return;
  }

  // ============ Relay messages (original behavior preserved) ============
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

  const [fxRes, cgRes, cbBtc, cbEth, cbTon, cbPaxg, binTon] = await Promise.all([
    fetchJson("https://open.er-api.com/v6/latest/USD").catch(() => null),
    fetchJson("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,the-open-network,tether,pax-gold&vs_currencies=usd").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/BTC-USD/spot").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/ETH-USD/spot").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/TON-USD/spot").catch(() => null),
    fetchJson("https://api.coinbase.com/v2/prices/PAXG-USD/spot").catch(() => null),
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

  const btc = cgRes?.bitcoin?.usd || Number(cbBtc?.data?.amount || 0);
  const eth = cgRes?.ethereum?.usd || Number(cbEth?.data?.amount || 0);
  const ton = cgRes?.["the-open-network"]?.usd || Number(cbTon?.data?.amount || 0) || Number(binTon?.price || 0);
  const goldOz = cgRes?.["pax-gold"]?.usd || Number(cbPaxg?.data?.amount || 0);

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
function mailWithTimeout(opts = {}, ms = 4500) {
  if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function") {
    return { ...opts, signal: AbortSignal.timeout(ms) };
  }
  return opts;
}

function stripMailHtml(raw) {
  const s = Array.isArray(raw) ? raw.join(" ") : String(raw || "");
  return s.replace(/<style[\s\S]*?<\/style>/gi, " ")
    .replace(/<script[\s\S]*?<\/script>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/\s+/g, " ")
    .trim();
}

async function tryMailTmStyle(base) {
  const headers = {
    "Accept": "application/json",
    "Content-Type": "application/json",
    "User-Agent": "Mozilla/5.0 (compatible; MargoBot/3.1)"
  };
  const domRes = await fetch(base + "/domains", mailWithTimeout({ headers }, 3500));
  if (!domRes.ok) throw new Error(base + " HTTP " + domRes.status);
  const domData = await domRes.json().catch(() => null);
  const list = domData?.["hydra:member"] || [];
  const activeDom = list.find(d => d && d.isActive !== false && d.domain) || list[0];
  const domain = activeDom?.domain;
  if (!domain) throw new Error(base + " بدون دامنه فعال");

  const rand = Math.random().toString(36).substring(2, 10);
  const address = "margo_" + rand + "@" + domain;
  const password = "Mg!" + rand + "99";

  const accRes = await fetch(base + "/accounts", mailWithTimeout({
    method: "POST",
    headers,
    body: JSON.stringify({ address, password })
  }, 4500));
  if (!accRes.ok) throw new Error("ساخت حساب ناموفق (" + accRes.status + ")");

  const tokRes = await fetch(base + "/token", mailWithTimeout({
    method: "POST",
    headers,
    body: JSON.stringify({ address, password })
  }, 4500));
  const tokData = await tokRes.json().catch(() => null);
  if (!tokData || !tokData.token) throw new Error("توکن دریافت نشد");
  return { provider: "mailtm", address, token: tokData.token, baseUrl: base };
}

async function createTempMailAccount() {
  let lastError = "سرویس ایمیل موقت موقتاً در دسترس نیست";

  // 1. Try Mail.tm first (fast fail on blocked IPs)
  try {
    return await tryMailTmStyle("https://api.mail.tm");
  } catch (e) {
    lastError = e?.message || String(e);
  }

  // 2. GuerrillaMail (works reliably from Cloudflare Workers edge)
  try {
    const gRes = await fetch(
      "https://api.guerrillamail.com/ajax.php?f=get_email_address&ip=127.0.0.1&agent=MargoBot",
      mailWithTimeout({ headers: { "Accept": "application/json", "User-Agent": "Mozilla/5.0" } }, 5000)
    );
    if (gRes.ok) {
      const gData = await gRes.json().catch(() => null);
      if (gData && gData.email_addr && gData.sid_token) {
        return {
          provider: "guerrilla",
          address: gData.email_addr,
          sidToken: gData.sid_token
        };
      }
    } else {
      lastError = "GuerrillaMail HTTP " + gRes.status;
    }
  } catch (e) {
    lastError = e?.message || String(e);
  }

  // 3. Maildrop.cc GraphQL fallback (works reliably from Cloudflare Workers edge)
  try {
    const mailbox = "margo" + Math.random().toString(36).substring(2, 10);
    const mdRes = await fetch("https://api.maildrop.cc/graphql", mailWithTimeout({
      method: "POST",
      headers: { "Content-Type": "application/json", "Accept": "application/json", "User-Agent": "Mozilla/5.0" },
      body: JSON.stringify({ query: "query { inbox(mailbox: \"" + mailbox + "\") { id } }" })
    }, 5000));
    if (mdRes.ok) {
      const mdJson = await mdRes.json().catch(() => null);
      if (mdJson && mdJson.data && Array.isArray(mdJson.data.inbox)) {
        return {
          provider: "maildrop",
          address: mailbox + "@maildrop.cc",
          mailbox
        };
      }
    }
  } catch (e) {
    lastError = e?.message || String(e);
  }

  // 4. Mail.gw final fallback
  try {
    return await tryMailTmStyle("https://api.mail.gw");
  } catch (e) {
    lastError = e?.message || String(e);
  }

  throw new Error(lastError);
}

async function fetchTempMailInbox(acc) {
  if (acc.provider === "guerrilla" && acc.sidToken) {
    const listRes = await fetch(
      "https://api.guerrillamail.com/ajax.php?f=get_email_list&offset=0&sid_token=" + encodeURIComponent(acc.sidToken),
      mailWithTimeout({ headers: { "Accept": "application/json", "User-Agent": "Mozilla/5.0" } }, 6000)
    );
    if (!listRes || !listRes.ok) return null;
    const data = await listRes.json().catch(() => ({}));
    const rawList = Array.isArray(data?.list) ? data.list : [];
    if (rawList.length === 0) return [];
    const first = rawList[0];
    const detRes = await fetch(
      "https://api.guerrillamail.com/ajax.php?f=fetch_email&email_id=" + encodeURIComponent(String(first.mail_id)) + "&sid_token=" + encodeURIComponent(acc.sidToken),
      mailWithTimeout({ headers: { "Accept": "application/json", "User-Agent": "Mozilla/5.0" } }, 6000)
    ).catch(() => null);
    const detail = detRes && detRes.ok ? await detRes.json().catch(() => first) : first;
    return rawList.map((m, idx) => ({
      from: m.mail_from || "نامشخص",
      subject: m.mail_subject || "(بدون عنوان)",
      body: idx === 0
        ? stripMailHtml(detail?.mail_body || m.mail_excerpt || "")
        : stripMailHtml(m.mail_excerpt || "")
    }));
  }

  if (acc.provider === "maildrop" && acc.mailbox) {
    const listRes = await fetch("https://api.maildrop.cc/graphql", mailWithTimeout({
      method: "POST",
      headers: { "Content-Type": "application/json", "Accept": "application/json", "User-Agent": "Mozilla/5.0" },
      body: JSON.stringify({ query: "query { inbox(mailbox: \"" + acc.mailbox + "\") { id headerfrom subject date } }" })
    }, 6000));
    if (!listRes || !listRes.ok) return null;
    const data = await listRes.json().catch(() => ({}));
    const rawList = data?.data?.inbox || [];
    if (rawList.length === 0) return [];
    const first = rawList[0];
    const detRes = await fetch("https://api.maildrop.cc/graphql", mailWithTimeout({
      method: "POST",
      headers: { "Content-Type": "application/json", "Accept": "application/json", "User-Agent": "Mozilla/5.0" },
      body: JSON.stringify({ query: "query { message(mailbox: \"" + acc.mailbox + "\", id: \"" + first.id + "\") { id headerfrom subject data html } }" })
    }, 6000)).catch(() => null);
    const detJson = detRes && detRes.ok ? await detRes.json().catch(() => null) : null;
    const detail = detJson?.data?.message || {};
    return rawList.map((m, idx) => ({
      from: m.headerfrom || "نامشخص",
      subject: m.subject || "(بدون عنوان)",
      body: idx === 0 ? (detail.data || stripMailHtml(detail.html || "")) : ""
    }));
  }

  if (!acc.token) return null;
  const base = acc.baseUrl || "https://api.mail.tm";
  const msgRes = await fetch(base + "/messages", mailWithTimeout({
    headers: {
      "Authorization": "Bearer " + acc.token,
      "Accept": "application/json",
      "User-Agent": "Mozilla/5.0 (compatible; MargoBot/3.1)"
    }
  }, 7000)).catch(() => null);
  if (!msgRes || !msgRes.ok) return null;
  const msgData = await msgRes.json().catch(() => ({}));
  const list = msgData?.["hydra:member"] || [];
  if (list.length === 0) return [];
  const first = list[0];
  const detail = await fetch(base + "/messages/" + first.id, mailWithTimeout({
    headers: {
      "Authorization": "Bearer " + acc.token,
      "Accept": "application/json"
    }
  }, 6000)).then(r => r.json()).catch(() => first);
  return list.map((m, idx) => ({
    from: m.from?.address || "نامشخص",
    subject: m.subject || "(بدون عنوان)",
    body: idx === 0 ? (detail.text || stripMailHtml(detail.html) || first.intro || "") : (m.intro || "")
  }));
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
    if (!acc || !acc.address) {
      await ctx.reply("ابتدا یک ایمیل موقت بسازید:", buttons);
      return;
    }
    const items = await fetchTempMailInbox(acc);
    if (items === null) {
      await ctx.reply("⚠️ اتصال به صندوق ورودی برقرار نشد. می‌توانید یک ایمیل جدید بسازید:", buttons);
      return;
    }
    if (items.length === 0) {
      await ctx.reply("📭 صندوق ورودی (" + acc.address + ") هنوز خالی است.", buttons);
      return;
    }
    const preview = items.slice(0, 4).map((m, i) => (i + 1) + ". از: " + m.from + "\nموضوع: " + m.subject).join("\n\n");
    const bodyText = String(items[0].body || "").slice(0, 1200);
    await ctx.reply(
      "📬 صندوق ایمیل: " + acc.address + "\n\n" + preview + "\n\n📄 متن آخرین ایمیل:\n" + (bodyText || "(محتوای متنی ندارد)"),
      buttons
    );
    return;
  }

  const existing = await ctx.kvGet("mail_" + ctx.userId, null);
  const currentInfo = existing ? ("\n\n📩 ایمیل فعلی شما:\n" + existing.address) : "";
  await ctx.reply("📧 ربات ایمیل موقت واقعی (ساخت آنی و دریافت کد تایید)" + currentInfo, buttons);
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
    {
      ua: "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12) gzip",
      client: { clientName: "ANDROID_VR", clientVersion: "1.60.19", androidSdkVersion: 32, osName: "Android", osVersion: "12", hl: "fa" }
    },
    {
      ua: "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5 like Mac OS X)",
      client: { clientName: "IOS", clientVersion: "19.29.1", deviceModel: "iPhone16,2", hl: "fa" }
    }
  ];
  let fallbackMeta = null;
  for (const entry of clients) {
    try {
      const opts = {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "User-Agent": entry.ua
        },
        body: JSON.stringify({ videoId, context: { client: entry.client } })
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
        .sort((a, b) => {
          const aM4a = String(a.mimeType || "").includes("audio/mp4") ? 1 : 0;
          const bM4a = String(b.mimeType || "").includes("audio/mp4") ? 1 : 0;
          if (bM4a !== aM4a) return bM4a - aM4a;
          return Number(b.bitrate || 0) - Number(a.bitrate || 0);
        });
      const videoUrl = muxedMp4[0]?.url || allFormats.find(f => String(f.mimeType || "").includes("video/"))?.url || "";
      const audioUrl = audioOnly[0]?.url || "";
      if (videoUrl || audioUrl) {
        return {
          title: details.title || "",
          author: details.author || "",
          thumbnail: "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg",
          videoUrl,
          audioUrl,
          qualityLabel: muxedMp4[0]?.qualityLabel || (muxedMp4[0]?.height ? (muxedMp4[0].height + "p") : "MP4")
        };
      }
      if (!fallbackMeta && details.title) {
        fallbackMeta = {
          title: details.title,
          author: details.author || "",
          thumbnail: "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg",
          videoUrl: "",
          audioUrl: "",
          qualityLabel: "MP4"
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
  return fallbackMeta;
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

    private fun worldWarHandler(): String = """
const WW_COUNTRIES = {
  iran: { id: "iran", name: "ایران 🇮🇷", bonus: "اقتصاد و موشکی" },
  russia: { id: "russia", name: "روسیه 🇷🇺", bonus: "زرهی و پدافند" },
  germany: { id: "germany", name: "آلمان 🇩🇪", bonus: "صنعت و تانک" },
  usa: { id: "usa", name: "آمریکا 🇺🇸", bonus: "نیروی هوایی" },
  china: { id: "china", name: "چین 🇨🇳", bonus: "پیاده‌نظام و تولید" },
  turkey: { id: "turkey", name: "ترکیه 🇹🇷", bonus: "پهپاد و چابکی" }
};

const WW_UNITS = {
  infantry: { name: "سرباز پیاده 🪖", batch: 25, coins: 900, oil: 0, steel: 15, atk: 2, def: 2 },
  tanks: { name: "تانک سنگین 🚜", batch: 3, coins: 1100, oil: 25, steel: 45, atk: 22, def: 18 },
  jets: { name: "جنگنده بمب‌افکن ✈️", batch: 1, coins: 1300, oil: 50, steel: 30, atk: 55, def: 20 },
  airdef: { name: "سامانه پدافند هوایی 🛡️", batch: 2, coins: 1050, oil: 10, steel: 40, atk: 8, def: 58 },
  missiles: { name: "موشک بالستیک 🚀", batch: 1, coins: 1700, oil: 60, steel: 60, atk: 125, def: 0 }
};

function wwCalcPower(p) {
  const atk = (p.infantry || 0) * 2 + (p.tanks || 0) * 22 + (p.jets || 0) * 55 + (p.airdef || 0) * 8 + (p.missiles || 0) * 125;
  const def = (p.infantry || 0) * 2 + (p.tanks || 0) * 18 + (p.jets || 0) * 20 + (p.airdef || 0) * 58;
  return { atk, def, total: Math.round((atk + def) / 2) + (p.ecoLevel || 1) * 40 };
}

function wwCreateNation(userId, chatId, platform, countryName, startCoins) {
  return {
    userId,
    chatId,
    platform,
    country: countryName,
    coins: startCoins,
    oil: 300,
    steel: 300,
    ecoLevel: 1,
    infantry: 50,
    tanks: 4,
    jets: 1,
    airdef: 2,
    missiles: 1,
    score: 100,
    wins: 0,
    losses: 0,
    alliance: "",
    shieldUntil: 0,
    lastCollectAt: 0,
    lastAttackAt: 0,
    lastDailyAt: 0,
    createdAt: Date.now()
  };
}

function wwMainMenu() {
  return [
    [{ id: "ww_status", label: "وضعیت کشور و ارتش 🎖️" }, { id: "ww_economy", label: "اقتصاد و منابع ⛏️" }],
    [{ id: "ww_shop", label: "کارخانه تسلیحات 🏭" }, { id: "ww_war", label: "جبهه نبرد و حمله ⚔️" }],
    [{ id: "ww_alliance", label: "ائتلاف و دیپلماسی 🤝" }, { id: "ww_top", label: "رتبه‌بندی جهانی 🏆" }],
    [{ id: "ww_daily", label: "پاداش روزانه 🎁" }, { id: "ww_advisor", label: "فرمانده هوش مصنوعی 🧠" }]
  ];
}

async function wwSyncWorldIndex(ctx, p) {
  const world = await ctx.kvGet("ww_world", []);
  const arr = Array.isArray(world) ? world : [];
  const pwr = wwCalcPower(p);
  const summary = {
    userId: p.userId,
    chatId: p.chatId,
    platform: p.platform,
    country: p.country,
    score: p.score || 0,
    power: pwr.total,
    alliance: p.alliance || "",
    shieldUntil: p.shieldUntil || 0,
    updatedAt: Date.now()
  };
  const idx = arr.findIndex(x => x.userId === p.userId);
  if (idx >= 0) arr[idx] = summary;
  else arr.unshift(summary);
  arr.sort((a, b) => (b.score || 0) - (a.score || 0));
  await ctx.kvPut("ww_world", arr.slice(0, 80));
}

async function wwSavePlayer(ctx, p) {
  p.chatId = ctx.chatId;
  p.platform = ctx.platform;
  await ctx.kvPut("ww_p_" + p.userId, p);
  await wwSyncWorldIndex(ctx, p);
}

async function wwCallCommanderAi(cfg, env, systemPrompt, userPrompt) {
  const key = String(env.AI_API_KEY || "").trim();
  const optsTimeout = () => (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function")
    ? AbortSignal.timeout(5500)
    : undefined;

  if (key.startsWith("AIza")) {
    try {
      const res = await fetch(
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + encodeURIComponent(key),
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          signal: optsTimeout(),
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemPrompt }] },
            contents: [{ role: "user", parts: [{ text: userPrompt }] }]
          })
        }
      );
      const data = await res.json().catch(() => null);
      const txt = data?.candidates?.[0]?.content?.parts?.[0]?.text;
      if (txt) return txt.trim();
    } catch {}
  } else if (key.startsWith("sk-")) {
    try {
      const endpoint = key.startsWith("sk-or-")
        ? "https://openrouter.ai/api/v1/chat/completions"
        : "https://api.openai.com/v1/chat/completions";
      const res = await fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json", "Authorization": "Bearer " + key },
        signal: optsTimeout(),
        body: JSON.stringify({
          model: key.startsWith("sk-or-") ? "openai/gpt-4o-mini" : "gpt-4o-mini",
          messages: [{ role: "system", content: systemPrompt }, { role: "user", content: userPrompt }]
        })
      });
      const data = await res.json().catch(() => null);
      const txt = data?.choices?.[0]?.message?.content;
      if (txt) return txt.trim();
    } catch {}
  }

  if (env.AI) {
    try {
      const aiOut = await env.AI.run("@cf/meta/llama-3.1-8b-instruct", {
        messages: [{ role: "system", content: systemPrompt }, { role: "user", content: userPrompt }]
      });
      const txt = aiOut?.response || aiOut?.result?.response;
      if (txt) return String(txt).trim();
    } catch {}
  }
  return "";
}

function wwBuildOfflineAdvice(p, pwr) {
  const tips = [];
  if (p.coins < 1500) tips.push("خزانه شما کم است؛ فوراً از بخش اقتصاد مالیات و منابع جمع‌آوری کنید.");
  if (p.airdef < 4) tips.push("پدافند هوایی کشور ضعیف است؛ حداقل ۲ سامانه پدافند برای مقابله با بمباران بسازید.");
  if (pwr.atk < pwr.def * 0.9) tips.push("قدرت تهاجمی از دفاعی عقب‌تر است؛ تانک سنگین و جنگنده اضافه کنید.");
  if (!p.alliance) tips.push("هنوز عضو ائتلافی نیستید؛ با ساخت یا عضویت در ائتلاف، امنیت کشور را بالا ببرید.");
  if (tips.length === 0) tips.push("ارتش در وضعیت توازن عالی است! برای فتح رده اول جهانی، به پایگاه دشمن یا رقبا حمله کنید.");
  return "🧠 تحلیل ستاد فرماندهی برای «" + p.country + "»:\n" +
    "⚔️ قدرت حمله: " + pwr.atk + " | 🛡️ قدرت دفاع: " + pwr.def + "\n\n" +
    tips.map((t, i) => (i + 1) + ". " + t).join("\n");
}

function wwCountryPickerButtons() {
  return [
    [{ id: "ww_pick_iran", label: "ایران 🇮🇷" }, { id: "ww_pick_russia", label: "روسیه 🇷🇺" }],
    [{ id: "ww_pick_germany", label: "آلمان 🇩🇪" }, { id: "ww_pick_usa", label: "آمریکا 🇺🇸" }],
    [{ id: "ww_pick_china", label: "چین 🇨🇳" }, { id: "ww_pick_turkey", label: "ترکیه 🇹🇷" }]
  ];
}

async function handleBotEvent(ctx, env) {
  const cfg = ctx.config || {};
  const worldName = String(cfg.WORLD_NAME || "نبرد جهانی مارگو — فصل ۱").trim();
  const startCoins = Math.max(1000, Number(cfg.START_COINS || 5000) || 5000);
  const atkCooldownSec = Math.max(15, Number(cfg.ATTACK_COOLDOWN_SEC || 90) || 90);
  const lorePrompt = String(
    cfg.WORLD_LORE_PROMPT ||
    "تو فرمانده کل و تحلیل‌گر ارشد یک بازی استراتژیک جنگ جهانی فارسی‌زبان هستی. با لحنی حماسی و تاکتیکی وضعیت کشور و نبرد را در ۳ خط تحلیل کن."
  ).trim();

  // Admin Commands
  if (ctx.isAdmin()) {
    if (ctx.text === "/ww_admin") {
      const world = await ctx.kvGet("ww_world", []);
      await ctx.reply(
        "👑 پنل فرماندهی ادمین جنگ جهانی\n" +
        "🌍 دنیا: " + worldName + "\n" +
        "🏳️ تعداد کل کشورها: " + (Array.isArray(world) ? world.length : 0) + "\n\n" +
        "دستورات ادمین:\n" +
        "• /ww_event متن_خبر — ارسال بیانیه فوری برای همه بازیکنان\n" +
        "• /ww_gift شناسه_کاربر مقدار_سکه — اهدای سکه جنگی\n" +
        "• /ww_reset — ریست کردن رده‌بندی فصل جدید",
        wwMainMenu()
      );
      return;
    }
    if (ctx.text.startsWith("/ww_gift ")) {
      const parts = ctx.text.replace("/ww_gift ", "").trim().split(/\s+/);
      const targetId = parts[0];
      const amt = Number(parts[1] || 0);
      if (!targetId || !amt) {
        await ctx.reply("فرمت: /ww_gift USER_ID 5000");
        return;
      }
      const target = await ctx.kvGet("ww_p_" + targetId, null);
      if (!target) {
        await ctx.reply("❌ بازیکنی با شناسه " + targetId + " پیدا نشد.");
        return;
      }
      target.coins = Number(target.coins || 0) + amt;
      await ctx.kvPut("ww_p_" + target.userId, target);
      await wwSyncWorldIndex(ctx, target);
      await ctx.sendTo(target.chatId, "🎁 کمک اضطراری فرماندهی کل: +" + amt + " سکه به خزانه «" + target.country + "» واریز شد!");
      await ctx.reply("✅ مبلغ " + amt + " سکه به «" + target.country + "» اهدا شد.");
      return;
    }
    if (ctx.text.startsWith("/ww_event ")) {
      const news = ctx.text.replace("/ww_event ", "").trim();
      const world = await ctx.kvGet("ww_world", []);
      let sent = 0;
      for (const w of (Array.isArray(world) ? world : []).slice(0, 40)) {
        if (w.chatId) {
          await sendToPlatform(ctx.env, w.platform || ctx.platform, w.chatId, "🚨 بیانیه فوری ستاد جنگ جهانی:\n\n" + news, [], ctx._outbox);
          sent++;
        }
      }
      await ctx.reply("📢 بیانیه جنگ جهانی برای " + sent + " فرمانده ارسال شد.");
      return;
    }
    if (ctx.text === "/ww_reset") {
      await ctx.kvPut("ww_world", []);
      await ctx.kvPut("ww_alliances", {});
      await ctx.reply("♻️ جدول رده‌بندی و ائتلاف‌ها برای فصل جدید ریست شد.");
      return;
    }
  }

  let player = await ctx.kvGet("ww_p_" + ctx.userId, null);

  if (ctx.buttonId.startsWith("ww_pick_")) {
    const code = ctx.buttonId.replace("ww_pick_", "");
    const c = WW_COUNTRIES[code];
    if (c) {
      if (!player) {
        player = wwCreateNation(ctx.userId, ctx.chatId, ctx.platform, c.name, startCoins);
      } else {
        player.country = c.name;
      }
      await wwSavePlayer(ctx, player);
      await ctx.reply(
        "🎖️ فرمانده! پرچم «" + player.country + "» در " + worldName + " برافراشته شد!\n" +
        "⭐ مزیت استراتژیک: " + c.bonus + "\n" +
        "💰 خزانه اولیه: " + player.coins + " سکه | 🛢️ نفت: " + player.oil + " | 🔩 فولاد: " + player.steel + "\n\n" +
        "از منوی فرماندهی زیر کشور خود را قدرتمند کنید و به رده اول جهان برسید:",
        wwMainMenu()
      );
      return;
    }
  }

  if (ctx.text.startsWith("/country ")) {
    const customName = ctx.text.replace("/country ", "").trim().slice(0, 28);
    if (customName) {
      if (!player) {
        player = wwCreateNation(ctx.userId, ctx.chatId, ctx.platform, "🏴 " + customName, startCoins);
      } else {
        player.country = "🏴 " + customName;
      }
      await wwSavePlayer(ctx, player);
      await ctx.reply("✅ کشور اختصاصی «" + player.country + "» با خزانه " + player.coins + " سکه ثبت شد!", wwMainMenu());
      return;
    }
  }

  if (!player) {
    await ctx.reply(
      "🌍 به «" + worldName + "» خوش آمدید!\n\n" +
      "در این نبرد جهانی، فرماندهی یک کشور را برعهده بگیرید؛ منابع استخراج کنید، ارتش و موشک بالستیک بسازید، ائتلاف تشکیل دهید و امپراتوری خود را بسازید.\n\n" +
      "👇 کشور خود را انتخاب کنید (یا با دستور /country نام_دلخواه کشور خودتان را بسازید):",
      wwCountryPickerButtons()
    );
    return;
  }

  const pwr = wwCalcPower(player);
  const now = Date.now();
  const shieldRemMin = player.shieldUntil > now ? Math.ceil((player.shieldUntil - now) / 60000) : 0;

  if (ctx.text === "/start" || ctx.text === "/help" || ctx.buttonId === "ww_home" || ctx.buttonId === "ww_status") {
    await ctx.reply(
      "🎖️ اتاق فرماندهی «" + player.country + "»\n" +
      "🌍 " + worldName + "\n" +
      "━━━━━━━━━━━━━━━\n" +
      "💰 سکه: " + Math.round(player.coins) + " | 🛢️ نفت: " + Math.round(player.oil) + " | 🔩 فولاد: " + Math.round(player.steel) + "\n" +
      "🏭 سطح اقتصاد: " + player.ecoLevel + " | 🤝 ائتلاف: " + (player.alliance || "مستقل") + "\n" +
      "🛡️ سپر دفاعی: " + (shieldRemMin > 0 ? (shieldRemMin + " دقیقه فعال ✅") : "خاموش ⚪") + "\n" +
      "━━━━━━━━━━━━━━━\n" +
      "🪖 پیاده: " + player.infantry + " | 🚜 تانک: " + player.tanks + "\n" +
      "✈️ جنگنده: " + player.jets + " | 🛡️ پدافند: " + player.airdef + " | 🚀 موشک: " + player.missiles + "\n" +
      "⚔️ قدرت حمله: " + pwr.atk + " | 🛡️ دفاع: " + pwr.def + "\n" +
      "🏆 امتیاز جنگ: " + player.score + " (برد: " + player.wins + " / باخت: " + player.losses + ")",
      wwMainMenu()
    );
    return;
  }

  if (ctx.buttonId === "ww_economy") {
    const upgCost = player.ecoLevel * 1500;
    const yieldCoins = 1000 + player.ecoLevel * 450;
    await ctx.reply(
      "⛏️ وزارت اقتصاد و منابع «" + player.country + "»\n\n" +
      "🏭 سطح فعلی اقتصاد: " + player.ecoLevel + "\n" +
      "💵 درآمد هر نوبت استخراج: " + yieldCoins + " سکه + نفت و فولاد\n" +
      "📈 هزینه ارتقا به سطح " + (player.ecoLevel + 1) + ": " + upgCost + " سکه\n" +
      "🛡️ هزینه خرید سپر صلح ۳۰ دقیقه‌ای: 900 سکه",
      [
        [{ id: "ww_collect", label: "جمع‌آوری مالیات و منابع ⛏️" }],
        [{ id: "ww_upgrade_eco", label: "ارتقای اقتصاد (" + upgCost + " سکه) 📈" }],
        [{ id: "ww_shield", label: "خرید سپر دفاعی ۳۰ دقیقه (900 سکه) 🛡️" }],
        [{ id: "ww_home", label: "بازگشت به اتاق فرمان 🔙" }]
      ]
    );
    return;
  }

  if (ctx.buttonId === "ww_collect") {
    const waitMs = 60000;
    const remSec = Math.ceil((waitMs - (now - (player.lastCollectAt || 0))) / 1000);
    if (remSec > 0) {
      await ctx.reply("⏳ کارخانه‌ها در حال استخراج هستند! " + remSec + " ثانیه دیگر دوباره جمع‌آوری کنید.", wwMainMenu());
      return;
    }
    const gainCoins = 1000 + player.ecoLevel * 450;
    const gainOil = 120 + player.ecoLevel * 45;
    const gainSteel = 120 + player.ecoLevel * 45;
    player.coins += gainCoins;
    player.oil += gainOil;
    player.steel += gainSteel;
    player.lastCollectAt = now;
    await wwSavePlayer(ctx, player);
    await ctx.reply(
      "✅ منابع استخراج و به خزانه واریز شد:\n+" + gainCoins + " 💰 سکه\n+" + gainOil + " 🛢️ نفت\n+" + gainSteel + " 🔩 فولاد",
      wwMainMenu()
    );
    return;
  }

  if (ctx.buttonId === "ww_upgrade_eco") {
    const cost = player.ecoLevel * 1500;
    if (player.coins < cost) {
      await ctx.reply("❌ سکه کافی نیست! برای ارتقای اقتصاد به " + cost + " سکه نیاز دارید.", wwMainMenu());
      return;
    }
    player.coins -= cost;
    player.ecoLevel += 1;
    player.score += 20;
    await wwSavePlayer(ctx, player);
    await ctx.reply("🎉 اقتصاد کشور به سطح " + player.ecoLevel + " ارتقا یافت! درآمد شما ۲۵٪ افزایش پیدا کرد.", wwMainMenu());
    return;
  }

  if (ctx.buttonId === "ww_shield") {
    if (player.coins < 900) {
      await ctx.reply("❌ برای فعال‌سازی سپر دفاعی ۹۰۰ سکه نیاز دارید.", wwMainMenu());
      return;
    }
    player.coins -= 900;
    player.shieldUntil = now + 30 * 60000;
    await wwSavePlayer(ctx, player);
    await ctx.reply("🛡️ سپر دفاعی کشور به مدت ۳۰ دقیقه فعال شد! هیچ کشوری نمی‌تواند شما را غارت کند.", wwMainMenu());
    return;
  }

  if (ctx.buttonId === "ww_daily") {
    const cooldownMs = 20 * 3600 * 1000;
    if (now - (player.lastDailyAt || 0) < cooldownMs) {
      const remHrs = Math.ceil((cooldownMs - (now - player.lastDailyAt)) / 3600000);
      await ctx.reply("⏳ پاداش روزانه تدارکات قبلاً دریافت شده است. حدود " + remHrs + " ساعت دیگر برگردید.", wwMainMenu());
      return;
    }
    player.coins += 2500;
    player.oil += 220;
    player.steel += 220;
    player.lastDailyAt = now;
    await wwSavePlayer(ctx, player);
    await ctx.reply("🎁 محموله تدارکات روزانه رسید!\n+2500 💰 سکه | +220 🛢️ نفت | +220 🔩 فولاد", wwMainMenu());
    return;
  }

  if (ctx.buttonId === "ww_shop") {
    const shopText =
      "🏭 کارخانه تسلیحات نظامی\n" +
      "خزانه شما: " + Math.round(player.coins) + " 💰 | " + Math.round(player.oil) + " 🛢️ | " + Math.round(player.steel) + " 🔩\n\n" +
      Object.entries(WW_UNITS).map(([k, u]) =>
        "• " + u.name + " (×" + u.batch + ")\n  قیمت: " + u.coins + " سکه" +
        (u.oil ? (" + " + u.oil + " نفت") : "") +
        (u.steel ? (" + " + u.steel + " فولاد") : "") +
        " | حمله +" + (u.atk * u.batch) + " دفاع +" + (u.def * u.batch)
      ).join("\n\n");
    await ctx.reply(shopText, [
      [{ id: "ww_buy_infantry", label: "خرید ۲۵ سرباز 🪖 (900 سکه)" }],
      [{ id: "ww_buy_tanks", label: "خرید ۳ تانک 🚜 (1100 سکه)" }, { id: "ww_buy_jets", label: "خرید ۱ جنگنده ✈️ (1300 سکه)" }],
      [{ id: "ww_buy_airdef", label: "خرید ۲ پدافند 🛡️ (1050 سکه)" }, { id: "ww_buy_missiles", label: "خرید ۱ موشک 🚀 (1700 سکه)" }],
      [{ id: "ww_home", label: "بازگشت به اتاق فرمان 🔙" }]
    ]);
    return;
  }

  if (ctx.buttonId.startsWith("ww_buy_")) {
    const uKey = ctx.buttonId.replace("ww_buy_", "");
    const u = WW_UNITS[uKey];
    if (!u) {
      await ctx.reply("واحد نظامی یافت نشد.", wwMainMenu());
      return;
    }
    if (player.coins < u.coins || player.oil < u.oil || player.steel < u.steel) {
      await ctx.reply(
        "❌ منابع کافی ندارید!\nنیاز: " + u.coins + " سکه" + (u.oil ? (", " + u.oil + " نفت") : "") + (u.steel ? (", " + u.steel + " فولاد") : ""),
        wwMainMenu()
      );
      return;
    }
    player.coins -= u.coins;
    player.oil -= u.oil;
    player.steel -= u.steel;
    player[uKey] = Number(player[uKey] || 0) + u.batch;
    player.score += 12;
    await wwSavePlayer(ctx, player);
    const nextPwr = wwCalcPower(player);
    await ctx.reply(
      "✅ +" + u.batch + " " + u.name + " به ارتش اضافه شد!\n⚔️ قدرت حمله جدید: " + nextPwr.atk + " | 🛡️ دفاع: " + nextPwr.def,
      wwMainMenu()
    );
    return;
  }

  if (ctx.buttonId === "ww_war") {
    const world = await ctx.kvGet("ww_world", []);
    const opponents = (Array.isArray(world) ? world : [])
      .filter(w => w.userId !== ctx.userId && (!player.alliance || w.alliance !== player.alliance))
      .slice(0, 5);

    const warButtons = [
      [{ id: "ww_atk_ai", label: "⚔️ حمله به پایگاه ارتش دشمن (ماموریت فوری)" }]
    ];
    for (const op of opponents) {
      const shielded = Number(op.shieldUntil || 0) > now;
      warButtons.push([{
        id: "ww_atk_" + op.userId,
        label: (shielded ? "🛡️ " : "🎯 ") + op.country + " (قدرت: " + (op.power || 100) + ")"
      }]);
    }
    warButtons.push([{ id: "ww_home", label: "بازگشت به اتاق فرمان 🔙" }]);

    await ctx.reply(
      "⚔️ جبهه نبرد جهانی\n" +
      "قدرت حمله شما: " + pwr.atk + "\n\n" +
      (opponents.length === 0
        ? "در حال حاضر کشور رقیب دیگری ثبت نشده، می‌توانید به پایگاه ارتش دشمن حمله کنید و غنیمت بگیرید:"
        : "هدف مورد نظر را از لیست زیر برای حمله انتخاب کنید:"),
      warButtons
    );
    return;
  }

  if (ctx.buttonId === "ww_atk_ai") {
    const cdRem = Math.ceil((atkCooldownSec * 1000 - (now - (player.lastAttackAt || 0))) / 1000);
    if (cdRem > 0) {
      await ctx.reply("⏳ یگان‌های تهاجمی در حال تجدید قوا هستند. " + cdRem + " ثانیه دیگر صبر کنید.", wwMainMenu());
      return;
    }
    const enemyDef = Math.max(180, Math.round(pwr.atk * (0.72 + Math.random() * 0.45)));
    const myAtk = Math.round(pwr.atk * (0.9 + Math.random() * 0.25));
    player.lastAttackAt = now;
    player.shieldUntil = 0;

    if (myAtk >= enemyDef) {
      const lootCoins = 950 + Math.floor(Math.random() * 750) + player.ecoLevel * 120;
      const lootOil = 90 + Math.floor(Math.random() * 80);
      const lootSteel = 90 + Math.floor(Math.random() * 80);
      player.coins += lootCoins;
      player.oil += lootOil;
      player.steel += lootSteel;
      player.wins += 1;
      player.score += 30;
      const lostInf = Math.min(player.infantry, Math.max(1, Math.floor(player.infantry * 0.06)));
      player.infantry -= lostInf;
      await wwSavePlayer(ctx, player);

      await ctx.reply(
        "💥 پیروزی درخشان در جبهه جهانی!\n" +
        "⚔️ قدرت عملیات: " + myAtk + " در برابر دفاع دشمن: " + enemyDef + "\n\n" +
        "🎁 غنائم جنگی:\n+" + lootCoins + " 💰 سکه | +" + lootOil + " 🛢️ نفت | +" + lootSteel + " 🔩 فولاد\n" +
        "🏆 +۳۰ امتیاز جنگ | تلفات: " + lostInf + " سرباز",
        wwMainMenu()
      );
    } else {
      const lostInf = Math.min(player.infantry, Math.max(2, Math.floor(player.infantry * 0.14)));
      const lostTank = player.tanks > 1 ? 1 : 0;
      player.infantry -= lostInf;
      player.tanks -= lostTank;
      player.losses += 1;
      player.score = Math.max(0, player.score - 8);
      await wwSavePlayer(ctx, player);
      await ctx.reply(
        "⚠️ حمله به پایگاه دشمن با مقاومت شدید پدافند شکست خورد!\n" +
        "⚔️ حمله شما: " + myAtk + " | 🛡️ دفاع دشمن: " + enemyDef + "\n" +
        "تلفات: " + lostInf + " سرباز" + (lostTank ? " و ۱ تانک" : "") + "\n" +
        "💡 ارتش و موشک‌های خود را تقویت کرده و دوباره حمله کنید.",
        wwMainMenu()
      );
    }
    return;
  }

  if (ctx.buttonId.startsWith("ww_atk_")) {
    const targetId = ctx.buttonId.replace("ww_atk_", "");
    const cdRem = Math.ceil((atkCooldownSec * 1000 - (now - (player.lastAttackAt || 0))) / 1000);
    if (cdRem > 0) {
      await ctx.reply("⏳ برای حمله بعدی " + cdRem + " ثانیه صبر کنید.", wwMainMenu());
      return;
    }
    const target = await ctx.kvGet("ww_p_" + targetId, null);
    if (!target) {
      await ctx.reply("❌ کشور هدف یافت نشد.", wwMainMenu());
      return;
    }
    if (Number(target.shieldUntil || 0) > now) {
      await ctx.reply("🛡️ کشور «" + target.country + "» هم‌اکنون دارای سپر دفاعی فعال است و امکان حمله وجود ندارد!", wwMainMenu());
      return;
    }
    const targetPwr = wwCalcPower(target);
    const myAtk = Math.round(pwr.atk * (0.88 + Math.random() * 0.28));
    const foeDef = Math.round(targetPwr.def * (0.88 + Math.random() * 0.25));
    player.lastAttackAt = now;
    player.shieldUntil = 0;

    if (myAtk > foeDef) {
      const lootCoins = Math.min(Math.round(target.coins * 0.22), 3500);
      const lootOil = Math.min(Math.round(target.oil * 0.2), 300);
      const lootSteel = Math.min(Math.round(target.steel * 0.2), 300);
      player.coins += lootCoins;
      player.oil += lootOil;
      player.steel += lootSteel;
      player.wins += 1;
      player.score += 45;

      target.coins = Math.max(0, target.coins - lootCoins);
      target.oil = Math.max(0, target.oil - lootOil);
      target.steel = Math.max(0, target.steel - lootSteel);
      target.losses = (target.losses || 0) + 1;
      target.infantry = Math.max(0, (target.infantry || 0) - Math.min(target.infantry || 0, 8));
      target.shieldUntil = now + 15 * 60000;

      await wwSavePlayer(ctx, player);
      await ctx.kvPut("ww_p_" + target.userId, target);
      await wwSyncWorldIndex(ctx, target);

      if (target.chatId) {
        await ctx.sendTo(
          target.chatId,
          "🚨 هشدار جنگ! کشور «" + player.country + "» به شما حمله کرد و پیروز شد!\n" +
          "💸 غارت شده: " + lootCoins + " سکه، " + lootOil + " نفت، " + lootSteel + " فولاد\n" +
          "🛡️ سپر اضطراری ۱۵ دقیقه‌ای برای محافظت از شما فعال شد.",
          wwMainMenu()
        );
      }
      await ctx.reply(
        "🏆 پیروزی قاطع بر «" + target.country + "»!\n" +
        "⚔️ قدرت حمله شما: " + myAtk + " | 🛡️ دفاع حریف: " + foeDef + "\n" +
        "💰 غنائم: +" + lootCoins + " سکه | +" + lootOil + " نفت | +" + lootSteel + " فولاد\n" +
        "⭐ +۴۵ امتیاز جهانی",
        wwMainMenu()
      );
    } else {
      player.losses += 1;
      player.score = Math.max(0, player.score - 12);
      const lostInf = Math.min(player.infantry, 6);
      player.infantry -= lostInf;
      target.wins = (target.wins || 0) + 1;
      target.score = (target.score || 0) + 15;
      await wwSavePlayer(ctx, player);
      await ctx.kvPut("ww_p_" + target.userId, target);
      await wwSyncWorldIndex(ctx, target);

      if (target.chatId) {
        await ctx.sendTo(
          target.chatId,
          "🛡️ دفاع قهرمانانه! حمله کشور «" + player.country + "» با قدرت دفاعی شما دفع شد (+۱۵ امتیاز دفاع)!",
          wwMainMenu()
        );
      }
      await ctx.reply(
        "❌ حمله به «" + target.country + "» دفع شد!\n" +
        "⚔️ حمله شما: " + myAtk + " | 🛡️ دفاع حریف: " + foeDef + "\n" +
        "تلفات: " + lostInf + " سرباز.",
        wwMainMenu()
      );
    }
    return;
  }

  if (ctx.buttonId === "ww_alliance") {
    const alliances = await ctx.kvGet("ww_alliances", {});
    const names = Object.keys(alliances || {});
    const btns = names.slice(0, 4).map(a => [{ id: "ww_joinally_" + a, label: "عضویت در ائتلاف «" + a + "» 🤝" }]);
    btns.push([{ id: "ww_home", label: "بازگشت به اتاق فرمان 🔙" }]);
    await ctx.reply(
      "🤝 دیپلماسی و ائتلاف‌های نظامی\n" +
      "ائتلاف فعلی شما: " + (player.alliance ? ("«" + player.alliance + "» ✅") : "بدون ائتلاف") + "\n\n" +
      "دستورات ائتلاف:\n" +
      "• ساخت ائتلاف جدید (۱۰۰۰ سکه):\n/ally_create نام_اتحاد\n" +
      "• عضویت در ائتلاف:\n/ally_join نام_اتحاد\n" +
      "• پیام به اعضای ائتلاف:\n/ally_chat متن_پیام\n\n" +
      (names.length > 0 ? ("ائتلاف‌های فعال (" + names.length + "):\n" + names.map(n => "• " + n + " (" + (alliances[n]?.members?.length || 1) + " عضو)").join("\n")) : "هنوز ائتلافی ساخته نشده است؛ اولین پیمان نظامی را بسازید!"),
      btns
    );
    return;
  }

  if (ctx.text.startsWith("/ally_create ")) {
    const aName = ctx.text.replace("/ally_create ", "").trim().slice(0, 24);
    if (!aName) return;
    if (player.coins < 1000) {
      await ctx.reply("❌ ساخت ائتلاف ۱۰۰۰ سکه هزینه دارد.", wwMainMenu());
      return;
    }
    const alliances = await ctx.kvGet("ww_alliances", {});
    if (alliances[aName]) {
      await ctx.reply("❌ ائتلافی با نام «" + aName + "» از قبل وجود دارد.", wwMainMenu());
      return;
    }
    player.coins -= 1000;
    player.alliance = aName;
    player.score += 25;
    alliances[aName] = { leaderId: player.userId, members: [{ userId: player.userId, chatId: player.chatId, platform: player.platform, country: player.country }] };
    await ctx.kvPut("ww_alliances", alliances);
    await wwSavePlayer(ctx, player);
    await ctx.reply("🤝 پیمان نظامی «" + aName + "» با موفقیت تاسیس شد!", wwMainMenu());
    return;
  }

  if (ctx.text.startsWith("/ally_join ") || ctx.buttonId.startsWith("ww_joinally_")) {
    const aName = ctx.buttonId.startsWith("ww_joinally_")
      ? ctx.buttonId.replace("ww_joinally_", "")
      : ctx.text.replace("/ally_join ", "").trim();
    const alliances = await ctx.kvGet("ww_alliances", {});
    const ally = alliances[aName];
    if (!ally) {
      await ctx.reply("❌ ائتلاف «" + aName + "» پیدا نشد.", wwMainMenu());
      return;
    }
    player.alliance = aName;
    if (!ally.members.some(m => m.userId === player.userId)) {
      ally.members.push({ userId: player.userId, chatId: player.chatId, platform: player.platform, country: player.country });
      await ctx.kvPut("ww_alliances", alliances);
    }
    await wwSavePlayer(ctx, player);
    await ctx.reply("✅ شما رسماً به ائتلاف «" + aName + "» پیوستید!", wwMainMenu());
    return;
  }

  if (ctx.text.startsWith("/ally_chat ")) {
    if (!player.alliance) {
      await ctx.reply("ابتدا عضو یک ائتلاف شوید.", wwMainMenu());
      return;
    }
    const msg = ctx.text.replace("/ally_chat ", "").trim();
    const alliances = await ctx.kvGet("ww_alliances", {});
    const ally = alliances[player.alliance];
    let delivered = 0;
    for (const m of (ally?.members || [])) {
      if (m.userId !== player.userId && m.chatId) {
        await sendToPlatform(ctx.env, m.platform || ctx.platform, m.chatId, "📻 پیام ائتلاف «" + player.alliance + "» از " + player.country + ":\n" + msg, [], ctx._outbox);
        delivered++;
      }
    }
    await ctx.reply("📻 پیام نظامی شما به " + delivered + " عضو ائتلاف مخابره شد.", wwMainMenu());
    return;
  }

  if (ctx.buttonId === "ww_top" || ctx.text === "/top") {
    const world = await ctx.kvGet("ww_world", []);
    const sorted = [...(Array.isArray(world) ? world : [])].sort((a, b) => (b.score || 0) - (a.score || 0)).slice(0, 10);
    const txt = sorted.length === 0
      ? "هنوز کشوری در جدول ثبت نشده است."
      : sorted.map((w, i) =>
          (i + 1) + ". " + w.country + " — 🏆 " + (w.score || 0) + " امتیاز | ⚔️ قدرت " + (w.power || 0) +
          (w.alliance ? (" [" + w.alliance + "]") : "")
        ).join("\n");
    await ctx.reply("🏆 رده‌بندی ابرقدرت‌های " + worldName + ":\n\n" + txt, wwMainMenu());
    return;
  }

  if (ctx.buttonId === "ww_advisor" || ctx.text.startsWith("/ask ") || ctx.text.length > 2) {
    const q = ctx.text.startsWith("/ask ") ? ctx.text.replace("/ask ", "").trim() : (ctx.buttonId === "ww_advisor" ? "وضعیت فعلی کشور من را تحلیل کن و بهترین استراتژی بعدی را بگو." : ctx.text);
    const snapshot = "کشور: " + player.country +
      " | سکه: " + player.coins + " | نفت: " + player.oil + " | فولاد: " + player.steel +
      " | سطح اقتصاد: " + player.ecoLevel +
      " | پیاده: " + player.infantry + " | تانک: " + player.tanks + " | جنگنده: " + player.jets + " | پدافند: " + player.airdef + " | موشک: " + player.missiles +
      " | قدرت حمله: " + pwr.atk + " | دفاع: " + pwr.def + " | امتیاز: " + player.score;
    const aiReply = await wwCallCommanderAi(cfg, env, lorePrompt, "وضعیت فعلی:\n" + snapshot + "\n\nسوال فرمانده: " + q);
    const finalReply = aiReply || wwBuildOfflineAdvice(player, pwr);
    await ctx.reply(finalReply, wwMainMenu());
    return;
  }

  await ctx.reply("🎖️ فرمانده «" + player.country + "»، از منوی زیر عملیات بعدی را انتخاب کنید:", wwMainMenu());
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
