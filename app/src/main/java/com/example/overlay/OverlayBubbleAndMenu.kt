package com.example.overlay

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.LiquidGlassSquircleIcon
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassSliderColors
import com.example.ui.theme.liquidGlassSurface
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
    val isWhiteAccent = remember(accent) {
        accent.red > 0.90f && accent.green > 0.90f && accent.blue > 0.90f
    }
    val bubbleGradientColors = remember(accent, isWhiteAccent) {
        if (isWhiteAccent) {
            listOf(Color.White.copy(alpha = 0.94f), Color(0xFFE2E8F0).copy(alpha = 0.84f))
        } else {
            listOf(accent.copy(alpha = 0.80f), IndigoElectric.copy(alpha = 0.76f))
        }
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
                .background(Brush.verticalGradient(colors = bubbleGradientColors))
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                }
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isWhiteAccent) 0.95f else 0.75f),
                            Color.White.copy(alpha = if (isWhiteAccent) 0.45f else 0.16f)
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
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
                    .background(
                        if (isWhiteAccent) Color(0x66060913)
                        else Color.White.copy(alpha = 0.92f)
                    )
            )
        }
    } else {
        // Liquid Glass Droplet Orb
        Box(
            modifier = Modifier
                .size(settings.bubbleSizeDp.dp)
                .alpha(settings.bubbleOpacity)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors = bubbleGradientColors))
                .drawBehind {
                    // Upper-left liquid glass specular highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width * 0.30f, size.height * 0.25f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.30f, size.height * 0.25f),
                        radius = size.width * 0.55f
                    )
                }
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isWhiteAccent) 0.95f else 0.75f),
                            Color.White.copy(alpha = if (isWhiteAccent) 0.40f else 0.18f),
                            accent.copy(alpha = 0.45f)
                        )
                    ),
                    shape = CircleShape
                )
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
                tint = if (isWhiteAccent) ObsidianBackground.copy(alpha = 0.88f) else Color.White,
                modifier = Modifier.size((settings.bubbleSizeDp * 0.46f).dp)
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

    Column(
        modifier = Modifier
            .width(338.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                isOverlay = true,
                accentGlow = CyanElectric
            )
            .padding(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassSquircleIcon(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    accent = CyanElectric,
                    size = 34.dp,
                    iconSize = 18.dp,
                    cornerRadius = 11.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "R Space Hub",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = "Pro Unlocked • Liquid Glass",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OverlayCircleGlassIconButton(
                    icon = Icons.Rounded.OpenInNew,
                    contentDescription = "Open R Space App",
                    tint = SlateTextSecondary,
                    onClick = {
                        onClose()
                        onOpenMainApp(null)
                    }
                )
                OverlayCircleGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Minimize to Bubble",
                    tint = SlateTextPrimary,
                    onClick = onClose
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Segmented Frosted Glass Tab Bar
        val tabs = listOf("AI & Tools", "Assistive", "Apps & Media")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x14FFFFFF))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) CyanElectric.copy(alpha = 0.24f) else Color.Transparent)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        listOf(CyanElectric.copy(alpha = 0.72f), Color.White.copy(alpha = 0.20f))
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            } else Modifier
                        )
                        .clickable { selectedTab = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) Color.White else SlateTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                    QuickActionItem("Screen Trans", Icons.Rounded.Translate, EmeraldMint) {
                        onClose()
                        ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_TRANSLATE)
                    },
                    QuickActionItem("Subtitle", Icons.Rounded.Subtitles, EmeraldMint) {
                        OverlayBridge.setActiveTool(FloatingToolMode.SUBTITLE_TRANSLATE)
                    },
                    QuickActionItem("Crop Search", Icons.Rounded.Public, CyanElectric) {
                        onClose()
                        ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_SEARCH)
                    },
                    QuickActionItem("Browser", Icons.Rounded.Public, CyanElectric) {
                        OverlayBridge.setActiveTool(FloatingToolMode.BROWSER)
                    },
                    QuickActionItem("Notes", Icons.Rounded.EditNote, AmberGold) {
                        OverlayBridge.setActiveTool(FloatingToolMode.NOTES)
                    },
                    QuickActionItem("Calculator", Icons.Rounded.Calculate, IndigoElectric) {
                        OverlayBridge.setActiveTool(FloatingToolMode.CALCULATOR)
                    },
                    QuickActionItem("Color Pick", Icons.Rounded.Colorize, RoseCoral) {
                        onClose()
                        ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.COLOR_PICKER)
                    },
                    QuickActionItem("Draw Screen", Icons.Rounded.Brush, Color(0xFFF472B6)) {
                        OverlayBridge.setActiveTool(FloatingToolMode.DRAW_ON_SCREEN)
                    },
                    QuickActionItem("Auto Clicker", Icons.Rounded.AdsClick, AmberGold) {
                        OverlayBridge.setActiveTool(FloatingToolMode.AUTO_CLICKER)
                    },
                    QuickActionItem("Doc & QR", Icons.Rounded.DocumentScanner, EmeraldMint) {
                        onClose()
                        onOpenMainApp("scanner")
                    }
                )
                ActionGrid(items = tools)
            }

            1 -> {
                val assistiveActions = listOf(
                    QuickActionItem("Back", Icons.AutoMirrored.Rounded.ArrowBack, CyanElectric) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performBack() }
                    },
                    QuickActionItem("Home", Icons.Rounded.Home, CyanElectric) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performHome() }
                    },
                    QuickActionItem("Recents", Icons.Rounded.ViewCarousel, IndigoElectric) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performRecents() }
                    },
                    QuickActionItem("Screenshot", Icons.Rounded.Screenshot, EmeraldMint) {
                        onClose()
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performScreenshot() }
                    },
                    QuickActionItem("Split Screen", Icons.Rounded.Splitscreen, IndigoElectric) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performSplitScreen() }
                    },
                    QuickActionItem("Lock", Icons.Rounded.Lock, RoseCoral) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performLockScreen() }
                    },
                    QuickActionItem("Notifs", Icons.Rounded.Notifications, AmberGold) {
                        onClose()
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performNotifications() }
                    },
                    QuickActionItem("Quick Set", Icons.Rounded.Tune, CyanElectric) {
                        onClose()
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performQuickSettings() }
                    },
                    QuickActionItem("Power", Icons.Rounded.PowerSettingsNew, RoseCoral) {
                        runAccessibilityOrPrompt(context) { VanFlowAccessibilityService.performPowerDialog() }
                    }
                )
                ActionGrid(items = assistiveActions)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tintColor = Color(0x14FFFFFF)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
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
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tintColor = Color(0x14FFFFFF)
                        )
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
                        colors = liquidGlassSliderColors(CyanElectric),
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
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tintColor = Color(0x16FFFFFF),
                                accentGlow = CyanElectric
                            )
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
                                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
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
                                        .liquidGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            tintColor = Color(0x14FFFFFF)
                                        )
                                        .clickable {
                                            onClose()
                                            DeviceControlHelper.launchApp(context, app.packageName)
                                        }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LiquidGlassSquircleIcon(
                                        icon = Icons.Rounded.Apps,
                                        contentDescription = app.label,
                                        accent = CyanElectric,
                                        size = 34.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 11.dp
                                    )
                                    Spacer(Modifier.height(5.dp))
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

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hide Bubble",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = RoseCoral,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(RoseCoral.copy(alpha = 0.16f))
                    .border(1.dp, RoseCoral.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .clickable(onClick = onStopOverlay)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Text(
                text = "R Space • v1.0",
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextSecondary
            )
        }
    }
}

@Composable
private fun OverlayCircleGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0x16FFFFFF))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ActionGrid(items: List<QuickActionItem>) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp),
        contentPadding = PaddingValues(2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items) { item ->
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "overlay_tile_scale"
            )
            Column(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = Color(0x14FFFFFF),
                        isPressed = isPressed
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = item.onClick
                    )
                    .padding(vertical = 9.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LiquidGlassSquircleIcon(
                    icon = item.icon,
                    contentDescription = item.label,
                    accent = item.accent,
                    size = 36.dp,
                    iconSize = 19.dp,
                    cornerRadius = 12.dp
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
