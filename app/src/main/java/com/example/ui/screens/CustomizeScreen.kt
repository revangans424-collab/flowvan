package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.OverlaySettings
import com.example.overlay.FloatingBubbleButton
import com.example.system.DeviceControlHelper
import com.example.system.PermissionHelper
import com.example.system.PermissionStatus
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianBackground
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    settings: OverlaySettings,
    permissions: PermissionStatus,
    onBubbleSizeChange: (Float) -> Unit,
    onBubbleOpacityChange: (Float) -> Unit,
    onSnapToEdgeChange: (Boolean) -> Unit,
    onAccentHexChange: (String) -> Unit,
    onTogglePinnedApp: (String) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val installedApps = remember { DeviceControlHelper.getInstalledLauncherApps(context) }
    val accentOptions = listOf("#38BDF8", "#818CF8", "#34D399", "#FB7185", "#FBBF24")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Floating Bubble Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        FloatingBubbleButton(
                            settings = settings,
                            onTap = {},
                            onDrag = { _, _ -> },
                            onDragEnd = {}
                        )
                    }

                    Column {
                        Text(
                            text = "Bubble Size: ${settings.bubbleSizeDp.roundToInt()} dp",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = settings.bubbleSizeDp,
                            onValueChange = onBubbleSizeChange,
                            valueRange = 42f..76f,
                            modifier = Modifier.testTag("bubble_size_slider")
                        )
                    }

                    Column {
                        Text(
                            text = "Opacity: ${(settings.bubbleOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = settings.bubbleOpacity,
                            onValueChange = onBubbleOpacityChange,
                            valueRange = 0.35f..1.0f,
                            modifier = Modifier.testTag("bubble_opacity_slider")
                        )
                    }

                    Text("Bubble Accent Color", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        accentOptions.forEach { hex ->
                            val color = Color(android.graphics.Color.parseColor(hex))
                            val selected = settings.accentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onAccentHexChange(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected $hex",
                                        tint = ObsidianBackground,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Snap Bubble to Screen Edge", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.snapToEdge,
                            onCheckedChange = onSnapToEdgeChange
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Obsidian Dark Theme", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.darkTheme,
                            onCheckedChange = onDarkThemeChange,
                            modifier = Modifier.testTag("dark_theme_switch")
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Overlay & Accessibility Controls", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "VanFlow uses Android Overlay & Accessibility APIs strictly to render floating tools, trigger Assistive Touch actions, and perform Auto Clicker gestures. No data is sold or tracked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Layers, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (permissions.overlayGranted) "Overlay ON" else "Grant Overlay")
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AccessibilityNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (permissions.accessibilityEnabled) "A11y ON" else "Enable A11y")
                        }
                    }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onTogglePinnedApp(app.packageName) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = if (isPinned) EmeraldMint else CyanElectric,
                    modifier = Modifier.size(22.dp)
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
