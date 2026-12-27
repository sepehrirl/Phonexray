package com.sepehrirl.phonexray.ui

import com.sepehrirl.phonexray.ai.AiServiceStatus
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.sepehrirl.phonexray.ai.PhoneXrayAiViewModel
import com.sepehrirl.phonexray.ai.buildAiDeviceContext
import com.sepehrirl.phonexray.ui.DeviceHealthViewModel
import com.sepehrirl.phonexray.ui.DeviceHealthScreen
import com.sepehrirl.phonexray.notifications.PhoneXrayNotificationManager
import com.sepehrirl.phonexray.notifications.NotificationPermissionPolicy
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import com.sepehrirl.phonexray.widgets.PhoneXraySmallWidgetProvider
import com.sepehrirl.phonexray.widgets.PhoneXrayMediumWidgetProvider
import com.sepehrirl.phonexray.widgets.PhoneXrayLargeWidgetProvider
import com.sepehrirl.phonexray.data.AdvancedDiagnosticsSnapshot
import com.sepehrirl.phonexray.data.AdvancedMetric
import androidx.compose.foundation.background
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.sepehrirl.phonexray.data.BatterySnapshot
import com.sepehrirl.phonexray.ui.components.DiagnosticScreenHeader
import com.sepehrirl.phonexray.ui.components.DiagnosticValueCard
import com.sepehrirl.phonexray.data.SavedDiagnosticReport
import com.sepehrirl.phonexray.domain.AppPreferences
import com.sepehrirl.phonexray.domain.AppLanguage
import com.sepehrirl.phonexray.domain.AppThemeMode
import com.sepehrirl.phonexray.data.DiagnosticReportPdfExporter
import com.sepehrirl.phonexray.domain.DiagnosticReport
import com.sepehrirl.phonexray.domain.DiagnosticReportComparison
import com.sepehrirl.phonexray.domain.DiagnosticValueChange
import com.sepehrirl.phonexray.data.DeviceSnapshot
import com.sepehrirl.phonexray.data.DisplaySnapshot
import com.sepehrirl.phonexray.data.HardwareSnapshot
import com.sepehrirl.phonexray.data.SensorInfo
import com.sepehrirl.phonexray.data.SystemSnapshot
import com.sepehrirl.phonexray.domain.DiagnosticReading
import com.sepehrirl.phonexray.domain.SensorValueFormatter
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneXrayApp(viewModel: DiagnosticsViewModel, preferencesViewModel: AppPreferencesViewModel, preferences: AppPreferences, historyViewModel: ReportHistoryViewModel, aiViewModel: PhoneXrayAiViewModel, healthViewModel: DeviceHealthViewModel) {
    CompositionLocalProvider(LocalLayoutDirection provides if (preferences.usesRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        PhoneXrayContent(viewModel, preferencesViewModel, preferences, historyViewModel, aiViewModel, healthViewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
private fun PhoneXrayContent(viewModel: DiagnosticsViewModel, preferencesViewModel: AppPreferencesViewModel, preferences: AppPreferences, historyViewModel: ReportHistoryViewModel, aiViewModel: PhoneXrayAiViewModel, healthViewModel: DeviceHealthViewModel) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val display by viewModel.display.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val report by viewModel.report.collectAsStateWithLifecycle()
    val reportHistory by historyViewModel.history.collectAsStateWithLifecycle()
    val system by viewModel.system.collectAsStateWithLifecycle()
    val hardware by viewModel.hardware.collectAsStateWithLifecycle()
    val advanced by viewModel.advanced.collectAsStateWithLifecycle()
    val storageBenchmark by viewModel.storageBenchmark.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationManager = remember(context) { PhoneXrayNotificationManager(context) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        NotificationPermissionPolicy.settingsAfterPermissionResult(granted)?.let { settings ->
            notificationManager.setStatusEnabled(settings.statusEnabled)
            notificationManager.setAlertsEnabled(settings.alertsEnabled)
        }
    }
    LaunchedEffect(context) {
        val permissionGranted = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (NotificationPermissionPolicy.shouldRequest(Build.VERSION.SDK_INT, permissionGranted)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(5_000L)
                viewModel.refresh()
            }
        }
    }
    val aiStatus by aiViewModel.status.collectAsStateWithLifecycle()
    val healthAssessment by healthViewModel.assessment.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var aiReturnTab by rememberSaveable { mutableStateOf(0) }
    var isToolsMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var healthAnalysisRequested by rememberSaveable { mutableStateOf(false) }
    val hazeState = remember { HazeState() }
    val fa = preferences.language == AppLanguage.PERSIAN
    val layoutDirection = LocalLayoutDirection.current
    val backTarget = floatingNavigationBackTarget(selectedTab)
    BackHandler(enabled = isToolsMenuExpanded || selectedTab != 0) {
        if (isToolsMenuExpanded) {
            isToolsMenuExpanded = false
        } else {
            healthAnalysisRequested = false
            selectedTab = if (selectedTab == 10) aiReturnTarget(aiReturnTab) else backTarget
        }
    }
    Scaffold(
        topBar = {
            if (selectedTab != 10) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onSurface),
                navigationIcon = {
                    if (selectedTab != 0) {
                        IconButton(onClick = { selectedTab = backTarget }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = if (fa) "بازگشت" else "Back")
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Column(Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(13.dp)).padding(9.dp)) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("PhoneXray", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = (-0.4).sp)
                            Text(if (fa) "آزمایشگاه هوشمند سخت‌افزار" else "HARDWARE INTELLIGENCE", fontSize = 9.sp, letterSpacing = 1.15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = tr("Refresh diagnostics", fa), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
            }
        },
        bottomBar = {},
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                targetState = selectedTab,
                transitionSpec = {
                    val isForward = targetState > initialState
                    val direction = if (isForward == (layoutDirection == LayoutDirection.Ltr)) 1 else -1
                    (fadeIn(animationSpec = tween(180)) +
                        slideInHorizontally(
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioNoBouncy
                            )
                        ) { direction * it / 12 }) togetherWith
                        (fadeOut(animationSpec = tween(140)) +
                            slideOutHorizontally(
                                animationSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioNoBouncy
                                )
                            ) { -direction * it / 16 })
                },
                label = "PhoneXray page transition"
            ) { tab ->
                val pageModifier = Modifier.padding(padding)
                when (tab) {
                    0 -> if (snapshot == null) LoadingPanel(tr("Scanning device…", fa), pageModifier) else Dashboard(snapshot!!, fa, { aiReturnTab = selectedTab; aiViewModel.refreshStatus(); selectedTab = 10 }, aiStatus, pageModifier)
                    1 -> SensorLab(sensors, fa, pageModifier)
                    2 -> display?.let { DisplayDiagnosticsScreen(it, fa, pageModifier) } ?: LoadingPanel(tr("Reading display specifications…", fa), pageModifier)
                    3 -> battery?.let { BatteryDiagnosticsScreen(it, fa, pageModifier) } ?: LoadingPanel(if (fa) "در حال خواندن وضعیت باتری و دما…" else "Reading battery and thermal status…", pageModifier)
                    4 -> MoreToolsScreen(fa, pageModifier) { selectedTab = it }
                    5 -> report?.let { DiagnosticReportScreen(it, reportHistory, historyViewModel, fa, pageModifier) } ?: LoadingPanel(tr("Preparing Xray report…", fa), pageModifier)
                    6, 7, 9 -> DeviceDetailsHub(
                        system = system,
                        hardware = hardware,
                        advanced = advanced,
                        benchmark = storageBenchmark,
                        isPersian = fa,
                        onRunBenchmark = viewModel::runStorageBenchmark,
                        modifier = pageModifier
                    )
                    11 -> DeviceHealthScreen(
                        viewModel = healthViewModel,
                        isPersian = fa,
                        onAnalyzeWithAi = { aiReturnTab = 11; healthAnalysisRequested = true; aiViewModel.refreshStatus(); selectedTab = 10 },
                        modifier = pageModifier
                    )
                    10 -> PhoneXrayAiScreen(
                        aiViewModel,
                        fa,
                        remember(report, advanced, sensors, storageBenchmark) {
                            buildAiDeviceContext(report, advanced, sensors, storageBenchmark).orEmpty()
                        },
                        onBack = { healthAnalysisRequested = false; selectedTab = aiReturnTarget(aiReturnTab) },
                        modifier = pageModifier,
                        autoAnalyzeHealthReport = healthAnalysisRequested,
                        healthReportContext = healthAssessment?.let { assessment ->
                            "Device Health report: overall_score=${assessment.overallScore ?: "unknown"}/100; weighted_coverage=${assessment.coveragePercent}%; overall_confidence=${assessment.overallConfidence}; assessed_at_epoch_ms=${assessment.assessedAtEpochMs}; algorithm_version=${assessment.algorithmVersion}; categories: " +
                                assessment.categories.joinToString("; ") { category ->
                                    "${category.category.name}(weight=${category.weight}%, score=${category.score ?: "unknown"}, status=${category.status.name}, confidence=${category.confidence}, note=${category.note ?: "none"})"
                                }
                        }.orEmpty(),
                        onHealthAnalysisHandled = { healthAnalysisRequested = false }
                    )
                    else -> SettingsScreen(preferences, preferencesViewModel, aiViewModel, pageModifier)
                }
            }

            if (selectedTab != 10) {
                AnimatedVisibility(
                    visible = isToolsMenuExpanded,
                    modifier = Modifier.fillMaxSize(),
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(140))
                ) {
                    NavigationMenuBackdrop(
                        hazeState = hazeState,
                        isPersian = fa,
                        onDismiss = { isToolsMenuExpanded = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                FloatingGlassNavigationBar(
                    hazeState = hazeState,
                    selectedTab = selectedTab,
                    isPersian = fa,
                    onNavigate = { destination ->
                        isToolsMenuExpanded = false
                        if (destination == 10) {
                            aiReturnTab = selectedTab
                            aiViewModel.refreshStatus()
                        }
                        if (destination != selectedTab) selectedTab = destination
                    },
                    onToggleTools = { isToolsMenuExpanded = !isToolsMenuExpanded },
                    toolsExpanded = isToolsMenuExpanded,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
                ExpandedToolsMenu(
                    hazeState = hazeState,
                    isPersian = fa,
                    visible = isToolsMenuExpanded,
                    onNavigate = { destination ->
                        isToolsMenuExpanded = false
                        if (destination == 10) {
                            aiReturnTab = selectedTab
                            aiViewModel.refreshStatus()
                        }
                        if (destination != selectedTab) selectedTab = destination
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 86.dp)
                )
            }
        }
    }
}

internal fun isFloatingNavigationItemSelected(currentTab: Int, itemTab: Int): Boolean =
    if (itemTab == 4) currentTab in setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
    else currentTab == itemTab

internal fun aiReturnTarget(previousTab: Int): Int =
    if (previousTab == 10) 0 else previousTab

internal fun floatingNavigationBackTarget(tab: Int): Int =
    if (tab in setOf(5, 6, 7, 8, 9)) 4 else 0

internal fun floatingNavigationIndicatorDirection(layoutDirection: LayoutDirection): Int =
    if (layoutDirection == LayoutDirection.Ltr) 1 else -1

internal fun floatingNavigationIndexForTab(tab: Int): Int? = when (tab) {
    0 -> 0
    10 -> 1
    11 -> 2
    1, 2, 3, 4, 5, 6, 7, 8, 9 -> 3
    else -> null
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun NavigationMenuBackdrop(
    hazeState: HazeState,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .hazeEffect(
                state = hazeState,
                style = HazeMaterials.thick(containerColor = MaterialTheme.colorScheme.background)
            )
            .background(Color.Black.copy(alpha = 0.16f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .semantics {
                contentDescription = if (isPersian) "بستن منوی ابزارها" else "Dismiss tools menu"
            }
    )
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun FloatingGlassNavigationBar(
    hazeState: HazeState,
    selectedTab: Int,
    isPersian: Boolean,
    onNavigate: (Int) -> Unit,
    onToggleTools: () -> Unit,
    toolsExpanded: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(30.dp) }
    val activeIndex = floatingNavigationIndexForTab(selectedTab)
    val layoutDirection = LocalLayoutDirection.current

    Box(modifier = modifier.shadow(elevation = 18.dp, shape = shape, clip = false)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeMaterials.ultraThin(containerColor = MaterialTheme.colorScheme.surface)
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.08f)
                        )
                    ),
                    shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.28f)
                        )
                    ),
                    shape = shape
                )
                .padding(6.dp)
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val slotWidth = maxWidth / 4
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * (activeIndex ?: 0) * floatingNavigationIndicatorDirection(layoutDirection),
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioNoBouncy
                    ),
                    label = "floating-navigation-indicator"
                )
                if (activeIndex != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .height(56.dp)
                            .padding(horizontal = 2.dp, vertical = 1.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.76f),
                                RoundedCornerShape(23.dp)
                            )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingNavigationItem(
                        selected = isFloatingNavigationItemSelected(selectedTab, 0),
                        icon = Icons.Default.Home,
                        label = if (isPersian) "خانه" else "Home",
                        onClick = { if (selectedTab != 0) onNavigate(0) },
                        modifier = Modifier.weight(1f)
                    )
                    FloatingNavigationItem(
                        selected = isFloatingNavigationItemSelected(selectedTab, 10),
                        icon = Icons.Default.AutoAwesome,
                        label = if (isPersian) "هوش مصنوعی" else "AI",
                        onClick = { if (selectedTab != 10) onNavigate(10) },
                        modifier = Modifier.weight(1f)
                    )
                    FloatingNavigationItem(
                        selected = isFloatingNavigationItemSelected(selectedTab, 11),
                        icon = Icons.Default.Favorite,
                        label = if (isPersian) "سلامت" else "Health",
                        onClick = { if (selectedTab != 11) onNavigate(11) },
                        modifier = Modifier.weight(1f)
                    )
                    FloatingNavigationItem(
                        selected = toolsExpanded || isFloatingNavigationItemSelected(selectedTab, 4),
                        icon = if (toolsExpanded) Icons.Default.Close else Icons.Default.MoreHoriz,
                        label = if (isPersian) "ابزارها" else "Tools",
                        onClick = onToggleTools,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun ExpandedToolsMenu(
    hazeState: HazeState,
    isPersian: Boolean,
    visible: Boolean,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(150)) +
            scaleIn(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                initialScale = 0.82f,
                transformOrigin = TransformOrigin(if (layoutDirection == LayoutDirection.Ltr) 1f else 0f, 1f)
            ) + slideInVertically(tween(190)) { it / 5 },
        exit = fadeOut(tween(110)) +
            scaleOut(animationSpec = tween(120), targetScale = 0.94f) +
            slideOutVertically(tween(120)) { it / 7 }
    ) {
        val shape = RoundedCornerShape(25.dp)
        Column(
            modifier = Modifier
                .widthIn(min = 218.dp, max = 270.dp)
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .shadow(20.dp, shape)
                .clip(shape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeMaterials.regular(containerColor = MaterialTheme.colorScheme.surface)
                )
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.64f), shape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                if (isPersian) "دسترسی سریع" else "QUICK ACCESS",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            NavigationMenuItem(Icons.Default.Memory, if (isPersian) "آزمایشگاه حسگرها" else "Sensor lab", onNavigate = { onNavigate(1) })
            NavigationMenuItem(Icons.Default.Tv, if (isPersian) "مشخصات نمایشگر" else "Display", onNavigate = { onNavigate(2) })
            NavigationMenuItem(Icons.Default.BatteryChargingFull, if (isPersian) "باتری و دما" else "Battery & thermal", onNavigate = { onNavigate(3) })
            NavigationMenuItem(Icons.Default.MoreHoriz, if (isPersian) "ابزارهای بیشتر" else "More tools", onNavigate = { onNavigate(4) })
        }
    }
}

