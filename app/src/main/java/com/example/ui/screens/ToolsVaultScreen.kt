package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.capture.ScreenCaptureCoordinator
import com.example.data.local.AutoClickerProfileEntity
import com.example.data.local.ColorSwatchEntity
import com.example.data.local.FloatingNoteEntity
import com.example.data.local.ScanRecordEntity
import com.example.overlay.evaluateCalculatorExpression
import com.example.service.VanFlowOverlayService
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral

@Composable
fun ToolsVaultScreen(
    initialSubTab: Int,
    cameraGranted: Boolean,
    overlayGranted: Boolean,
    notes: List<FloatingNoteEntity>,
    swatches: List<ColorSwatchEntity>,
    scans: List<ScanRecordEntity>,
    clickerProfiles: List<AutoClickerProfileEntity>,
    summarizingScanId: Long?,
    onRefreshPermissions: () -> Unit,
    onSaveNote: (String, String) -> Unit,
    onTogglePinNote: (FloatingNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSaveSwatch: (String, String, String) -> Unit,
    onDeleteSwatch: (Long) -> Unit,
    onQrDetected: (String) -> Unit,
    onCaptureDocument: (android.graphics.Bitmap, Boolean) -> Unit,
    onPickDocumentUri: (Uri, Boolean) -> Unit,
    onDeleteScan: (Long) -> Unit,
    onSaveClickerProfile: (String, String, Long) -> Unit,
    onDeleteClickerProfile: (Long) -> Unit
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 4)) }
    val tabs = listOf(
        "Scanner" to Icons.Rounded.DocumentScanner,
        "Notes" to Icons.Rounded.EditNote,
        "Colors" to Icons.Rounded.Colorize,
        "Clicker" to Icons.Rounded.AdsClick,
        "Calc & Web" to Icons.Rounded.Calculate
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tabs) { index, (label, icon) ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("tools_subtab_$index"),
                    label = { Text(label) },
                    leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        when (selectedTab) {
            0 -> ScannerSubScreen(
                cameraGranted = cameraGranted,
                scans = scans,
                summarizingScanId = summarizingScanId,
                onRefreshPermissions = onRefreshPermissions,
                onQrDetected = onQrDetected,
                onCaptureDocument = onCaptureDocument,
                onPickDocumentUri = onPickDocumentUri,
                onDeleteScan = onDeleteScan
            )

            1 -> NotesSubScreen(
                notes = notes,
                overlayGranted = overlayGranted,
                onSaveNote = onSaveNote,
                onTogglePinNote = onTogglePinNote,
                onDeleteNote = onDeleteNote
            )

            2 -> ColorsSubScreen(
                swatches = swatches,
                overlayGranted = overlayGranted,
                onSaveSwatch = onSaveSwatch,
                onDeleteSwatch = onDeleteSwatch
            )

            3 -> AutoClickerSubScreen(
                profiles = clickerProfiles,
                overlayGranted = overlayGranted,
                onSaveProfile = onSaveClickerProfile,
                onDeleteProfile = onDeleteClickerProfile
            )

            4 -> CalcAndWebSubScreen()
        }
    }
}

