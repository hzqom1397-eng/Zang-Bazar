# زنگ بازار - نسخه اصلاح‌شده 1.3

## تغییرات این بسته
- حفظ صفحه اصلی دو ستونه با شش دارایی BTC، ETH، GRAM، USDT، XAU و XAG.
- نمایش قیمت به تومان در کارت‌های صفحه اصلی.
- هماهنگ‌سازی صفحه مدیریت هشدارها با تم سبز و طلایی.
- نمایش قیمت فعلی دارایی‌ها در صفحه هشدارها از همان MarketRepository برنامه.
- نمایش قیمت فعلی کنار هر هشدار ثبت‌شده.
- پشتیبانی از ارقام فارسی و عربی هنگام وارد کردن قیمت هدف.
- با انتخاب هر کارت در صفحه اصلی، همان دارایی در فرم هشدار انتخاب می‌شود.
- افزودن آیکون برداری سبز و طلایی با زنگ و نمودار.
- افزایش versionCode به 4 و versionName به 1.3.

## قیمت‌ها
قیمت رمزارزها از API نوبیتکس و قیمت انس طلا/نقره از gold-api.com گرفته می‌شود. قیمت فلزات با نرخ تتر نوبیتکس به تومان تبدیل می‌شود. در صورت در دسترس نبودن اینترنت یا سرویس منبع، برنامه قیمت ساختگی نمایش نمی‌دهد.

## ساخت APK امضاشده
Workflow موجود در `.github/workflows/android.yml` از Secretهای `KEYSTORE_BASE64` و `KEYSTORE_PASSWORD` استفاده می‌کند. این دو مقدار باید متعلق به همان keystore قبلی باشند که نسخه نصب‌شده کاربر با آن امضا شده است. ساخت کلید جدید باعث می‌شود نصب به‌روزرسانی روی نسخه قبلی ممکن نباشد.

**مهم:** فایل ZIP شامل سورس اصلاح‌شده است، نه APK امضاشده. در محیط آماده‌سازی این بسته Android SDK/Gradle در دسترس نبود و کلید امضای خصوصی نیز داخل ZIP وجود ندارد؛ بنابراین APK نهایی ساخته یا امضا نشده است. برای حفظ اطلاعات برنامه، نسخه قبلی را حذف نکنید تا امضای قبلی تأیید و APK سازگار ساخته شود.


## نسخه ۲.۰
این نسخه با شناسه مستقل `ir.zangbazar.app.v2` ساخته می‌شود تا نسخه قبلی روی گوشی حذف نشود و اطلاعات آن محفوظ بماند. امضای انتشار از Secretهای `KEYSTORE_BASE64` و `KEYSTORE_PASSWORD` با alias برابر `zangbazar` استفاده می‌کند. برای همه به‌روزرسانی‌های آینده نسخه ۲.۰ باید همین کلید ثابت حفظ شود.


## Background price alerts (revised)

Background checks are handled by one WorkManager worker. The app schedules an immediate one-time check when the application process starts and a periodic check with a 15-minute interval. Android WorkManager may defer execution because of Doze, battery saver, network availability, and manufacturer power management; it does not guarantee exact timing. Five-minute checks while the app is open are only for refreshing the visible price screen, not a guaranteed background schedule. WorkManager persists and reschedules eligible work across device restarts.

Alert notifications use a new sound-enabled channel ID (`zang_bazar_alerts_sound_v2`). On Android 8+, the user can still mute or change this channel in system notification settings. Android 13+ notification permission must be granted for alerts to appear.
