# ممیزی MahsaFreeConfig برای سرویس AI Friendly مکران

تاریخ بررسی: 2026-12-23  
مخزن: https://github.com/mahsanet/MahsaFreeConfig  
شاخه: `main`  
وضعیت مخزن در زمان بررسی: عمومی، به‌روزرسانی‌شده در 2026-12-23  
این سند فهرست منابع را توصیف می‌کند؛ زنده‌بودن یا امن‌بودن endpointها را تضمین نمی‌کند.

## ساختار منابع

| مسیر | محتوا | تصمیم ادغام |
|---|---|---|
| `mci/sub_1.txt ... sub_4.txt` | اشتراک‌های Base64 شامل لینک‌های پروتکل‌های مختلف | در صفحه AI Friendly خوانده و در حافظه decode می‌شوند |
| `mtn/sub_1.txt ... sub_4.txt` | اشتراک‌های Base64 برای MTN | در صفحه AI Friendly خوانده و در حافظه decode می‌شوند |
| `warp/warp.json` | پروفایل Xray با WireGuard outbound برای WARP | دریافت و JSON validation؛ اتصال هنوز غیرفعال |
| `warp/WarpOnWarp.json` | پروفایل زنجیره‌ای دو WARP | دریافت و JSON validation؛ اتصال هنوز غیرفعال |
| `telegram/index.json` | گروه‌های پراکسی MTProto و timestamp آخرین به‌روزرسانی | نمایش گروه‌ها و بازکردن لینک در Telegram |
| `telegram/index.md` | نسخه متنی فهرست Telegram | منبع توضیحی |
| `fragment/*.json` | پروفایل‌های Fragment برای ترافیک TCP/TLS/WS | برای مرحله بعد؛ نیازمند Xray fork سازگار |
| `udp_noise/*.json` | تنظیمات UDP noise | برای مرحله بعد؛ وابسته به نسخه/فورک Xray |
| `app/sub.txt` | payload بزرگ Base64-مانند با محتوای غیرقابل‌تشخیص | قرنطینه؛ الگوریتم رمزگشایی/رمزگشایی مستند نیست |
| `app/wireguard.txt` | payload Base64-مانند opaque | قرنطینه؛ قالب و مالکیت کلیدها روشن نیست |
| `segment/test_sub.txt` | نمونه اشتراک Base64 با لینک‌های V2Ray | فقط نمونه؛ منبع اصلی UI نیست |
| `QRCode/*` | نمونه‌های QR و لینک‌های NikaNG/WireGuard | فعلاً خارج از دامنه UI |

## یافته‌های مهم

1. فایل‌های MCI و MTN متن خام نیستند؛ هر فایل یک متن Base64 است که پس از decode شامل URIهای اتصال می‌شود. کل محتوای اشتراک در حافظه پردازش می‌شود و در preferences یا log ذخیره نمی‌شود.
2. لینک‌های V2Ray ممکن است VLESS، VMess، Trojan یا Shadowsocks باشند. در UI فقط نوع، endpoint و نام نمایشی نشان داده می‌شود و لینک کامل تنها با اقدام کاربر کپی می‌شود.
3. `telegram/index.json` گروه‌های `@ProxyMTProto` و `@ProxyDaemi` را به همراه لینک‌های قابل بازشدن در Telegram ارائه می‌کند. timestamp داخل JSON به‌عنوان زمان منبع نمایش داده می‌شود، نه زمان تأیید سلامت پراکسی.
4. پروفایل‌های WARP در فایل عمومی دارای اطلاعات کلیدی و پارامترهای شبکه‌اند. عمومی‌بودن این اطلاعات یعنی نباید آن‌ها را credential اختصاصی یا محرمانه فرض کرد. خود مخزن نیز هشدار می‌دهد WARP لزوماً کشور IP خروجی را پنهان نمی‌کند و برای کارهای حساس مناسب فرض نشود.
5. نمونه Fragment در `tlshello_ws443_IranBypass.json` مقدار `allowInsecure: true` دارد و قواعد bypass/direct برای بعضی دامنه‌ها و IPها تعریف می‌کند. این نمونه بدون بازبینی نباید به‌عنوان پروفایل امن یا leak-proof فعال شود.
6. مستندات UDP Noise از پارامترهایی مانند `wnoise`، `wnoisecount`، `wnoisedelay` و `wpayloadsize` استفاده می‌کنند و به قابلیت‌های خاص mahsa-xray-core وابسته‌اند. این‌ها قابلیت عمومی هر نسخه Xray نیستند.
7. پراکسی MTProto فقط ترافیک سازگار Telegram را از طریق اپ Telegram هدایت می‌کند؛ این قابلیت جایگزین Android VpnService یا تونل سراسری دستگاه نیست.

## پیاده‌سازی فعلی در Makoran

- ورودی مستقل AI Friendly به صفحه اصلی اضافه شده است.
- V2Ray: دریافت ۸ فایل اشتراک MCI/MTN، Base64 decode، فیلتر schemeهای شناخته‌شده، حذف لینک‌های تکراری و امکان کپی هر لینک.
- WARP: دریافت دو JSON و اعتبارسنجی ساختار JSON؛ کپی پروفایل با هشدار درباره کلید عمومی.
- Telegram: دریافت گروه‌ها و timestamp، نمایش لینک‌های MTProto و بازکردن آن‌ها با Android ACTION_VIEW.
- درخواست‌ها فقط هنگام انتخاب کاربر و از HTTPS به raw.githubusercontent.com ارسال می‌شوند؛ timeout اتصال و خواندن تنظیم شده است.

## مواردی که هنوز پیاده نشده‌اند

- موتور Xray و اتصال VLESS/VMess/Trojan/SS.
- موتور WARP و پشتیبانی عملی از پارامترهای اختصاصی mahsa-xray-core.
- Fragment و UDP Noise.
- سلامت‌سنجی واقعی endpointها و refresh زمان‌بندی‌شده.
- حفاظت ضدنشت مستقل از موتور: full-tunnel IPv4/IPv6، DNS interception، fail-closed و kill switch.
- تست اتصال/قطع اتصال و تغییر شبکه روی Android 13.

تا تکمیل موارد بالا، AI Friendly یک کاتالوگ زنده و ابزار دریافت/کپی/ارسال کانفیگ است، نه ادعای اتصال امن یا ناشناس‌ماندن.