@Composable
private fun NotesSubScreen(
    notes: List<FloatingNoteEntity>,
    overlayGranted: Boolean,
    onSaveNote: (String, String) -> Unit,
    onTogglePinNote: (FloatingNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("New Sticky Note", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(
                            onClick = {
                                if (!overlayGranted) {
                                    context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                                } else {
                                    VanFlowOverlayService.start(context)
                                    OverlayBridge.setActiveTool(FloatingToolMode.NOTES)
                                }
                            }
                        ) {
                            Text("Float Note")
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Content or checklist") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_content_input")
                    )
                    Button(
                        onClick = {
                            if (title.isBlank() && content.isBlank()) return@Button
                            onSaveNote(title.trim().ifEmpty { "Note" }, content.trim())
                            title = ""
                            content = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_note_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Note")
                    }
                }
            }
        }

        items(notes, key = { it.id }) { note ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (note.isPinned) AmberGold else MaterialTheme.colorScheme.onSurface
                        )
                        if (note.content.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onTogglePinNote(note) }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            "Pin note",
                            tint = if (note.isPinned) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteNote(note.id) }) {
                        Icon(Icons.Rounded.Delete, "Delete note", tint = RoseCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorsSubScreen(
    swatches: List<ColorSwatchEntity>,
    overlayGranted: Boolean,
    onSaveSwatch: (String, String, String) -> Unit,
    onDeleteSwatch: (Long) -> Unit
) {
    val context = LocalContext.current
    var r by remember { mutableIntStateOf(56) }
    var g by remember { mutableIntStateOf(189) }
    var b by remember { mutableIntStateOf(248) }
    val hex = String.format("#%02X%02X%02X", r, g, b)
    val rgbStr = "rgb($r, $g, $b)"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(AndroidColor.rgb(r, g, b)))
                                .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hex, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                            Text(rgbStr, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { DeviceControlHelper.copyToClipboard(context, "HEX", hex) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy HEX", tint = CyanElectric)
                        }
                    }

                    Text("R: $r", style = MaterialTheme.typography.labelSmall)
                    Slider(value = r.toFloat(), onValueChange = { r = it.toInt() }, valueRange = 0f..255f)
                    Text("G: $g", style = MaterialTheme.typography.labelSmall)
                    Slider(value = g.toFloat(), onValueChange = { g = it.toInt() }, valueRange = 0f..255f)
                    Text("B: $b", style = MaterialTheme.typography.labelSmall)
                    Slider(value = b.toFloat(), onValueChange = { b = it.toInt() }, valueRange = 0f..255f)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveSwatch(hex, rgbStr, "Custom Swatch") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Color")
                        }
                        OutlinedButton(
                            onClick = {
                                if (!overlayGranted) {
                                    context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                                } else {
                                    VanFlowOverlayService.start(context)
                                    ScreenCaptureCoordinator.launchCapture(
                                        context = context,
                                        purpose = CapturePurpose.COLOR_PICKER,
                                        minimizeCurrentApp = true
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Colorize, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Screen")
                        }
                    }
                }
            }
        }

        items(swatches, key = { it.id }) { swatch ->
            val colorInt = runCatching { AndroidColor.parseColor(swatch.hex) }.getOrDefault(AndroidColor.CYAN)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(colorInt))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(swatch.hex, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        Text("${swatch.label} • ${swatch.rgb}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { DeviceControlHelper.copyToClipboard(context, "HEX", swatch.hex) }) {
                        Icon(Icons.Rounded.ContentCopy, "Copy", tint = CyanElectric)
                    }
                    IconButton(onClick = { onDeleteSwatch(swatch.id) }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = RoseCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoClickerSubScreen(
    profiles: List<AutoClickerProfileEntity>,
    overlayGranted: Boolean,
    onSaveProfile: (String, String, Long) -> Unit,
    onDeleteProfile: (Long) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("MULTI") }
    var intervalMs by remember { mutableStateOf(350L) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Auto Clicker & Gesture Profiles", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile name (e.g. Fast Tap)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SINGLE", "MULTI", "SWIPE").forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = { mode = m },
                                label = { Text(m) }
                            )
                        }
                    }
                    Text("Interval: ${intervalMs}ms", fontFamily = JetBrainsMonoFontFamily)
                    Slider(
                        value = intervalMs.toFloat(),
                        onValueChange = { intervalMs = it.toLong() },
                        valueRange = 50f..2000f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSaveProfile(
                                    name.trim().ifEmpty { "$mode ${intervalMs}ms" },
                                    mode,
                                    intervalMs
                                )
                                name = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Preset")
                        }
                        Button(
                            onClick = {
                                OverlayBridge.setClickerIntervalMs(intervalMs)
                                if (!overlayGranted) {
                                    context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                                } else {
                                    VanFlowOverlayService.start(context)
                                    OverlayBridge.setActiveTool(FloatingToolMode.AUTO_CLICKER)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = ObsidianBackground
                            )
                        ) {
                            Icon(Icons.Rounded.AdsClick, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Launch Bar")
                        }
                    }
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${profile.mode} • ${profile.intervalMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric
                        )
                    }
                    OutlinedButton(onClick = {
                        OverlayBridge.setClickerIntervalMs(profile.intervalMs)
                        if (!overlayGranted) {
                            context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                        } else {
                            VanFlowOverlayService.start(context)
                            OverlayBridge.setActiveTool(FloatingToolMode.AUTO_CLICKER)
                        }
                    }) {
                        Text("Load")
                    }
                    IconButton(onClick = { onDeleteProfile(profile.id) }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = RoseCoral)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CalcAndWebSubScreen() {
    val context = LocalContext.current
    var showBrowser by remember { mutableStateOf(false) }
    var expr by remember { mutableStateOf("") }
    var calcResult by remember { mutableStateOf("0") }
    var urlInput by remember { mutableStateOf("https://www.google.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showBrowser,
                onClick = { showBrowser = false },
                label = { Text("Calculator") },
                leadingIcon = { Icon(Icons.Rounded.Calculate, null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = showBrowser,
                onClick = { showBrowser = true },
                label = { Text("Mini Browser") },
                leadingIcon = { Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp)) }
            )
        }

        if (!showBrowser) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianBackground)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = expr.ifEmpty { "0" },
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color(0xFF94A3B8)
                        )
                        Text(
                            text = calcResult,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanElectric
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val keys = listOf(
                        listOf("C", "⌫", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "−"),
                        listOf("1", "2", "3", "+"),
                        listOf("0", ".", "=", "Copy")
                    )
                    keys.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { k ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when (k) {
                                                "=" -> CyanElectric
                                                "÷", "×", "−", "+", "%" -> IndigoElectric.copy(alpha = 0.28f)
                                                "C" -> RoseCoral.copy(alpha = 0.25f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .clickable {
                                            when (k) {
                                                "C" -> {
                                                    expr = ""
                                                    calcResult = "0"
                                                }
                                                "⌫" -> {
                                                    if (expr.isNotEmpty()) {
                                                        expr = expr.dropLast(1)
                                                        calcResult = evaluateCalculatorExpression(expr)
                                                    }
                                                }
                                                "=" -> {
                                                    calcResult = evaluateCalculatorExpression(expr)
                                                    if (calcResult != "Error") expr = calcResult
                                                }
                                                "Copy" -> DeviceControlHelper.copyToClipboard(context, "Calc", calcResult)
                                                else -> {
                                                    expr += k
                                                    val preview = evaluateCalculatorExpression(expr)
                                                    if (preview != "Error") calcResult = preview
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = k,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (k == "=") ObsidianBackground else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { webViewRef?.goBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val dest = urlInput.trim().let {
                        when {
                            it.startsWith("http://") || it.startsWith("https://") -> it
                            it.contains(".") && !it.contains(" ") -> "https://$it"
                            else -> "https://www.google.com/search?q=${Uri.encode(it)}"
                        }
                    }
                    urlInput = dest
                    webViewRef?.loadUrl(dest)
                }) {
                    Icon(Icons.Rounded.Refresh, "Go", tint = CyanElectric)
                }
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) urlInput = url
                            }
                        }
                        loadUrl(urlInput)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            )
        }
    }
}
