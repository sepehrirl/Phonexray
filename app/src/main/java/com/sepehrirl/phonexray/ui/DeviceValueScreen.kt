package com.sepehrirl.phonexray.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.ai.IranMarketException
import com.sepehrirl.phonexray.ai.IranMarketOffer
import com.sepehrirl.phonexray.ai.IranMarketPriceSummary
import com.sepehrirl.phonexray.ai.IranMarketRepository
import com.sepehrirl.phonexray.ai.IranMarketSnapshot
import com.sepehrirl.phonexray.ai.buildIranMarketModelKey
import com.sepehrirl.phonexray.ai.buildIranMarketModelLabel
import java.text.NumberFormat
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import kotlinx.coroutines.launch

@Composable
fun DeviceValueScreen(
    manufacturer: String?,
    model: String?,
    isPersian: Boolean,
    modifier: Modifier = Modifier
) {
    val modelKey = remember(manufacturer, model) { buildIranMarketModelKey(manufacturer, model) }
    val modelLabel = remember(manufacturer, model) { buildIranMarketModelLabel(manufacturer, model) }
    val repository = remember { IranMarketRepository() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var showConsent by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<IranMarketSnapshot?>(null) }
    var errorCode by remember { mutableStateOf<String?>(null) }

    fun loadMarket() {
        val key = modelKey
        val label = modelLabel
        if (key == null || label == null) {
            errorCode = "device_model_unavailable"
            showConsent = false
            return
        }
        showConsent = false
        isLoading = true
        errorCode = null
        result = null
        scope.launch {
            try {
                result = repository.fetchMarket(key, label)
            } catch (failure: IranMarketException) {
                errorCode = failure.errorCode
            } catch (_: Exception) {
                errorCode = "request_failed"
            } finally {
                isLoading = false
            }
        }
    }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text(if (isPersian) "اجازهٔ بررسی قیمت" else "Allow market lookup") },
            text = {
                Text(
                    if (isPersian) "نام سازنده و مدل گزارش‌شده توسط اندروید برای جست‌وجوی قیمت به سرویس آنلاین PhoneXray فرستاده می‌شود. شناسهٔ منحصربه‌فرد دستگاه یا اطلاعات شخصی ارسال نمی‌شود."
                    else "The manufacturer and model reported by Android will be sent to PhoneXray's online service for market lookup. No unique device identifier or personal data is sent."
                )
            },
            confirmButton = {
                TextButton(onClick = ::loadMarket) { Text(if (isPersian) "ادامه" else "Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showConsent = false }) { Text(if (isPersian) "انصراف" else "Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (isPersian) "بازار موبایل ایران" else "IRAN PHONE MARKET", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (isPersian) "گوشیم چند؟" else "What's my phone worth?", color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (isPersian) "قیمت‌های ثبت‌شده برای مدل گوشی‌ات را در بازار ایران بررسی کن." else "Check observed listings for your phone model in Iran.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (isPersian) "مدل شناسایی‌شده" else "Detected model", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text(modelLabel ?: if (isPersian) "مدل توسط اندروید گزارش نشده" else "Android did not report a model", color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(if (isPersian) "ظرفیت حافظه و نسخهٔ منطقه‌ای حدس زده نمی‌شود." else "Storage and regional variants are not guessed.", color = MaterialTheme.colorScheme.outline, fontSize = 11.sp)
                }
            }
        }
        item {
            Button(
                onClick = { showConsent = true },
                enabled = !isLoading && modelKey != null,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(17.dp)
            ) {
                if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Search, contentDescription = null)
                Text(if (isPersian) "بررسی قیمت در بازار ایران" else "Check Iranian market prices", Modifier.padding(start = 9.dp))
            }
        }
        if (isLoading) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(if (isPersian) "در حال دریافت داده‌های بازار…" else "Loading market data…", Modifier.padding(start = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        errorCode?.let { code ->
            item {
                val title = when (code) {
                    "market_data_unavailable" -> if (isPersian) "منبع قیمت هنوز متصل نیست" else "No market source is connected yet"
                    "network_error" -> if (isPersian) "اتصال اینترنت در دسترس نیست" else "Internet connection unavailable"
                    "device_model_unavailable" -> if (isPersian) "مدل دستگاه مشخص نیست" else "Device model unavailable"
                    else -> if (isPersian) "دریافت اطلاعات ناموفق بود" else "Could not load market data"
                }
                val detail = when (code) {
                    "market_data_unavailable" -> if (isPersian) "تا اتصال منبع مجاز بازار ایران، هیچ قیمتی نمایش داده نمی‌شود." else "No prices are shown until an authorized Iranian market source is connected."
                    "network_error" -> if (isPersian) "اتصال را بررسی کن و دوباره تلاش کن." else "Check your connection and try again."
                    "device_model_unavailable" -> if (isPersian) "برای جلوگیری از قیمت اشتباه، جست‌وجو انجام نشد." else "Lookup was skipped to avoid a mismatched price."
                    else -> if (isPersian) "سرویس بازار پاسخ معتبر نداد. بعداً دوباره تلاش کن." else "The market service returned an invalid response."
                }
                MarketMessage(title, detail)
            }
        }
        result?.let { snapshot ->
            item {
                Text(if (isPersian) "قیمت گوشی نو" else "New phone listings", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                MarketPriceCard(snapshot.newPrices, isPersian)
            }
            item {
                Text(if (isPersian) "قیمت گوشی کارکرده" else "Used phone listings", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                MarketPriceCard(snapshot.usedPrices, isPersian)
            }
            item {
                MarketMessage(
                    if (isPersian) "نکته دربارهٔ قیمت کارکرده" else "About used listings",
                    if (isPersian) "این بازه فقط از آگهی‌های هم‌مدل به دست آمده و قیمت قطعی گوشی خودت نیست. سلامت باتری، بدنه، نمایشگر و لوازم همراه باید جداگانه بررسی شوند."
                    else "This range comes from listings for the same model; it is not an appraisal of your own phone. Battery, body, display and accessories need separate assessment."
                )
            }
            if (snapshot.offers.isNotEmpty()) {
                item {
                    Text(if (isPersian) "منابع قیمت" else "Price sources", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                items(snapshot.offers.take(8), key = { it.url }) { offer ->
                    MarketOfferRow(offer, isPersian) { url -> runCatching { uriHandler.openUri(url) } }
                }
            }
            item {
                Text(
                    (if (isPersian) "آخرین دریافت: " else "Retrieved: ") + formatMarketDate(snapshot.generatedAtEpochMs, isPersian),
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun MarketPriceCard(summary: IranMarketPriceSummary, isPersian: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(19.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (!summary.available || summary.lowToman == null || summary.highToman == null) {
                Text(if (isPersian) "دادهٔ کافی در دسترس نیست" else "Not enough data available", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    formatToman(summary.lowToman, isPersian) + " تا " + formatToman(summary.highToman, isPersian) + if (isPersian) " تومان" else " Toman",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                summary.medianToman?.let {
                    Text((if (isPersian) "میانهٔ آگهی‌ها: " else "Listing median: ") + formatToman(it, isPersian), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
            }
            Text(
                if (isPersian) summary.offerCount.toString() + " آگهی از " + summary.providerCount + " منبع"
                else summary.offerCount.toString() + " listings from " + summary.providerCount + " sources",
                color = MaterialTheme.colorScheme.outline,
                fontSize = 10.sp
            )
            val confidence = when {
                summary.providerCount >= 3 && summary.offerCount >= 8 -> if (isPersian) "زیاد" else "High"
                summary.providerCount >= 2 && summary.offerCount >= 3 -> if (isPersian) "متوسط" else "Medium"
                else -> if (isPersian) "محدود" else "Low"
            }
            Text(
                (if (isPersian) "پوشش داده: " else "Data coverage: ") + confidence,
                color = MaterialTheme.colorScheme.outline,
                fontSize = 10.sp
            )
            summary.latestObservedAtEpochMs?.let {
                Text(
                    (if (isPersian) "آخرین به‌روزرسانی منبع: " else "Latest source update: ") + formatMarketDate(it, isPersian),
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun MarketOfferRow(offer: IranMarketOffer, isPersian: Boolean, onOpen: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onOpen(offer.url) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(offer.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(offer.providerName, color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
            Text(formatToman(offer.priceToman, isPersian) + if (isPersian) " تومان" else " Toman", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Icon(Icons.Default.OpenInNew, contentDescription = if (isPersian) "باز کردن منبع" else "Open source", tint = MaterialTheme.colorScheme.outline)
    }
}

private fun formatMarketDate(epochMs: Long, isPersian: Boolean): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm", if (isPersian) Locale("fa", "IR") else Locale.US).format(Date(epochMs))

@Composable
private fun MarketMessage(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

private fun formatToman(value: Long, isPersian: Boolean): String =
    NumberFormat.getIntegerInstance(if (isPersian) Locale("fa", "IR") else Locale.US).format(value)
