package com.sepehrirl.phonexray.ai

import com.sepehrirl.phonexray.BuildConfig

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class IranDeviceValueServiceStatus(
    val aiAvailable: Boolean,
    val marketDataAvailable: Boolean,
    val marketStatus: String,
    val webSearchConfigured: Boolean
)

data class UsedDeviceCondition(
    val battery: String = "unknown",
    val body: String = "unknown",
    val screen: String = "unknown",
    val accessories: String = "unknown",
    val functionality: String = "unknown",
    val repairHistory: String = "unknown",
    val screenUsability: String = "unknown",
    val repairComponent: String = "unknown"
)

data class IranMarketLookupRequest(
    val brand: String,
    val model: String,
    val storageGb: Int,
    val ramGb: Int
)

data class DeviceHardwareAssessment(
    val title: String,
    val assessment: String,
    val evidenceKeys: List<String>,
    val evidence: List<String>
)

data class DeviceWebSource(
    val title: String,
    val url: String,
    val description: String
)

data class DeviceSoftwareSupportAssessment(
    val status: String,
    val note: String,
    val currentStatusVerified: Boolean
)

data class DeviceValueAssessment(
    val status: String,
    val score: Int?,
    val note: String
)

data class DeviceCompetitorAssessment(
    val status: String,
    val note: String
)

data class IranDeviceValueAnalysis(
    val modelKey: String,
    val modelLabel: String,
    val generatedAtEpochMs: Long,
    val summary: String,
    val hardware: List<DeviceHardwareAssessment>,
    val softwareSupport: DeviceSoftwareSupportAssessment,
    val valueForMoney: DeviceValueAssessment,
    val competitors: DeviceCompetitorAssessment,
    val usedDeviceNote: String,
    val limitations: List<String>,
    val webSearchStatus: String = "unavailable",
    val webSources: List<DeviceWebSource> = emptyList()
) {
    fun toShareText(): String = buildString {
        appendLine("PhoneXray — گوشی من چند؟")
        appendLine(modelLabel)
        appendLine(summary)
        appendLine()
        appendLine("تحلیل سخت‌افزار")
        hardware.forEach { item ->
            appendLine("• ${item.title}: ${item.assessment}")
            item.evidence.forEach { appendLine("  شاهد دستگاه: $it") }
        }
        appendLine()
        appendLine("پشتیبانی نرم‌افزاری: ${softwareSupport.note}")
        appendLine("ارزش خرید: ${valueForMoney.note}")
        appendLine("مقایسه رقبا: ${competitors.note}")
        appendLine("وضعیت کارکرده: $usedDeviceNote")
        if (webSources.isNotEmpty()) {
            appendLine()
            appendLine("منابع جست‌وجوی وب")
            webSources.forEach { appendLine("• ${it.title}: ${it.url}") }
        }
        if (limitations.isNotEmpty()) {
            appendLine()
            appendLine("محدودیت‌ها")
            limitations.forEach { appendLine("• $it") }
        }
        appendLine()
        append("گزارش تولیدشده توسط PhoneXray؛ اطلاعات قیمت فقط با منبع معتبر قابل استناد است.")
    }
}

class IranDeviceValueAnalysisRepository {
    companion object {
        val ENDPOINT = BuildConfig.DEVICE_VALUE_ANALYSIS_ENDPOINT
        val STATUS_ENDPOINT = BuildConfig.DEVICE_VALUE_STATUS_ENDPOINT
        private const val MAX_RESPONSE_BYTES = 192 * 1024
        private const val MAX_REQUEST_BYTES = 24 * 1024
    }

