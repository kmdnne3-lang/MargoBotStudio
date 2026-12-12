# راهنمای گام‌به‌گام انتشار در گیت‌هاب (`margo-bot-builder`) و دریافت لینک دانلود مستقیم APK

این پروژه به‌صورت خودکار به گردش‌کار **GitHub Actions** مجهز شده است؛ بنابراین به‌محض قرار گرفتن کد در مخزن گیت‌هاب، فایل نصبی اندروید (`margo-bot-builder-debug.apk`) بدون نیاز به هیچ تنظیم یا سکرت اضافه‌ای ساخته و با لینک دانلود مستقیم منتشر می‌شود.

---

## روش ۱: سریع‌ترین راه از داخل Google AI Studio
1. در منوی بالای محیط **Google AI Studio** روی آیکون تنظیمات / صادرات (**Export / GitHub / Generate APK**) کلیک کنید.
2. می‌توانید مستقیماً گزینه **Generate APK** را بزنید تا فایل نصبی همین‌جا ساخته شود، یا گزینه **Push to GitHub** را انتخاب کنید و نام مخزن جدید را **`margo-bot-builder`** بگذارید.
3. پس از پوش شدن پروژه به مخزن `margo-bot-builder`، وارد تب **Actions** در مخزن گیت‌هاب خود شوید و حدود ۲ تا ۳ دقیقه صبر کنید تا ورکفلو **Build & Release Margo Bot Builder APK** سبز (`✓`) شود.
4. سپس لینک دانلود مستقیم فایل نصبی شما همیشه از آدرس زیر قابل دریافت است:
   ```text
   https://github.com/<USERNAME>/margo-bot-builder/releases/latest/download/margo-bot-builder-debug.apk
   ```
   *(به جای `<USERNAME>` نام کاربری گیت‌هاب خود را بگذارید.)*

---

## روش ۲: دانلود ZIP و ارسال دستی به مخزن جدید گیت‌هاب
1. از منوی AI Studio گزینه **Download ZIP** را بزنید و فایل را از حالت فشرده خارج کنید.
2. در گیت‌هاب یک مخزن جدید (خالی، بدون README) با نام **`margo-bot-builder`** بسازید.
3. در پوشه پروژه دستورات زیر را اجرا کنید:
   ```bash
   git init
   git add .
   git commit -m "Initial Margo Bot Builder"
   git branch -M main
   git remote add origin https://github.com/<USERNAME>/margo-bot-builder.git
   git push -u origin main
   ```
4. به تب **Releases** در مخزن خود بروید و فایل **`margo-bot-builder-debug.apk`** را مستقیم روی گوشی اندروید دانلود و نصب کنید.

---

## نکته امنیتی مهم
اگر قبلاً توکن شخصی گیت‌هاب (Personal Access Token / `ghp_...`) را در گفتگو ارسال کرده‌اید، حتماً وارد مسیر زیر در گیت‌هاب شوید و آن را **Revoke** (باطل) کنید:
`GitHub Settings -> Developer settings -> Personal access tokens -> Revoke`
