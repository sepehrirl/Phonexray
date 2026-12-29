package com.sepehrirl.phonexray.ai

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

/**
 * Read-only direct Digikala fallback. It uses the device's ordinary network
 * connection; it does not solve or bypass anti-bot challenges.
 */
internal class DigikalaPublicMarketClient {
    fun findExactOffer(
        brand: String,
        model: String,
        ramGb: Int,
        storageGb: Int
    ): IranMarketOffer? {
        val searchModel = when (normalizeMarketMatchText(model).replace(" ", "")) {
            "sma155f" -> "Galaxy A15 4G"
            "sma156b" -> "Galaxy A15 5G"
            else -> model
        }
        val query = "$brand $searchModel"
        val searchUrl = "https://api.digikala.com/discovery/api/v2/search?" +
            "q=${URLEncoder.encode(query, "UTF-8")}&columns_per_page=2"
        val searchBody = requestJson(searchUrl)
        val root = JSONObject(searchBody)
        val data = root.optJSONObject("data") ?: return null
        val widgets = data.optJSONArray("widgets") ?: return null
        val listing = (0 until widgets.length())
            .mapNotNull { widgets.optJSONObject(it) }
            .firstOrNull { it.optString("type") == "vertical_product_listing" }
            ?.optJSONObject("data") ?: return null
        val productWidgets = listing.optJSONArray("widgets") ?: return null
        val candidates = (0 until productWidgets.length()).mapNotNull { index ->
            val widget = productWidgets.optJSONObject(index) ?: return@mapNotNull null
            if (widget.optString("type") != "product") return@mapNotNull null
            val product = widget.optJSONObject("data") ?: return@mapNotNull null
            val status = product.optString("status")
            if (status.isNotBlank() && status != "marketable") return@mapNotNull null
            val title = listOf(
                product.optString("title_fa"),
                product.optString("title_en")
            ).filter(String::isNotBlank).joinToString(" ")
            if (!isExactDigikalaVariant(title, brand, model, ramGb, storageGb)) return@mapNotNull null
            val id = product.optLong("id")
            if (id <= 0L) return@mapNotNull null
            product to title
        }

        // Do not guess which listing is right when Digikala returns duplicates.
        if (candidates.size != 1) return null
        val (product, title) = candidates.single()
        val productId = product.optLong("id")
        if (isKnownDigikalaModelCode(model)) {
            val details = requestJson("https://api.digikala.com/product/v1/products/$productId/")
            if (!normalizeMarketMatchText(details).replace(" ", "")
                    .contains(normalizeMarketMatchText(model).replace(" ", ""))) {
                return null
            }
        }

        val defaultVariant = product.optJSONObject("default_variant") ?: return null
        val priceRial = defaultVariant.optJSONObject("price")?.optLong("selling_price") ?: 0L
        val priceToman = priceRial / 10L
        if (priceRial <= 0L || priceToman <= 0L) return null

        val seller = defaultVariant.optJSONObject("seller")
        val sellerName = seller?.optString("title").orEmpty()
            .ifBlank { seller?.optString("name").orEmpty() }
            .ifBlank { "فروشندهٔ ثبت‌شده در دیجی‌کالا" }
        val productUrl = "https://www.digikala.com/product/dkp-$productId/"
        return IranMarketOffer(
            providerName = sellerName,
            title = title,
            priceToman = priceToman,
            condition = "new",
            observedAtEpochMs = Instant.now().toEpochMilli(),
            url = productUrl
        )
    }

    private fun requestJson(initialUrl: String): String {
        var current = URL(initialUrl)
        val visited = mutableSetOf<String>()
        repeat(MAX_REDIRECTS + 1) {
            if (!visited.add(current.toString())) throw IOException("digikala_redirect_loop")
            val connection = (current.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = true
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "fa-IR,fa;q=0.9,en;q=0.5")
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
                )
                setRequestProperty("Referer", "https://www.digikala.com/")
            }
            try {
                val status = connection.responseCode
                if (status in REDIRECT_CODES) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("digikala_redirect_missing_location")
                    val next = URL(current, location)
                    if (next.protocol != "https" || next.host.lowercase() !in ALLOWED_HOSTS) {
                        throw IOException("digikala_redirect_host_not_allowed")
                    }
                    current = next
                    return@repeat
                }
                if (status !in 200..299) throw IOException("digikala_http_$status")
                val contentType = connection.contentType.orEmpty()
                if (!contentType.contains("application/json", ignoreCase = true)) {
                    throw IOException("digikala_invalid_content_type")
                }
                val body = connection.inputStream.use { it.readBounded(MAX_PROVIDER_RESPONSE_BYTES) }
                return body
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("digikala_too_many_redirects")
    }

    private fun InputStream.readBounded(maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IOException("digikala_response_too_large")
            output.write(buffer, 0, count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 12_000
        const val READ_TIMEOUT_MS = 18_000
        const val MAX_PROVIDER_RESPONSE_BYTES = 1_500_000
        const val MAX_REDIRECTS = 3
        val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        val ALLOWED_HOSTS = setOf("api.digikala.com", "www.digikala.com", "digikala.com")
    }
}
