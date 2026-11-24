package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatMessage
import com.example.capture.ScreenCaptureCoordinator
import com.example.service.VanFlowOverlayService
import com.example.system.CapturePurpose
import com.example.system.DeviceControlHelper
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSquircleIcon
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.liquidGlassSurface
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.TranslateUiState

@Composable
fun AiStudioScreen(
    initialSubTab: Int,
    chatMessages: List<AiChatMessage>,
    aiChatState: AiChatUiState,
    attachedBitmap: Bitmap?,
    translateState: TranslateUiState,
    defaultLanguage: String,
    overlayGranted: Boolean,
    onAttachImageUri: (android.net.Uri) -> Unit,
    onClearAttachedBitmap: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onTranslateText: (String, String) -> Unit,
    onTranslateImageUri: (android.net.Uri, String, Boolean) -> Unit,
    onChangeTargetLanguage: (String) -> Unit,
    onSaveAiNote: (String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 1)) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Frosted Glass Segmented Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .liquidGlassSurface(shape = RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GlassSegmentTab(
                selected = selectedTab == 0,
                label = "Ask AI (Gemini)",
                icon = Icons.Rounded.AutoAwesome,
                accent = CyanElectric,
                tag = "ai_tab_chat",
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = 0 }
            )
            GlassSegmentTab(
                selected = selectedTab == 1,
                label = "Screen & Translate",
                icon = Icons.Rounded.Translate,
                accent = EmeraldMint,
                tag = "ai_tab_translate",
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = 1 }
            )
        }

        if (selectedTab == 0) {
            AskAiTabContent(
                messages = chatMessages,
                aiState = aiChatState,
                attachedBitmap = attachedBitmap,
                overlayGranted = overlayGranted,
                onAttachImageUri = onAttachImageUri,
                onClearAttachedBitmap = onClearAttachedBitmap,
                onSendPrompt = onSendPrompt,
                onClearChat = onClearChat,
                onSaveAiNote = { text ->
                    onSaveAiNote("AI Note", text)
                    Toast.makeText(context, "Saved reply to Floating Notes", Toast.LENGTH_SHORT).show()
                },
                onLaunchCropToAi = {
                    if (!overlayGranted) {
                        context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                    } else {
                        VanFlowOverlayService.start(context)
                        ScreenCaptureCoordinator.launchCapture(
                            context = context,
                            purpose = CapturePurpose.CROP_TO_AI,
                            minimizeCurrentApp = true
                        )
                    }
                }
            )
        } else {
            TranslateTabContent(
                translateState = translateState,
                defaultLanguage = defaultLanguage,
                overlayGranted = overlayGranted,
                onTranslateText = onTranslateText,
                onTranslateImageUri = onTranslateImageUri,
                onChangeTargetLanguage = onChangeTargetLanguage,
                onLaunchScreenTranslate = { subtitle ->
                    if (!overlayGranted) {
                        context.startActivity(PermissionHelper.buildOverlaySettingsIntent(context))
                    } else {
                        VanFlowOverlayService.start(context)
                        if (subtitle) {
                            OverlayBridge.setActiveTool(FloatingToolMode.SUBTITLE_TRANSLATE)
                        } else {
                            ScreenCaptureCoordinator.launchCapture(
                                context = context,
                                purpose = CapturePurpose.CROP_TO_TRANSLATE,
                                minimizeCurrentApp = true
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun GlassSegmentTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.liquidGlassSurface(
                        shape = shape,
                        tintColor = accent.copy(alpha = 0.22f),
                        accentGlow = accent
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AskAiTabContent(
    messages: List<AiChatMessage>,
    aiState: AiChatUiState,
    attachedBitmap: Bitmap?,
    overlayGranted: Boolean,
    onAttachImageUri: (android.net.Uri) -> Unit,
    onClearAttachedBitmap: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onSaveAiNote: (String) -> Unit,
    onLaunchCropToAi: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onAttachImageUri) }

    val quickPrompts = listOf(
        "Explain this simply",
        "Summarize key points",
        "Solve step by step",
        "Translate to Indonesian"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassButton(
                onClick = onLaunchCropToAi,
                outlined = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("crop_to_ai_button")
            ) {
                Icon(Icons.Rounded.Crop, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (overlayGranted) "Crop Screen" else "Enable Overlay", style = MaterialTheme.typography.labelMedium)
            }
            LiquidGlassButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                outlined = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_ai_image_button")
            ) {
                Icon(Icons.Rounded.Image, null, tint = IndigoElectric, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pick Photo", style = MaterialTheme.typography.labelMedium)
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassSurface(shape = CircleShape, tintColor = RoseCoral.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.DeleteSweep, "Clear chat", tint = RoseCoral, modifier = Modifier.size(18.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && aiState is AiChatUiState.Idle) {
                item {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        accentGlow = CyanElectric,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        LiquidGlassSquircleIcon(
                            icon = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            accent = CyanElectric,
                            size = 46.dp,
                            iconSize = 24.dp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Ask AI Anything",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Powered by Gemini 3.8 Flash. Ask questions, attach a screenshot or photo, or use Crop Screen to analyze content from any app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        tintColor = if (msg.isUser) CyanElectric.copy(alpha = 0.20f) else null,
                        accentGlow = if (msg.isUser) CyanElectric else IndigoElectric,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        if (msg.hasImage) {
                            Text(
                                text = "[Image attached]",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoElectric
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (!msg.isUser) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .liquidGlassSurface(shape = RoundedCornerShape(50), tintColor = CyanElectric.copy(alpha = 0.14f))
                                        .clickable {
                                            DeviceControlHelper.copyToClipboard(context, "AI Answer", msg.text)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = CyanElectric, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                }
                                Row(
                                    modifier = Modifier
                                        .liquidGlassSurface(shape = RoundedCornerShape(50), tintColor = EmeraldMint.copy(alpha = 0.14f))
                                        .clickable { onSaveAiNote(msg.text) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, "Save Note", tint = EmeraldMint, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save Note", style = MaterialTheme.typography.labelSmall, color = EmeraldMint)
                                }
                            }
                        }
                    }
                }
            }

            when (aiState) {
                is AiChatUiState.Streaming -> {
                    item {
                        LiquidGlassCard(cornerRadius = 20.dp, accentGlow = CyanElectric, contentPadding = PaddingValues(14.dp)) {
                            Text(text = aiState.partialText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is AiChatUiState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyanElectric)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating with Gemini...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                is AiChatUiState.Error -> {
                    item {
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            tintColor = RoseCoral.copy(alpha = 0.18f),
                            accentGlow = RoseCoral,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(text = aiState.message, style = MaterialTheme.typography.bodySmall, color = RoseCoral)
                        }
                    }
                }

                AiChatUiState.Idle -> Unit
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { chipText ->
                LiquidGlassChip(
                    selected = false,
                    onClick = { input = chipText },
                    label = chipText
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (attachedBitmap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .liquidGlassSurface(shape = RoundedCornerShape(16.dp), accentGlow = EmeraldMint)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = attachedBitmap.asImageBitmap(),
                        contentDescription = "Attached image",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Image ready for Gemini multimodal analysis",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldMint,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearAttachedBitmap) {
                        Icon(Icons.Rounded.Close, "Remove image")
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask R Space AI anything...") },
                    shape = RoundedCornerShape(22.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val q = input.trim()
                        if (q.isNotEmpty()) {
                            input = ""
                            onSendPrompt(q)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CyanElectric, IndigoElectric)))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send prompt",
                        tint = MidnightBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslateTabContent(
    translateState: TranslateUiState,
    defaultLanguage: String,
    overlayGranted: Boolean,
    onTranslateText: (String, String) -> Unit,
    onTranslateImageUri: (android.net.Uri, String, Boolean) -> Unit,
    onChangeTargetLanguage: (String) -> Unit,
    onLaunchScreenTranslate: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    var subtitleMode by remember { mutableStateOf(false) }
    val languages = listOf("Indonesian", "English", "Japanese", "Korean", "Chinese", "Arabic", "Spanish")

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onTranslateImageUri(it, defaultLanguage, subtitleMode) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Target Language", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages) { lang ->
                    LiquidGlassChip(
                        selected = defaultLanguage == lang,
                        onClick = { onChangeTargetLanguage(lang) },
                        label = lang,
                        accent = EmeraldMint
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassButton(
                    onClick = { onLaunchScreenTranslate(false) },
                    accent = EmeraldMint,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_screen_translate_button")
                ) {
                    Icon(Icons.Rounded.Crop, null, tint = MidnightBlack, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (overlayGranted) "Crop Screen" else "Overlay Perms",
                        color = MidnightBlack,
                        fontWeight = FontWeight.Bold
                    )
                }
                LiquidGlassButton(
                    onClick = { onLaunchScreenTranslate(true) },
                    outlined = true,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Subtitles, null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Subtitle Bar")
                }
            }
        }

        item {
            LiquidGlassCard(cornerRadius = 22.dp, accentGlow = EmeraldMint, contentPadding = PaddingValues(14.dp)) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Paste text, manga dialogue, or article") },
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translate_text_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassButton(
                        onClick = { onTranslateText(textInput, defaultLanguage) },
                        accent = CyanElectric,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("translate_submit_button")
                    ) {
                        Icon(Icons.Rounded.Translate, null, tint = MidnightBlack, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Translate Text", color = MidnightBlack, fontWeight = FontWeight.Bold)
                    }
                    LiquidGlassButton(
                        onClick = {
                            subtitleMode = false
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        outlined = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("From Photo")
                    }
                }
            }
        }

        when (translateState) {
            TranslateUiState.Idle -> Unit
            TranslateUiState.Loading -> {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = EmeraldMint)
                        Spacer(Modifier.width(10.dp))
                        Text("Translating into $defaultLanguage...")
                    }
                }
            }

            is TranslateUiState.Error -> {
                item {
                    LiquidGlassCard(
                        cornerRadius = 18.dp,
                        tintColor = RoseCoral.copy(alpha = 0.18f),
                        accentGlow = RoseCoral,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(text = translateState.message, color = RoseCoral)
                    }
                }
            }

            is TranslateUiState.Success -> {
                val res = translateState.result
                item {
                    LiquidGlassCard(cornerRadius = 22.dp, accentGlow = EmeraldMint, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${res.detectedLanguage} → $defaultLanguage",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldMint
                            )
                            IconButton(
                                onClick = {
                                    DeviceControlHelper.copyToClipboard(
                                        context,
                                        "Translation",
                                        res.translatedText
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, "Copy translation", tint = CyanElectric)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = res.translatedText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                items(res.segments) { seg ->
                    LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                        Text(
                            text = seg.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = seg.translation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