@Composable
private fun NavigationMenuItem(
    icon: ImageVector,
    label: String,
    onNavigate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onNavigate)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FloatingNavigationItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "navigation-item-content"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "navigation-item-icon-scale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Tab
                stateDescription = if (selected) "Selected" else "Not selected"
            }
            .heightIn(min = 56.dp)
            .padding(horizontal = 1.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DiagnosticReportScreen(report: DiagnosticReport, history: List<SavedDiagnosticReport>, historyViewModel: ReportHistoryViewModel, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var saveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isSavingReport by rememberSaveable { mutableStateOf(false) }
    val selectedHistoryIds = remember { mutableStateListOf<Long>() }
    var comparison by remember { mutableStateOf<List<DiagnosticValueChange>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(if (fa) "گزارش تشخیصی دستگاه" else "DEVICE DIAGNOSTICS REPORT", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(tr("Complete device report", fa), color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (fa) "PhoneXray تصویربرداری با اشعه ایکس انجام نمی‌دهد؛ Xray نام گزارش اطلاعات تشخیصی دستگاه است."
                    else "PhoneXray does not perform X-ray imaging. Xray refers to the device diagnostics report.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Text(report.deviceLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (fa) "${report.availableCount} از ${report.entries.size} مقدار در دسترس • ${report.coveragePercent}٪ پوشش" else "${report.availableCount} of ${report.entries.size} readings available • ${report.coveragePercent}% coverage",
                    color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    tr("Coverage describes API data availability only. It is not a device quality, safety, or battery-health score.", fa),
                    color = MaterialTheme.colorScheme.outline, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    enabled = !isSavingReport,
                    onClick = {
                        isSavingReport = true
                        saveMessage = null
                        historyViewModel.save(
                            report,
                            onSaved = {
                                isSavingReport = false
                                saveMessage = tr("Report saved to on-device history.", fa)
                            },
                            onError = { error ->
                                isSavingReport = false
                                saveMessage = (if (fa) "ذخیره گزارش ناموفق بود: " else "Could not save report: ") + (error.localizedMessage ?: if (fa) "خطای نامشخص" else "unknown error")
                            }
                        )
                    }
                ) {
                    Text(
                        if (isSavingReport) tr("Saving…", fa) else tr("Save to history", fa),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                saveMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
                TextButton(
                    onClick = {
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    DiagnosticReportPdfExporter(context).export(report)
                                }
                            }
                            result.onSuccess { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, tr("Share PhoneXray report", fa)))
                                exportMessage = tr("PDF report created.", fa)
                            }.onFailure {
                                exportMessage = (if (fa) "ساخت فایل PDF ناموفق بود: " else "Could not create the PDF report: ") + (it.localizedMessage ?: if (fa) "خطای نامشخص" else "unknown error")
                            }
                        }
                    }
                ) {
                    Text(tr("Export and share PDF", fa), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                exportMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
            }
        }
        items(report.entries, key = { it.title }) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr(entry.title, fa), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            localizedStatus(entry.status.name, fa),
                            color = if (entry.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE)
                                MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            fontSize = 12.sp
                        )
                    }
                    Text(localizedReadingValue(entry.title, entry.value ?: tr("No value reported", fa), fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text(tr("Source: ${entry.source}", fa), color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                    Text(tr("Captured: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(entry.capturedAtEpochMs)), fa), color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                    entry.note?.let { Text(tr(it, fa), color = MaterialTheme.colorScheme.tertiary, fontSize = 12.sp) }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr("REPORT HISTORY", fa), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(tr("Saved locally on this device", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(tr("Select two reports to compare their readings.", fa), color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                TextButton(
                    enabled = selectedHistoryIds.size == 2,
                    onClick = {
                        val older = history.firstOrNull { it.id == selectedHistoryIds[0] }
                        val newer = history.firstOrNull { it.id == selectedHistoryIds[1] }
                        if (older != null && newer != null) {
                            val ordered = listOf(older.report, newer.report).sortedBy { it.generatedAtEpochMs }
                            comparison = DiagnosticReportComparison.compare(ordered[0], ordered[1])
                        }
                    }
                ) { Text(tr("Compare selected reports", fa), color = MaterialTheme.colorScheme.primary) }
                if (history.isEmpty()) {
                    Text(tr("No saved reports yet. Use “Save to history” above after a scan.", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
        items(history, key = { "history-${it.id}" }) { saved ->
            val selected = saved.id in selectedHistoryIds
            Card(
                modifier = Modifier.fillMaxWidth()
                    .semantics {
                        role = Role.Button
                        stateDescription = tr(
                            if (selected) "Selected for comparison" else "Not selected for comparison",
                            fa
                        )
                    }
                    .clickable(role = Role.Button) {
                        if (selected) selectedHistoryIds.remove(saved.id)
                        else {
                            if (selectedHistoryIds.size == 2) selectedHistoryIds.removeAt(0)
                            selectedHistoryIds.add(saved.id)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(saved.report.deviceLabel, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(if (fa) { if (selected) "● انتخاب‌شده" else "○ انتخاب" } else { if (selected) "● Selected" else "○ Select" }, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                    }
                    Text(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(saved.report.generatedAtEpochMs)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(if (fa) "${saved.report.availableCount}/${saved.report.entries.size} مقدار در دسترس • ${saved.report.coveragePercent}٪ پوشش" else "${saved.report.availableCount}/${saved.report.entries.size} readings available • ${saved.report.coveragePercent}% coverage", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    TextButton(onClick = { historyViewModel.delete(saved.id); selectedHistoryIds.remove(saved.id) }) {
                        Text(tr("Delete report", fa), color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        item {
            Text(
                tr("This report contains only readings exposed to PhoneXray by Android public APIs. It is generated and shared locally; it is not uploaded automatically.", fa),
                color = MaterialTheme.colorScheme.outline, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }

    comparison?.let { changes ->
        AlertDialog(
            onDismissRequest = { comparison = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Report comparison", fa), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (changes.isEmpty()) {
                        Text(tr("No changed readings were found between these reports.", fa), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(if (fa) "${changes.size} مورد تغییرکرده" else "${changes.size} changed reading(s)", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(changes, key = { it.title }) { change ->
                                Column {
                                    Text(change.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text((if (fa) "گزارش قدیمی‌تر: " else "Older: ") + (change.olderValue ?: localizedStatus(change.olderStatus.name, fa)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    Text((if (fa) "گزارش جدیدتر: " else "Newer: ") + (change.newerValue ?: localizedStatus(change.newerStatus.name, fa)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { comparison = null }) { Text(tr("Close", fa), color = MaterialTheme.colorScheme.primary) } }
        )
    }

}


internal data class MoreToolEntry(val title: String, val description: String, val destination: Int)

internal fun moreToolsEntries(isPersian: Boolean): List<MoreToolEntry> = if (isPersian) {
    listOf(
        MoreToolEntry("گزارش تشخیصی Xray", "مشاهده، ذخیره و مقایسهٔ گزارش کامل دستگاه", 5),
        MoreToolEntry("جزئیات دستگاه", "اطلاعات سیستم، سخت‌افزار و سنجش‌های پیشرفته در یک بخش", 6),
        MoreToolEntry("تنظیمات و حریم خصوصی", "زبان، ظاهر، اعلان‌ها، ویجت‌ها و کنترل داده‌ها", 8)
    )
} else {
    listOf(
        MoreToolEntry("Xray diagnostic report", "View, save and compare the complete device report", 5),
        MoreToolEntry("Device details", "System, hardware and advanced measurements in one place", 6),
        MoreToolEntry("Settings & privacy", "Language, appearance, notifications, widgets and data controls", 8)
    )
}

@Composable
private fun MoreToolsScreen(isPersian: Boolean, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val tools = moreToolsEntries(isPersian)
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp)).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(if (isPersian) "مرکز ابزارها" else "TOOL CENTER", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(if (isPersian) "ابزارهای ضروری PhoneXray" else "PhoneXray essentials", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (isPersian) "ابزارهای مرتبط کنار هم قرار گرفته‌اند تا سریع‌تر به نتیجه برسی." else "Related tools are grouped together so you can get useful results faster.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        items(tools, key = { it.destination }) { tool ->
            val icon = when (tool.destination) {
                5 -> Icons.Default.Description
                6 -> Icons.Default.Memory
                else -> Icons.Default.Settings
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(19.dp))
                    .clickable(role = Role.Button) { onSelect(tool.destination) }
                    .padding(horizontal = 15.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tool.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(tool.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 16.sp)
                }
                Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun DeviceDetailsHub(
    system: SystemSnapshot?,
    hardware: HardwareSnapshot?,
    advanced: AdvancedDiagnosticsSnapshot?,
    benchmark: AdvancedMetric?,
    isPersian: Boolean,
    onRunBenchmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableStateOf(0) }
    val sections = if (isPersian) listOf("سیستم", "سخت‌افزار", "آزمایش‌ها") else listOf("System", "Hardware", "Tests")
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sections.forEachIndexed { index, label ->
                val selected = selectedSection == index
                Box(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f))
                        .clickable(role = Role.Tab) { selectedSection = index }
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        when (selectedSection) {
            0 -> system?.let { SystemIntelligenceScreen(it, isPersian, Modifier.weight(1f)) }
                ?: LoadingPanel(if (isPersian) "در حال دریافت اطلاعات سیستم…" else "Loading system details…", Modifier.weight(1f))
            1 -> hardware?.let { HardwareDiagnosticsScreen(it, isPersian, Modifier.weight(1f)) }
                ?: LoadingPanel(if (isPersian) "در حال دریافت اطلاعات سخت‌افزار…" else "Loading hardware details…", Modifier.weight(1f))
            else -> advanced?.let {
                AdvancedDiagnosticsScreen(it, benchmark, isPersian, onRunBenchmark, Modifier.weight(1f))
            } ?: LoadingPanel(if (isPersian) "در حال آماده‌سازی آزمایش‌ها…" else "Preparing diagnostics…", Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdvancedDiagnosticsScreen(
    snapshot: AdvancedDiagnosticsSnapshot,
    benchmark: AdvancedMetric?,
    isPersian: Boolean,
    onRunBenchmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = listOf(
        (if (isPersian) "پردازنده (CPU)" else "CPU") to snapshot.cpu,
        (if (isPersian) "پردازنده گرافیکی (GPU)" else "GPU") to snapshot.gpu,
        (if (isPersian) "باتری" else "Battery") to snapshot.battery,
        (if (isPersian) "نمایشگر" else "Display") to snapshot.display,
        (if (isPersian) "دوربین‌ها" else "Cameras") to snapshot.cameras,
        (if (isPersian) "شبکه" else "Network") to snapshot.network,
        (if (isPersian) "حافظه ذخیره‌سازی" else "Storage") to snapshot.storage
    )
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            DiagnosticScreenHeader(
                eyebrow = if (isPersian) "آزمایشگاه سخت‌افزار" else "ADVANCED HARDWARE LAB",
                title = if (isPersian) "اندازه‌گیری‌های عمیق دستگاه" else "Deep device measurements",
                description = if (isPersian) "مقادیر از رابط‌های سیستم خوانده می‌شوند؛ داده‌های محدود یا پشتیبانی‌نشده حدس زده نمی‌شوند." else "Measurements come from system interfaces. Restricted or unsupported values are never guessed."
            )
        }
        items(sections, key = { it.first }) { (title, metrics) ->
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                metrics.forEach { metric ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(metric.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(metric.reading.value ?: if (isPersian) "در دسترس نیست" else "Unavailable",
                            color = if (metric.reading.value == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp)
                        Text("${if (isPersian) "وضعیت" else "Status"}: ${localizedStatus(metric.reading.status.name, isPersian)}  •  ${metric.reading.source}",
                            color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
                        metric.reading.note?.let { Text(it, color = MaterialTheme.colorScheme.outline, fontSize = 11.sp) }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isPersian) "آزمون سرعت حافظه" else "Storage speed test", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(if (isPersian) "یک فایل موقت ۴ مگابایتی در حافظه خصوصی برنامه نوشته و خوانده می‌شود و سپس حذف می‌شود." else "A temporary 4 MB file is written and read in app-private storage, then deleted.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                TextButton(onClick = onRunBenchmark) { Text(if (isPersian) "اجرای آزمون خواندن و نوشتن" else "Run read/write benchmark") }
                benchmark?.let { Text(it.reading.value ?: it.reading.note.orEmpty(), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun HardwareDiagnosticsScreen(snapshot: HardwareSnapshot, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    val readings = listOf(
        "System-on-chip model" to snapshot.socModel,
        "Board" to snapshot.board,
        "Hardware platform" to snapshot.hardware,
        "Device codename" to snapshot.device,
        "Product identifier" to snapshot.product,
        "Supported ABIs" to snapshot.supportedAbis,
        "App process architecture" to snapshot.processArchitecture,
        "OpenGL ES version" to snapshot.glEsVersion,
        "Reported system feature count" to snapshot.featureCount
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DiagnosticScreenHeader(
                eyebrow = tr("HARDWARE EXPLORER", fa),
                title = tr("Inside your device", fa),
                description = tr("Hardware identifiers and capabilities reported by Android. No root access or extra permissions required.", fa)
            )
        }
        items(readings, key = { it.first }) { (title, reading) ->
            HardwareReadingCard(tr(title, fa), fa, reading.value?.toString(), reading.status.name, reading.source, reading.note)
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr("ANDROID SYSTEM FEATURES", fa), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                val features = snapshot.systemFeatures.value
                if (features.isNullOrEmpty()) {
                    Text(
                        snapshot.systemFeatures.note?.let { tr(it, fa) } ?: tr("No feature list was reported.", fa),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                    )
                } else {
                    features.forEach { feature ->
                        Text("• $feature", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }
                Text(
                    tr("These are Android package-manager feature declarations, not a complete physical inventory. GPU model and exact chipset details may not be exposed.", fa),
                    color = MaterialTheme.colorScheme.outline, fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun HardwareReadingCard(
    title: String,
    isPersian: Boolean,
    value: String?,
    status: String,
    source: String,
    note: String?
) {
    DiagnosticValueCard(
        title = tr(title, isPersian),
        value = value ?: tr("Not exposed by Android", isPersian),
        statusLabel = localizedStatus(status, isPersian),
        isAvailable = status == "AVAILABLE",
        source = tr(source, isPersian),
        note = note?.let { tr(it, isPersian) }
    )
}

@Composable
private fun SystemIntelligenceScreen(snapshot: SystemSnapshot, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    val readings = listOf(
        "Device codename" to snapshot.deviceCodename,
        "Product" to snapshot.product,
        "Hardware platform" to snapshot.hardwarePlatform,
        "Bootloader" to snapshot.bootloader,
        "Build fingerprint" to snapshot.buildFingerprint,
        "Build type" to snapshot.buildType,
        "Build tags" to snapshot.buildTags,
        "Incremental build" to snapshot.incrementalBuild,
        "Android security patch" to snapshot.securityPatch,
        "Kernel version" to snapshot.kernelVersion,
        "Supported ABIs" to snapshot.supportedAbis,
        "Process architecture" to snapshot.processArchitecture,
        "System uptime" to snapshot.uptime
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DiagnosticScreenHeader(
                eyebrow = tr("SYSTEM INTELLIGENCE", fa),
                title = tr("Android build & platform", fa),
                description = tr("Read-only system properties exposed by Android. Values are not inferred or modified.", fa)
            )
        }
        items(readings, key = { it.first }) { (title, reading) ->
            SystemReadingCard(tr(title, fa), reading, fa)
        }
        item {
            Text(
                tr("Build fingerprint and bootloader strings are shown as reported by Android. They do not prove that a device is secure, rooted, genuine, or free from modification.", fa),
                color = MaterialTheme.colorScheme.outline, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SystemReadingCard(title: String, reading: DiagnosticReading<String>, isPersian: Boolean) {
    DiagnosticValueCard(
        title = title,
        value = reading.value ?: tr("Not reported", isPersian),
        statusLabel = localizedStatus(reading.status.name, isPersian),
        isAvailable = reading.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE,
        source = tr(reading.source, isPersian),
        note = reading.note?.let { tr(it, isPersian) }
    )
}

@Composable
private fun LoadingPanel(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(38.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp
        )
        Spacer(Modifier.height(18.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(0.58f).height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun BatteryDiagnosticsScreen(snapshot: BatterySnapshot, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    val readings = listOf(
        "Charge level" to snapshot.level,
        "Battery status" to snapshot.status,
        "Battery health" to snapshot.health,
        "Power source" to snapshot.chargingSource,
        "Voltage" to snapshot.voltage,
        "Battery temperature" to snapshot.temperature,
        "Instantaneous current" to snapshot.current,
        "Charge counter" to snapshot.chargeCounter,
        "Thermal status" to snapshot.thermalStatus,
        "Power saving mode" to snapshot.powerSaveMode
    )
    val level = snapshot.level.value?.toString() ?: "—"
    val animatedLevel by animateFloatAsState(
        targetValue = ((snapshot.level.value?.removeSuffix("%")?.toIntOrNull() ?: 0).coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 650),
        label = "batteryLevelProgress"
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (fa) "آزمایشگاه انرژی" else "POWER & THERMAL LAB", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(if (fa) "وضعیت باتری" else "Battery overview", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (fa) "سطح شارژ گزارش‌شده" else "REPORTED CHARGE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(level, color = MaterialTheme.colorScheme.primary, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (fa) "وضعیت" else "STATUS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(snapshot.status.value?.let { tr(it, fa) } ?: localizedStatus(snapshot.status.status.name, fa), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LinearProgressIndicator(
                    progress = animatedLevel,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Text(tr("Measurements exposed by Android system APIs. No battery health estimate is fabricated.", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        item {
            Text(if (fa) "اندازه‌گیری‌ها" else "MEASUREMENTS", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        items(readings, key = { it.first }) { (title, reading) ->
            DisplayReadingCard(tr(title, fa), reading, fa)
        }
        item {
            Text(tr("Battery health is Android's reported health state, not a measured remaining-capacity or lifespan estimate. Current and charge-counter availability varies by device.", fa), color = MaterialTheme.colorScheme.outline, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun DisplayDiagnosticsScreen(snapshot: DisplaySnapshot, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    val readings = listOf(
        "Physical display mode" to snapshot.resolution,
        "Current refresh rate" to snapshot.refreshRate,
        "Supported refresh rates" to snapshot.supportedRefreshRates,
        "Logical density" to snapshot.density,
        "Density scale" to snapshot.densityScale,
        "Font scale" to snapshot.fontScale
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (fa) "آزمایشگاه نمایشگر" else "DISPLAY LAB", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(if (fa) "مشخصات صفحه‌نمایش" else "Screen overview", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(snapshot.resolution.value ?: localizedStatus(snapshot.resolution.status.name, fa), color = MaterialTheme.colorScheme.primary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (fa) "نرخ نوسازی فعلی" else "CURRENT REFRESH", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(snapshot.refreshRate.value ?: "—", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (fa) "مقیاس تراکم" else "DENSITY SCALE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(snapshot.densityScale.value ?: "—", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(tr("Read from the active Android display and app resource configuration.", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        item { Text(if (fa) "جزئیات فنی" else "TECHNICAL DETAILS", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
        items(readings, key = { it.first }) { (title, reading) ->
            DisplayReadingCard(tr(title, fa), reading, fa)
        }
        item {
            Text(tr("Refresh rates are reported by Android. The active rate can change dynamically due to system policy, power mode, and display content.", fa), color = MaterialTheme.colorScheme.outline, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun DisplayReadingCard(title: String, reading: DiagnosticReading<String>, isPersian: Boolean) {
    DiagnosticValueCard(
        title = tr(title, isPersian),
        value = reading.value ?: localizedStatus(reading.status.name, isPersian),
        statusLabel = localizedStatus(reading.status.name, isPersian),
        isAvailable = reading.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE,
        source = tr(reading.source, isPersian),
        note = reading.note?.let { tr(it, isPersian) }
    )
}

@Composable
private fun Dashboard(snapshot: DeviceSnapshot, isPersian: Boolean, onOpenAi: () -> Unit, aiStatus: AiServiceStatus, modifier: Modifier = Modifier) {
    val fa = isPersian
    val cards = listOf(
        "Processor cores" to snapshot.processorCores,
        "Total memory" to snapshot.totalMemoryBytes,
        "Available memory" to snapshot.availableMemoryBytes,
        "Total storage" to snapshot.storageTotalBytes,
        "Free storage" to snapshot.storageFreeBytes,
        "Battery" to snapshot.batteryPercent,
        "Battery temperature" to snapshot.batteryTemperatureCelsius,
        "Sensors" to snapshot.sensorCount,
        "Thermal status" to snapshot.thermalStatus
    )
    val deviceName = listOfNotNull(snapshot.manufacturer.value, snapshot.model.value).joinToString(" ").ifBlank { tr("Unknown device", fa) }
    val batteryValue = snapshot.batteryPercent.value?.let { "$it%" } ?: "—"
    val batteryProgress by animateFloatAsState(
        targetValue = (snapshot.batteryPercent.value ?: 0).coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 650),
        label = "dashboardBatteryProgress"
    )
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface)), RoundedCornerShape(28.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        Text(if (fa) "وضعیت دستگاه" else "DEVICE STATUS", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    }
                    Text(if (fa) "تشخیص محلی" else "ON-DEVICE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                Text(deviceName, color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
                Text((if (fa) "اندروید " else "Android ") + (snapshot.androidVersion.value ?: tr("Unavailable", fa)) + "  •  API " + (snapshot.apiLevel.value?.toString() ?: "—"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (fa) "شارژ باتری" else "BATTERY LEVEL", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold)
                        Text(batteryValue, color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (fa) "حسگرهای شناسایی‌شده" else "SENSORS DETECTED", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(snapshot.sensorCount.value?.toString() ?: "—", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                LinearProgressIndicator(
                    progress = batteryProgress,
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenAi),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), RoundedCornerShape(15.dp)).padding(12.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (fa) "دستیار هوشمند PhoneXray" else "PhoneXray AI Assistant", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(if (fa) "تحلیل گوشی و پاسخ به پرسش‌ها" else "Understand your device and ask questions", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(
                            when (aiStatus) {
                                AiServiceStatus.CHECKING -> if (fa) "در حال بررسی اتصال…" else "Checking connection…"
                                AiServiceStatus.OFFLINE -> if (fa) "اینترنت قطع است" else "Internet unavailable"
                                AiServiceStatus.SERVICE_UNAVAILABLE -> if (fa) "سرویس فعلاً در دسترس نیست" else "Service unavailable"
                                AiServiceStatus.READY -> if (fa) "سرویس متصل است" else "Service reachable"
                                AiServiceStatus.SENDING -> if (fa) "در حال پاسخ‌گویی…" else "Generating…"
                                AiServiceStatus.ERROR -> if (fa) "خطای موقت" else "Temporary error"
                            },
                            color = if (aiStatus == AiServiceStatus.READY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
        item {
            Text(
                if (fa) "PhoneXray تصویربرداری با اشعه ایکس انجام نمی‌دهد؛ Xray فقط نام گزارش تشخیصی اطلاعات دستگاه است."
                else "PhoneXray does not perform X-ray imaging; Xray is only the name of its device diagnostics report.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (fa) "نمای کلی سخت‌افزار" else "HARDWARE OVERVIEW", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(if (fa) "شاخص‌های زنده" else "Live metrics", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Text(if (fa) "${cards.size} شاخص" else "${cards.size} metrics", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
        items(cards.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (title, reading) ->
                    DashboardMetricCard(title = tr(title, fa), reading = reading, isPersian = fa, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(16.dp)).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Values come from Android public APIs. Restricted or unavailable data is never guessed.", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(title: String, reading: DiagnosticReading<*>, isPersian: Boolean, modifier: Modifier = Modifier) {
    val available = reading.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE
    val displayValue = when (val value = reading.value) {
        is Long -> formatBytes(value)
        is Float -> String.format(Locale.US, "%.1f °C", value)
        is Int -> if (title == "Battery" || title == "باتری") "$value%" else value.toString()
        null -> localizedStatus(reading.status.name, isPersian)
        else -> value.toString()
    }
    Column(
        modifier = modifier.heightIn(min = 132.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(21.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Box(Modifier.size(7.dp).background(if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary, CircleShape))
        }
        Text(displayValue, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
        Text(if (available) (if (isPersian) "در دسترس" else "AVAILABLE") else localizedStatus(reading.status.name, isPersian), color = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(tr(reading.source, isPersian), color = MaterialTheme.colorScheme.outline, fontSize = 9.sp, maxLines = 2)
    }
}

@Composable
private fun SensorLab(sensors: List<SensorInfo>, isPersian: Boolean, modifier: Modifier = Modifier) {
    val fa = isPersian
    var query by rememberSaveable { mutableStateOf("") }
    var selectedSensor by remember { mutableStateOf<SensorInfo?>(null) }
    val filtered = remember(sensors, query) {
        sensors.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.vendor.contains(query, ignoreCase = true) ||
                it.typeLabel.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DiagnosticScreenHeader(
                eyebrow = tr("SENSOR LAB", fa),
                title = sensors.size.toString() + (if (fa) " حسگر شناسایی شد" else " sensors detected"),
                description = tr("Hardware sensors exposed by Android on this device.", fa)
            )
        }
        item {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp)
                    .semantics { contentDescription = if (fa) "جست‌وجوی حسگرها یا سازندگان" else "Search sensors or vendors" },
                textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text(tr("Search sensors or vendors…", fa), color = MaterialTheme.colorScheme.outline, fontSize = 14.sp)
                    inner()
                }
            )
        }
        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        tr(if (sensors.isEmpty()) "No sensors were reported by Android." else "No matching sensors.", fa),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (query.isNotBlank()) {
                        TextButton(onClick = { query = "" }) {
                            Text(tr("Clear search", fa))
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.type.toString() + "-" + it.name + "-" + it.vendor }) { sensor ->
                SensorInfoCard(sensor, fa) { selectedSensor = sensor }
            }
        }
        item {
            Text(
                tr("Tap a sensor to start a live sample. Sampling stops automatically when the detail view closes.", fa),
                color = MaterialTheme.colorScheme.outline, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
    selectedSensor?.let { sensor ->
        SensorLiveDialog(sensor = sensor, isPersian = fa, onDismiss = { selectedSensor = null })
    }
}

@Composable
private fun SensorInfoCard(sensor: SensorInfo, isPersian: Boolean, onClick: () -> Unit) {
    val fa = isPersian
    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tr(sensor.typeLabel, fa).uppercase(Locale.US), color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Text(if (fa) "مشاهده زنده ←" else "LIVE DETAILS →", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Text(if (sensor.name == sensor.typeLabel) tr(sensor.name, fa) else sensor.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(tr(sensor.vendor, fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SensorMetric("Range", formatSensorNumber(sensor.maximumRange), fa)
                SensorMetric("Resolution", formatSensorNumber(sensor.resolution), fa)
                SensorMetric("Power", formatSensorNumber(sensor.powerMilliAmps) + " mA", fa)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SensorMetric("Version", sensor.version.toString(), fa)
                SensorMetric("Mode", tr(sensor.reportingMode, fa), fa)
                SensorMetric("Min delay", if (sensor.minimumDelayMicroseconds > 0) sensor.minimumDelayMicroseconds.toString() + " µs" else tr("Event", fa), fa)
            }
            Text(tr(if (sensor.isWakeUpSensor) "Wake-up sensor" else "Non-wake-up sensor", fa), color = MaterialTheme.colorScheme.outline, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SensorLiveDialog(sensor: SensorInfo, isPersian: Boolean, onDismiss: () -> Unit) {
    val fa = isPersian
    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(android.content.Context.SENSOR_SERVICE) as SensorManager
    }
    val hardwareSensor = remember(sensor, sensorManager) {
        sensorManager.getSensorList(sensor.type).firstOrNull {
            it.name == sensor.name && it.vendor == sensor.vendor
        }
    }
    var sample by remember(sensor) { mutableStateOf(emptyList<Float>()) }
    var hasSample by remember(sensor) { mutableStateOf(false) }
    var accuracy by remember(sensor) { mutableStateOf<Int?>(null) }
    var accessRestricted by remember(sensor) { mutableStateOf(false) }

    val listener = remember(sensor) {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                sample = event.values.map { it }
                hasSample = true
            }

            override fun onAccuracyChanged(changedSensor: Sensor, newAccuracy: Int) {
                if (changedSensor.type == sensor.type) accuracy = newAccuracy
            }
        }
    }

    DisposableEffect(hardwareSensor, listener) {
        val registered = try {
            hardwareSensor?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            } ?: false
        } catch (_: SecurityException) {
            accessRestricted = true
            false
        }
        onDispose {
            if (registered) sensorManager.unregisterListener(listener)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(tr(sensor.typeLabel, fa), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                Text(if (sensor.name == sensor.typeLabel) tr(sensor.name, fa) else sensor.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("LIVE SENSOR SAMPLE", fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (hasSample) SensorValueFormatter.format(sample) else tr("Waiting for sensor events…", fa),
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    (if (fa) "مقادیر خام با واحدهای تعریف‌شده در اندروید. دقت: " else "Raw values in Android-defined sensor units. Accuracy: ") +
                        (accuracy?.toString() ?: if (fa) "گزارش نشده" else "not reported"),
                    color = MaterialTheme.colorScheme.outline, fontSize = 12.sp
                )
                if (hardwareSensor == null) {
                    Text(tr("This sensor is no longer available.", fa), color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                }
                if (accessRestricted) {
                    Text(tr("Android restricts access to this sensor without an additional permission. No permission was requested.", fa), color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close", fa), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
private fun SensorMetric(label: String, value: String, isPersian: Boolean) {
    val fa = isPersian
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(tr(label, fa), color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun formatSensorNumber(value: Float): String =
    if (!value.isFinite()) "—" else String.format(Locale.US, "%.3f", value)

@Composable
private fun <T> ReadingCard(title: String, reading: DiagnosticReading<T>, isPersian: Boolean) {
    val fa = isPersian
    val displayValue = when (val value = reading.value) {
        is Long -> formatBytes(value)
        is Float -> String.format(Locale.US, "%.1f °C", value)
        is Int -> if (title == "Battery") "$value%" else value.toString()
        null -> localizedStatus(reading.status.name, fa)
        else -> value.toString()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tr(title, fa), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text(localizedReadingValue(title, displayValue, fa), color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(tr(reading.source, fa), color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                reading.note?.let {
                    Text(tr(it, fa), color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                }
            }
            Text(
                if (reading.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE) "●" else "○",
                color = if (reading.status == com.sepehrirl.phonexray.domain.ReadingStatus.AVAILABLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                fontSize = 18.sp
            )
        }
    }
}


private fun localizedReadingValue(title: String, value: String, isPersian: Boolean): String {
    if (!isPersian) return value
    if (title == "System uptime") {
        val duration = Regex("""(?:(\d+)d\s+)?(\d+)h\s+(\d+)m\s+(\d+)s""").matchEntire(value)
        if (duration != null) {
            val (days, hours, minutes, seconds) = duration.destructured
            return listOf(
                days.toIntOrNull()?.takeIf { it > 0 }?.let { "$it روز" },
                hours.toIntOrNull()?.takeIf { it > 0 }?.let { "$it ساعت" },
                minutes.toIntOrNull()?.takeIf { it > 0 }?.let { "$it دقیقه" },
                seconds.toIntOrNull()?.let { "$it ثانیه" }
            ).filterNotNull().joinToString(" و ")
        }
    }
    if (title == "Thermal status") {
        return when (value) {
            "None" -> "عادی"
            "Light" -> "کم"
            "Moderate" -> "متوسط"
            "Severe" -> "شدید"
            "Critical" -> "بحرانی"
            "Emergency" -> "اضطراری"
            "Shutdown" -> "خاموشی"
            else -> tr(value, true)
        }
    }
    return tr(value, true)
}

private fun tr(text: String, isPersian: Boolean): String {
    if (!isPersian) return text
    val translations = listOf(
        "Scanning device…" to "در حال بررسی دستگاه…",
        "No sensors were reported by Android." to "اندروید هیچ حسگری گزارش نکرد.",
        "No matching sensors." to "حسگری با این عبارت پیدا نشد.",
        "Event" to "رویداد",
        "No value reported" to "مقداری گزارش نشده است",
        "Reading battery and thermal status…" to "در حال خواندن وضعیت باتری و دما…",
        "More" to "بیشتر",
        "Overview" to "نمای کلی",
        "Sensor Lab" to "آزمایشگر حسگر",
        "Display" to "نمایشگر",
        "Battery" to "باتری",
        "MORE TOOLS" to "ابزارهای بیشتر",
        "Explore PhoneXray" to "بخش‌های تخصصی PhoneXray",
        "Charging" to "در حال شارژ",
        "Discharging" to "در حال تخلیه شارژ",
        "Not charging" to "در حال شارژ نیست",
        "Full" to "کاملاً شارژ",
        "Good" to "خوب",
        "Overheat" to "بیش‌ازحد داغ",
        "Dead" to "ازکارافتاده",
        "Over voltage" to "ولتاژ بیش‌ازحد",
        "Unspecified failure" to "خطای نامشخص",
        "Cold" to "سرد",
        "AC" to "برق شهری",
        "Wireless" to "بی‌سیم",
        "Not connected / unknown" to "متصل نیست / نامشخص",
        "Enabled" to "فعال",
        "Disabled" to "غیرفعال",
        "No sample yet" to "هنوز نمونه‌ای دریافت نشده است",
        "Default display is unavailable." to "نمایشگر پیش‌فرض در دسترس نیست.",
        "Refresh rate is unavailable." to "نرخ نوسازی در دسترس نیست.",
        "Display modes are unavailable." to "حالت‌های نمایشگر در دسترس نیستند.",
        "Display density is unavailable." to "تراکم نمایشگر در دسترس نیست.",
        "Display density scale is unavailable." to "مقیاس تراکم نمایشگر در دسترس نیست.",
        "Font scale is unavailable." to "مقیاس قلم در دسترس نیست.",
        "Android did not report this measurement." to "اندروید این مقدار را گزارش نکرده است.",
        "Android did not report a recognized battery status." to "اندروید وضعیت شناخته‌شده‌ای برای باتری گزارش نکرده است.",
        "Android did not report a recognized battery health state." to "اندروید وضعیت شناخته‌شده‌ای برای سلامت باتری گزارش نکرده است.",
        "Android did not report a recognized charging source." to "اندروید منبع شناخته‌شده‌ای برای شارژ گزارش نکرده است.",
        "Battery broadcast was unavailable." to "گزارش سیستمی باتری در دسترس نبود.",
        "Battery current was unavailable." to "اطلاعات جریان باتری در دسترس نبود.",
        "Charge counter was unavailable." to "شمارنده شارژ در دسترس نبود.",
        "Requires Android 10 or later." to "به اندروید ۱۰ یا بالاتر نیاز دارد.",
        "Thermal status was not exposed." to "وضعیت حرارتی توسط سیستم ارائه نشد.",
        "Android returned an unrecognized thermal status." to "اندروید وضعیت حرارتی ناشناخته‌ای برگرداند.",
        "Android did not report a valid display measurement." to "اندروید اندازه‌گیری معتبر نمایشگر را گزارش نکرد.",
        "Battery percentage was not reported." to "درصد باتری گزارش نشد.",
        "Battery level was not reported." to "سطح باتری گزارش نشد.",
        "Battery temperature was not reported." to "دمای باتری گزارش نشد.",
        "Thermal status is not exposed on this Android version or device." to "وضعیت حرارتی در این نسخه اندروید یا این دستگاه ارائه نمی‌شود.",
        "Unknown device" to "دستگاه ناشناخته",
        "Unknown vendor" to "سازنده نامشخص",
        "Know your phone. Down to its core." to "گوشی‌ات را تا عمیق‌ترین جزئیات بشناس.",
        "Refresh diagnostics" to "به‌روزرسانی اطلاعات تشخیصی",
        "Reading battery and thermal status…" to "در حال خواندن وضعیت باتری و دما…",
        "Source: " to "منبع: ",
        "Captured: " to "زمان ثبت: ",
        "Saving…" to "در حال ذخیره‌سازی…",
        "Could not save report: " to "ذخیره گزارش انجام نشد: ",
        "Could not create the PDF report: " to "ساخت فایل PDF گزارش انجام نشد: ",
        "unknown error" to "خطای نامشخص",
        "Report saved to on-device history." to "گزارش در تاریخچه همین دستگاه ذخیره شد.",
        "PDF report created." to "فایل PDF گزارش ساخته شد.",
        "Share PhoneXray report" to "اشتراک‌گذاری گزارش PhoneXray",
        "No saved reports yet. Use “Save to history” above after a scan." to "هنوز گزارشی ذخیره نشده است. پس از بررسی دستگاه، گزینه «ذخیره در تاریخچه» را انتخاب کنید.",
        "This report contains only readings exposed to PhoneXray by Android public APIs. It is generated and shared locally; it is not uploaded automatically." to "این گزارش فقط شامل داده‌هایی است که اندروید از طریق APIهای عمومی در اختیار PhoneXray می‌گذارد. گزارش به‌صورت محلی ساخته می‌شود و بدون انتخاب شما جایی بارگذاری نمی‌شود.",
        "Continuous" to "پیوسته",
        "On change" to "هنگام تغییر",
        "One shot" to "تک‌مرحله‌ای",
        "Special trigger" to "محرک ویژه",
        "Unknown" to "نامشخص",
        "Unknown vendor" to "سازنده نامشخص",
        "Accelerometer" to "شتاب‌سنج",
        "Magnetic field" to "میدان مغناطیسی",
        "Orientation (legacy)" to "جهت‌گیری (قدیمی)",
        "Gyroscope" to "ژیروسکوپ",
        "Light" to "نور",
        "Pressure" to "فشار",
        "Proximity" to "مجاورت",
        "Gravity" to "گرانش",
        "Linear acceleration" to "شتاب خطی",
        "Rotation vector" to "بردار چرخش",
        "Relative humidity" to "رطوبت نسبی",
        "Ambient temperature" to "دمای محیط",
        "Magnetic field (uncalibrated)" to "میدان مغناطیسی (کالیبره‌نشده)",
        "Game rotation vector" to "بردار چرخش بازی",
        "Gyroscope (uncalibrated)" to "ژیروسکوپ (کالیبره‌نشده)",
        "Significant motion" to "حرکت قابل‌توجه",
        "Step detector" to "تشخیص گام",
        "Step counter" to "شمارنده گام",
        "Geomagnetic rotation vector" to "بردار چرخش ژئومغناطیسی",
        "Heart rate" to "ضربان قلب",
        "Motion detect" to "تشخیص حرکت",
        "Heart beat" to "ضربان قلب",
        "Dynamic sensor metadata" to "فراداده حسگر پویا",
        "Additional information" to "اطلاعات تکمیلی",
        "APP SETTINGS" to "تنظیمات برنامه",
        "Make PhoneXray yours" to "PhoneXray را مطابق سلیقه‌ات تنظیم کن",
        "Your preferences are saved on this device." to "تنظیمات شما روی همین دستگاه ذخیره می‌شوند.",
        "APP LANGUAGE" to "زبان برنامه",
        "APPEARANCE" to "ظاهر برنامه",
        "PRIVACY & DATA" to "حریم خصوصی و داده‌ها",
        "ABOUT" to "درباره برنامه",
        "Persian" to "فارسی",
        "English" to "انگلیسی",
        "Dark" to "تیره",
        "Light" to "روشن",
        "Follow system" to "مطابق تم دستگاه",
        "Read full privacy policy" to "مطالعه سیاست کامل حریم خصوصی",
        "Clear temporary report files" to "پاک‌کردن فایل‌های موقت گزارش",
        "Temporary report files cleared." to "فایل‌های موقت گزارش پاک شدند.",
        "No temporary report files were found." to "فایل موقتی برای پاک‌کردن پیدا نشد.",
        "Privacy policy" to "سیاست حریم خصوصی",
        "Close" to "بستن",
        "Selected for comparison" to "برای مقایسه انتخاب شده",
        "Not selected for comparison" to "برای مقایسه انتخاب نشده",
        "Older: " to "گزارش قدیمی‌تر: ",
        "Newer: " to "گزارش جدیدتر: ",
        "Reading display specifications…" to "در حال خواندن مشخصات نمایشگر…",
        "Preparing Xray report…" to "در حال آماده‌سازی گزارش تشخیصی…",
        "Inspecting Android build information…" to "در حال بررسی اطلاعات ساخت اندروید…",
        "Inspecting hardware capabilities…" to "در حال بررسی قابلیت‌های سخت‌افزاری…",
        "No changed readings were found between these reports." to "بین این دو گزارش تغییری در مقادیر پیدا نشد.",
        "No feature list was reported." to "فهرستی از قابلیت‌ها گزارش نشده است.",
        "LOCAL DIAGNOSTICS" to "بررسی محلی دستگاه",
        "Unavailable" to "ناموجود",
        "Private, on-device readings. No root access required." to "اطلاعات خصوصی و محلی دستگاه؛ بدون نیاز به دسترسی روت.",
        "Search sensors or vendors…" to "جست‌وجوی حسگر یا سازنده…",
        "Clear search" to "پاک‌کردن جست‌وجو",
        "XRAY REPORT" to "گزارش تشخیصی",
        "Complete device report" to "گزارش کامل دستگاه",
        "Save to history" to "ذخیره در تاریخچه",
        "Saving…" to "در حال ذخیره…",
        "Export and share PDF" to "خروجی و اشتراک‌گذاری PDF",
        "REPORT HISTORY" to "تاریخچه گزارش‌ها",
        "Saved locally on this device" to "ذخیره‌شده روی همین دستگاه",
        "Select two reports to compare their readings." to "برای مقایسه اطلاعات، دو گزارش را انتخاب کنید.",
        "Compare selected reports" to "مقایسه گزارش‌های انتخاب‌شده",
        "Delete report" to "حذف گزارش",
        "Report comparison" to "مقایسه گزارش‌ها",
        "Close" to "بستن",
        "HARDWARE EXPLORER" to "کاوشگر سخت‌افزار",
        "Inside your device" to "درون دستگاه شما",
        "ANDROID SYSTEM FEATURES" to "قابلیت‌های اعلام‌شده اندروید",
        "Not exposed by Android" to "توسط اندروید ارائه نشده است",
        "SYSTEM INTELLIGENCE" to "هوشمندی سیستم",
        "Android build & platform" to "اطلاعات ساخت و پلتفرم اندروید",
        "Not reported" to "گزارش نشده",
        "BATTERY & THERMAL LAB" to "آزمایشگاه باتری و دما",
        "Power diagnostics" to "بررسی وضعیت انرژی",
        "DISPLAY DIAGNOSTICS" to "بررسی نمایشگر",
        "Screen specifications" to "مشخصات صفحه‌نمایش",
        "DEVICE OVERVIEW" to "نمای کلی دستگاه",
        "Unknown device" to "دستگاه ناشناخته",
        "Live diagnostics" to "اطلاعات زنده دستگاه",
        "SENSOR LAB" to "آزمایشگاه حسگرها",
        "Range" to "بازه",
        "Resolution" to "تفکیک‌پذیری",
        "Power" to "مصرف",
        "Version" to "نسخه",
        "Mode" to "حالت",
        "Min delay" to "حداقل تأخیر",
        "Event" to "رویدادمحور",
        "Wake-up sensor" to "حسگر بیدارکننده",
        "Non-wake-up sensor" to "حسگر غیربیدارکننده",
        "LIVE SENSOR SAMPLE" to "نمونه زنده حسگر",
        "Waiting for sensor events…" to "در انتظار داده‌های حسگر…",
        "This sensor is no longer available." to "این حسگر دیگر در دسترس نیست.",
        "Processor cores" to "تعداد هسته‌های پردازنده",
        "Total memory" to "حافظه کل",
        "Available memory" to "حافظه در دسترس",
        "Total storage" to "فضای ذخیره‌سازی کل",
        "Free storage" to "فضای ذخیره‌سازی آزاد",
        "Battery" to "باتری",
        "Battery temperature" to "دمای باتری",
        "Sensors" to "حسگرها",
        "Thermal status" to "وضعیت حرارتی",
        "Charge level" to "سطح شارژ",
        "Battery status" to "وضعیت باتری",
        "Battery health" to "سلامت گزارش‌شده باتری",
        "Power source" to "منبع تغذیه",
        "Voltage" to "ولتاژ",
        "Instantaneous current" to "جریان لحظه‌ای",
        "Charge counter" to "شمارنده شارژ",
        "Power saving mode" to "حالت ذخیره انرژی",
        "Physical display mode" to "حالت فیزیکی نمایشگر",
        "Current refresh rate" to "نرخ نوسازی فعلی",
        "Supported refresh rates" to "نرخ‌های نوسازی پشتیبانی‌شده",
        "Logical density" to "تراکم منطقی پیکسل",
        "Density scale" to "مقیاس تراکم",
        "Font scale" to "مقیاس قلم",
        "System-on-chip model" to "مدل سیستم روی تراشه",
        "Board" to "برد",
        "Hardware platform" to "پلتفرم سخت‌افزاری",
        "Device codename" to "نام رمز دستگاه",
        "Product identifier" to "شناسه محصول",
        "Supported ABIs" to "رابط‌های باینری پشتیبانی‌شده",
        "App process architecture" to "معماری فرایند برنامه",
        "OpenGL ES version" to "نسخه OpenGL ES",
        "Reported system feature count" to "تعداد قابلیت‌های گزارش‌شده سیستم",
        "Product" to "محصول",
        "Bootloader" to "بوت‌لودر",
        "Build fingerprint" to "شناسه ساخت سیستم",
        "Build type" to "نوع ساخت",
        "Build tags" to "برچسب‌های ساخت",
        "Incremental build" to "شماره ساخت افزایشی",
        "Android security patch" to "وصله امنیتی اندروید",
        "Kernel version" to "نسخه کرنل",
        "Process architecture" to "معماری فرایند",
        "System uptime" to "مدت‌زمان روشن‌بودن سیستم",
        "AVAILABLE" to "در دسترس",
        "UNAVAILABLE" to "ناموجود",
        "RESTRICTED" to "محدودشده",
        "UNSUPPORTED" to "پشتیبانی‌نشده",
        "ERROR" to "خطا",
        "available" to "در دسترس",
        "unavailable" to "ناموجود",
        "restricted" to "محدودشده",
        "unsupported" to "پشتیبانی‌نشده",
        "error" to "خطا",
        "Coverage describes API data availability only. It is not a device quality, safety, or battery-health score." to "درصد پوشش فقط میزان دسترسی به داده‌های API را نشان می‌دهد و امتیاز کیفیت، ایمنی یا سلامت باتری دستگاه نیست.",
        "Hardware identifiers and capabilities reported by Android. No root access or extra permissions required." to "شناسه‌ها و قابلیت‌های سخت‌افزاری اعلام‌شده توسط اندروید؛ بدون نیاز به روت یا مجوز اضافی.",
        "These are Android package-manager feature declarations, not a complete physical inventory. GPU model and exact chipset details may not be exposed." to "این موارد قابلیت‌های اعلام‌شده در مدیر بسته‌های اندروید هستند، نه فهرست کامل قطعات فیزیکی. ممکن است مدل GPU و جزئیات دقیق چیپست در دسترس نباشند.",
        "Read-only system properties exposed by Android. Values are not inferred or modified." to "ویژگی‌های فقط‌خواندنی سیستم که اندروید ارائه می‌کند؛ مقادیر حدس زده یا تغییر داده نمی‌شوند.",
        "Build fingerprint and bootloader strings are shown as reported by Android. They do not prove that a device is secure, rooted, genuine, or free from modification." to "شناسه ساخت و اطلاعات بوت‌لودر همان‌طور که اندروید گزارش می‌کند نمایش داده می‌شوند؛ این اطلاعات به‌تنهایی امن‌بودن، روت‌نبودن، اصالت یا دست‌کاری‌نشدن دستگاه را اثبات نمی‌کنند.",
        "Measurements exposed by Android system APIs. No battery health estimate is fabricated." to "اندازه‌گیری‌هایی که APIهای اندروید ارائه می‌کنند؛ هیچ تخمینی درباره سلامت باتری ساخته یا حدس زده نمی‌شود.",
        "Battery health is Android's reported health state, not a measured remaining-capacity or lifespan estimate. Current and charge-counter availability varies by device." to "سلامت باتری فقط وضعیت گزارش‌شده توسط اندروید است و تخمینی از ظرفیت باقی‌مانده یا عمر باتری نیست. دسترسی به جریان و شمارنده شارژ در دستگاه‌های مختلف متفاوت است.",
        "Read from the active Android display and app resource configuration." to "اطلاعات از نمایشگر فعال اندروید و پیکربندی منابع برنامه خوانده می‌شوند.",
        "Refresh rates are reported by Android. The active rate can change dynamically due to system policy, power mode, and display content." to "نرخ‌های نوسازی توسط اندروید گزارش می‌شوند. نرخ فعال ممکن است با توجه به سیاست سیستم، حالت مصرف انرژی و محتوای نمایشگر تغییر کند.",
        "Values come from Android public APIs. Restricted or unavailable data is never guessed." to "مقادیر از APIهای عمومی اندروید دریافت می‌شوند. اطلاعات محدود یا ناموجود هرگز حدس زده نمی‌شوند.",
        "Hardware sensors exposed by Android on this device." to "حسگرهای سخت‌افزاری که اندروید در این دستگاه در دسترس برنامه قرار داده است.",
        "Tap a sensor to start a live sample. Sampling stops automatically when the detail view closes." to "برای مشاهده داده زنده، یک حسگر را انتخاب کنید. نمونه‌برداری با بستن جزئیات به‌طور خودکار متوقف می‌شود.",
        "Android restricts access to this sensor without an additional permission. No permission was requested." to "اندروید دسترسی به این حسگر را بدون مجوز اضافی محدود کرده است. هیچ مجوزی درخواست نشد.",

        "Refresh diagnostics" to "به‌روزرسانی اطلاعات",
        "No value reported" to "مقداری گزارش نشده است",
        "Share PhoneXray report" to "اشتراک‌گذاری گزارش PhoneXray",
        "PDF report created." to "فایل PDF گزارش ساخته شد",
        "Report saved to on-device history." to "گزارش در تاریخچه دستگاه ذخیره شد",
        "No saved reports yet. Use “Save to history” above after a scan." to "هنوز گزارشی ذخیره نشده است. پس از بررسی دستگاه، از گزینه ذخیره در تاریخچه استفاده کنید.",
        "This report contains only readings exposed to PhoneXray by Android public APIs. It is generated and shared locally; it is not uploaded automatically." to "این گزارش فقط شامل اطلاعاتی است که اندروید از طریق APIهای عمومی در اختیار PhoneXray قرار می‌دهد. گزارش به‌صورت محلی ساخته و با انتخاب شما به اشتراک گذاشته می‌شود و خودکار بارگذاری نمی‌شود."
    ).toMap()
    return translations[text] ?: when {
        text.startsWith("Source: ") -> "منبع: " + text.removePrefix("Source: ")
        text.startsWith("Captured: ") -> "زمان ثبت: " + text.removePrefix("Captured: ")
        text.startsWith("Older: ") -> "گزارش قدیمی‌تر: " + text.removePrefix("Older: ")
        text.startsWith("Newer: ") -> "گزارش جدیدتر: " + text.removePrefix("Newer: ")
        text.startsWith("Sensor type ") -> "نوع حسگر " + text.removePrefix("Sensor type ")
        else -> text
    }
}
private fun localizedStatus(status: String, isPersian: Boolean) = tr(status.replace('_', ' '), isPersian)

private fun formatBytes(bytes: Long): String {
    val gb = bytes / 1024.0 / 1024.0 / 1024.0
    return if (gb >= 1.0) String.format(Locale.US, "%.1f GB", gb)
    else String.format(Locale.US, "%.0f MB", bytes / 1024.0 / 1024.0)
}


@Composable
private fun SettingsChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun SettingsScreen(preferences: AppPreferences, viewModel: AppPreferencesViewModel, aiViewModel: PhoneXrayAiViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val notificationManager = remember(context) { PhoneXrayNotificationManager(context) }
    var statusNotificationEnabled by remember { mutableStateOf(notificationManager.isStatusEnabled()) }
    var deviceAlertsEnabled by remember { mutableStateOf(notificationManager.isAlertsEnabled()) }
    var pendingNotificationToggle by rememberSaveable { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingNotificationToggle) {
                "status" -> { notificationManager.setStatusEnabled(true); statusNotificationEnabled = true }
                "alerts" -> { notificationManager.setAlertsEnabled(true); deviceAlertsEnabled = true }
            }
        }
        pendingNotificationToggle = null
    }
    fun enableNotification(key: String) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingNotificationToggle = key
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            if (key == "status") { notificationManager.setStatusEnabled(true); statusNotificationEnabled = true }
            if (key == "alerts") { notificationManager.setAlertsEnabled(true); deviceAlertsEnabled = true }
        }
    }
    fun pinWidget(provider: Class<out AppWidgetProvider>) {
        val manager = AppWidgetManager.getInstance(context)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(context, provider), null, null)
        } else {
            android.widget.Toast.makeText(
                context,
                if (preferences.language == AppLanguage.PERSIAN) "از صفحه اصلی گوشی، بخش ابزارک‌ها را باز کن و PhoneXray را انتخاب کن."
                else "Open Widgets from your home screen and choose PhoneXray.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
    var cacheMessage by remember { mutableStateOf<String?>(null) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showQuickGuide by remember { mutableStateOf(false) }
    var showDeviceContextConsent by rememberSaveable { mutableStateOf(false) }
    val includeDeviceContext by aiViewModel.includeDiagnostics.collectAsStateWithLifecycle()
    val fa = preferences.language == AppLanguage.PERSIAN
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)), RoundedCornerShape(26.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (fa) "شخصی‌سازی" else "PERSONALIZATION", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(if (fa) "تنظیمات PhoneXray" else "Make PhoneXray yours", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (fa) "زبان، ظاهر و کنترل داده‌های محلی برنامه را مدیریت کن." else "Manage language, appearance and local app data.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        item { SettingsGroup(if (fa) "زبان برنامه" else "APP LANGUAGE") {
            SettingsChoice(if (fa) "فارسی" else "Persian", preferences.language == AppLanguage.PERSIAN) { viewModel.setLanguage(AppLanguage.PERSIAN) }
            SettingsChoice(if (fa) "انگلیسی" else "English", preferences.language == AppLanguage.ENGLISH) { viewModel.setLanguage(AppLanguage.ENGLISH) }
        } }
        item { SettingsGroup(if (fa) "ظاهر برنامه" else "APPEARANCE") {
            SettingsChoice(if (fa) "تیره" else "Dark", preferences.themeMode == AppThemeMode.DARK) { viewModel.setTheme(AppThemeMode.DARK) }
            SettingsChoice(if (fa) "روشن" else "Light", preferences.themeMode == AppThemeMode.LIGHT) { viewModel.setTheme(AppThemeMode.LIGHT) }
            SettingsChoice(if (fa) "مطابق سیستم" else "Follow system", preferences.themeMode == AppThemeMode.SYSTEM) { viewModel.setTheme(AppThemeMode.SYSTEM) }
        } }
        item { SettingsGroup(if (fa) "اعلان‌ها و هشدارهای دستگاه" else "DEVICE NOTIFICATIONS & ALERTS") {
            Text(
                if (fa) "اعلان وضعیت، آخرین اطلاعاتی را که هنگام بازبودن برنامه جمع‌آوری شده نمایش می‌دهد؛ پایش مخفی یا دائمی در پس‌زمینه انجام نمی‌شود."
                else "The status notification shows the latest snapshot collected while the app is active. PhoneXray does not silently monitor in the background.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (fa) "اعلان وضعیت هوشمند" else "Smart status notification", fontWeight = FontWeight.SemiBold)
                    Text(if (fa) "نمایش درصد باتری، دما و رم" else "Battery, temperature and RAM snapshot", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                androidx.compose.material3.Switch(
                    checked = statusNotificationEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) enableNotification("status") else {
                            notificationManager.setStatusEnabled(false)
                            statusNotificationEnabled = false
                        }
                    }
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (fa) "هشدارهای مهم دستگاه" else "Important device alerts", fontWeight = FontWeight.SemiBold)
                    Text(if (fa) "باتری کم، دمای بالای باتری و وضعیت حرارتی شدید" else "Low battery, high battery temperature and severe thermal status", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                androidx.compose.material3.Switch(
                    checked = deviceAlertsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) enableNotification("alerts") else {
                            notificationManager.setAlertsEnabled(false)
                            deviceAlertsEnabled = false
                        }
                    }
                )
            }
            Text(
                if (fa) "هشدارها فقط پس از تازه‌سازی اطلاعات در برنامه بررسی می‌شوند. برای دریافت اعلان، اجازهٔ اعلان اندروید لازم است."
                else "Alerts are evaluated when diagnostics refresh in the app. Android notification permission is required.",
                color = MaterialTheme.colorScheme.outline,
                fontSize = 12.sp
            )
        } }
        item { SettingsGroup(if (fa) "ویجت‌های صفحه اصلی" else "HOME SCREEN WIDGETS") {
            Text(
                if (fa) "سه اندازهٔ کاربردی برای نمایش وضعیت دستگاه روی صفحهٔ اصلی. برای افزودن، یکی از گزینه‌ها را بزن و جای ویجت را در لانچر تأیید کن."
                else "Three useful sizes for your home screen. Choose a widget and confirm its placement in your launcher.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            TextButton(onClick = { pinWidget(PhoneXraySmallWidgetProvider::class.java) }) {
                Text(if (fa) "افزودن ویجت کوچک" else "Add compact widget", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = { pinWidget(PhoneXrayMediumWidgetProvider::class.java) }) {
                Text(if (fa) "افزودن ویجت متوسط" else "Add medium dashboard", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = { pinWidget(PhoneXrayLargeWidgetProvider::class.java) }) {
                Text(if (fa) "افزودن داشبورد بزرگ" else "Add large dashboard", color = MaterialTheme.colorScheme.primary)
            }
            Text(
                if (fa) "اطلاعات ویجت از آخرین بررسی برنامه استفاده می‌کند؛ تازه‌سازی دستی هم در خود ویجت وجود دارد."
                else "Widgets use the latest in-app snapshot and include a manual refresh action.",
                color = MaterialTheme.colorScheme.outline,
                fontSize = 11.sp
            )
        } }
        item { SettingsGroup(if (fa) "راهنما، حریم خصوصی و پشتیبانی" else "GUIDE, PRIVACY & SUPPORT") {
            Text(
                if (fa) "راهنمای امکانات برنامه، توضیح نحوه پردازش اطلاعات و راه‌های ارتباط با توسعه‌دهنده را از همین بخش پیدا می‌کنی."
                else "Find the app guide, data-handling details, and developer contact options together in one place.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            TextButton(onClick = { showQuickGuide = true }) {
                Text(if (fa) "راهنمای استفاده از برنامه" else "How to use PhoneXray", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = { showPrivacyPolicy = true }) {
                Text(if (fa) "سیاست کامل حریم خصوصی" else "Full privacy policy", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = {
                val deleted = context.cacheDir.resolve("reports").deleteRecursively()
                cacheMessage = if (deleted) {
                    if (fa) "فایل‌های موقت گزارش حذف شدند." else "Temporary report files cleared."
                } else {
                    if (fa) "فایل موقتی برای حذف وجود نداشت." else "No temporary report files were found."
                }
            }) { Text(if (fa) "پاک‌کردن فایل‌های موقت گزارش" else "Clear temporary report files", color = MaterialTheme.colorScheme.primary) }
            cacheMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
            Text(if (fa) "ارتباط با توسعه‌دهنده" else "Contact the developer", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text(if (fa) "برای پرسش، پیشنهاد یا گزارش مشکل می‌توانی از راه‌های زیر استفاده کنی." else "For questions, suggestions, or issue reports, use either contact option below.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:09932883293")))
            }) {
                Text(if (fa) "تماس تلفنی: 09932883293" else "Phone: 09932883293", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:sepehr2sodoury@gmail.com")))
            }) {
                Text(if (fa) "ایمیل: sepehr2sodoury@gmail.com" else "Email: sepehr2sodoury@gmail.com", color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/sepehrirl/Phonexray")))
            }) {
                Text(if (fa) "مخزن کد در گیت‌هاب" else "GitHub source repository", color = MaterialTheme.colorScheme.primary)
            }
        } }
        item { SettingsGroup(if (fa) "اشتراک‌گذاری اطلاعات با دستیار هوشمند" else "AI DEVICE DATA SHARING") {
            Text(
                if (fa) "پس از تأیید اولیه، خلاصه ساختاریافته‌ای از اطلاعات فنی جمع‌آوری‌شده دستگاه، هر بار همراه پیام AI به سرور PhoneXray روی Cloudflare ارسال می‌شود. این کار اختیاری است و هر زمان می‌توانی خاموشش کنی."
                else "After first-use approval, a limited technical device summary is sent by default with online assistant messages to the PhoneXray Cloudflare Worker. This is optional and can be disabled at any time.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (fa) "ارسال خلاصه اطلاعات دستگاه" else "Share device summary", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (includeDeviceContext) (if (fa) "فعال؛ همراه پیام‌ها ارسال می‌شود" else "On; included with chat messages")
                        else (if (fa) "خاموش" else "Off"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                androidx.compose.material3.Switch(
                    checked = includeDeviceContext,
                    onCheckedChange = { enabled ->
                        if (enabled) showDeviceContextConsent = true else aiViewModel.setIncludeDiagnostics(false)
                    }
                )
            }
        } }
        item { SettingsGroup(if (fa) "درباره برنامه" else "ABOUT") {
            Text("PhoneXray  •  v${com.sepehrirl.phonexray.BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text(if (fa) "ابزار بررسی اطلاعاتی که اندروید از طریق APIهای عمومی ارائه می‌کند." else "A diagnostic explorer for information exposed through public Android APIs.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } }
    }
    if (showQuickGuide) {
        QuickGuideDialog(isPersian = fa, onDismiss = { showQuickGuide = false })
    }
    if (showDeviceContextConsent) {
        AlertDialog(
            onDismissRequest = { showDeviceContextConsent = false },
            title = { Text(if (fa) "اجازه ارسال خلاصه دستگاه" else "Allow device summary sharing") },
            text = {
                Text(
                    if (fa) "با فعال‌کردن این گزینه، خلاصه‌ای از مقادیر فنی موجود مانند سازنده و مدل، نسخه اندروید، پردازنده، RAM و حافظه، باتری، نمایشگر، سخت‌افزار، دوربین، شبکه و حسگرها همراه هر پیام به سرور PhoneXray روی Cloudflare ارسال می‌شود؛ فقط مقادیر در دسترس Android فرستاده می‌شوند و شناسه‌های یکتای ساخت حذف می‌شوند. این کار برای گفت‌وگو ضروری نیست و هر زمان می‌توانی خاموشش کنی."
                    else "When enabled, a summary of available technical readings—manufacturer and model, Android version, processor, RAM and storage, battery, display, hardware, cameras, network, and sensors—is sent with each message to the PhoneXray Cloudflare Worker. Only values exposed by Android are included; unique build identifiers are excluded. Chat works without sharing, and you can disable it at any time."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    aiViewModel.resolveDeviceConsent(true)
                    showDeviceContextConsent = false
                }) { Text(if (fa) "اجازه می‌دهم" else "Allow") }
            },
            dismissButton = {
                TextButton(onClick = {
                    aiViewModel.setIncludeDiagnostics(false)
                    showDeviceContextConsent = false
                }) { Text(if (fa) "فعلاً نه" else "Not now") }
            }
        )
    }
    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(
            isPersian = fa,
            onDismiss = { showPrivacyPolicy = false }
        )
    }
}

@Composable
private fun QuickGuideDialog(isPersian: Boolean, onDismiss: () -> Unit) {
    val guide = if (isPersian) """
راهنمای سریع PhoneXray

۱. صفحه خانه: نمای کلی دستگاه و وضعیت‌های اصلی را ببین.
۲. ابزارها: گزارش تشخیصی، حسگرها، اطلاعات سیستم و آزمایش‌های سخت‌افزاری را باز کن.
۳. گزارش‌ها: گزارش را ذخیره کن، از تاریخچه ببین یا در صورت نیاز PDF بگیر.
۴. دستیار هوشمند: برای پرسش درباره گوشی و اندروید به اینترنت وصل شو. پیام‌های ارسالی برای پاسخ‌گویی به سرور PhoneXray روی Cloudflare فرستاده می‌شوند.
۵. پس از تأیید اولیه، ارسال خلاصه‌ای از مقادیر فنی موجود دستگاه به‌طور پیش‌فرض روشن است؛ این خلاصه می‌تواند شامل سازنده و مدل، نسخه اندروید، پردازنده، RAM و فضای ذخیره‌سازی، وضعیت باتری و دما، مشخصات نمایشگر، قابلیت‌های سخت‌افزاری، دوربین‌ها، قدرت سیگنال Wi‑Fi و نام حسگرهای شناسایی‌شده باشد. فقط مقادیری که Android ارائه می‌کند ارسال می‌شوند؛ شناسه‌های یکتای ساخت مانند Build fingerprint و Bootloader، مخاطبین، پیام‌ها، تماس‌ها، مکان، برنامه‌های نصب‌شده و فایل‌های خصوصی ارسال نمی‌شوند. هر زمان می‌توانی اشتراک‌گذاری را در تنظیمات یا صفحه AI خاموش کنی.
۶. اعلان‌ها و ویجت‌ها: اعلان وضعیت و هشدارها را در تنظیمات فعال کن. از همان بخش می‌توانی ویجت کوچک، متوسط یا داشبورد بزرگ را مستقیماً به صفحه اصلی اضافه کنی. ویجت‌ها اطلاعات آخرین بررسی را نشان می‌دهند و تازه‌سازی دستی دارند؛ پایش دائمی پس‌زمینه ندارند.
""" .trimIndent() else """
PhoneXray quick guide

1. Home: review the device overview and key status information.
2. Tools: open diagnostic reports, sensors, system information, and hardware tests.
3. Reports: save a report, view it in history, or export a PDF when needed.
4. AI assistant: connect to the internet to ask about your phone and Android. Submitted messages are sent to the PhoneXray Cloudflare Worker for a reply.
5. After first-use approval, sharing a limited technical device summary is on by default; you can turn it off in Settings or on the AI screen.
6. Notifications and widgets: enable status notifications and alerts in Settings. Add the compact, medium, or large dashboard widget directly from the same screen. Widgets show the latest snapshot and support manual refresh; they do not continuously monitor in the background.
""" .trimIndent()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPersian) "راهنمای استفاده" else "Quick guide", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(guide, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 22.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "متوجه شدم" else "Got it", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
private fun PrivacyPolicyDialog(isPersian: Boolean, onDismiss: () -> Unit) {
    val policyText = if (isPersian) """
سیاست حریم خصوصی PhoneXray
آخرین به‌روزرسانی: ۲۰ دسامبر ۲۰۲۶

۱. خلاصه
PhoneXray یک ابزار تشخیصی است که اطلاعات عمومی دستگاه را به‌صورت محلی نمایش می‌دهد و یک دستیار هوشمند آنلاین اختیاری دارد. قابلیت‌های تشخیصی معمولی به حساب کاربری نیاز ندارند؛ استفاده از دستیار AI به اینترنت وابسته است.

۲. اطلاعاتی که روی دستگاه پردازش می‌شوند
بسته به قابلیت‌هایی که باز می‌کنید، برنامه ممکن است اطلاعات فنی دستگاه مانند سازنده و مدل، نسخه اندروید، حافظه، فضای ذخیره‌سازی، مشخصات نمایشگر، وضعیت باتری، وضعیت حرارتی عمومی، اطلاعات ساخت سیستم، قابلیت‌های اعلام‌شده سخت‌افزار و فهرست حسگرهای قابل مشاهده را بخواند.
اگر خودتان صفحه نمونه‌برداری زنده یک حسگر را باز کنید، مقادیر حسگر تا زمان باز بودن همان صفحه در حافظه موقت برنامه نمایش داده می‌شوند.

۳. ذخیره‌سازی
تنظیمات برنامه با DataStore و گزارش‌هایی که خودتان ذخیره می‌کنید با پایگاه داده محلی Room روی همین دستگاه نگهداری می‌شوند. فایل PDF گزارش نیز فقط هنگام درخواست شما ساخته و به‌طور موقت در فضای خصوصی برنامه ذخیره می‌شود. خلاصه محدود موردنیاز ویجت‌ها و تنظیمات اعلان‌ها نیز در فضای خصوصی برنامه روی همین دستگاه ذخیره می‌شوند.
اعلان وضعیت و ویجت‌ها آخرین داده‌های تشخیصی جمع‌آوری‌شده هنگام استفاده از برنامه را نمایش می‌دهند. این قابلیت‌ها پایش دائمی پس‌زمینه انجام نمی‌دهند و داده‌های ویجت به سرور ارسال نمی‌شوند.
این اطلاعات به‌صورت خودکار به توسعه‌دهنده یا سرور دیگری ارسال نمی‌شوند.

۴. اشتراک‌گذاری گزارش
اگر گزینه خروجی و اشتراک‌گذاری PDF را انتخاب کنید، Android پنجره اشتراک‌گذاری را نمایش می‌دهد. فایل فقط در صورتی از محیط برنامه خارج می‌شود که خودتان یک برنامه یا مقصد را انتخاب کنید. گزارش ممکن است شامل اطلاعات فنی دستگاه باشد؛ پیش از ارسال، محتوای آن و مقصد انتخابی را بررسی کنید.

۵. مجوزها و دسترسی‌ها
برای بررسی اتصال و استفاده از دستیار هوشمند، برنامه از اینترنت و وضعیت اتصال شبکه استفاده می‌کند. اگر اعلان‌ها را در تنظیمات فعال کنید، مجوز اعلان اندروید درخواست می‌شود. ردکردن این مجوز مانع استفاده از سایر قابلیت‌های برنامه نیست. به مخاطبین، پیامک‌ها، تماس‌ها، موقعیت مکانی، دوربین، میکروفون، گذرواژه‌ها یا فایل‌های خصوصی سایر برنامه‌ها دسترسی نمی‌گیرد. داده‌های محدود یا پشتیبانی‌نشده به‌عنوان ناموجود یا محدود نمایش داده می‌شوند و حدس زده نمی‌شوند.

۶. تبلیغات، تحلیل‌گر و ردیابی
نسخه فعلی تبلیغات، حساب کاربری یا ردیابی تبلیغاتی ندارد. برای دریافت پاسخ AI، حداکثر ۱۲ پیام اخیر گفت‌وگوی جاری همراه هر درخواست به سرور PhoneXray روی Cloudflare Workers AI فرستاده می‌شود. گفت‌وگوی جاری فقط در حافظه موقت برنامه نگهداری می‌شود؛ تاریخچه دائمی ساخته نمی‌شود و با شروع گفت‌وگوی جدید یا پایان فرایند برنامه پاک می‌شود. Worker مکالمه‌ها را در پایگاه داده ذخیره نمی‌کند و متن پیام‌ها را در گزارش‌های برنامه ثبت نمی‌کند. برای محدودسازی تعداد درخواست‌ها، Worker نشانی IP ارائه‌شده در سرآیند درخواست را به‌صورت موقت در حافظه خود به‌عنوان کلید محدودکننده استفاده می‌کند؛ این کلید در پایگاه داده برنامه ذخیره نمی‌شود. پس از تأیید اولیه شما، خلاصه‌ای ساختاریافته از مقادیر فنی موجود دستگاه به‌طور پیش‌فرض همراه درخواست‌های AI ارسال می‌شود. این خلاصه می‌تواند شامل سازنده و مدل، نسخه اندروید، پردازنده، RAM و فضای ذخیره‌سازی، وضعیت باتری و دما، مشخصات نمایشگر، قابلیت‌های سخت‌افزاری، دوربین‌ها، قدرت سیگنال Wi‑Fi و نام حسگرهای شناسایی‌شده باشد؛ فقط مقادیری که Android ارائه می‌کند ارسال می‌شوند. شناسه‌های یکتای ساخت مانند Build fingerprint و Bootloader، مخاطبین، پیام‌ها، تماس‌ها، موقعیت مکانی، برنامه‌های نصب‌شده و فایل‌های شخصی ارسال نمی‌شوند. می‌توانید این گزینه را هر زمان از تنظیمات یا صفحه AI خاموش کنید؛ در صورت ردکردن درخواست اولیه نیز خلاصه دستگاه ارسال نخواهد شد. Cloudflare نیز ممکن است فراداده‌های شبکه را طبق شرایط و سیاست‌های سرویس خود پردازش کند.

۷. نگهداری و حذف
گزارش‌های ذخیره‌شده تا زمانی که آن‌ها را از بخش تاریخچه حذف کنید روی دستگاه باقی می‌مانند. فایل‌های PDF موقت را می‌توانید از همین صفحه تنظیمات پاک کنید. حذف برنامه نیز داده‌های خصوصی محلی آن را طبق رفتار استاندارد Android حذف می‌کند؛ فایل‌هایی که قبلاً با برنامه دیگری به اشتراک گذاشته‌اید تابع سیاست همان برنامه هستند.

۸. کودکان و نوجوانان
PhoneXray اطلاعات شخصی کاربران را برای ایجاد حساب یا تبلیغات درخواست نمی‌کند. استفاده از قابلیت اشتراک‌گذاری گزارش باید با آگاهی از محتوای فایل و مقصد انجام شود.

۹. تغییرات سیاست
در صورت تغییر اساسی در نحوه پردازش داده‌ها، این متن و تاریخ به‌روزرسانی آن اصلاح خواهد شد.

۱۰. پشتیبانی
برای پرسش یا گزارش مشکل می‌توانید با شماره 09932883293 تماس بگیرید یا به sepehr2sodoury@gmail.com ایمیل بزنید.
""".trimIndent() else """
PhoneXray Privacy Policy
Last updated: December 20, 2026

1. Overview
PhoneXray is a diagnostic utility that displays public device information locally and includes an optional online AI assistant. Core diagnostics do not require an account; the AI assistant requires an internet connection.

2. Information processed on your device
Depending on the screens you open, the app may read technical device information such as manufacturer and model, Android version, memory, storage, display specifications, battery state, public thermal status, system build information, Android-declared hardware capabilities, and the sensors exposed by the device.
If you open a live sensor sampling screen, sensor values are shown in the app's temporary memory while that screen remains open.

3. Local storage
App preferences are stored with DataStore. Reports you explicitly save are stored in the local Room database on this device. A PDF report is created only when you request it and is temporarily stored in the app's private cache. The minimal snapshot needed by widgets and notification settings are also stored in app-private storage on this device.
The status notification and widgets display the latest diagnostic snapshot collected while the app is in use. These features do not continuously monitor in the background, and widget data is not sent to a server.
This information is not automatically sent to the developer or another server.

4. Sharing reports
If you choose Export and share PDF, Android opens the system share sheet. The file leaves the app only if you select a destination. A report may contain technical device information; review its contents and the selected destination before sharing.

5. Permissions and access
The app uses internet and network-state access for connectivity checks and its online AI assistant. If you enable notifications in Settings, Android's notification permission is requested; declining it does not block other app features. The app does not access contacts, SMS, call logs, location, camera, microphone, passwords, or private files belonging to other apps. Restricted or unsupported readings are labelled accordingly rather than guessed.

6. Ads, analytics, and tracking
The current version has no ads, account system, or advertising-ID tracking. Up to the 12 most recent messages in the current chat are sent with each AI request to the PhoneXray Cloudflare Worker. The current chat is held only in the app's temporary memory; no persistent chat history is created, and it is cleared when you start a new chat or the app process ends. The Worker does not store conversations in the app database or log prompt contents in application logs. To rate-limit requests, the Worker temporarily uses the request IP supplied in a request header as an in-memory limiter key; this key is not stored in the app database. After you approve the first-use prompt, a structured summary of available technical device readings is sent by default with AI requests. It may include manufacturer and model, Android version, processor, RAM and storage, battery and thermal state, display specifications, hardware capabilities, cameras, Wi-Fi signal strength, and detected sensor names; only values exposed by Android are included. Unique build identifiers such as Build fingerprint and Bootloader, contacts, messages, calls, location, installed apps, and private files are not sent. You can turn this option off at any time in Settings or on the AI screen. If you decline the first-use prompt, no device summary is sent. Cloudflare may also process network metadata under its applicable service terms and policies.

7. Retention and deletion
Saved reports remain on this device until you delete them from report history. Temporary PDF files can be cleared from this Settings screen. Uninstalling the app removes its private local data according to standard Android behavior; files previously shared with another app are governed by that app's policies.

8. Children and teens
PhoneXray does not request personal information to create an account or serve ads. Report sharing should be done with awareness of the file contents and selected destination.

9. Policy changes
If data practices materially change, this policy and its update date will be revised.

10. Support
For questions or issue reports, call 09932883293 or email sepehr2sodoury@gmail.com.
""".trimIndent()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (isPersian) "سیاست حریم خصوصی" else "Privacy policy",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())
            ) {
                Text(policyText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 20.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "متوجه شدم" else "Close", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

