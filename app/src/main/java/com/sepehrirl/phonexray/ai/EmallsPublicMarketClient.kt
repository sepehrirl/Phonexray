package com.sepehrirl.phonexray.ai

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Read-only Emalls public search fallback.
 * Uses ordinary HTTPS requests only; access challenges and redirects are not bypassed.
 */
internal class EmallsPublicMarketClient {
    fun findExactOffer(
        manufacturer: String,
        model: String,
        ramGb: Int,
        storageGb: Int
    ): IranMarketOffer? {
        if (manufacturer.isBlank() || model.isBlank() || ramGb <= 0 || storageGb <= 0) return null

        val searchText = "$manufacturer $model ${ramGb}GB ${storageGb}GB"
        val currentPath = "/${encodePathSegment("لیست-قیمت")}~Category~39~skey~${encodePathSegment(searchText)}"
        val currentUrl = "https://emalls.ir$currentPath"
        val form = linkedMapOf(
            "entekhab" to "listitemv2",
            "currenturl" to currentUrl,
            "attfilters" to "",
            "minprice" to "0",
            "maxprice" to "0",
            "brandid" to "0",
            "findstr" to "",
            "pagenum" to "1",
            "exist" to "1",
            "shop" to "0",
            "sort" to "vd"
        ).entries.joinToString("&") { (key, value) ->
            "${formEncode(key)}=${formEncode(value)}"
        }

        val searchBody = request(
            url = URL("https://emalls.ir/swservice/site_search"),
            method = "POST",
            body = form,
            referer = currentUrl,
            accept = "application/json"
        )
        val rows = JSONObject(searchBody).optJSONArray("lstsearchresualt") ?: return null
        val candidates = (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val id = row.optLong("id", -1L)
            val title = row.optString("title").trim()
            val normalizedTitle = normalizeMarketMatchText(title)
            val used = listOf("کارکرده", "دست دوم", "استوک", "used", "refurbished")
                .any { normalizeMarketMatchText(it) in normalizedTitle }
            if (id <= 0L || used || !isExactDigikalaVariant(title, manufacturer, model, ramGb, storageGb)) {
                return@mapNotNull null
            }
            row to id
        }

        if (candidates.size != 1) return null
        val (selected, id) = candidates.single()
        val productUrl = URI("https", "emalls.ir", "/مشخصات~id~$id", null).toASCIIString()

        if (isKnownDigikalaModelCode(model)) {
            val details = request(
                url = URL(productUrl),
                method = "GET",
                body = null,
                referer = currentUrl,
                accept = "text/html,application/xhtml+xml"
            )
            if (normalizeMarketMatchText(model) !in normalizeMarketMatchText(details)) return null
        }

        val price = parseToman(selected.optString("price")) ?: return null
        if (selected.optInt("offcount", 0) < 1) return null
        val observedAt = System.currentTimeMillis()
        return IranMarketOffer(
            providerName = "ایمالز",
            title = selected.optString("title").take(240),
            priceToman = price,
            condition = "new",
            observedAtEpochMs = observedAt,
            url = productUrl
        )
    }

    private fun request(
        url: URL,
        method: String,
        body: String?,
        referer: String,
        accept: String
    ): String {
        require(url.protocol == "https" && url.host == "emalls.ir") { "emalls_host_not_allowed" }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = body != null
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "PhoneXray-Android/1.3.0")
            setRequestProperty("Referer", referer)
            if (body != null) {
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("X-Requested-With", "XMLHttpRequest")
                setRequestProperty("Origin", "https://emalls.ir")
            }
        }
        try {
            if (body != null) {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body) }
            }
            val status = connection.responseCode
            if (status !in 200..299) throw IranMarketException("emalls_http_$status")
            val stream = connection.inputStream
            val content = stream.use { it.readBounded(MAX_RESPONSE_BYTES) }
            if (method == "POST" && !connection.contentType.orEmpty().contains("json", ignoreCase = true)) {
                throw IranMarketException("emalls_invalid_content_type")
            }
            return content
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readBounded(maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IranMarketException("emalls_response_too_large")
            output.write(buffer, 0, count)
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }

    private fun parseToman(value: String): Long? {
        val digits = buildString {
            value.forEach { character ->
                val persian = "۰۱۲۳۴۵۶۷۸۹".indexOf(character)
                val arabic = "٠١٢٣٤٥٦٧٨٩".indexOf(character)
                when {
                    persian >= 0 -> append(persian)
                    arabic >= 0 -> append(arabic)
                    character in '0'..'9' -> append(character)
                }
            }
        }
        return digits.toLongOrNull()?.takeIf { it > 0L }
    }

    private fun encodePathSegment(value: String): String =
        formEncode(value).replace("+", "%20").replace("%7E", "~")

    private fun formEncode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private companion object {
        const val MAX_RESPONSE_BYTES = 1_500_000
    }
}
