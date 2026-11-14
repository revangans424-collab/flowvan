package com.example.overlay

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatMessage
import com.example.ai.TranslationResult
import com.example.ai.VanFlowAiRepository
import com.example.capture.ScreenCaptureActivity
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

@Composable
fun FloatingWindowHeader(
    title: String,
    accentColor: Color = CyanElectric,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianCardElevated)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = "Drag window",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SlateTextPrimary
            )
        }
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close Window",
                tint = SlateTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun FloatingAskAiWindow(
    aiRepository: VanFlowAiRepository,
    initialBitmap: Bitmap?,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<AiChatMessage>() }
    var promptInput by remember { mutableStateOf("") }
    var pendingBitmap by remember(initialBitmap) { mutableStateOf(initialBitmap) }
    var streamingReply by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialBitmap) {
        if (initialBitmap != null && messages.isEmpty()) {
            isLoading = true
            errorMsg = null
            streamingReply = ""
            val autoPrompt = "Explain, solve, or summarize the content in this cropped screen region."
            messages += AiChatMessage(isUser = true, text = autoPrompt, hasImage = true)
            try {
                aiRepository.streamAskAi(emptyList(), autoPrompt, initialBitmap).collect { partial ->
                    streamingReply = partial
                }
                messages += AiChatMessage(isUser = false, text = streamingReply)
                streamingReply = ""
                pendingBitmap = null
                OverlayBridge.setPendingCroppedAiBitmap(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMsg = e.localizedMessage ?: "AI request failed."
            } finally {
                isLoading = false
            }
        }
    }

    Surface(
        modifier = Modifier
            .width(336.dp)
            .height(430.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.97f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FloatingWindowHeader(
                title = "VanFlow Ask AI",
                accentColor = CyanElectric,
                onDrag = onDrag,
                onClose = onClose
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty() && !isLoading) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianCardElevated)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ask Gemini AI anything over any app",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanElectric
                            )
                            Text(
                                text = "Tap 'Crop Screen' to analyze text, math, code, or images directly from your display.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (msg.isUser) IndigoElectric.copy(alpha = 0.25f)
                                    else ObsidianCardElevated
                                )
                                .padding(10.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextPrimary
                            )
                            if (!msg.isUser) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            DeviceControlHelper.copyToClipboard(context, "AI Reply", msg.text)
                                        }
                                        .padding(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = CyanElectric,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                }
                            }
                        }
                    }
                }

                if (streamingReply.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianCardElevated)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = streamingReply,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextPrimary
                            )
                        }
                    }
                }

                if (isLoading && streamingReply.isEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanElectric)
                            Spacer(Modifier.width(8.dp))
                            Text("Thinking with Gemini...", style = MaterialTheme.typography.labelSmall, color = SlateTextSecondary)
                        }
                    }
                }

                if (errorMsg != null) {
                    item {
                        Text(
                            text = errorMsg ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseCoral
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                if (pendingBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = pendingBitmap!!.asImageBitmap(),
                            contentDescription = "Cropped region",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Screen crop attached",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { pendingBitmap = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = SlateTextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            ScreenCaptureActivity.launch(context, CapturePurpose.CROP_TO_AI)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianCardElevated)
                    ) {
                        Icon(Icons.Rounded.Crop, "Crop Screen to AI", tint = IndigoElectric, modifier = Modifier.size(18.dp))
                    }
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        placeholder = { Text("Ask AI...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val q = promptInput.trim()
                            if (q.isEmpty() || isLoading) return@IconButton
                            promptInput = ""
                            val snapHistory = messages.toList()
                            val attached = pendingBitmap
                            messages += AiChatMessage(isUser = true, text = q, hasImage = attached != null)
                            isLoading = true
                            errorMsg = null
                            streamingReply = ""
                            scope.launch {
                                try {
                                    aiRepository.streamAskAi(snapHistory, q, attached).collect { partial ->
                                        streamingReply = partial
                                    }
                                    messages += AiChatMessage(isUser = false, text = streamingReply)
                                    streamingReply = ""
                                    pendingBitmap = null
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    errorMsg = e.localizedMessage ?: "Failed to get AI reply."
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CyanElectric)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = ObsidianBackground, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingTranslateWindow(
    aiRepository: VanFlowAiRepository,
    initialBitmap: Bitmap?,
    subtitleMode: Boolean,
    defaultLanguage: String,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetLang by remember { mutableStateOf(defaultLanguage) }
    var textInput by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<TranslationResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val languages = listOf("Indonesian", "English", "Japanese", "Korean", "Chinese", "Arabic", "Spanish")

    LaunchedEffect(initialBitmap) {
        if (initialBitmap != null) {
            isLoading = true
            errorMsg = null
            try {
                result = aiRepository.translateScreenImage(initialBitmap, targetLang, subtitleMode)
                OverlayBridge.setCapturedScreenBitmap(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMsg = e.localizedMessage ?: "Screen translation failed."
            } finally {
                isLoading = false
            }
        }
    }

    Surface(
        modifier = Modifier
            .width(336.dp)
            .height(if (subtitleMode) 280.dp else 400.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.96f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FloatingWindowHeader(
                title = if (subtitleMode) "Subtitle Translator" else "Screen Translator",
                accentColor = EmeraldMint,
                onDrag = onDrag,
                onClose = onClose
            )

            LazyRow(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(languages) { lang ->
                    FilterChip(
                        selected = targetLang == lang,
                        onClick = { targetLang = lang },
                        label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                        ScreenCaptureActivity.launch(context, CapturePurpose.CROP_TO_TRANSLATE)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = ObsidianBackground),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Crop, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (subtitleMode) "Capture Subtitle" else "Crop Screen", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (!subtitleMode) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Paste text to translate...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val txt = textInput.trim()
                            if (txt.isEmpty() || isLoading) return@IconButton
                            isLoading = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    result = aiRepository.translateText(txt, targetLang)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    errorMsg = e.localizedMessage ?: "Translation failed."
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldMint)
                    ) {
                        Icon(Icons.Rounded.Translate, "Translate", tint = ObsidianBackground, modifier = Modifier.size(18.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EmeraldMint)
                            Spacer(Modifier.width(8.dp))
                            Text("Translating to $targetLang...", style = MaterialTheme.typography.bodySmall, color = SlateTextSecondary)
                        }
                    }
                }
                if (errorMsg != null) {
                    item {
                        Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = RoseCoral)
                    }
                }
                result?.let { res ->
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianCardElevated)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${res.detectedLanguage} → $targetLang",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldMint
                                )
                                IconButton(
                                    onClick = {
                                        DeviceControlHelper.copyToClipboard(context, "Translation", res.translatedText)
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = CyanElectric, modifier = Modifier.size(15.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = res.translatedText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateTextPrimary
                            )
                        }
                    }
                    items(res.segments) { seg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianCardElevated.copy(alpha = 0.6f))
                                .padding(8.dp)
                        ) {
                            Text(seg.source, style = MaterialTheme.typography.labelSmall, color = SlateTextSecondary)
                            Text(seg.translation, style = MaterialTheme.typography.bodySmall, color = SlateTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenCropperOverlay(
    capturedBitmap: Bitmap,
    purposeLabel: String,
    onCropConfirmed: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var startOffset by remember { mutableStateOf(Offset(140f, 360f)) }
    var endOffset by remember { mutableStateOf(Offset(680f, 760f)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
    ) {
        Image(
            bitmap = capturedBitmap.asImageBitmap(),
            contentDescription = "Captured screen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            startOffset = offset
                            endOffset = offset
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            endOffset = change.position
                        }
                    )
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.52f))
            val left = min(startOffset.x, endOffset.x).coerceIn(0f, size.width)
            val top = min(startOffset.y, endOffset.y).coerceIn(0f, size.height)
            val width = abs(endOffset.x - startOffset.x).coerceAtLeast(48f)
            val height = abs(endOffset.y - startOffset.y).coerceAtLeast(48f)
            val cropRect = Rect(left, top, (left + width).coerceAtMost(size.width), (top + height).coerceAtMost(size.height))

            drawRect(
                color = CyanElectric.copy(alpha = 0.14f),
                topLeft = cropRect.topLeft,
                size = Size(cropRect.width, cropRect.height)
            )
            drawRect(
                color = CyanElectric,
                topLeft = cropRect.topLeft,
                size = Size(cropRect.width, cropRect.height),
                style = Stroke(width = 5f)
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface.copy(alpha = 0.95f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = purposeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateTextPrimary
                )
                OutlinedButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            val scaleX = capturedBitmap.width.toFloat() / boxSize.width
                            val scaleY = capturedBitmap.height.toFloat() / boxSize.height
                            val left = (min(startOffset.x, endOffset.x) * scaleX).toInt()
                                .coerceIn(0, capturedBitmap.width - 2)
                            val top = (min(startOffset.y, endOffset.y) * scaleY).toInt()
                                .coerceIn(0, capturedBitmap.height - 2)
                            val w = (abs(endOffset.x - startOffset.x) * scaleX).toInt()
                                .coerceIn(24, capturedBitmap.width - left)
                            val h = (abs(endOffset.y - startOffset.y) * scaleY).toInt()
                                .coerceIn(24, capturedBitmap.height - top)
                            val cropped = Bitmap.createBitmap(capturedBitmap, left, top, w, h)
                            onCropConfirmed(cropped)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanElectric, contentColor = ObsidianBackground)
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Analyze")
                }
            }
        }
    }
}
