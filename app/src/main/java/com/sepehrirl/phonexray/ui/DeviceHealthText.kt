package com.sepehrirl.phonexray.ui

import com.sepehrirl.phonexray.domain.HealthCategory
import com.sepehrirl.phonexray.domain.HealthDataStatus

internal fun healthCategoryLabel(category: HealthCategory, isPersian: Boolean): String =
    if (!isPersian) when (category) {
        HealthCategory.BATTERY -> "Battery"
        HealthCategory.STORAGE -> "Storage"
        HealthCategory.RAM -> "RAM"
        HealthCategory.THERMAL -> "Thermal"
        HealthCategory.SENSORS -> "Sensors"
        HealthCategory.DISPLAY -> "Display"
    } else when (category) {
        HealthCategory.BATTERY -> "باتری"
        HealthCategory.STORAGE -> "فضای ذخیره‌سازی"
        HealthCategory.RAM -> "حافظهٔ موقت (RAM)"
        HealthCategory.THERMAL -> "وضعیت حرارتی"
        HealthCategory.SENSORS -> "حسگرها"
        HealthCategory.DISPLAY -> "نمایشگر"
    }

internal fun healthStatusLabel(status: HealthDataStatus, isPersian: Boolean): String =
    if (!isPersian) when (status) {
        HealthDataStatus.AVAILABLE -> "Assessed"
        HealthDataStatus.UNKNOWN -> "Unknown"
        HealthDataStatus.RESTRICTED -> "Restricted"
        HealthDataStatus.UNSUPPORTED -> "Unsupported"
        HealthDataStatus.ERROR -> "Error"
        HealthDataStatus.NOT_TESTED -> "Not tested"
    } else when (status) {
        HealthDataStatus.AVAILABLE -> "ارزیابی‌شده"
        HealthDataStatus.UNKNOWN -> "نامشخص"
        HealthDataStatus.RESTRICTED -> "دسترسی محدود"
        HealthDataStatus.UNSUPPORTED -> "پشتیبانی‌نشده"
        HealthDataStatus.ERROR -> "خطا در بررسی"
        HealthDataStatus.NOT_TESTED -> "هنوز آزمایش نشده"
    }

private val persianHealthNotes = mapOf(
    "Based on Android-reported battery health and the current temperature snapshot; not a laboratory capacity measurement." to
        "این ارزیابی بر پایهٔ وضعیت گزارش‌شدهٔ باتری در اندروید و دمای فعلی آن انجام شده است؛ ظرفیت واقعی باتری با این روش اندازه‌گیری نمی‌شود.",
    "Measures storage capacity pressure only; it does not detect flash-memory wear or physical damage." to
        "این شاخص فقط میزان پُرشدن حافظه را نشان می‌دهد و فرسودگی یا آسیب فیزیکی حافظه را تشخیص نمی‌دهد.",
    "A point-in-time memory-pressure indicator, not a measure of RAM-chip health." to
        "این مقدار، فشار لحظه‌ای واردشده به حافظهٔ موقت را نشان می‌دهد و معیار سلامت فیزیکی تراشهٔ RAM نیست.",
    "Reflects the current system thermal status, not a long-term temperature history." to
        "این نتیجه وضعیت حرارتی فعلی سیستم را نشان می‌دهد و سابقهٔ دمایی بلندمدت دستگاه نیست.",
    "Sensor interaction test has not been run." to
        "آزمایش تعاملی حسگرها هنوز اجرا نشده است. برای سنجش واکنش حسگرها، آزمایش را اجرا کن و در طول بررسی دستگاه را کمی حرکت بده.",
    "Display interaction test has not been run." to
        "آزمایش دستی نمایشگر هنوز انجام نشده است. الگوهای رنگی را بررسی کن و نتیجه را ثبت کن.",
    "Manual visual observation only; this does not replace automated pixel, touch-grid, or panel diagnostics." to
        "این نتیجه فقط بر پایهٔ مشاهدهٔ چشمی است و جایگزین آزمایش خودکار پیکسل‌ها، شبکهٔ لمس یا بررسی تخصصی پنل نمی‌شود.",
    "No supported motion or environment sensors were exposed for this observation." to
        "در این دستگاه حسگر حرکتی یا محیطیِ قابل‌آزمایش در دسترس نیست.",
    "Android did not allow observation of the available sensors." to
        "اندروید اجازهٔ مشاهدهٔ حسگرهای موجود را نداد.",
    "No sensor event was observed. The device may have remained stationary or the vendor may suppress events; this is not evidence of sensor failure." to
        "در مدت آزمایش رویدادی از حسگر دریافت نشد. ممکن است دستگاه ثابت بوده باشد یا سازنده ارسال رویدادها را محدود کرده باشد؛ این نتیجه به‌تنهایی نشانهٔ خرابی حسگر نیست.",
    "This short observation checks whether selected sensors emit events. A missing event can be caused by a stationary device or vendor behavior and is not proof of hardware failure." to
        "این آزمایش کوتاه بررسی می‌کند که حسگرهای منتخب رویداد ارسال می‌کنند یا نه. ثابت‌بودن دستگاه یا رفتار نرم‌افزاری سازنده می‌تواند مانع دریافت رویداد شود؛ بنابراین نتیجه، اثبات خرابی سخت‌افزار نیست.",
    "Android returned an unrecognized battery-health state." to
        "اندروید وضعیت سلامت باتری را با مقداری ناشناخته گزارش کرده است.",
    "Android returned an unrecognized thermal state." to
        "اندروید وضعیت حرارتی ناشناخته‌ای گزارش کرده است.",
    "Storage total is missing." to
        "ظرفیت کل حافظه در دسترس نیست.",
    "Storage free space is missing." to
        "مقدار فضای خالی حافظه در دسترس نیست.",
    "Storage measurements were outside valid bounds." to
        "مقادیر خوانده‌شده برای حافظه معتبر نیستند.",
    "RAM total is missing." to
        "مقدار کل حافظهٔ موقت در دسترس نیست.",
    "Available RAM is missing." to
        "مقدار حافظهٔ موقت آزاد در دسترس نیست.",
    "RAM measurements were outside valid bounds." to
        "مقادیر خوانده‌شده برای حافظهٔ موقت معتبر نیستند."
)

