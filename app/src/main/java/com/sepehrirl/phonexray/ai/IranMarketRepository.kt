package com.sepehrirl.phonexray.ai

import com.sepehrirl.phonexray.BuildConfig

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun isAllowedIranMarketSourceUrl(value: String): Boolean {
    val sourceUri = runCatching { URI(value) }.getOrNull() ?: return false
    val host = sourceUri.host?.lowercase()
    val allowedHost = host != null && host in setOf(
        "torob.com", "www.torob.com",
        "digikala.com", "www.digikala.com",
        "emalls.ir", "www.emalls.ir",
        "click.emalls.ir"
    )
    val allowedClickPath = host != "click.emalls.ir" || sourceUri.path == "/click"
    return sourceUri.scheme == "https" &&
        allowedHost &&
        allowedClickPath &&
        sourceUri.userInfo == null &&
        sourceUri.port in setOf(-1, 443)
}

data class IranMarketPriceSummary(
    val available: Boolean,
    val offerCount: Int,
    val providerCount: Int,
    val lowToman: Long?,
    val medianToman: Long?,
    val highToman: Long?,
    val latestObservedAtEpochMs: Long?
)

data class IranMarketOffer(
    val providerName: String,
    val title: String,
    val priceToman: Long,
    val condition: String,
    val observedAtEpochMs: Long,
    val url: String
)

data class IranMarketSnapshot(
    val modelKey: String,
    val modelLabel: String,
    val generatedAtEpochMs: Long,
    val newPrices: IranMarketPriceSummary,
    val usedPrices: IranMarketPriceSummary,
    val offers: List<IranMarketOffer>,
    val researchOnly: Boolean,
    val webSources: List<DeviceWebSource>
)

class IranMarketRepository {
    companion object {
        val ENDPOINT = BuildConfig.MARKET_API_ENDPOINT
        private const val MAX_RESPONSE_BYTES = 256 * 1024
    }

