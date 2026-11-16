package com.example.overlay

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.capture.ScreenCaptureCoordinator
import com.example.data.preferences.OverlaySettings
import com.example.service.VanFlowAccessibilityService
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import kotlin.math.roundToInt

private data class QuickActionItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color = CyanElectric,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingBubbleButton(
    settings: OverlaySettings,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val accent = remember(settings.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(settings.accentHex)) }
            .getOrDefault(CyanElectric)
    }
    if (settings.bubbleStyle == "EDGE_HANDLE") {
        val edgeWidth = settings.edgeWidthDp.coerceIn(4f, 20f)
        val edgeHeight = settings.edgeHeightDp.coerceIn(36f, 140f)
        Box(
            modifier = Modifier
                .width(edgeWidth.dp)
                .height(edgeHeight.dp)
                .alpha(settings.bubbleOpacity)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(accent, IndigoElectric)
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onDragEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .combinedClickable(
                    onClick = onTap,
                    onDoubleClick = onDoubleTap,
                    onLongClick = onLongPress
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width((edgeWidth * 0.35f).coerceIn(1.5f, 4f).dp)
                    .height((edgeHeight * 0.42f).coerceIn(14f, 52f).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.9f))
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(settings.bubbleSizeDp.dp)
                .alpha(settings.bubbleOpacity)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent, IndigoElectric)
                    )
                )
                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onDragEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .combinedClickable(
                    onClick = onTap,
                    onDoubleClick = onDoubleTap,
                    onLongClick = onLongPress
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "R Space Floating Bubble",
                tint = Color.White,
                modifier = Modifier.size((settings.bubbleSizeDp * 0.48f).dp)
            )
        }
    }
}

