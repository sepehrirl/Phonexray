package com.sepehrirl.phonexray.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.ReadingStatus
import java.io.File
import java.io.RandomAccessFile
import kotlin.system.measureNanoTime

data class AdvancedMetric(val title: String, val reading: DiagnosticReading<String>)

data class AdvancedDiagnosticsSnapshot(
    val cpu: List<AdvancedMetric>,
    val gpu: List<AdvancedMetric>,
    val battery: List<AdvancedMetric>,
    val display: List<AdvancedMetric>,
    val cameras: List<AdvancedMetric>,
    val network: List<AdvancedMetric>,
    val storage: List<AdvancedMetric>
)

class AdvancedDiagnosticsRepository(context: Context) {
    private val app = context.applicationContext

    fun collect(): AdvancedDiagnosticsSnapshot {
        val now = System.currentTimeMillis()
        fun metric(title: String, value: String?, source: String, note: String = "Android or the device vendor does not expose this measurement."): AdvancedMetric =
            AdvancedMetric(title, value?.takeIf { it.isNotBlank() }?.let {
                DiagnosticReading(it, ReadingStatus.AVAILABLE, source, 1f, now)
            } ?: DiagnosticReading(null, ReadingStatus.UNAVAILABLE, source, 0f, now, note))

        fun read(paths: List<String>): String? = paths.asSequence().map(::File)
            .filter { it.isFile && it.canRead() }.mapNotNull { runCatching { it.readText().trim() }.getOrNull() }
            .firstOrNull { it.isNotBlank() && it != "0" }

        val cpuCores = (0 until Runtime.getRuntime().availableProcessors()).mapNotNull { core ->
            read(listOf("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq",
                "/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_cur_freq"))?.let {
                "هسته ${core + 1}: ${it.toLongOrNull()?.div(1000) ?: it} MHz"
            }
        }
        val cpu = listOf(
            metric("فرکانس لحظه‌ای هسته‌ها", cpuCores.takeIf { it.isNotEmpty() }?.joinToString("، "), "CPU cpufreq sysfs",
                "دسترسی به فرکانس هسته‌ها توسط کرنل محدود شده است.")
        ) + listOf(
            metric("تعداد هسته‌ها", Runtime.getRuntime().availableProcessors().toString(), "Runtime.availableProcessors")
        )

        val gpu = listOf(
            metric("مدل GPU", read(listOf("/sys/class/kgsl/kgsl-3d0/gpu_model",
                "/sys/devices/platform/host1x/57000000.gpu/devfreq/57000000.gpu/name",
                "/sys/class/misc/mali0/device/name")), "GPU sysfs",
                "نام GPU از رابط عمومی اندروید قابل دریافت نبود."),
            metric("نسخه OpenGL ES", runCatching {
                app.packageManager.systemAvailableFeatures.firstOrNull { it.name == null }?.reqGlEsVersion
                    ?.takeIf { it > 0 }?.let { "${it shr 16}.${it and 0xffff}" }
            }.getOrNull(), "PackageManager GL_ES_VERSION")
        )

        val battery = listOf(
            metric("ظرفیت طراحی باتری", read(listOf("/sys/class/power_supply/battery/charge_full_design",
                "/sys/class/power_supply/battery/energy_full_design"))?.let { raw ->
                val n = raw.toLongOrNull() ?: return@let raw
                if (raw.length > 7 || n > 100000) "${n / 1000} mAh (گزارش sysfs)" else "${n} (واحد گزارش‌شده)"
            }, "Battery sysfs charge_full_design"),
            metric("ظرفیت شارژ کامل گزارش‌شده", read(listOf("/sys/class/power_supply/battery/charge_full"))?.toLongOrNull()
                ?.let { "${it / 1000} mAh" }, "Battery sysfs charge_full"),
            metric("شمارنده شارژ فعلی", runCatching {
                val bm = app.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER).takeIf { it > 0 }?.let { "${it / 1000} mAh" }
            }.getOrNull(), "BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER",
                "این مقدار شارژ باقی‌مانده است، نه ظرفیت کل باتری.")
        )

