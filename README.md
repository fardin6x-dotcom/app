# Silent Unlock — پروژه Android Studio

این فایل یک **پروژه کدنویسی اندروید** است، نه APK آماده نصب. برای ساخت و نصب باید آن را با Android Studio باز و Build کنید.

## اجرای پروژه

1. آخرین نسخه پایدار Android Studio را نصب کنید.
2. این پوشه را از ZIP خارج کنید.
3. در Android Studio گزینه **Open** یا **File > New > Import Project** را بزنید.
4. پوشه‌ای را انتخاب کنید که فایل `settings.gradle.kts` در آن قرار دارد.
5. منتظر بمانید Gradle Sync و دانلود وابستگی‌ها تمام شود.
6. اگر SDK 34 نصب نیست، از **Tools > SDK Manager**، Android SDK Platform 34 را نصب کنید.
7. برای تست واقعی دریافت پیامک، بهتر است گوشی واقعی استفاده شود؛ شبیه‌ساز برای این قابلیت محدودتر است.
8. در گوشی، Developer options و USB debugging را فعال کنید، گوشی را وصل کنید و Run را بزنید.

## ساخت APK

از منوی Android Studio:

`Build > Build App Bundles or APKs > Build APKs`

APK آزمایشی معمولاً در مسیر زیر ساخته می‌شود:

`app/build/outputs/apk/debug/app-debug.apk`

## مجوزهایی که باید روی گوشی تأیید شوند

- دریافت پیامک
- نمایش اعلان
- دسترسی Notification Policy / مزاحم نشوید
- خارج کردن برنامه از Battery Optimization

## نکات مهم

- برنامه برای Android 8 به بالا تنظیم شده است.
- دریافت SMS و سرویس دائمی باید حتماً روی گوشی واقعی آزمایش شود.
- انتشار در Google Play به دلیل مجوز حساس SMS و نوع Foreground Service ممکن است نیازمند اظهارنامه و تأیید سیاست‌های گوگل باشد.
- قبل از استفاده جدی، برنامه را فقط با شماره خودتان و یک کد مخفی غیرقابل حدس آزمایش کنید.
