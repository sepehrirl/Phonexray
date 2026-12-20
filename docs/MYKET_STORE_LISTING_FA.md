# PhoneXray — Myket Store Listing Draft

> Draft only. Verify every statement against the final release build before publishing.

## Proposed metadata

- **English title:** PhoneXray
- **Persian title:** فون‌اکس‌ری
- **Category suggestion:** Tools / Device information (choose the closest available category in Myket's current panel)
- **App type:** Application
- **Pricing suggestion:** Free (confirm carefully; Myket's publishing guide says a free app cannot later be changed to paid)
- **Tagline draft:** عیب‌یابی و شناخت گوشی
- **Package ID:** `com.sepehrirl.phonexray` (must be reserved and verified in Myket before release)
- **Version currently in source:** 0.1.0 (versionCode 1; review/update before release)

## Persian short description

شناخت دقیق‌تر گوشی با نمایش اطلاعات سخت‌افزار، نمایشگر، باتری و حسگرها؛ بدون نیاز به روت. دستیار هوشمند آنلاین و اختیاری است.

## Persian full description

PhoneXray ابزاری برای مشاهده و بررسی اطلاعات فنی گوشی اندرویدی است. این برنامه اطلاعاتی را که اندروید از طریق APIهای عمومی در اختیار برنامه قرار می‌دهد، در بخش‌های مختلف نمایش می‌دهد. این برنامه تصویربرداری با اشعه ایکس انجام نمی‌دهد و عبارت Xray به گزارش تشخیصی اطلاعات دستگاه اشاره دارد.

**امکانات نسخه فعلی:**
- نمای کلی دستگاه شامل سازنده، مدل، نسخه اندروید، حافظه و فضای ذخیره‌سازی
- فهرست حسگرهای قابل‌شناسایی همراه با مشخصات فنی آن‌ها
- مشاهده نمونه زنده حسگرها با انتخاب کاربر
- بررسی مشخصات نمایشگر، وضوح تصویر، تراکم پیکسلی و نرخ نوسازی
- نمایش وضعیت باتری، ولتاژ، دما و جریان در صورت ارائه توسط دستگاه
- مشاهده اطلاعات ساخت سیستم و قابلیت‌های سخت‌افزاری اعلام‌شده توسط اندروید
- تهیه گزارش یکپارچه از اطلاعات قابل‌دسترسی دستگاه
- ذخیره گزارش‌ها روی دستگاه، مقایسه گزارش‌ها و خروجی PDF با انتخاب کاربر
- انتخاب زبان فارسی یا انگلیسی و تنظیمات ظاهری

**حریم خصوصی:**
قابلیت‌های اصلی تشخیصی، تنظیمات و تاریخچه گزارش‌ها به‌صورت محلی روی دستگاه پردازش و ذخیره می‌شوند و برای آن‌ها حساب کاربری لازم نیست. دستیار هوشمند برنامه آنلاین است و برای پاسخ‌گویی به اینترنت نیاز دارد؛ پیام‌هایی که خودتان برای دستیار ارسال می‌کنید، برای پردازش به سرور PhoneXray روی Cloudflare فرستاده می‌شوند. خلاصه‌ای محدود از مشخصات دستگاه فقط در صورت فعال‌کردن صریح گزینه اشتراک‌گذاری اطلاعات دستگاه ارسال می‌شود. فایل PDF فقط با درخواست شما ساخته می‌شود و از طریق پنجره اشتراک‌گذاری اندروید ارسال می‌شود.

**نکات مهم:**
- برنامه به روت نیاز ندارد.
- اطلاعاتی که اندروید در اختیار برنامه قرار نمی‌دهد، به‌صورت ناموجود یا محدود نمایش داده می‌شوند.
- نام دقیق چیپست یا پردازنده گرافیکی، سلامت واقعی و عمر باقی‌مانده باتری و برخی جزئیات سخت‌افزاری ممکن است توسط همه دستگاه‌ها ارائه نشوند.
- PhoneXray ابزار مشاهده اطلاعات تشخیصی است و جایگزین ابزار تعمیر، ارزیابی تخصصی ایمنی یا آزمایشگاه سخت‌افزار نیست.

## English short description

Explore your Android phone's device, display, battery, sensor, and system information — no root required.

## English full description

PhoneXray is an Android device information and diagnostics utility. It presents technical readings exposed by Android through public APIs. It does not perform X-ray imaging; “Xray” refers to its device diagnostics report.

**Current features:**
- Device overview: manufacturer, model, Android version, memory, and storage
- Searchable sensor inventory and user-initiated live sensor sampling
- Display resolution, density, and refresh-rate information
- Battery status, voltage, temperature, and current when exposed by the device
- Android build details and declared hardware capabilities
- A consolidated diagnostic report with source and availability information
- On-device report history, comparison, and user-initiated PDF export
- Persian and English language preferences and appearance settings

**Privacy:**
Core diagnostics, preferences, and report history are processed and stored locally and do not require an account. The optional AI assistant is online and requires internet access. Chat messages you submit to the assistant are sent to the PhoneXray Cloudflare Worker for inference. A minimized device summary is sent only if you explicitly enable device-context sharing. A PDF is created only when requested and is shared through the Android system share sheet after you select a destination.

**Important limitations:**
PhoneXray does not require root. Android may restrict or omit certain hardware readings. Exact chipset/GPU details, actual remaining battery lifespan, and some low-level hardware values are not available on every device. PhoneXray is an information utility, not a repair tool or a definitive hardware safety test.

## First-release version notes

نسخه اولیه PhoneXray؛ شامل نمای کلی دستگاه، آزمایشگر حسگرها، بررسی نمایشگر و باتری، اطلاعات سیستم و سخت‌افزار، گزارش تشخیصی و ذخیره محلی تاریخچه گزارش‌ها.

## Screenshot plan (capture from the actual final build)

1. **Overview:** Phone model, Android version, memory, storage, and summary cards.
2. **Sensor Lab:** Real sensor inventory on a physical Android device.
3. **Display Diagnostics:** Resolution, refresh rate, density, and font scale.
4. **Battery & Thermal:** Values exposed by the tested device, including unavailable states where applicable.
5. **Hardware Explorer:** Board/SoC/ABI and Android-declared feature information.
6. **Xray Report:** Availability coverage and sample report entries.

Use at least 3 screenshots. Do not fabricate values or show mock device data. Avoid overlays that imply features not present in the submitted APK.

## Store assets and account fields still needed

- Final square icon matching the APK launcher icon.
- At least 3 real screenshots from the final release.
- Developer support email (required by Myket's publishing guide).
- Website/support page if available.
- Confirmation that the package ID is reserved and available.
- Final category and pricing selection in the Myket panel.


## AI service disclosure

The AI assistant is an optional online feature. Clearly disclose in the listing that submitted messages are sent to the PhoneXray Cloudflare Worker for inference and that device context is optional and user-controlled. Do not describe the entire app as offline. Before publishing, verify that this wording matches the current privacy policy and Cloudflare service terms.