        val display = listOf(
            metric("شناسه پنل نمایشگر", read(listOf("/sys/class/graphics/fb0/name",
                "/sys/devices/platform/soc/soc:display-subsystem/graphics/fb0/name",
                "/sys/class/drm/card0-DSI-1/modes")), "Display sysfs",
                "شناسه دقیق پنل از رابط عمومی دستگاه ارائه نشد."),
            metric("وضوح فیزیکی", app.resources.displayMetrics.let { "${it.widthPixels} × ${it.heightPixels} px" }, "DisplayMetrics")
        )

        val cameras = runCatching {
            val cm = app.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.map { id ->
                val c = cm.getCameraCharacteristics(id)
                val facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "پشتی"
                    CameraCharacteristics.LENS_FACING_FRONT -> "سلفی"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "خارجی"
                    else -> "نامشخص"
                }
                val sizes = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(android.graphics.ImageFormat.JPEG)
                val max = sizes?.maxByOrNull { it.width.toLong() * it.height }
                val mp = max?.let { String.format(java.util.Locale.US, "%.1f MP", it.width * it.height / 1_000_000.0) }
                metric("دوربین $id", listOfNotNull(facing, mp).joinToString(" • "), "Camera2 CameraCharacteristics")
            }
        }.getOrElse { emptyList() }.ifEmpty {
            listOf(metric("دوربین‌ها", null, "CameraManager", "اطلاعات دوربین در دسترس نیست."))
        }

        val network = mutableListOf<AdvancedMetric>()
        val wifi = runCatching {
            @Suppress("DEPRECATION")
            (app.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).connectionInfo
                ?.takeIf { it.networkId != -1 }?.rssi?.let { "$it dBm (Wi‑Fi)" }
        }.getOrNull()
        network += metric("قدرت سیگنال Wi‑Fi", wifi, "WifiInfo.rssi", "اتصال Wi‑Fi فعال یا قابل‌خواندن نیست.")
        val phonePermission = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val mobile = if (phonePermission) runCatching {
            val tm = app.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) tm.signalStrength?.level?.let { "سطح $it از ۴" } else null
        }.getOrNull() else null
        network += metric("قدرت سیگنال شبکه موبایل", mobile, "TelephonyManager.signalStrength",
            "برای خواندن سیگنال موبایل باید مجوز تلفن داده شود؛ در غیر این صورت مقدار پشتیبانی‌نشده است.")

        val stat = StatFs(Environment.getDataDirectory().path)
        val storage = listOf(
            metric("حجم فضای داده", "${stat.totalBytes / 1024 / 1024} MB", "StatFs.totalBytes"),
            metric("فضای خالی", "${stat.availableBytes / 1024 / 1024} MB", "StatFs.availableBytes"),
            metric("سرعت خواندن/نوشتن", null, "Storage benchmark",
                "برای جلوگیری از نوشتن ناخواسته یا فرسایش حافظه، آزمون سرعت فقط با اقدام صریح کاربر اجرا می‌شود.")
        )
        return AdvancedDiagnosticsSnapshot(cpu, gpu, battery, display, cameras, network, storage)
    }

    fun benchmarkStorage(): AdvancedMetric {
        val file = File(app.cacheDir, "phonexray-storage-benchmark.tmp")
        return try {
            val data = ByteArray(4 * 1024 * 1024) { (it * 31).toByte() }
            val writeNs = measureNanoTime { RandomAccessFile(file, "rw").use { it.write(data); it.fd.sync() } }
            val readNs = measureNanoTime { RandomAccessFile(file, "r").use { raf ->
                val buffer = ByteArray(data.size); var offset = 0
                while (offset < buffer.size) { val n = raf.read(buffer, offset, buffer.size - offset); if (n < 0) break; offset += n }
            } }
            fun speed(ns: Long) = String.format(java.util.Locale.US, "%.1f MB/s", 4.0 / (ns / 1_000_000_000.0))
            AdvancedMetric("آزمون سرعت حافظه (فایل ۴ مگابایتی)", DiagnosticReading(
                "خواندن: ${speed(readNs)} • نوشتن: ${speed(writeNs)}", ReadingStatus.AVAILABLE,
                "PhoneXray local cache benchmark", 1f, System.currentTimeMillis()
            ))
        } catch (e: Exception) {
            AdvancedMetric("آزمون سرعت حافظه", DiagnosticReading(null, ReadingStatus.ERROR,
                "PhoneXray local cache benchmark", 0f, System.currentTimeMillis(), e.message ?: "Storage benchmark failed."))
        } finally { file.delete() }
    }
}