internal fun localizedHealthNote(note: String, isPersian: Boolean): String {
    if (!isPersian) return note
    return persianHealthNotes[note.trim()] ?: "جزئیات این بخش در دسترس نیست."
}

internal fun toPersianDigits(value: String): String = buildString(value.length) {
    value.forEach { character ->
        append(if (character in '0'..'9') ('۰'.code + character.code - '0'.code).toChar() else character)
    }
}

internal fun healthAnalysisPrompt(isPersian: Boolean): String =
    if (isPersian) {
        "گزارش سلامت دستگاه من را بر اساس داده‌های ارسالی PhoneXray بررسی و تحلیل کن. امتیاز کلی، میزان پوشش و اطمینان، نقاط قوت، بخش‌های نیازمند توجه و چند راهکار عملی و ایمن را توضیح بده. اگر داده‌ای نامشخص یا آزمایش‌نشده است، حدس نزن و محدودیت آن را روشن بگو."
    } else {
        "Analyze my PhoneXray device health report using the attached diagnostic context. Explain the overall score, coverage and confidence, strengths, areas that need attention, and practical safe recommendations. Do not guess missing or untested data; explain its limitations."
    }

internal fun localizedHealthError(error: String, isPersian: Boolean): String {
    if (!isPersian) return error
    return when (error) {
        "PDF export failed." -> "ساخت یا اشتراک‌گذاری گزارش PDF انجام نشد."
        "Device health assessment failed." -> "ارزیابی سلامت دستگاه انجام نشد."
        "Sensor observation failed." -> "آزمایش حسگرها با خطا روبه‌رو شد."
        else -> "انجام این عملیات با خطا روبه‌رو شد. دوباره تلاش کن."
    }
}

internal fun shouldAutoSubmitHealthAnalysis(
    requestPending: Boolean,
    waitingForSharing: Boolean,
    consentDialogVisible: Boolean,
    diagnosticsEnabled: Boolean,
    aiReady: Boolean
): Boolean = (requestPending || waitingForSharing) &&
    !consentDialogVisible && diagnosticsEnabled && aiReady

internal fun shouldRequestHealthSharingForAnalysis(
    requestPending: Boolean,
    waitingForSharing: Boolean,
    consentDialogVisible: Boolean,
    diagnosticsEnabled: Boolean
): Boolean = (requestPending || waitingForSharing) &&
    !consentDialogVisible && !diagnosticsEnabled
