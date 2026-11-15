package com.example.overlay

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.AiChatMessage
import com.example.ai.VanFlowAiRepository
import com.example.capture.CropShareHelper
import com.example.capture.ScreenCaptureCoordinator
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MiniBrowserEngine(val label: String, val url: String?) {
    GOOGLE_AI("Google AI", "https://www.google.com/?udm=50"),
    LENS_WEB("Lens Web", "https://lens.google.com"),
    CHATGPT("ChatGPT", "https://chatgpt.com"),
    GEMINI_INSTANT("Gemini Instan", null),
    GOOGLE("Google", "https://www.google.com")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FloatingAiBrowserWindow(
    aiRepository: VanFlowAiRepository,
    initialQuery: String?,
    croppedBitmap: Bitmap?,
    cropUri: Uri?,
    cropAttachVersion: Int,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val startUrl = remember(initialQuery) {
        when {
            initialQuery.isNullOrBlank() -> MiniBrowserEngine.GOOGLE_AI.url!!
            initialQuery.startsWith("http") -> initialQuery
            else -> "https://www.google.com/search?q=${Uri.encode(initialQuery)}"
        }
    }

    var selectedEngine by remember { mutableStateOf(MiniBrowserEngine.GOOGLE_AI) }
    var urlInput by remember(startUrl) { mutableStateOf(startUrl) }
    var isExpanded by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var cropBase64 by remember(cropAttachVersion, croppedBitmap) { mutableStateOf<String?>(null) }
    var lastAutoInjectedKey by remember { mutableStateOf("") }

    // Gemini instant tab state (login-free fallback inside mini browser)
    val instantMessages = remember { mutableStateListOf<AiChatMessage>() }
    var instantInput by remember { mutableStateOf("") }
    var instantStreaming by remember { mutableStateOf("") }
    var instantLoading by remember { mutableStateOf(false) }
    var instantError by remember { mutableStateOf<String?>(null) }

    val currentCropUri by rememberUpdatedState(cropUri)

    LaunchedEffect(cropAttachVersion, croppedBitmap) {
        if (croppedBitmap != null) {
            cropBase64 = withContext(Dispatchers.Default) {
                CropShareHelper.bitmapToJpegBase64(croppedBitmap)
            }
        } else {
            cropBase64 = null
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
                    var file = new File([blob], 'vanflow_crop.jpg', { type: 'image/jpeg' });
                    var dt = new DataTransfer();
                    dt.items.add(file);

                    var attached = false;
                    var fileInputs = document.querySelectorAll('input[type="file"]');
                    for (var j = 0; j < fileInputs.length; j++) {
                        try {
                            fileInputs[j].files = dt.files;
                            fileInputs[j].dispatchEvent(new Event('input', { bubbles: true }));
                            fileInputs[j].dispatchEvent(new Event('change', { bubbles: true }));
                            attached = true;
                        } catch (e) {}
                    }

                    var target = document.querySelector('#prompt-textarea, textarea, [contenteditable="true"], input[type="search"], input[type="text"]');
                    if (target) {
                        target.focus();
                        try {
                            var pasteEvent = new ClipboardEvent('paste', {
                                bubbles: true,
                                cancelable: true,
                                clipboardData: dt
                            });
                            target.dispatchEvent(pasteEvent);
                            attached = true;
                        } catch (e) {}
                        try {
                            var dropEvent = new DragEvent('drop', {
                                bubbles: true,
                                cancelable: true,
                                dataTransfer: dt
                            });
                            target.dispatchEvent(dropEvent);
                        } catch (e) {}
                    }
                    return attached ? 'OK' : 'NO_TARGET';
                } catch (err) {
                    return 'ERR:' + err.message;
                }
            })();
        """.trimIndent()
        view.evaluateJavascript(js) { res ->
            if (res?.contains("OK") == true) {
                Toast.makeText(context, "Foto crop dikirim ke web AI", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(cropAttachVersion, cropBase64, webViewRef, selectedEngine) {
        val b64 = cropBase64
        val wv = webViewRef
        if (b64 != null && wv != null && selectedEngine.url != null) {
            val key = "$cropAttachVersion:${selectedEngine.name}"
            if (lastAutoInjectedKey != key) {
                lastAutoInjectedKey = key
                injectCroppedPhotoIntoWebView(wv, b64)
            }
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

    LaunchedEffect(selectedEngine) {
        if (selectedEngine == MiniBrowserEngine.GEMINI_INSTANT &&
            croppedBitmap != null &&
            instantMessages.isEmpty() &&
            !instantLoading
        ) {
            runGeminiInstant("Jelaskan, baca, atau bantu selesaikan konten pada foto crop ini.")
        }
    }

    Surface(
        modifier = Modifier
            .width(if (isExpanded) 360.dp else 342.dp)
            .height(if (isExpanded) 570.dp else 490.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.98f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FloatingWindowHeader(
                title = "Mini Browser AI",
                accentColor = CyanElectric,
                onDrag = onDrag,
                onClose = onClose
            )

            // Engine Preset Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBrowserEngine.entries.forEach { engine ->
                    val selected = selectedEngine == engine
                    Text(
                        text = engine.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) ObsidianBackground else SlateTextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) CyanElectric else ObsidianCardElevated)
                            .clickable {
                                selectedEngine = engine
                                engine.url?.let { targetUrl ->
                                    urlInput = targetUrl
                                    webViewRef?.loadUrl(targetUrl)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Attached Cropped Screenshot Strip (Auto-Attached after Crop)
            if (croppedBitmap != null || cropUri != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCardElevated)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (croppedBitmap != null) {
                        Image(
                            bitmap = croppedBitmap.asImageBitmap(),
                            contentDescription = "Cropped preview",
                            modifier = Modifier
                                .size(34.dp)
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
                    if (selectedEngine != MiniBrowserEngine.GEMINI_INSTANT) {
                        Text(
                            text = "Tempel",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianBackground,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanElectric)
                                .clickable {
                                    injectCroppedPhotoIntoWebView(webViewRef, cropBase64)
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    if (cropUri != null) {
                        IconButton(
                            onClick = {
                                CropShareHelper.sendCropToGoogleAi(context, cropUri, preferDirectGoogle = true)
                            },
                            modifier = Modifier.size(28.dp)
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
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (selectedEngine == MiniBrowserEngine.GEMINI_INSTANT) {
                // Login-free Instant AI Mode inside Mini Browser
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianCardElevated)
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (msg.isUser) IndigoElectric.copy(alpha = 0.25f)
                                            else ObsidianCardElevated
                                        )
                                        .padding(10.dp)
                                ) {
                                    Text(msg.text, style = MaterialTheme.typography.bodySmall, color = SlateTextPrimary)
                                    if (!msg.isUser) {
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { DeviceControlHelper.copyToClipboard(context, "AI", msg.text) }
                                                .padding(2.dp),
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianCardElevated)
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
                                .background(ObsidianCardElevated)
                        ) {
                            Icon(Icons.Rounded.Crop, "Crop Layar", tint = CyanElectric, modifier = Modifier.size(18.dp))
                        }
                        OutlinedTextField(
                            value = instantInput,
                            onValueChange = { instantInput = it },
                            placeholder = { Text("Tanya tentang gambar...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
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
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, "Kirim", tint = ObsidianBackground, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                // Toolbar URL + Back + Crop + Expand + Go
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = SlateTextPrimary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { ScreenCaptureCoordinator.launchCapture(context, CapturePurpose.CROP_TO_AI) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Crop, "Crop Screen", tint = IndigoElectric, modifier = Modifier.size(16.dp))
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val dest = urlInput.trim().let {
                                when {
                                    it.startsWith("http://") || it.startsWith("https://") -> it
                                    it.contains(".") && !it.contains(" ") -> "https://$it"
                                    else -> "https://www.google.com/search?q=${Uri.encode(it)}"
                                }
                            }
                            urlInput = dest
                            webViewRef?.loadUrl(dest)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, "Go", tint = CyanElectric, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInFull, "Resize", tint = SlateTextSecondary, modifier = Modifier.size(15.dp))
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
                                    if (scheme == "http" || scheme == "https") return false
                                    return try {
                                        val intent = if (scheme == "intent") {
                                            Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME)
                                        } else {
                                            Intent(Intent.ACTION_VIEW, u)
                                        }
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        ctx.startActivity(intent)
                                        true
                                    } catch (_: Exception) {
                                        true
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) urlInput = url
                                    if (cropBase64 != null) {
                                        injectCroppedPhotoIntoWebView(view, cropBase64)
                                    }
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
                                        Toast.makeText(
                                            ctx,
                                            "Foto crop otomatis dilampirkan",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return true
                                    }
                                    return false
                                }
                            }

                            loadUrl(startUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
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
    Surface(
        modifier = Modifier
            .width(326.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.98f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            FloatingWindowHeader(
                title = "Izin Capture Sekali Saja",
                accentColor = CyanElectric,
                onDrag = onDrag,
                onClose = onClose
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyanElectric.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            tint = CyanElectric
                        )
                    }
                    Column {
                        Text(
                            text = "Bebas Popup Rekam Layar",
                            style = MaterialTheme.typography.titleSmall,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                "Aktifkan Aksesibilitas VanFlow 1x agar Crop & AI berjalan otomatis tanpa dialog 'Mulai merekam' lagi."
                            } else {
                                "Izinkan sekali untuk mengambil tangkapan layar."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        onClose()
                        context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanElectric,
                        contentColor = ObsidianBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aktifkan Aksesibilitas (1x Selamanya)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        OverlayBridge.preferMediaProjectionThisSession = true
                        val purpose = OverlayBridge.pendingCapturePurpose
                        ScreenCaptureCoordinator.launchCapture(
                            context = context,
                            purpose = purpose,
                            forceMediaProjection = true
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pakai Sekali Ini (Popup Sistem)", color = SlateTextPrimary)
                }
            }
        }
    }
}
