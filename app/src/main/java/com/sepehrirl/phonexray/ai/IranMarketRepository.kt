package com.sepehrirl.phonexray.ai

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
        const val ENDPOINT = "https://phone-xray-ai.sepehr2sodoury.workers.dev/v1/device-value/market"
        private const val MAX_RESPONSE_BYTES = 256 * 1024
    }

    suspend fun fetchMarket(modelKey: String, modelLabel: String): IranMarketSnapshot =
        withContext(Dispatchers.IO) {
            require(modelKey.isNotBlank() && modelKey.length <= 120) { "invalid_device_model" }
            require(modelLabel.isNotBlank() && modelLabel.length <= 160) { "invalid_device_model" }

            val payload = JSONObject()
                .put("modelKey", modelKey)
                .put("modelLabel", modelLabel)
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
                val body = stream?.use { input ->
                    input.readBoundedResponse()
                }.orEmpty()
                val response = runCatching { JSONObject(body) }
                    .getOrElse { throw IranMarketException("invalid_response", it) }
                if (statusCode !in 200..299) {
                    val code = response.optJSONObject("error")?.optString("code")
                        ?.takeIf { it.isNotBlank() } ?: "market_data_unavailable"
                    throw IranMarketException(code)
                }
                if (response.optString("market") != "IR" || response.optString("currency") != "TOMAN") {
                    throw IranMarketException("invalid_market_response")
                }
                if (response.optString("modelKey") != modelKey) {
                    throw IranMarketException("model_mismatch")
                }
                IranMarketSnapshot(
                    modelKey = response.optString("modelKey"),
                    modelLabel = response.optString("modelLabel"),
                    generatedAtEpochMs = response.optLong("generatedAt"),
                    newPrices = response.getJSONObject("new").toPriceSummary(),
                    usedPrices = response.getJSONObject("used").toPriceSummary(),
                    offers = response.optJSONArray("offers")?.let { array ->
                        (0 until array.length()).mapNotNull { index ->
                            array.optJSONObject(index)?.let { offer ->
                                val url = offer.optString("url")
                                if (!url.startsWith("https://")) {
                                    null
                                } else {
                                    IranMarketOffer(
                                        providerName = offer.optString("providerName"),
                                        title = offer.optString("title"),
                                        priceToman = offer.optLong("priceToman"),
                                        condition = offer.optString("condition"),
                                        observedAtEpochMs = offer.optLong("observedAt"),
                                        url = url
                                    )
                                }
                            }
                        }
                    }.orEmpty(),
                    researchOnly = response.optString("status") == "research_only",
                    webSources = response.optJSONObject("webResearch")?.optJSONArray("items")?.let { array ->
                        (0 until array.length()).mapNotNull { index ->
                            array.optJSONObject(index)?.let { source ->
                                val title = source.optString("title").trim().take(180)
                                val url = source.optString("url").trim().take(2_048)
                                if (title.isBlank() || !url.startsWith("https://")) null
                                else DeviceWebSource(title, url, source.optString("description").trim().take(600))
                            }
                        }
                    }?.take(6).orEmpty()
                )
            } catch (failure: IranMarketException) {
                throw failure
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: IOException) {
                throw IranMarketException("network_error", failure)
            } catch (failure: Exception) {
                throw IranMarketException("request_failed", failure)
            } finally {
                connection.disconnect()
            }
        }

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

    private fun JSONObject.toPriceSummary(): IranMarketPriceSummary {
        fun optionalLong(key: String): Long? =
            if (isNull(key) || !has(key)) null else optLong(key).takeIf { it > 0L }

        return IranMarketPriceSummary(
            available = optString("status") == "available",
            offerCount = optInt("offerCount").coerceAtLeast(0),
            providerCount = optInt("providerCount").coerceAtLeast(0),
            lowToman = optionalLong("lowToman"),
            medianToman = optionalLong("medianToman"),
            highToman = optionalLong("highToman"),
            latestObservedAtEpochMs = optionalLong("latestObservedAt")
        )
    }
}

class IranMarketException(
    val errorCode: String,
    cause: Throwable? = null
) : Exception(errorCode, cause)