    suspend fun fetchServiceStatus(): IranDeviceValueServiceStatus = withContext(Dispatchers.IO) {
        val connection = (URL(STATUS_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PhoneXray-Android")
        }
        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) throw IranMarketException("service_status_unavailable")
            val body = connection.inputStream.use { it.readBoundedResponse() }
            val response = runCatching { JSONObject(body) }
                .getOrElse { throw IranMarketException("invalid_response", it) }
            if (response.optString("market") != "IR" || response.optString("currency") != "TOMAN") {
                throw IranMarketException("invalid_service_status")
            }
            IranDeviceValueServiceStatus(
                aiAvailable = response.optBoolean("aiAvailable", false),
                marketDataAvailable = response.optBoolean("marketDataAvailable", false),
                marketStatus = response.optString("marketStatus", "unknown"),
                webSearchConfigured = response.optBoolean("webSearchConfigured", false)
            )
        } catch (failure: IranMarketException) {
            throw failure
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: IOException) {
            throw IranMarketException("network_error", failure)
        } catch (failure: Exception) {
            throw IranMarketException("service_status_unavailable", failure)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun analyze(
        modelKey: String,
        modelLabel: String,
        deviceFacts: String,
        usedCondition: UsedDeviceCondition,
        language: String = "fa",
        marketLookup: IranMarketLookupRequest? = null
    ): IranDeviceValueAnalysis = withContext(Dispatchers.IO) {
        require(modelKey.isNotBlank() && modelKey.length <= 120) { "invalid_device_model" }
        require(modelLabel.isNotBlank() && modelLabel.length <= 160) { "invalid_device_model" }
        require(deviceFacts.isNotBlank() && deviceFacts.length <= 16_000) { "device_facts_unavailable" }
        require(usedCondition.battery in setOf("unknown", "good", "worn")) { "invalid_used_condition" }
        require(usedCondition.body in setOf("unknown", "good", "fair", "damaged")) { "invalid_used_condition" }
        require(usedCondition.screen in setOf("unknown", "good", "fair", "damaged")) { "invalid_used_condition" }
        require(usedCondition.accessories in setOf("unknown", "complete", "partial")) { "invalid_used_condition" }
        require(usedCondition.functionality in setOf("unknown", "all_work", "minor_issue", "major_issue")) { "invalid_used_condition" }
        require(usedCondition.repairHistory in setOf("unknown", "none", "repaired", "liquid_damage")) { "invalid_used_condition" }
        require(usedCondition.screenUsability in setOf("unknown", "works", "touch_issue", "not_working")) { "invalid_used_condition" }
        require(usedCondition.repairComponent in setOf("unknown", "battery", "screen", "board", "other")) { "invalid_used_condition" }
        marketLookup?.let {
            require(it.brand.isNotBlank() && it.brand.length <= 60) { "invalid_device_brand" }
            require(it.model.isNotBlank() && it.model.length <= 100) { "invalid_device_model" }
            require(it.storageGb in 1..4096 && it.ramGb in 1..512) { "exact_variant_required" }
        }

        val payload = JSONObject()
            .put("modelKey", modelKey)
            .put("modelLabel", modelLabel)
            .put("deviceFacts", deviceFacts)
            .put("language", if (language == "en") "en" else "fa")
            .put(
                "usedCondition",
                JSONObject()
                    .put("battery", usedCondition.battery)
                    .put("body", usedCondition.body)
                    .put("screen", usedCondition.screen)
                    .put("accessories", usedCondition.accessories)
                    .put("functionality", usedCondition.functionality)
                    .put("repairHistory", usedCondition.repairHistory)
                    .put("screenUsability", usedCondition.screenUsability)
                    .put("repairComponent", usedCondition.repairComponent)
            )
        marketLookup?.let {
            payload.put(
                "marketLookup",
                JSONObject()
                    .put("brand", it.brand.trim())
                    .put("model", it.model.trim())
                    .put("storageGb", it.storageGb)
                    .put("ramGb", it.ramGb)
            )
        }
        val payloadText = payload.toString()
        if (payloadText.toByteArray(Charsets.UTF_8).size > MAX_REQUEST_BYTES) {
            throw IranMarketException("request_too_large")
        }

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 45_000
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PhoneXray-Android")
        }
        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payloadText) }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readBoundedResponse() }.orEmpty()
            val root = runCatching { JSONObject(body) }
                .getOrElse { throw IranMarketException("invalid_response", it) }
            if (statusCode !in 200..299) {
                val errorCode = root.optJSONObject("error")?.optString("code")
                    ?.takeIf { it.isNotBlank() } ?: "analysis_unavailable"
                throw IranMarketException(errorCode)
            }
            val report = root.optJSONObject("report") ?: throw IranMarketException("invalid_response")
            if (report.optString("modelKey") != modelKey) throw IranMarketException("model_mismatch")
            report.toAnalysis()
        } catch (failure: IranMarketException) {
            throw failure
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: IOException) {
            throw IranMarketException("network_error", failure)
        } catch (failure: Exception) {
            throw IranMarketException("analysis_unavailable", failure)
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toAnalysis(): IranDeviceValueAnalysis {
        val hardwareItems = optJSONArray("hardware")?.toList()?.mapNotNull { item ->
            val entry = item as? JSONObject ?: return@mapNotNull null
            val title = entry.optString("title").trim()
            val assessment = entry.optString("assessment").trim()
            if (title.isBlank() || assessment.isBlank()) return@mapNotNull null
            DeviceHardwareAssessment(
                title = title.take(100),
                assessment = assessment.take(500),
                evidenceKeys = entry.optJSONArray("evidenceKeys")?.toStringList().orEmpty(),
                evidence = entry.optJSONArray("evidence")?.toStringList().orEmpty()
            )
        }.orEmpty()
        val support = optJSONObject("softwareSupport") ?: JSONObject()
        val value = optJSONObject("valueForMoney") ?: JSONObject()
        val competitors = optJSONObject("competitors") ?: JSONObject()
        val used = optJSONObject("usedDevice") ?: JSONObject()
        return IranDeviceValueAnalysis(
            modelKey = optString("modelKey"),
            modelLabel = optString("modelLabel"),
            generatedAtEpochMs = optLong("generatedAtEpochMs"),
            summary = optString("summary").take(900),
            hardware = hardwareItems,
            softwareSupport = DeviceSoftwareSupportAssessment(
                status = support.optString("status", "not_verified"),
                note = support.optString("note", "وضعیت پشتیبانی نرم‌افزاری تأیید نشده است.").take(500),
                currentStatusVerified = support.optBoolean("currentStatusVerified", false)
            ),
            valueForMoney = DeviceValueAssessment(
                status = value.optString("status", "insufficient_market_data"),
                score = if (value.isNull("score")) null else value.optInt("score").takeIf { it in 0..100 },
                note = value.optString("note", "برای امتیازدهی به دادهٔ بازار معتبر نیاز است.").take(500)
            ),
            competitors = DeviceCompetitorAssessment(
                status = competitors.optString("status", "unavailable"),
                note = competitors.optString("note", "اطلاعات مقایسه‌ای معتبر در دسترس نیست.").take(500)
            ),
            usedDeviceNote = used.optString("note", "این ارزیابی، قیمت قطعی دستگاه شما نیست.").take(500),
            limitations = optJSONArray("limitations")?.toStringList()?.take(8).orEmpty(),
            webSearchStatus = optString("webSearchStatus", "unavailable"),
            webSources = optJSONArray("webSources")?.toList()?.mapNotNull { item ->
                val source = item as? JSONObject ?: return@mapNotNull null
                val title = source.optString("title").trim().take(180)
                val url = source.optString("url").trim().take(2_048)
                if (title.isBlank() || !url.startsWith("https://")) null
                else DeviceWebSource(title, url, source.optString("description").trim().take(600))
            }?.take(6).orEmpty()
        )
    }

    private fun JSONArray.toList(): List<Any?> = (0 until length()).map { opt(it) }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { index -> optString(index).takeIf { it.isNotBlank() } }

    private fun InputStream.readBoundedResponse(): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_RESPONSE_BYTES) throw IranMarketException("response_too_large")
            output.write(buffer, 0, count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }
}
