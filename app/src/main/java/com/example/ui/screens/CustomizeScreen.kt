package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.OverlaySettings
import com.example.overlay.FloatingBubbleButton
import com.example.system.DeviceControlHelper
import com.example.system.PermissionHelper
import com.example.system.PermissionStatus
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSquircleIcon
import com.example.ui.theme.LiquidGlassSwitch
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.liquidGlassSliderColors
import com.example.ui.theme.liquidGlassSurface
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    settings: OverlaySettings,
    permissions: PermissionStatus,
    onBubbleSizeChange: (Float) -> Unit,
    onBubbleOpacityChange: (Float) -> Unit,
    onSnapToEdgeChange: (Boolean) -> Unit,
    onAccentHexChange: (String) -> Unit,
    onBubbleStyleChange: (String) -> Unit,
    onEdgeWidthChange: (Float) -> Unit,
    onEdgeHeightChange: (Float) -> Unit,
    onDoubleTapActionChange: (String) -> Unit,
    onLongPressActionChange: (String) -> Unit,
    onTogglePinnedApp: (String) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onOpenDeveloper: () -> Unit
) {
    val context = LocalContext.current
    val installedApps = remember { DeviceControlHelper.getInstalledLauncherApps(context) }
    val accentOptions = listOf("#38BDF8", "#818CF8", "#34D399", "#FB7185", "#FBBF24", "#FFFFFF")
    val doubleTapOptions = listOf(
        "CROP_TO_AI" to "Crop to AI",
        "BROWSER" to "Mini Browser",
        "SCREEN_TRANSLATE" to "Translate",
        "NONE" to "Nonaktif"
    )
    val longPressOptions = listOf(
        "HIDE_BUBBLE" to "Sembunyikan",
        "HOME" to "Home",
        "SCREENSHOT" to "Screenshot",
        "NONE" to "Nonaktif"
    )
    val accentColor = remember(settings.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(settings.accentHex)) }.getOrDefault(CyanElectric)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Tampilan & Mode Bubble", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            LiquidGlassCard(
                cornerRadius = 26.dp,
                accentGlow = accentColor,
                contentPadding = PaddingValues(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tintColor = Color(0x66060913)
                        )
                        .padding(horizontal = if (settings.bubbleStyle == "EDGE_HANDLE") 0.dp else 12.dp),
                    contentAlignment = if (settings.bubbleStyle == "EDGE_HANDLE") {
                        Alignment.CenterEnd
                    } else {
                        Alignment.Center
                    }
                ) {
                    FloatingBubbleButton(
                        settings = settings,
                        onTap = {},
                        onDrag = { _, _ -> },
                        onDragEnd = {}
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Mode Tampilan Mengambang", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassChip(
                        selected = settings.bubbleStyle != "EDGE_HANDLE",
                        onClick = { onBubbleStyleChange("BUBBLE") },
                        label = "Floating Bubble",
                        accent = accentColor,
                        modifier = Modifier.testTag("style_bubble_chip")
                    )
                    LiquidGlassChip(
                        selected = settings.bubbleStyle == "EDGE_HANDLE",
                        onClick = { onBubbleStyleChange("EDGE_HANDLE") },
                        label = "Edge Panel Tipis",
                        accent = accentColor,
                        modifier = Modifier.testTag("style_edge_chip")
                    )
                }

                Spacer(Modifier.height(12.dp))
                if (settings.bubbleStyle == "EDGE_HANDLE") {
                    Text(
                        text = "Lebar Edge Panel: ${settings.edgeWidthDp.roundToInt()} dp",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = settings.edgeWidthDp,
                        onValueChange = onEdgeWidthChange,
                        valueRange = 4f..20f,
                        colors = liquidGlassSliderColors(accentColor),
                        modifier = Modifier.testTag("edge_width_slider")
                    )
                    Text(
                        text = "Panjang Edge Panel: ${settings.edgeHeightDp.roundToInt()} dp",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = settings.edgeHeightDp,
                        onValueChange = onEdgeHeightChange,
                        valueRange = 36f..140f,
                        colors = liquidGlassSliderColors(accentColor),
                        modifier = Modifier.testTag("edge_height_slider")
                    )
                } else {
                    Text(
                        text = "Ukuran Bubble: ${settings.bubbleSizeDp.roundToInt()} dp",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = settings.bubbleSizeDp,
                        onValueChange = onBubbleSizeChange,
                        valueRange = 42f..76f,
                        colors = liquidGlassSliderColors(accentColor),
                        modifier = Modifier.testTag("bubble_size_slider")
                    )
                }

                Text(
                    text = "Transparansi: ${(settings.bubbleOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = settings.bubbleOpacity,
                    onValueChange = onBubbleOpacityChange,
                    valueRange = 0.35f..1.0f,
                    colors = liquidGlassSliderColors(accentColor),
                    modifier = Modifier.testTag("bubble_opacity_slider")
                )

                Text("Warna Aksen", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    accentOptions.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val selected = settings.accentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        if (hex.equals("#FFFFFF", ignoreCase = true)) CyanElectric else Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.30f)
                                    },
                                    shape = CircleShape
                                )
                                .clickable { onAccentHexChange(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected $hex",
                                    tint = MidnightBlack,
                                    modifier = Modifier.size(16.dp)
                                )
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
                    Text("Tempel ke Tepi Layar", style = MaterialTheme.typography.bodyMedium)
                    LiquidGlassSwitch(
                        checked = settings.snapToEdge,
                        onCheckedChange = onSnapToEdgeChange,
                        activeColor = accentColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Obsidian Liquid Dark Theme", style = MaterialTheme.typography.bodyMedium)
                    LiquidGlassSwitch(
                        checked = settings.darkTheme,
                        onCheckedChange = onDarkThemeChange,
                        activeColor = accentColor,
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }
            }
        }

        // Quick Gestures Card
        item {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Text("Gestur Cepat Bubble / Edge Panel", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Text("Ketuk 2x (Double Tap)", style = MaterialTheme.typography.bodySmall, color = CyanElectric)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    doubleTapOptions.forEach { (key, label) ->
                        LiquidGlassChip(
                            selected = settings.bubbleDoubleTapAction == key,
                            onClick = { onDoubleTapActionChange(key) },
                            label = label,
                            accent = CyanElectric
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Tekan Lama (Long Press)", style = MaterialTheme.typography.bodySmall, color = EmeraldMint)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    longPressOptions.forEach { (key, label) ->
                        LiquidGlassChip(
                            selected = settings.bubbleLongPressAction == key,
                            onClick = { onLongPressActionChange(key) },
                            label = label,
                            accent = EmeraldMint
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Text("Overlay & Accessibility Controls", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "R Space menggunakan Android Overlay & Accessibility API khusus untuk menampilkan alat mengambang, aksi Assistive Touch, dan Auto Clicker. Tanpa iklan & tanpa pelacakan data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassButton(
                        onClick = {
                            context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                        },
                        outlined = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Layers, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (permissions.overlayGranted) "Overlay ON" else "Grant Overlay", style = MaterialTheme.typography.labelMedium)
                    }
                    LiquidGlassButton(
                        onClick = {
                            context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                        },
                        outlined = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AccessibilityNew, null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (permissions.accessibilityEnabled) "A11y ON" else "Enable A11y", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // About Developer Shortcut Card
        item {
            LiquidGlassCard(
                cornerRadius = 24.dp,
                accentGlow = CyanElectric,
                contentPadding = PaddingValues(14.dp),
                onClick = onOpenDeveloper,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customize_open_developer_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_developer_profile),
                        contentDescription = "Rizki Revandita Pratama",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, CyanElectric, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About Developer",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric
                        )
                        Text(
                            text = "RIZKI REVANDITA PRATAMA",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Web Portofolio • Saluran WA • Sosmed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Buka About Developer",
                        tint = CyanElectric
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pin App Shortcuts", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${settings.pinnedPackages.size} pinned",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanElectric
                )
            }
        }

        items(installedApps.take(25), key = { it.packageName }) { app ->
            val isPinned = settings.pinnedPackages.contains(app.packageName)
            LiquidGlassCard(
                cornerRadius = 18.dp,
                accentGlow = if (isPinned) EmeraldMint else null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = { onTogglePinnedApp(app.packageName) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassSquircleIcon(
                        icon = Icons.Rounded.Apps,
                        contentDescription = null,
                        accent = if (isPinned) EmeraldMint else CyanElectric,
                        size = 38.dp,
                        iconSize = 19.dp,
                        cornerRadius = 12.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isPinned) {
                        Icon(Icons.Rounded.Check, "Pinned", tint = EmeraldMint)
                    }
                }
            }
        }
    }
}
