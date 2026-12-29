package com.sepehrirl.phonexray.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.ai.DeviceHardwareAssessment
import com.sepehrirl.phonexray.ai.DeviceWebSource
import com.sepehrirl.phonexray.ai.IranDeviceValueAnalysis
import com.sepehrirl.phonexray.ai.IranDeviceValueServiceStatus
import com.sepehrirl.phonexray.ai.IranDeviceValueAnalysisRepository
import com.sepehrirl.phonexray.ai.IranMarketLookupRequest
import com.sepehrirl.phonexray.ai.IranMarketException
import com.sepehrirl.phonexray.ai.IranMarketOffer
import com.sepehrirl.phonexray.ai.IranMarketPriceSummary
import com.sepehrirl.phonexray.ai.IranMarketRepository
import com.sepehrirl.phonexray.ai.IranMarketSnapshot
import com.sepehrirl.phonexray.ai.UsedDeviceCondition
import com.sepehrirl.phonexray.ai.buildIranMarketModelKey
import com.sepehrirl.phonexray.ai.buildIranMarketModelLabel
import com.sepehrirl.phonexray.ai.extractIranMarketDeviceVariant
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun DeviceValueScreen(
    manufacturer: String?,
    model: String?,
    deviceFacts: String,
    isPersian: Boolean,
    modifier: Modifier = Modifier
) {
    val modelKey = remember(manufacturer, model) { buildIranMarketModelKey(manufacturer, model) }
    val modelLabel = remember(manufacturer, model) { buildIranMarketModelLabel(manufacturer, model) }
    val variant = remember(deviceFacts) { extractIranMarketDeviceVariant(deviceFacts) }
    val marketRepository = remember { IranMarketRepository() }
    val analysisRepository = remember { IranDeviceValueAnalysisRepository() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    var showMarketConsent by rememberSaveable { mutableStateOf(false) }
    var showAnalysisConsent by rememberSaveable { mutableStateOf(false) }
    var marketLookupConsentGranted by rememberSaveable { mutableStateOf(false) }
    var expandedSection by rememberSaveable { mutableStateOf("market") }
    var isMarketLoading by rememberSaveable { mutableStateOf(false) }
    var isAnalysisLoading by rememberSaveable { mutableStateOf(false) }
    var marketResult by remember { mutableStateOf<IranMarketSnapshot?>(null) }
    var analysisResult by remember { mutableStateOf<IranDeviceValueAnalysis?>(null) }
    var marketError by rememberSaveable { mutableStateOf<String?>(null) }
    var analysisError by rememberSaveable { mutableStateOf<String?>(null) }
    var serviceStatus by remember { mutableStateOf<IranDeviceValueServiceStatus?>(null) }
    var serviceStatusUnavailable by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(analysisRepository) {
        try {
            serviceStatus = analysisRepository.fetchServiceStatus()
            serviceStatusUnavailable = false
        } catch (_: Exception) {
            serviceStatusUnavailable = true
        }
    }

    var batteryCondition by rememberSaveable { mutableStateOf("unknown") }
    var bodyCondition by rememberSaveable { mutableStateOf("unknown") }
    var screenCondition by rememberSaveable { mutableStateOf("unknown") }
    var accessoriesCondition by rememberSaveable { mutableStateOf("unknown") }

    val usedCondition = UsedDeviceCondition(
        battery = batteryCondition,
        body = bodyCondition,
        screen = screenCondition,
        accessories = accessoriesCondition
    )

    fun loadMarket() {
        val brand = manufacturer?.trim().orEmpty()
        val exactModel = model?.trim().orEmpty()
        val exactVariant = variant
        if (brand.isBlank() || exactModel.isBlank()) {
            marketError = "device_model_unavailable"
            showMarketConsent = false
            return
        }
        if (exactVariant == null) {
            marketError = "exact_variant_required"
            showMarketConsent = false
            return
        }
        marketLookupConsentGranted = true
        showMarketConsent = false
        isMarketLoading = true
        marketError = null
        marketResult = null
        scope.launch {
            try {
                marketResult = marketRepository.fetchMarket(brand, exactModel, exactVariant.storageGb, exactVariant.ramGb)
            } catch (failure: IranMarketException) {
                marketError = failure.errorCode
            } catch (_: Exception) {
                marketError = "request_failed"
            } finally {
                isMarketLoading = false
            }
        }
    }

    fun runAnalysis() {
        val key = modelKey
        val label = modelLabel
        if (key == null || label == null) {
            analysisError = "device_model_unavailable"
            showAnalysisConsent = false
            return
        }
        if (deviceFacts.isBlank()) {
            analysisError = "device_facts_unavailable"
            showAnalysisConsent = false
            return
        }
        showAnalysisConsent = false
        isAnalysisLoading = true
        analysisError = null
        analysisResult = null
        val marketLookup = if (marketLookupConsentGranted && variant != null) {
            val brand = manufacturer?.trim().orEmpty()
            val exactModel = model?.trim().orEmpty()
            if (brand.isNotBlank() && exactModel.isNotBlank()) {
                IranMarketLookupRequest(brand, exactModel, variant.storageGb, variant.ramGb)
            } else null
        } else null
        scope.launch {
            try {
                analysisResult = analysisRepository.analyze(
                    modelKey = key,
                    modelLabel = label,
                    deviceFacts = deviceFacts,
                    usedCondition = usedCondition,
                    language = if (isPersian) "fa" else "en",
                    marketLookup = marketLookup
                )
            } catch (failure: IranMarketException) {
                analysisError = failure.errorCode
            } catch (_: Exception) {
                analysisError = "analysis_unavailable"
            } finally {
                isAnalysisLoading = false
            }
        }
    }

    fun shareReport() {
        val reportText = analysisResult?.toShareText() ?: buildString {
            appendLine("PhoneXray — گوشی من چند؟")
            appendLine(modelLabel ?: "مدل دستگاه گزارش نشده")
            appendLine("اطلاعات فنی فقط از خوانش‌های محلی PhoneXray تهیه شده است.")
            appendLine("قیمت بازار ایران تا اتصال منبع مجاز قابل ارائه نیست.")
            appendLine("وضعیت پشتیبانی نرم‌افزاری نیازمند تأیید سازنده است.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "PhoneXray — گوشی من چند؟")
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, if (isPersian) "اشتراک گزارش" else "Share report")) }
    }

    if (showMarketConsent) {
        AlertDialog(
            onDismissRequest = { showMarketConsent = false },
            title = { Text(if (isPersian) "اجازهٔ بررسی قیمت" else "Allow market lookup") },
            text = {
                Text(
                    if (isPersian) "نام سازنده، مدل و ظرفیت RAM و حافظه برای استعلام به سرویس PhoneXray و منابع عمومی ترب، دیجی‌کالا و ایمالز فرستاده می‌شود. در جست‌وجوی مستقیم دیجی‌کالا فقط نام سازنده و مدل ارسال و ظرفیت‌ها روی گوشی تطبیق داده می‌شوند؛ ایمالز برای جست‌وجوی نسخهٔ دقیق، ظرفیت‌ها را نیز دریافت می‌کند. هیچ شناسهٔ یکتای گوشی یا اطلاعات شخصی ارسال نمی‌شود. قیمت و موجودی را در صفحهٔ منبع بررسی کن."
                    else "The brand, model, RAM and storage are sent to PhoneXray's service and the public Torob, Digikala and Emalls sources. Direct Digikala search sends only the brand and model, then verifies capacities locally; Emalls receives capacities to search for the exact variant. No unique device identifier or personal data is sent. Confirm price and availability on the source page."
                )
            },
            confirmButton = {
                TextButton(onClick = ::loadMarket) { Text(if (isPersian) "ادامه" else "Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showMarketConsent = false }) { Text(if (isPersian) "انصراف" else "Cancel") }
            }
        )
    }

    if (showAnalysisConsent) {
        AlertDialog(
            onDismissRequest = { showAnalysisConsent = false },
            title = { Text(if (isPersian) "اجازهٔ تحلیل هوشمند دستگاه" else "Allow device analysis") },
            text = {
                Text(
                    if (isPersian) "خلاصهٔ مشخصات فنی و وضعیت انتخابی گوشی کارکرده برای تحلیل به PhoneXray ارسال می‌شود. اگر قبلاً اجازهٔ بررسی قیمت را داده باشی، سازنده، مدل و ظرفیت RAM و حافظه برای استعلام منابع عمومی ترب و ایمالز به سرویس فرستاده می‌شوند؛ در مسیر مستقیم دیجی‌کالا فقط سازنده و مدل جست‌وجو می‌شوند و ظرفیت‌ها روی گوشی تطبیق داده می‌شوند. شناسهٔ یکتا یا اطلاعات شخصی ارسال نمی‌شود؛ قیمت و پشتیبانی بدون منبع معتبر حدس زده نخواهد شد."
                    else "A summary of device specifications and your used-device condition is sent to PhoneXray for analysis. If you previously allowed market lookup, brand, model, RAM and storage are sent for Torob and Emalls lookups; the direct Digikala fallback searches by brand and model, then checks the capacities on-device. No unique device identifier or personal data is sent; prices and support are never guessed without sources."
                )
            },
            confirmButton = {
                TextButton(onClick = ::runAnalysis) { Text(if (isPersian) "اجازه و تحلیل" else "Allow and analyze") }
            },
            dismissButton = {
                TextButton(onClick = { showAnalysisConsent = false }) { Text(if (isPersian) "انصراف" else "Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DeviceValueHero(
                modelLabel = modelLabel,
                isPersian = isPersian,
                serviceStatus = serviceStatus,
                statusUnavailable = serviceStatusUnavailable
            )
        }

        item {
            DeviceValueSection(
                title = if (isPersian) "قیمت گوشی در ایران" else "Iran phone price",
                description = when {
                    marketResult?.newPrices?.available == true -> if (isPersian) "دادهٔ قیمت بازار دریافت شد؛ برای جزئیات باز کن." else "Market price data received; open for details."
                    marketError != null -> if (isPersian) "بررسی قبلی ناموفق بود؛ برای تلاش دوباره باز کن." else "The last lookup failed; open to retry."
                    else -> if (isPersian) "قیمت نو را با تطبیق دقیق نسخه بررسی کن." else "Check the new price with an exact variant match."
                },
                expanded = expandedSection == "market",
                onToggle = { expandedSection = if (expandedSection == "market") "" else "market" }
            ) {
                Button(
                    onClick = { showMarketConsent = true },
                    enabled = !isMarketLoading && manufacturer?.isNotBlank() == true &&
                        model?.isNotBlank() == true && variant != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    if (isMarketLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Search, contentDescription = null)
                    Text(if (isPersian) "استعلام قیمت بازار ایران" else "Check Iran market prices", Modifier.padding(start = 8.dp))
                }
                                variant?.let { detected ->
                    MarketMessage(
                        title = if (isPersian) "نسخه از اطلاعات دستگاه تأیید شد" else "Device variant verified",
                        description = if (isPersian) "RAM: ${detected.ramGb} GB  •  حافظه: ${detected.storageGb} GB" else "RAM: ${detected.ramGb} GB  •  Storage: ${detected.storageGb} GB"
                    )
                }
                if (isMarketLoading) LoadingLine(if (isPersian) "در حال دریافت قیمت‌های واقعی…" else "Fetching live listings…")
                if (variant == null) {
                    MarketMessage(
                        title = if (isPersian) "نسخهٔ دقیق شناسایی نشد" else "Exact variant unavailable",
                        description = if (isPersian) "ظرفیت RAM و حافظه باید از اطلاعات دستگاه قابل تأیید باشد؛ در غیر این صورت قیمت حدس زده نمی‌شود." else "RAM and storage must be verified from device readings; otherwise no price is guessed."
                    )
                }
                marketError?.let { code ->
                    MarketMessage(
                        title = marketErrorTitle(code, isPersian),
                        description = marketErrorDescription(code, isPersian)
                    )
                }
                marketResult?.let { result ->
                    MarketPriceCard(if (isPersian) "آگهی‌های نو در بازار ایران" else "New Iran market listings", result.newPrices, isPersian)
                    MarketMessage(
                        title = if (isPersian) "منبع عمومی ترب، دیجی‌کالا یا ایمالز" else "Public Torob, Digikala or Emalls source",
                        description = if (isPersian) "این قیمت‌ها فقط آگهی‌های پیدا‌شده را نشان می‌دهند؛ پیش از تصمیم‌گیری، قیمت و موجودی را در صفحهٔ منبع بررسی کن." else "These are observed listings only. Verify price and availability on the source page."
                    )
                    Text(
                        (if (isPersian) "آخرین دریافت: " else "Retrieved: ") + formatMarketDate(result.generatedAtEpochMs, isPersian),
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 10.sp
                    )
                    if (result.offers.isNotEmpty()) {
                        Text(if (isPersian) "فروشگاه‌ها و منابع" else "Shops and sources", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        result.offers.take(8).forEach { offer ->
                            MarketOfferRow(offer, isPersian) { url -> runCatching { uriHandler.openUri(url) } }
                        }
                    }
                    result.webSources.forEach { source ->
                        MarketWebSourceRow(source, isPersian) { url -> runCatching { uriHandler.openUri(url) } }
                    }
                } ?: if (marketError == null) {
                    MarketMessage(
                        title = if (isPersian) "هنوز قیمتی دریافت نشده" else "No price fetched yet",
                        description = if (isPersian) "برای شروع، استعلام قیمت بازار ایران را اجرا کن. فقط تطبیق دقیق نسخه پذیرفته می‌شود." else "Run an Iran market lookup to begin. Only exact variant matches are accepted."
                    )
                } else Unit
            }
        }

        item {
            DeviceValueSection(
                title = if (isPersian) "وضعیت گوشی کارکرده" else "Used-device condition",
                description = if (isPersian) "فقط مواردی را که خودت می‌دانی انتخاب کن." else "Choose only what you know about the device.",
                expanded = expandedSection == "used",
                onToggle = { expandedSection = if (expandedSection == "used") "" else "used" }
            ) {
                Card(
                    modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        ConditionPicker(
                            title = if (isPersian) "باتری" else "Battery",
                            selected = batteryCondition,
                            options = listOf(
                                "unknown" to if (isPersian) "نمی‌دانم" else "Unknown",
                                "good" to if (isPersian) "خوب" else "Good",
                                "worn" to if (isPersian) "فرسوده" else "Worn"
                            ),
                            onSelect = { batteryCondition = it }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ConditionPicker(
                            title = if (isPersian) "بدنه" else "Body",
                            selected = bodyCondition,
                            options = listOf(
                                "unknown" to if (isPersian) "نمی‌دانم" else "Unknown",
                                "good" to if (isPersian) "خوب" else "Good",
                                "fair" to if (isPersian) "معمولی" else "Fair",
                                "damaged" to if (isPersian) "آسیب‌دیده" else "Damaged"
                            ),
                            onSelect = { bodyCondition = it }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ConditionPicker(
                            title = if (isPersian) "نمایشگر" else "Display",
                            selected = screenCondition,
                            options = listOf(
                                "unknown" to if (isPersian) "نمی‌دانم" else "Unknown",
                                "good" to if (isPersian) "خوب" else "Good",
                                "fair" to if (isPersian) "معمولی" else "Fair",
                                "damaged" to if (isPersian) "آسیب‌دیده" else "Damaged"
                            ),
                            onSelect = { screenCondition = it }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ConditionPicker(
                            title = if (isPersian) "لوازم همراه" else "Accessories",
                            selected = accessoriesCondition,
                            options = listOf(
                                "unknown" to if (isPersian) "نمی‌دانم" else "Unknown",
                                "complete" to if (isPersian) "کامل" else "Complete",
                                "partial" to if (isPersian) "ناقص" else "Partial"
                            ),
                            onSelect = { accessoriesCondition = it }
                        )
                    }
                }
                MarketMessage(
                    title = if (isPersian) "قیمت کارکرده قطعی نیست" else "Used price is not guaranteed",
                    description = if (isPersian) "این وضعیت‌ها به گزارش اضافه می‌شوند؛ قیمت کارکرده فقط با آگهی‌های مشابه و معتبر قابل محاسبه است." else "These details are included in the report. A used estimate needs comparable, reliable listings."
                )
            }
        }

        item {
            DeviceValueSection(
                title = if (isPersian) "تحلیل هوشمند و ارزش خرید" else "AI analysis & value",
                description = if (isPersian) "مشخصات واقعی گوشی و در صورت اجازه، دادهٔ قیمت بازار ایران." else "Actual device readings and, with consent, Iran market price evidence.",
                expanded = expandedSection == "analysis",
                onToggle = { expandedSection = if (expandedSection == "analysis") "" else "analysis" }
            ) {
                OutlinedButton(
                    onClick = { showAnalysisConsent = true },
                    enabled = !isAnalysisLoading && modelKey != null && deviceFacts.isNotBlank() && serviceStatus?.aiAvailable != false,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    if (isAnalysisLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Assessment, contentDescription = null)
                    Text(if (isPersian) "ساخت گزارش هوشمند" else "Generate AI report", Modifier.padding(start = 8.dp))
                }
                if (isAnalysisLoading) LoadingLine(if (isPersian) "در حال تحلیل اطلاعات دستگاه و داده‌های بازار…" else "Analyzing device and market evidence…")
                analysisError?.let { code ->
                    MarketMessage(
                        title = if (isPersian) "تحلیل انجام نشد" else "Analysis failed",
                        description = if (isPersian) analysisErrorDescription(code) else "The analysis service could not complete the report. Check your connection and try again."
                    )
                }
                analysisResult?.let { report ->
                    AnalysisSummaryCard(report, isPersian)
                    if (report.webSearchStatus != "available") {
                        MarketMessage(
                            title = if (isPersian) "جست‌وجوی زندهٔ وب در دسترس نبود" else "Live web search was unavailable",
                            description = if (isPersian) "تحلیل سخت‌افزار و قیمت بازار جداگانه نمایش داده می‌شوند؛ اطلاعات تازهٔ پشتیبانی سازنده و رقبا بدون جست‌وجوی وب تأیید نشده‌اند." else "Hardware analysis and market pricing are shown separately; current manufacturer support and competitor data remain unverified without web search."
                        )
                    }
                    AnalysisSection(
                        title = if (isPersian) "تحلیل سخت‌افزار" else "Hardware analysis",
                        description = report.hardware.joinToString("\n\n") { item ->
                            "• ${item.title}: ${item.assessment}" + item.evidence.takeIf { it.isNotEmpty() }?.let { lines ->
                                "\n  " + (if (isPersian) "شاهد ثبت‌شده: " else "Reported evidence: ") + lines.joinToString("؛ ")
                            }.orEmpty()
                        }.ifBlank {
                            if (isPersian) "دادهٔ کافی برای تحلیل جزئیات سخت‌افزار موجود نیست." else "There is not enough evidence for detailed hardware analysis."
                        }
                    )
                    AnalysisSection(
                        title = if (isPersian) "پشتیبانی نرم‌افزاری و به‌روزرسانی" else "Software support & updates",
                        description = report.softwareSupport.note,
                        footnote = if (isPersian) "وضعیت فعلی پشتیبانی سازنده با منبع رسمی بررسی زنده نشده است." else "Current manufacturer support has not been checked against a live official source."
                    )
                    AnalysisSection(
                        title = if (isPersian) "ارزش خرید در بازار ایران" else "Value for money in Iran",
                        description = report.valueForMoney.note,
                        footnote = if (report.valueForMoney.score == null) {
                            if (isPersian) "امتیاز عددی فقط پس از اتصال قیمت مدل‌های هم‌رده صادر می‌شود." else "A numeric score requires sourced prices for comparable models."
                        } else (if (isPersian) "امتیاز: " else "Score: ") + report.valueForMoney.score
                    )
                    AnalysisSection(
                        title = if (isPersian) "رقبای هم‌قیمت در ایران" else "Similarly priced competitors in Iran",
                        description = report.competitors.note,
                        footnote = if (isPersian) "مدل رقیب بدون دادهٔ ساختاریافته حدس زده نمی‌شود." else "Competitors are never guessed without structured market data."
                    )
                    AnalysisSection(
                        title = if (isPersian) "ارزیابی گوشی کارکرده" else "Used-device assessment",
                        description = report.usedDeviceNote
                    )
                    if (report.webSources.isNotEmpty()) {
                        Text(if (isPersian) "منابع جست‌وجوی وب" else "Web research sources", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        report.webSources.forEach { source ->
                            MarketWebSourceRow(source, isPersian) { url -> runCatching { uriHandler.openUri(url) } }
                        }
                    }
                    if (report.limitations.isNotEmpty()) {
                        AnalysisSection(
                            title = if (isPersian) "محدودیت‌های گزارش" else "Report limitations",
                            description = report.limitations.joinToString("\n") { "• $it" }
                        )
                    }
                    OutlinedButton(
                        onClick = ::shareReport,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Text(if (isPersian) "اشتراک‌گذاری گزارش" else "Share report", Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceValueSection(
    title: String,
    description: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun DeviceValueHero(
    modelLabel: String?,
    isPersian: Boolean,
    serviceStatus: IranDeviceValueServiceStatus?,
    statusUnavailable: Boolean
) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (isPersian) "گوشیم چند؟" else "What's my phone worth?",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        modelLabel ?: if (isPersian) "مدل گوشی شناسایی نشد" else "Device model unavailable",
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Assessment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceStatusPill(
                    modifier = Modifier.weight(1f),
                    label = when {
                        serviceStatus?.aiAvailable == true -> if (isPersian) "AI آماده" else "AI ready"
                        serviceStatus == null && !statusUnavailable -> if (isPersian) "بررسی AI…" else "Checking AI"
                        else -> if (isPersian) "AI در دسترس نیست" else "AI unavailable"
                    },
                    active = serviceStatus?.aiAvailable == true
                )
                ServiceStatusPill(
                    modifier = Modifier.weight(1f),
                    label = when {
                        serviceStatus?.marketDataAvailable == true -> if (isPersian) "قیمت بازار در دسترس" else "Market prices available"
                        serviceStatus == null && !statusUnavailable -> if (isPersian) "بررسی منابع بازار…" else "Checking market sources"
                        else -> if (isPersian) "قیمت بازار تأیید نشده" else "Market prices unverified"
                    },
                    active = serviceStatus?.marketDataAvailable == true
                )
            }
        }
    }
}
@Composable
private fun ServiceStatusPill(
    modifier: Modifier = Modifier,
    label: String,
    active: Boolean
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionTitle(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun LoadingLine(message: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(message, Modifier.padding(start = 9.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun ConditionPicker(
    title: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun MarketPriceCard(title: String, summary: IranMarketPriceSummary, isPersian: Boolean) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(19.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (!summary.available || summary.lowToman == null || summary.highToman == null) {
                Text(if (isPersian) "دادهٔ کافی در دسترس نیست" else "Not enough data available", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    formatMarketPriceToman(summary.lowToman) + " – " + formatMarketPriceToman(summary.highToman),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                summary.medianToman?.let {
                    Text((if (isPersian) "میانهٔ آگهی‌ها: " else "Listing median: ") + formatMarketPriceToman(it), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
            }
            Text(
                if (isPersian) summary.offerCount.toString() + " آگهی از " + summary.providerCount + " منبع"
                else summary.offerCount.toString() + " listings from " + summary.providerCount + " sources",
                color = MaterialTheme.colorScheme.outline,
                fontSize = 10.sp
            )
            val coverage = when {
                summary.providerCount >= 3 && summary.offerCount >= 8 -> if (isPersian) "بالا" else "High"
                summary.providerCount >= 2 && summary.offerCount >= 3 -> if (isPersian) "متوسط" else "Medium"
                else -> if (isPersian) "محدود" else "Limited"
            }
            Text((if (isPersian) "پوشش داده: " else "Data coverage: ") + coverage, color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
            summary.latestObservedAtEpochMs?.let {
                Text(
                    (if (isPersian) "آخرین به‌روزرسانی: " else "Latest listing update: ") + formatMarketDate(it, isPersian),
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
            Text(offer.providerName + " • " + formatMarketDate(offer.observedAtEpochMs, isPersian), color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
            Text(formatMarketPriceToman(offer.priceToman), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Icon(Icons.Default.OpenInNew, contentDescription = if (isPersian) "باز کردن منبع" else "Open source", tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun MarketMessage(title: String, description: String) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun AnalysisSummaryCard(report: IranDeviceValueAnalysis, isPersian: Boolean) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(21.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(if (isPersian) "خلاصهٔ تحلیل PhoneXray" else "PhoneXray analysis summary", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(report.summary, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 13.sp, lineHeight = 20.sp)
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f))
            Text(
                if (isPersian) "به‌روزرسانی: " + formatMarketDate(report.generatedAtEpochMs, true) else "Updated: " + formatMarketDate(report.generatedAtEpochMs, false),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun MarketWebSourceRow(
    source: DeviceWebSource,
    isPersian: Boolean,
    onOpen: (String) -> Unit
) {
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().clickable { onOpen(source.url) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(15.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(source.title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            if (source.description.isNotBlank()) {
                Text(source.description, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Text(source.url, color = MaterialTheme.colorScheme.outline, fontSize = 9.sp, lineHeight = 13.sp)
            Text(if (isPersian) "باز کردن منبع" else "Open source", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp)
        }
    }
}

@Composable
private fun AnalysisSection(title: String, description: String, footnote: String? = null) {
    var expanded by rememberSaveable(title) {
        mutableStateOf(title == "تحلیل سخت‌افزار" || title == "Hardware analysis")
    }
    Card(
        modifier = Modifier.phoneXrayMotion().fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse section" else "Expand section",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(description, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, lineHeight = 18.sp)
                    footnote?.let { Text(it, color = MaterialTheme.colorScheme.outline, fontSize = 10.sp, lineHeight = 15.sp) }
                }
            }
        }
    }
}

private fun marketErrorTitle(code: String, isPersian: Boolean): String = when (code) {
    "exact_variant_required" -> if (isPersian) "نسخهٔ دقیق گوشی مشخص نیست" else "Exact phone variant unavailable"
    "no_exact_variant_found" -> if (isPersian) "قیمت نسخهٔ دقیق پیدا نشد" else "No exact-variant price found"
    "market_data_unavailable" -> if (isPersian) "منبع قیمت در دسترس نیست" else "Market source unavailable"
    "network_error" -> if (isPersian) "اتصال اینترنت در دسترس نیست" else "Internet connection unavailable"
    "device_model_unavailable" -> if (isPersian) "مدل دستگاه مشخص نیست" else "Device model unavailable"
    else -> if (isPersian) "دریافت قیمت ناموفق بود" else "Could not load market prices"
}

private fun marketErrorDescription(code: String, isPersian: Boolean): String = when (code) {
    "exact_variant_required" -> if (isPersian) "ظرفیت نصب‌شدهٔ RAM و حافظهٔ کل باید از اطلاعات فنی دستگاه قابل تأیید باشد؛ مقادیر آزاد یا مصرف‌شده جایگزین آن‌ها نمی‌شوند." else "Installed RAM and total storage must be explicitly available; free RAM and used storage are not substitutes."
    "no_exact_variant_found" -> if (isPersian) "از منابع عمومی، آگهی نو با تطبیق دقیق مدل، RAM و حافظه پیدا نشد؛ برای جلوگیری از نمایش قیمت اشتباه، عددی حدس زده نمی‌شود." else "No new listing matched the exact model, RAM and storage across the public sources. No price is guessed."
    "market_data_unavailable" -> if (isPersian) "ترب، دیجی‌کالا و ایمالز در حال حاضر قیمت قابل‌استفاده برنگرداندند. بعداً دوباره تلاش کن." else "Torob, Digikala and Emalls did not return a usable price. Try again later."
    "network_error" -> if (isPersian) "اتصال اینترنت را بررسی کن و دوباره تلاش کن." else "Check your internet connection and try again."
    "device_model_unavailable" -> if (isPersian) "اندروید مدل گوشی را گزارش نکرده است؛ برای جلوگیری از تطبیق اشتباه، جست‌وجو انجام نشد." else "Android did not report a model, so lookup was skipped to avoid a mismatch."
    else -> if (isPersian) "سرویس بازار پاسخ معتبر نداد. بعداً دوباره تلاش کن." else "The market service returned an invalid response. Try again later."
}

private fun analysisErrorDescription(code: String): String = when (code) {
    "device_facts_unavailable" -> "اطلاعات فنی کافی از PhoneXray در دسترس نیست؛ ابتدا دستگاه را تازه‌سازی کن."
    "network_error" -> "اتصال اینترنت در دسترس نیست."
    "request_too_large" -> "حجم اطلاعات دستگاه از حد مجاز بیشتر است."
    "model_mismatch" -> "پاسخ سرویس با مدل شناسایی‌شده مطابقت ندارد."
    else -> "سرویس هوش مصنوعی در حال حاضر نتوانست گزارش معتبر بسازد."
}

internal fun formatMarketPriceToman(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value) + " Toman"

private fun formatMarketDate(epochMs: Long, isPersian: Boolean): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm", if (isPersian) Locale("fa", "IR") else Locale.US).format(Date(epochMs))
