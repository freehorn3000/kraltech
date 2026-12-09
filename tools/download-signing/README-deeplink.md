# باز کردن لینک دعوت در اپ

دو فایل لازم است تا لینک دعوت مستقیم در ZedSecure باز شود.

## ۱. فایل تأیید دامنه

`assetlinks.json` را روی سرور پنل در این آدرس بگذارید (بدون تغییر نام):

```
https://id.kraltech.ir/.well-known/assetlinks.json
```

فایل باید با هدر `Content-Type: application/json` سرو شود و بدون ریدایرکت باز شود.
اثر انگشت SHA-256 داخل فایل، اثر انگشت کلیدی است که APK دانلودی با آن امضا شده است.

## ۲. شکل لینک دعوت

اندروید فقط مسیر آدرس را برای باز کردن اپ می‌بیند، نه بخش `#`. پس لینک باید مسیر
`/invite` داشته باشد:

```
https://id.kraltech.ir/invite#<token>
https://id.kraltech.ir/invite/<token>
zedsecure://invite/<token>
```

لینک فعلی پنل به شکل `https://id.kraltech.ir/#/invite/<token>` است. این شکل در
مرورگر کار می‌کند، ولی اندروید نمی‌تواند آن را به اپ بدهد. برای همین در سرور پنل،
مسیر `/invite` باید صفحهٔ ثبت‌نام را باز کند (توکن در `#` بماند).

## ۳. بررسی

پس از نصب APK و گذاشتن فایل روی سرور:

```bash
adb shell pm verify-app-links --re-verify com.zedsecure.vpn
adb shell pm get-app-links com.zedsecure.vpn
```

اگر وضعیت `verified` بود، لینک دعوت بدون انتخاب مرورگر در اپ باز می‌شود.