@Composable
fun FloatingCommandMenu(
    settings: OverlaySettings,
    onClose: () -> Unit,
    onOpenMainApp: (String?) -> Unit,
    onStopOverlay: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableFloatStateOf(DeviceControlHelper.getCurrentBrightness(context)) }
    val pinnedApps = remember(settings.pinnedPackages) {
        val installed = DeviceControlHelper.getInstalledLauncherApps(context)
        if (settings.pinnedPackages.isEmpty()) {
            installed.take(6)
        } else {
            installed.filter { settings.pinnedPackages.contains(it.packageName) }
        }
    }

    Surface(
        modifier = Modifier
            .width(332.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface.copy(alpha = 0.96f),
        tonalElevation = 12.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(CyanElectric, IndigoElectric))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "R Space Hub",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "Pro Unlocked • Ad-Free",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            onClose()
                            onOpenMainApp(null)
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = "Open R Space App",
                            tint = SlateTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Minimize to Bubble",
                            tint = SlateTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            val tabs = listOf("AI & Tools", "Assistive", "Apps & Media")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCardElevated,
                contentColor = CyanElectric,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    val tools = listOf(
                        QuickActionItem("Ask AI", Icons.Rounded.AutoAwesome, CyanElectric) {
                            OverlayBridge.setActiveTool(FloatingToolMode.BROWSER)
                        },
                        QuickActionItem("Crop to AI", Icons.Rounded.Crop, IndigoElectric) {
                            onClose()
                            ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_AI)
                        },
                        QuickActionItem("Screen Trans", Icons.Rounded.Translate, Color(0xFF34D399)) {
                            onClose()
                            ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_TRANSLATE)
                        },
                        QuickActionItem("Subtitle", Icons.Rounded.Subtitles, Color(0xFF34D399)) {
                            OverlayBridge.setActiveTool(FloatingToolMode.SUBTITLE_TRANSLATE)
                        },
                        QuickActionItem("Crop Search", Icons.Rounded.Public, Color(0xFF60A5FA)) {
                            onClose()
                            ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_SEARCH)
                        },
                        QuickActionItem("Browser", Icons.Rounded.Public, CyanElectric) {
                            OverlayBridge.setActiveTool(FloatingToolMode.BROWSER)
                        },
                        QuickActionItem("Notes", Icons.Rounded.EditNote, Color(0xFFFBBF24)) {
                            OverlayBridge.setActiveTool(FloatingToolMode.NOTES)
                        },
                        QuickActionItem("Calculator", Icons.Rounded.Calculate, IndigoElectric) {
                            OverlayBridge.setActiveTool(FloatingToolMode.CALCULATOR)
                        },
                        QuickActionItem("Color Pick", Icons.Rounded.Colorize, Color(0xFFFB7185)) {
                            onClose()
                            ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.COLOR_PICKER)
                        },
                        QuickActionItem("Draw Screen", Icons.Rounded.Brush, Color(0xFFF472B6)) {
                            OverlayBridge.setActiveTool(FloatingToolMode.DRAW_ON_SCREEN)
                        },
                        QuickActionItem("Auto Clicker", Icons.Rounded.AdsClick, Color(0xFFFBBF24)) {
                            OverlayBridge.setActiveTool(FloatingToolMode.AUTO_CLICKER)
                        },
                        QuickActionItem("Doc & QR", Icons.Rounded.DocumentScanner, Color(0xFF34D399)) {
                            onClose()
                            onOpenMainApp("scanner")
                        }
                    )
                    ActionGrid(items = tools)
                }

                1 -> {
                    val assistiveActions = listOf(
                        QuickActionItem("Back", Icons.AutoMirrored.Rounded.ArrowBack) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performBack() }
                        },
                        QuickActionItem("Home", Icons.Rounded.Home) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performHome() }
                        },
                        QuickActionItem("Recents", Icons.Rounded.ViewCarousel) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performRecents() }
                        },
                        QuickActionItem("Screenshot", Icons.Rounded.Screenshot, Color(0xFF34D399)) {
                            onClose()
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performScreenshot() }
                        },
                        QuickActionItem("Split Screen", Icons.Rounded.Splitscreen, IndigoElectric) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performSplitScreen() }
                        },
                        QuickActionItem("Lock", Icons.Rounded.Lock, Color(0xFFFB7185)) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performLockScreen() }
                        },
                        QuickActionItem("Notifs", Icons.Rounded.Notifications) {
                            onClose()
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performNotifications() }
                        },
                        QuickActionItem("Quick Set", Icons.Rounded.Tune) {
                            onClose()
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performQuickSettings() }
                        },
                        QuickActionItem("Power", Icons.Rounded.PowerSettingsNew, Color(0xFFFB7185)) {
                            runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performPowerDialog() }
                        }
                    )
                    ActionGrid(items = assistiveActions)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianCardElevated)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = {
                            DeviceControlHelper.adjustVolume(context, AudioManager.ADJUST_LOWER)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeDown, "Volume Down", tint = SlateTextPrimary)
                        }
                        IconButton(onClick = {
                            DeviceControlHelper.toggleMute(context)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, "Mute", tint = SlateTextSecondary)
                        }
                        IconButton(onClick = {
                            DeviceControlHelper.adjustVolume(context, AudioManager.ADJUST_RAISE)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Volume Up", tint = CyanElectric)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianCardElevated)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bright ${(brightness * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTextSecondary,
                            modifier = Modifier.width(68.dp)
                        )
                        Slider(
                            value = brightness,
                            onValueChange = { value ->
                                brightness = value
                                if (!DeviceControlHelper.setBrightness(context, value)) {
                                    Toast.makeText(
                                        context,
                                        "Enable 'Modify system settings' for brightness",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    context.startActivity(PermissionHelper.buildWriteSettingsIntent(context))
                                }
                            },
                            colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Music Controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianCardElevated)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = {
                                DeviceControlHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                            }) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous Track", tint = SlateTextPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CyanElectric)
                                    .clickable {
                                        DeviceControlHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "Play/Pause", tint = ObsidianBackground)
                            }
                            IconButton(onClick = {
                                DeviceControlHelper.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                            }) {
                                Icon(Icons.Rounded.SkipNext, "Next Track", tint = SlateTextPrimary)
                            }
                        }

                        Text(
                            text = "App Shortcuts",
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateTextSecondary
                        )

                        if (pinnedApps.isEmpty()) {
                            Text(
                                text = "No apps found. Pin shortcuts in R Space Customize.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(pinnedApps, key = { it.packageName }) { app ->
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ObsidianCardElevated)
                                            .clickable {
                                                onClose()
                                                DeviceControlHelper.launchApp(context, app.packageName)
                                            }
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = app.label,
                                            tint = CyanElectric,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hide Bubble",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFB7185),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onStopOverlay)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Text(
                    text = "R Space • v1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ActionGrid(items: List<QuickActionItem>) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
        contentPadding = PaddingValues(2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items) { item ->
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianCardElevated)
                    .clickable(onClick = item.onClick)
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = item.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = SlateTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun runAccessibilityOrPrompt(context: Context, action: () -> Boolean) {
    if (!action()) {
        Toast.makeText(
            context,
            "Enable R Space Accessibility Service for system actions",
            Toast.LENGTH_SHORT
        ).show()
        context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
    }
}