    suspend fun fetchMarket(
        manufacturer: String,
        model: String,
        storageGb: Int,
        ramGb: Int
    ): IranMarketSnapshot = withContext(Dispatchers.IO) {
        require(manufacturer.isNotBlank() && manufacturer.length <= 60) { "invalid_device_brand" }
        require(model.isNotBlank() && model.length <= 100) { "invalid_device_model" }
        require(storageGb in 1..4096 && ramGb in 1..512) { "exact_variant_required" }

        val modelKey = buildIranMarketModelKey(manufacturer, model)
            ?: throw IranMarketException("invalid_device_model")
        val modelLabel = buildIranMarketModelLabel(manufacturer, model)
            ?: throw IranMarketException("invalid_device_model")

        var workerFailureCode: String? = null
        val workerSnapshot = try {
            fetchWorkerMarket(manufacturer, model, storageGb, ramGb, modelKey, modelLabel)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: IranMarketException) {
            workerFailureCode = failure.errorCode
            null
        } catch (_: Exception) {
            workerFailureCode = "market_data_unavailable"
            null
        }
        if (workerSnapshot?.newPrices?.available == true) return@withContext workerSnapshot

        // The Worker may be unable to reach public marketplace endpoints from its edge network.
        // Try public read-only APIs from this device without cookies or challenge circumvention.
        val digikalaOffer = try {
            DigikalaPublicMarketClient().findExactOffer(manufacturer, model, ramGb, storageGb)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (digikalaOffer != null) {
            return@withContext buildSnapshot(
                modelKey, modelLabel, listOf(digikalaOffer), System.currentTimeMillis()
            )
        }

        // Independent third-source fallback; if Emalls blocks ordinary requests, stop and
        // report unavailable rather than attempting to bypass its access controls.
        val emallsOffer = try {
            EmallsPublicMarketClient().findExactOffer(manufacturer, model, ramGb, storageGb)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (emallsOffer != null) {
            return@withContext buildSnapshot(
                modelKey, modelLabel, listOf(emallsOffer), System.currentTimeMillis()
            )
        }

        workerSnapshot?.takeIf { it.newPrices.available }?.let { return@withContext it }
        throw IranMarketException(
            if (workerFailureCode == "no_exact_variant_found") "no_exact_variant_found"
            else "market_data_unavailable"
        )
    }

    private fun fetchWorkerMarket(
        manufacturer: String,
        model: String,
        storageGb: Int,
        ramGb: Int,
        modelKey: String,
        modelLabel: String
    ): IranMarketSnapshot {
        val payload = JSONObject()
            .put("brand", manufacturer.trim())
            .put("model", model.trim())
            .put("storage_gb", storageGb)
            .put("ram_gb", ramGb)
            .toString()

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 20_000
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PhoneXray-Android")
        }
        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readBoundedResponse(MAX_RESPONSE_BYTES) }.orEmpty()
            val response = runCatching { JSONObject(body) }
                .getOrElse { throw IranMarketException("invalid_response", it) }
            if (statusCode !in 200..299 || !response.optBoolean("success", false)) {
                throw IranMarketException(response.optString("error").ifBlank { "market_data_unavailable" })
            }
            val query = response.optJSONObject("query")
                ?: throw IranMarketException("invalid_market_response")
            if (query.optString("market") != "IR" || query.optString("currency") != "TOMAN" ||
                query.optInt("storage_gb") != storageGb || query.optInt("ram_gb") != ramGb ||
                query.optString("brand") != manufacturer || query.optString("model") != model) {
                throw IranMarketException("market_query_mismatch")
            }
            val fetchedAt = parseTimestamp(response.optString("fetched_at"))
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val newPrice = response.optJSONObject("new_price")
            val sources = newPrice?.optJSONArray("sources")
            val offers = if (sources == null) emptyList() else (0 until sources.length()).mapNotNull { index ->
                val source = sources.optJSONObject(index) ?: return@mapNotNull null
                val url = source.optString("url")
                val price = source.optLong("price")
                if (!isAllowedIranMarketSourceUrl(url) || price <= 0L) return@mapNotNull null
                IranMarketOffer(
                    providerName = source.optString("shop"),
                    title = source.optString("title"),
                    priceToman = price,
                    condition = "new",
                    observedAtEpochMs = parseTimestamp(source.optString("observed_at"))
                        .takeIf { it > 0L } ?: fetchedAt,
                    url = url
                )
            }
            if (offers.isEmpty()) throw IranMarketException("no_exact_variant_found")
            return buildSnapshot(modelKey, modelLabel, offers, fetchedAt)
        } finally {
            connection.disconnect()
        }
    }

    private fun buildSnapshot(
        modelKey: String,
        modelLabel: String,
        offers: List<IranMarketOffer>,
        fetchedAt: Long
    ): IranMarketSnapshot {
        val prices = offers.map { it.priceToman }.sorted()
        val median = if (prices.isEmpty()) null else {
            val middle = prices.size / 2
            if (prices.size % 2 == 0) (prices[middle - 1] + prices[middle]) / 2 else prices[middle]
        }
        val summary = IranMarketPriceSummary(
            available = prices.isNotEmpty(),
            offerCount = offers.size,
            providerCount = offers.map { it.providerName }.distinct().size,
            lowToman = prices.firstOrNull(),
            medianToman = median,
            highToman = prices.lastOrNull(),
            latestObservedAtEpochMs = offers.maxOfOrNull { it.observedAtEpochMs }
        )
        return IranMarketSnapshot(
            modelKey = modelKey,
            modelLabel = modelLabel,
            generatedAtEpochMs = fetchedAt,
            newPrices = summary,
            usedPrices = IranMarketPriceSummary(false, 0, 0, null, null, null, null),
            offers = offers,
            researchOnly = false,
            webSources = emptyList()
        )
    }

    private fun InputStream.readBoundedResponse(maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IranMarketException("response_too_large")
            output.write(buffer, 0, count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }

    private fun parseTimestamp(value: String): Long = runCatching {
        java.time.Instant.parse(value).toEpochMilli()
    }.getOrDefault(0L)
}

class IranMarketException(
    val errorCode: String,
    cause: Throwable? = null
) : Exception(errorCode, cause)
