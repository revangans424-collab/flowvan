package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.capture.ScreenCaptureCoordinator
import com.example.capture.ScreenCaptureCoordinator.findActivity
import com.example.service.VanFlowOverlayService
import com.example.system.CapturePurpose
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.system.PermissionStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.RoseCoral

private data class ToolTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun CockpitScreen(
    permissions: PermissionStatus,
    isOverlayRunning: Boolean,
    onRefreshPermissions: () -> Unit,
    onNavigateToAi: (Int) -> Unit,
    onNavigateToToolTab: (Int) -> Unit
) {
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    fun ensureOverlayAndLaunch(
        mode: FloatingToolMode? = null,
        capture: CapturePurpose? = null,
        minimizeApp: Boolean = false
    ) {
        if (!permissions.overlayGranted) {
            Toast.makeText(
                context,
                "Grant 'Display over other apps' permission to launch floating tools",
                Toast.LENGTH_SHORT
            ).show()
            context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
            return
        }
        if (!isOverlayRunning) {
            VanFlowOverlayService.start(context)
        }
        if (capture != null) {
            ScreenCaptureCoordinator.launchCapture(
                context = context,
                purpose = capture,
                minimizeCurrentApp = minimizeApp
            )
        } else if (mode != null) {
            if (minimizeApp) {
                context.findActivity()?.moveTaskToBack(true)
            }
            OverlayBridge.setActiveTool(mode)
        }
    }

    val toolTiles = listOf(
        ToolTile(
            id = "ask_ai",
            title = "Ask AI (Mini)",
            subtitle = "Floating Mini-Browser AI",
            icon = Icons.Rounded.AutoAwesome,
            accent = CyanElectric,
            onClick = {
                ensureOverlayAndLaunch(mode = FloatingToolMode.BROWSER, minimizeApp = true)
            }
        ),
        ToolTile(
            id = "crop_ai",
            title = "Crop to AI",
            subtitle = "Circle screen → Mini Browser",
            icon = Icons.Rounded.Crop,
            accent = IndigoElectric,
            onClick = { ensureOverlayAndLaunch(capture = CapturePurpose.CROP_TO_AI, minimizeApp = true) }
        ),
        ToolTile(
            id = "screen_translate",
            title = "Screen Translate",
            subtitle = "Manga, web & apps",
            icon = Icons.Rounded.Translate,
            accent = EmeraldMint,
            onClick = {
                if (permissions.overlayGranted) {
                    ensureOverlayAndLaunch(capture = CapturePurpose.CROP_TO_TRANSLATE, minimizeApp = true)
                } else {
                    onNavigateToAi(1)
                }
            }
        ),
        ToolTile(
            id = "subtitle_translate",
            title = "Subtitle Mode",
            subtitle = "Video caption overlay",
            icon = Icons.Rounded.Subtitles,
            accent = EmeraldMint,
            onClick = {
                if (permissions.overlayGranted) ensureOverlayAndLaunch(mode = FloatingToolMode.SUBTITLE_TRANSLATE, minimizeApp = true)
                else onNavigateToAi(1)
            }
        ),
        ToolTile(
            id = "auto_clicker",
            title = "Auto Clicker",
            subtitle = "Tap, hold & swipe",
            icon = Icons.Rounded.AdsClick,
            accent = AmberGold,
            onClick = {
                if (permissions.overlayGranted) ensureOverlayAndLaunch(mode = FloatingToolMode.AUTO_CLICKER, minimizeApp = true)
                else onNavigateToToolTab(3)
            }
        ),
        ToolTile(
            id = "assistive_touch",
            title = "Assistive Touch",
            subtitle = "Back, home, lock, vol",
            icon = Icons.Rounded.TouchApp,
            accent = CyanElectric,
            onClick = { ensureOverlayAndLaunch(mode = FloatingToolMode.MENU) }
        ),
        ToolTile(
            id = "floating_browser",
            title = "Mini Browser",
            subtitle = "Search & AI browse",
            icon = Icons.Rounded.Public,
            accent = IndigoElectric,
            onClick = {
                ensureOverlayAndLaunch(mode = FloatingToolMode.BROWSER, minimizeApp = true)
            }
        ),
        ToolTile(
            id = "floating_notes",
            title = "Floating Notes",
            subtitle = "Sticky synced notes",
            icon = Icons.Rounded.EditNote,
            accent = AmberGold,
            onClick = {
                if (permissions.overlayGranted) ensureOverlayAndLaunch(mode = FloatingToolMode.NOTES)
                else onNavigateToToolTab(1)
            }
        ),
        ToolTile(
            id = "calculator",
            title = "Calculator",
            subtitle = "Floating expression",
            icon = Icons.Rounded.Calculate,
            accent = IndigoElectric,
            onClick = {
                if (permissions.overlayGranted) ensureOverlayAndLaunch(mode = FloatingToolMode.CALCULATOR)
                else onNavigateToToolTab(4)
            }
        ),
        ToolTile(
            id = "color_picker",
            title = "Color Picker",
            subtitle = "Sample screen HEX",
            icon = Icons.Rounded.Colorize,
            accent = RoseCoral,
            onClick = {
                if (permissions.overlayGranted) ensureOverlayAndLaunch(capture = CapturePurpose.COLOR_PICKER, minimizeApp = true)
                else onNavigateToToolTab(2)
            }
        ),
        ToolTile(
            id = "draw_screen",
            title = "Draw on Screen",
            subtitle = "Annotate & share",
            icon = Icons.Rounded.Brush,
            accent = RoseCoral,
            onClick = { ensureOverlayAndLaunch(mode = FloatingToolMode.DRAW_ON_SCREEN) }
        ),
        ToolTile(
            id = "doc_scanner",
            title = "Doc & QR Scan",
            subtitle = "PDF, JPG & AI summary",
            icon = Icons.Rounded.DocumentScanner,
            accent = EmeraldMint,
            onClick = { onNavigateToToolTab(0) }
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner + Master Floating Bubble Control
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vanflow_hero),
                        contentDescription = "R Space command cockpit background",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xCC070B14),
                                        Color(0xE60F172A)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(EmeraldMint.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = EmeraldMint,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "PRO UNLOCKED • NO ADS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldMint
                                )
                            }
                            Text(
                                text = if (isOverlayRunning) "ACTIVE" else "STANDBY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverlayRunning) CyanElectric else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column {
                            Text(
                                text = "R Space",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Text(
                                text = "Floating AI, Screen Translate, Assistive Touch & Automation",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x991E293B))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Floating Bubble",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isOverlayRunning) "Bubble is floating over apps"
                                    else "Tap switch to launch overlay",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Switch(
                                checked = isOverlayRunning,
                                onCheckedChange = { wantOn ->
                                    if (wantOn) {
                                        if (!permissions.overlayGranted) {
                                            context.startActivity(
                                                PermissionHelper.buildOverlaySettingsIntent(context)
                                            )
                                        } else {
                                            VanFlowOverlayService.start(context)
                                        }
                                    } else {
                                        VanFlowOverlayService.stop(context)
                                    }
                                },
                                modifier = Modifier.testTag("master_bubble_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF070B14),
                                    checkedTrackColor = CyanElectric
                                )
                            )
                        }
                    }
                }
            }
        }

        // System Permissions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "System Permissions",
                    style = MaterialTheme.typography.titleMedium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        PermissionCard(
                            title = "Overlay",
                            granted = permissions.overlayGranted,
                            icon = Icons.Rounded.Layers,
                            tag = "perm_overlay_button",
                            onClick = {
                                context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                            }
                        )
                    }
                    item {
                        PermissionCard(
                            title = "Accessibility",
                            granted = permissions.accessibilityEnabled,
                            icon = Icons.Rounded.AccessibilityNew,
                            tag = "perm_a11y_button",
                            onClick = {
                                context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                            }
                        )
                    }
                    item {
                        PermissionCard(
                            title = "Camera",
                            granted = permissions.cameraGranted,
                            icon = Icons.Rounded.CameraAlt,
                            tag = "perm_camera_button",
                            onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item {
                            PermissionCard(
                                title = "Notifications",
                                granted = permissions.notificationsGranted,
                                icon = Icons.Rounded.NotificationsActive,
                                tag = "perm_notif_button",
                                onClick = {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 12-Tool Launchpad
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All-in-One Toolkit",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "12 Pro Tools Free",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanElectric
                )
            }
        }

        items(toolTiles.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_tile_${tile.id}")
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = tile.onClick)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tile.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tile.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { ensureOverlayAndLaunch(mode = FloatingToolMode.MENU) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_floating_hub_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Open Floating Command Menu",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    granted: Boolean,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    val accent = if (granted) EmeraldMint else AmberGold
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .width(136.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, title, tint = accent, modifier = Modifier.size(20.dp))
                if (granted) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        "Granted",
                        tint = EmeraldMint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
            Text(
                text = if (granted) "Ready" else "Tap to grant",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}
