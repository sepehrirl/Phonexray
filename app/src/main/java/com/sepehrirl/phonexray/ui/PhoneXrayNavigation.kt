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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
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

// Navigation shell components are isolated from feature screens to keep the app entry file focused.

@Composable
internal fun NavigationMenuBackdrop(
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
internal fun FloatingGlassNavigationBar(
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

internal fun quickAccessDestinations(): List<Int> = listOf(1, 2, 3, 12, 13, 4)

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun ExpandedToolsMenu(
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
            quickAccessDestinations().forEach { destination ->
                val (icon, label) = when (destination) {
                    1 -> Icons.Default.Memory to if (isPersian) "آزمایشگاه حسگرها" else "Sensor lab"
                    2 -> Icons.Default.Tv to if (isPersian) "مشخصات نمایشگر" else "Display"
                    3 -> Icons.Default.BatteryChargingFull to if (isPersian) "باتری و دما" else "Battery & thermal"
                    12 -> Icons.Default.Wifi to if (isPersian) "سلامت شبکه و اینترنت" else "Network health"
                    13 -> Icons.Default.Assessment to if (isPersian) "گوشیم چند؟" else "What's my phone worth?"
                    else -> Icons.Default.MoreHoriz to if (isPersian) "ابزارهای بیشتر" else "More tools"
                }
                NavigationMenuItem(icon, label, onNavigate = { onNavigate(destination) })
            }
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

