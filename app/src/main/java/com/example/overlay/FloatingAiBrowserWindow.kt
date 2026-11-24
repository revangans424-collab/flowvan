package com.example.overlay

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.AiChatMessage
import com.example.ai.VanFlowAiRepository
import com.example.capture.CropShareHelper
import com.example.capture.ScreenCaptureCoordinator
import com.example.data.preferences.BrowserBookmark
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassSquircleIcon
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassSliderColors
import com.example.ui.theme.liquidGlassSurface
import com.example.ui.theme.liquidGlassTextFieldColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class MiniBrowserPreset(val label: String, val url: String?) {
    GOOGLE_AI("Google AI", "https://www.google.com/?udm=50"),
    PERPLEXITY("Perplexity", "https://www.perplexity.ai"),
    CHATGPT("ChatGPT", "https://chatgpt.com"),
    LENS_WEB("Lens Web", "https://lens.google.com"),
    WIKIPEDIA("Wikipedia", "https://id.wikipedia.org"),
    KBBI("KBBI", "https://kbbi.kemdikbud.go.id"),
    GEMINI_INSTANT("Gemini Instan", null),
    GOOGLE("Google", "https://www.google.com")
}

private data class BrowserTab(
    val id: Int,
    val title: String,
    val url: String,
    val isGeminiInstant: Boolean = false
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FloatingAiBrowserWindow(
    aiRepository: VanFlowAiRepository,
    initialQuery: String?,
    croppedBitmap: Bitmap?,
    cropUri: Uri?,
    cropAttachVersion: Int,
    customBookmarks: List<BrowserBookmark> = emptyList(),
    onToggleBookmark: (title: String, url: String) -> Unit = { _, _ -> },
    onMinimizedChange: (Boolean) -> Unit = {},
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val startUrl = remember(initialQuery) {
        when {
            initialQuery.isNullOrBlank() -> MiniBrowserPreset.GOOGLE_AI.url!!
            initialQuery.startsWith("http") -> initialQuery
            else -> "https://www.google.com/search?q=${Uri.encode(initialQuery)}"
        }
    }

    val tabs = remember {
        mutableStateListOf(BrowserTab(id = 1, title = "Google AI", url = startUrl))
    }
    var activeTabId by remember { mutableIntStateOf(1) }
    var nextTabId by remember { mutableIntStateOf(2) }
    val webViews = remember { mutableStateMapOf<Int, WebView>() }

    DisposableEffect(Unit) {
        onDispose {
            webViews.values.forEach { wv ->
                runCatching { wv.destroy() }
            }
            webViews.clear()
        }
    }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember(activeTabId) { mutableStateOf(activeTab.url) }

    var isMinimized by remember { mutableStateOf(false) }
    var windowWidthDp by remember { mutableFloatStateOf(342f) }
    var windowHeightDp by remember { mutableFloatStateOf(500f) }
    var windowAlpha by remember { mutableFloatStateOf(1.0f) }
    var showOpacitySlider by remember { mutableStateOf(false) }

    var cropBase64 by remember(cropAttachVersion, croppedBitmap) { mutableStateOf<String?>(null) }
    val readyTabIds = remember { mutableStateMapOf<Int, Boolean>() }
    var injectedCropVersion by remember { mutableIntStateOf(-1) }

    // Gemini instant tab state (login-free fallback inside mini browser)
    val instantMessages = remember { mutableStateListOf<AiChatMessage>() }
    var instantInput by remember { mutableStateOf("") }
    var instantStreaming by remember { mutableStateOf("") }
    var instantLoading by remember { mutableStateOf(false) }
    var instantError by remember { mutableStateOf<String?>(null) }

    val currentCropUri by rememberUpdatedState(cropUri)

    LaunchedEffect(cropAttachVersion, croppedBitmap) {
        cropBase64 = if (croppedBitmap != null) {
            withContext(Dispatchers.Default) {
                CropShareHelper.bitmapToJpegBase64(croppedBitmap)
            }
        } else {
            null
        }
    }

    fun updateActiveTab(transform: (BrowserTab) -> BrowserTab) {
        val idx = tabs.indexOfFirst { it.id == activeTabId }
        if (idx >= 0) {
            tabs[idx] = transform(tabs[idx])
        }
    }

    fun navigateActiveTab(targetTitle: String?, targetUrl: String?, isInstant: Boolean = false) {
        if (isInstant) {
            updateActiveTab { it.copy(title = "Gemini Instan", isGeminiInstant = true) }
            return
        }
        val url = targetUrl ?: return
        val label = targetTitle ?: runCatching { Uri.parse(url).host?.removePrefix("www.") ?: "Web" }
            .getOrDefault("Web")
        urlInput = url
        readyTabIds[activeTabId] = false
        injectedCropVersion = -1
        updateActiveTab { it.copy(title = label, url = url, isGeminiInstant = false) }
        webViews[activeTabId]?.loadUrl(url)
    }

    fun openNewTab(title: String = "Google AI", url: String = MiniBrowserPreset.GOOGLE_AI.url!!) {
        val newId = nextTabId++
        tabs.add(BrowserTab(id = newId, title = title, url = url))
        activeTabId = newId
        urlInput = url
    }

    fun closeTab(tabId: Int) {
        if (tabs.size <= 1) return
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        tabs.removeAt(idx)
        webViews.remove(tabId)?.let { runCatching { it.destroy() } }
        readyTabIds.remove(tabId)
        if (activeTabId == tabId) {
            val next = tabs[idx.coerceAtMost(tabs.lastIndex)]
            activeTabId = next.id
            urlInput = next.url
        }
    }

    fun injectCroppedPhotoIntoWebView(view: WebView?, b64: String?) {
        if (view == null || b64.isNullOrBlank()) return
        val js = """
            (function() {
                try {
                    var b64 = "$b64";
                    var byteChars = atob(b64);
                    var byteNums = new Array(byteChars.length);
                    for (var i = 0; i < byteChars.length; i++) {
                        byteNums[i] = byteChars.charCodeAt(i);
                    }
                    var blob = new Blob([new Uint8Array(byteNums)], { type: 'image/jpeg' });
                    var file = new File([blob], 'rspace_crop.jpg', { type: 'image/jpeg' });
                    var dt = new DataTransfer();
                    dt.items.add(file);

                    var fileInput = document.querySelector('input[type="file"][accept*="image"]') ||
                        document.querySelector('input[type="file"]');
                    if (fileInput) {
                        fileInput.files = dt.files;
                        fileInput.dispatchEvent(new Event('change', { bubbles: true }));
                        return 'OK_INPUT';
                    }

                    var target = document.querySelector('#prompt-textarea, textarea, [contenteditable="true"], input[type="search"], input[type="text"]');
                    if (target) {
                        target.focus();
                        var pasteEvent = new ClipboardEvent('paste', {
                            bubbles: true,
                            cancelable: true,
                            clipboardData: dt
                        });
                        target.dispatchEvent(pasteEvent);
                        return 'OK_PASTE';
                    }
                    return 'NO_TARGET';
                } catch (err) {
                    return 'ERR:' + err.message;
                }
            })();
        """.trimIndent()
        view.evaluateJavascript(js, null)
    }

    val isCurrentTabReady = readyTabIds[activeTabId] == true
    val activeWebView = webViews[activeTabId]

    LaunchedEffect(isCurrentTabReady, cropAttachVersion, cropBase64, activeWebView, activeTab.isGeminiInstant) {
        val b64 = cropBase64
        if (isCurrentTabReady && b64 != null && activeWebView != null && !activeTab.isGeminiInstant && injectedCropVersion != cropAttachVersion) {
            injectedCropVersion = cropAttachVersion
            kotlinx.coroutines.delay(250L)
            injectCroppedPhotoIntoWebView(activeWebView, b64)
        }
    }

    fun runGeminiInstant(promptText: String) {
        if (instantLoading) return
        val q = promptText.trim().ifEmpty { "Jelaskan atau selesaikan isi gambar hasil crop ini dengan singkat dan jelas." }
        instantError = null
        instantStreaming = ""
        instantLoading = true
        val history = instantMessages.toList()
        val img = croppedBitmap
        instantMessages += AiChatMessage(isUser = true, text = q, hasImage = img != null)
        scope.launch {
            try {
                aiRepository.streamAskAi(history, q, img).collect { partial ->
                    instantStreaming = partial
                }
                instantMessages += AiChatMessage(isUser = false, text = instantStreaming)
                instantStreaming = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                instantError = e.localizedMessage ?: "Gagal memproses AI."
            } finally {
                instantLoading = false
            }
        }
    }

    LaunchedEffect(activeTab.isGeminiInstant) {
        if (activeTab.isGeminiInstant &&
            croppedBitmap != null &&
            instantMessages.isEmpty() &&
            !instantLoading
        ) {
            runGeminiInstant("Jelaskan, baca, atau bantu selesaikan konten pada foto crop ini.")
        }
    }

    val isCurrentBookmarked = !activeTab.isGeminiInstant &&
        customBookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }

    val containerShape = RoundedCornerShape(if (isMinimized) 24.dp else 26.dp)

    Box(
        modifier = Modifier
            .then(
                if (isMinimized) {
                    Modifier
                        .width(220.dp)
                        .height(46.dp)
                } else {
                    Modifier
                        .width(windowWidthDp.dp)
                        .height(windowHeightDp.dp)
                }
            )
            .alpha(if (isMinimized) 0.96f else windowAlpha)
            .liquidGlassSurface(
                shape = containerShape,
                isOverlay = true,
                accentGlow = CyanElectric
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isMinimized) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.x, dragAmount.y)
                            }
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CyanElectric)
                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                    )
                    Text(
                        text = "R Space Web",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(CyanElectric.copy(alpha = 0.22f))
                            .border(1.dp, CyanElectric.copy(alpha = 0.5f), CircleShape)
                            .clickable {
                                isMinimized = false
                                onMinimizedChange(false)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.OpenInFull, "Buka Web", tint = CyanElectric, modifier = Modifier.size(15.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(RoseCoral.copy(alpha = 0.18f))
                            .border(1.dp, RoseCoral.copy(alpha = 0.45f), CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, "Tutup Web", tint = RoseCoral, modifier = Modifier.size(15.dp))
                    }
                }
            } else {
                // Header with Drag, Opacity, Minimize & Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color(0x0AFFFFFF)))
                        )
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.x, dragAmount.y)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanElectric.copy(alpha = 0.22f))
                                .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Geser jendela",
                                tint = CyanElectric,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Mini Browser AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showOpacitySlider = !showOpacitySlider },
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (showOpacitySlider) CyanElectric.copy(alpha = 0.22f) else Color(0x16FFFFFF))
                        ) {
                            Icon(
                                Icons.Rounded.Opacity,
                                contentDescription = "Transparansi jendela",
                                tint = if (showOpacitySlider) CyanElectric else SlateTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                isMinimized = true
                                onMinimizedChange(true)
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0x16FFFFFF))
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Minimize ke pill",
                                tint = SlateTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0x16FFFFFF))
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Tutup Mini Browser",
                                tint = SlateTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                if (showOpacitySlider) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x14FFFFFF))
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Opacity ${(windowAlpha * 100).roundToInt()}%",
                            fontSize = 10.sp,
                            color = CyanElectric,
                            modifier = Modifier.width(68.dp)
                        )
                        Slider(
                            value = windowAlpha,
                            onValueChange = { windowAlpha = it.coerceIn(0.40f, 1.0f) },
                            valueRange = 0.40f..1.0f,
                            colors = liquidGlassSliderColors(CyanElectric),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                        )
                    }
                }

                // Multi-Tab Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEach { tab ->
                        val isActive = tab.id == activeTabId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) CyanElectric.copy(alpha = 0.24f) else Color(0x14FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) CyanElectric.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    activeTabId = tab.id
                                    urlInput = tab.url
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tab.title,
                                fontSize = 10.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) Color.White else SlateTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tabs.size > 1) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Tutup tab ${tab.title}",
                                    tint = SlateTextSecondary,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable { closeTab(tab.id) }
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x18FFFFFF))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable { openNewTab() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, "Tab baru", tint = CyanElectric, modifier = Modifier.size(15.dp))
                    }
                }

                // Preset + Custom Bookmarks Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniBrowserPreset.entries.forEach { preset ->
                        val selected = if (preset == MiniBrowserPreset.GEMINI_INSTANT) {
                            activeTab.isGeminiInstant
                        } else {
                            !activeTab.isGeminiInstant && activeTab.url == preset.url
                        }
                        Text(
                            text = preset.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ObsidianBackground else SlateTextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) CyanElectric else Color(0x14FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable {
                                    navigateActiveTab(
                                        targetTitle = preset.label,
                                        targetUrl = preset.url,
                                        isInstant = preset == MiniBrowserPreset.GEMINI_INSTANT
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    customBookmarks.forEach { bm ->
                        val selected = !activeTab.isGeminiInstant &&
                            activeTab.url.equals(bm.url, ignoreCase = true)
                        Text(
                            text = "★ ${bm.title}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) ObsidianBackground else AmberGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) AmberGold else AmberGold.copy(alpha = 0.14f))
                                .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    navigateActiveTab(targetTitle = bm.title, targetUrl = bm.url)
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Attached Cropped Screenshot Strip
                if (croppedBitmap != null || cropUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tintColor = Color(0x18FFFFFF),
                                accentGlow = EmeraldMint
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (croppedBitmap != null) {
                            Image(
                                bitmap = croppedBitmap.asImageBitmap(),
                                contentDescription = "Cropped preview",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Foto crop siap dikirim",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap '+' / Kamera di web, otomatis terisi",
                                fontSize = 10.sp,
                                color = SlateTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!activeTab.isGeminiInstant) {
                            Text(
                                text = "Tempel",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianBackground,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CyanElectric)
                                    .clickable {
                                        injectCroppedPhotoIntoWebView(activeWebView, cropBase64)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        if (cropUri != null) {
                            IconButton(
                                onClick = {
                                    CropShareHelper.sendCropToGoogleAi(context, cropUri, preferDirectGoogle = true)
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ImageSearch,
                                    contentDescription = "Kirim ke Google App / Lens",
                                    tint = IndigoElectric,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { OverlayBridge.clearCropAttachment() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Hapus lampiran crop",
                                tint = SlateTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (!activeTab.isGeminiInstant) {
                    // URL Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        IconButton(onClick = { activeWebView?.goBack() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = SlateTextPrimary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_AI) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Crop, "Crop Screen", tint = IndigoElectric, modifier = Modifier.size(16.dp))
                        }
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = liquidGlassTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                onToggleBookmark(activeTab.title, activeTab.url)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isCurrentBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Simpan bookmark",
                                tint = if (isCurrentBookmarked) AmberGold else SlateTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val dest = urlInput.trim().let {
                                    when {
                                        it.startsWith("http://") || it.startsWith("https://") -> it
                                        it.contains(".") && !it.contains(" ") -> "https://$it"
                                        else -> "https://www.google.com/search?q=${Uri.encode(it)}"
                                    }
                                }
                                navigateActiveTab(targetTitle = null, targetUrl = dest)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, "Go", tint = CyanElectric, modifier = Modifier.size(17.dp))
                        }
                    }
                } else {
                    // Gemini Instant Mode UI
                    Column(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (instantMessages.isEmpty() && !instantLoading) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                tintColor = Color(0x16FFFFFF),
                                                accentGlow = CyanElectric
                                            )
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Gemini Instan (Tanpa Login)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CyanElectric
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Tap Crop Layar di bawah atau ketik pertanyaan langsung.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateTextSecondary
                                        )
                                    }
                                }
                            }
                            items(instantMessages, key = { it.id }) { msg ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .liquidGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                tintColor = if (msg.isUser) IndigoElectric.copy(alpha = 0.28f) else Color(0x16FFFFFF),
                                                accentGlow = if (msg.isUser) IndigoElectric else null
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = SlateTextPrimary)
                                        if (!msg.isUser) {
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(CyanElectric.copy(alpha = 0.14f))
                                                    .clickable { DeviceControlHelper.copyToClipboard(context, "AI", msg.text) }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, null, tint = CyanElectric, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Salin", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                            }
                                        }
                                    }
                                }
                            }
                            if (instantStreaming.isNotEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                tintColor = Color(0x16FFFFFF)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Text(instantStreaming, style = MaterialTheme.typography.bodySmall, color = SlateTextPrimary)
                                    }
                                }
                            }
                            if (instantLoading && instantStreaming.isEmpty()) {
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanElectric)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Menganalisis gambar...", style = MaterialTheme.typography.labelSmall, color = SlateTextSecondary)
                                    }
                                }
                            }
                            if (instantError != null) {
                                item {
                                    Text(instantError ?: "", style = MaterialTheme.typography.bodySmall, color = RoseCoral)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_AI)
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x1CFFFFFF))
                                    .border(1.dp, CyanElectric.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Crop, "Crop Layar", tint = CyanElectric, modifier = Modifier.size(18.dp))
                            }
                            OutlinedTextField(
                                value = instantInput,
                                onValueChange = { instantInput = it },
                                placeholder = { Text("Tanya tentang gambar...", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = liquidGlassTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val text = instantInput.trim()
                                    if (text.isNotEmpty() || croppedBitmap != null) {
                                        instantInput = ""
                                        runGeminiInstant(text)
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(CyanElectric)
                                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, "Kirim", tint = ObsidianBackground, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Always keep open WebView tabs mounted (0.dp when minimized or Gemini Instant) so sessions NEVER reset!
            val showWebArea = !isMinimized && !activeTab.isGeminiInstant
            Box(
                modifier = if (showWebArea) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
                } else {
                    Modifier
                        .height(0.dp)
                        .fillMaxWidth()
                }
            ) {
                tabs.filter { !it.isGeminiInstant }.forEach { tab ->
                    key(tab.id) {
                        val isTabVisible = showWebArea && tab.id == activeTabId
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    settings.allowFileAccess = true
                                    settings.allowContentAccess = true
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.userAgentString = settings.userAgentString
                                        .replace("; wv)", ")")
                                        .replace("; wv", "")
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val u = request?.url ?: return false
                                            val scheme = u.scheme?.lowercase() ?: return false
                                            if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "blob" || scheme == "data") {
                                                return false
                                            }
                                            // Keep Mini Browser strictly inside the web: block app deep links (TikTok snssdk1233://, intent://, etc.)
                                            if (scheme == "intent") {
                                                val fallbackUrl = runCatching {
                                                    Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME)
                                                        .getStringExtra("browser_fallback_url")
                                                }.getOrNull()
                                                if (!fallbackUrl.isNullOrBlank() &&
                                                    (fallbackUrl.startsWith("http://") || fallbackUrl.startsWith("https://"))
                                                ) {
                                                    val currentHost = runCatching { Uri.parse(view?.url.orEmpty()).host }.getOrNull()
                                                    val fallbackHost = runCatching { Uri.parse(fallbackUrl).host }.getOrNull()
                                                    if (currentHost != fallbackHost && fallbackUrl != view?.url) {
                                                        view?.loadUrl(fallbackUrl)
                                                    }
                                                }
                                            }
                                            return true
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            if (!url.isNullOrBlank()) {
                                                val idx = tabs.indexOfFirst { it.id == tab.id }
                                                if (idx >= 0) {
                                                    val pageTitle = view?.title?.take(16)?.ifBlank { null }
                                                        ?: tabs[idx].title
                                                    tabs[idx] = tabs[idx].copy(url = url, title = pageTitle)
                                                }
                                                if (activeTabId == tab.id) {
                                                    urlInput = url
                                                }
                                            }
                                            readyTabIds[tab.id] = true
                                        }
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onShowFileChooser(
                                            webView: WebView?,
                                            filePathCallback: ValueCallback<Array<Uri>>?,
                                            fileChooserParams: FileChooserParams?
                                        ): Boolean {
                                            val cachedUri = currentCropUri
                                            if (cachedUri != null && filePathCallback != null) {
                                                filePathCallback.onReceiveValue(arrayOf(cachedUri))
                                                return true
                                            }
                                            return false
                                        }
                                    }

                                    loadUrl(tab.url)
                                    webViews[tab.id] = this
                                }
                            },
                            update = { wv ->
                                wv.alpha = windowAlpha
                            },
                            modifier = if (isTabVisible) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.size(0.dp)
                            }
                        )
                    }
                }
            }
        }

        // Bottom-right corner resize grip (only when expanded)
        if (!isMinimized) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0x990A1020))
                    .border(1.dp, CyanElectric.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val dxDp = drag.x / density.density
                            val dyDp = drag.y / density.density
                            windowWidthDp = (windowWidthDp + dxDp).coerceIn(270f, 400f)
                            windowHeightDp = (windowHeightDp + dyDp).coerceIn(280f, 660f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SouthEast,
                    contentDescription = "Ubah ukuran jendela",
                    tint = CyanElectric,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingCapturePermissionCard(
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .width(332.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                isOverlay = true,
                accentGlow = CyanElectric
            )
    ) {
        FloatingWindowHeader(
            title = "Izin Capture Sekali Saja",
            accentColor = CyanElectric,
            onDrag = onDrag,
            onClose = onClose
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSquircleIcon(
                    icon = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    accent = CyanElectric,
                    size = 46.dp,
                    iconSize = 24.dp,
                    cornerRadius = 15.dp
                )
                Column {
                    Text(
                        text = "Bebas Popup Rekam Layar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            "Aktifkan Aksesibilitas R Space 1x agar Crop & AI berjalan otomatis tanpa dialog 'Mulai merekam' lagi."
                        } else {
                            "Izinkan sekali untuk mengambil tangkapan layar."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                }
            }

            LiquidGlassButton(
                onClick = {
                    onClose()
                    context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                },
                accent = CyanElectric,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Aktifkan Aksesibilitas (1x Selamanya)",
                    fontWeight = FontWeight.Bold,
                    color = ObsidianBackground
                )
            }

            LiquidGlassButton(
                onClick = {
                    OverlayBridge.preferMediaProjectionThisSession = true
                    val purpose = OverlayBridge.pendingCapturePurpose
                    ScreenCaptureCoordinator.launchCapture(
                        context = context,
                        purpose = purpose,
                        forceMediaProjection = true
                    )
                },
                outlined = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pakai Sekali Ini (Popup Sistem)", color = SlateTextPrimary)
            }
        }
    }
}
