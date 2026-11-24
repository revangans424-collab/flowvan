package com.example.overlay

import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.capture.CropShareHelper
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassSurface
import kotlin.math.roundToInt

@Composable
fun FullScreenCropOverlay(
    capturedBitmap: Bitmap,
    purposeLabel: String,
    onAskMiniBrowserAi: (Bitmap, Uri) -> Unit,
    onTranslateCrop: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var cropViewRef by remember { mutableStateOf<InteractiveCropView?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var actionBarSize by remember { mutableStateOf(IntSize.Zero) }
    var selectionRect by remember { mutableStateOf(RectF()) }
    var isDragging by remember { mutableStateOf(false) }
    var autoSendOnRelease by remember { mutableStateOf(false) }
    var wasDragging by remember { mutableStateOf(false) }

    val marginPx = with(density) { 12.dp.toPx() }
    val topSafePx = with(density) { 42.dp.toPx() }
    val bottomSafePx = with(density) { 28.dp.toPx() }

    fun getValidCrop(): Bitmap? {
        val cropped = cropViewRef?.extractCroppedBitmap()
        if (cropped == null) {
            Toast.makeText(context, "Tarik kotak untuk memilih area layar", Toast.LENGTH_SHORT).show()
        }
        return cropped
    }

    fun sendCropToMiniBrowser() {
        val cropped = getValidCrop() ?: return
        val (_, uri) = CropShareHelper.saveCropToCache(context, cropped)
        onAskMiniBrowserAi(cropped, uri)
    }

    LaunchedEffect(isDragging) {
        if (wasDragging && !isDragging && autoSendOnRelease && selectionRect.width() > 24f) {
            sendCropToMiniBrowser()
        }
        wasDragging = isDragging
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        AndroidView(
            factory = { ctx ->
                InteractiveCropView(ctx).apply {
                    setCapturedBitmap(capturedBitmap)
                    onSelectionChanged = { rect, dragging ->
                        selectionRect = rect
                        isDragging = dragging
                    }
                    cropViewRef = this
                }
            },
            update = { view ->
                view.setCapturedBitmap(capturedBitmap)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Liquid Glass instruction pill header + Auto-on-release toggle at top
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 38.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    isOverlay = true,
                    accentGlow = CyanElectric
                )
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = purposeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SlateTextPrimary
            )
            Text(
                text = "• Seret area",
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextSecondary
            )
            Text(
                text = if (autoSendOnRelease) "Auto: ON" else "Auto: OFF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (autoSendOnRelease) ObsidianBackground else CyanElectric,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (autoSendOnRelease) CyanElectric else Color(0x1CFFFFFF))
                    .border(
                        width = 1.dp,
                        color = if (autoSendOnRelease) Color.White.copy(alpha = 0.55f) else CyanElectric.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { autoSendOnRelease = !autoSendOnRelease }
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }

        // Dynamic Floating Glass Action Pill directly beneath (or above) the selection rectangle
        val barWidthPx = actionBarSize.width.takeIf { it > 0 } ?: with(density) { 336.dp.roundToPx() }
        val barHeightPx = actionBarSize.height.takeIf { it > 0 } ?: with(density) { 68.dp.roundToPx() }
        val screenW = containerSize.width.takeIf { it > 0 } ?: 1080
        val screenH = containerSize.height.takeIf { it > 0 } ?: 1920

        val desiredX = (selectionRect.centerX() - barWidthPx / 2f)
            .coerceIn(marginPx, (screenW - barWidthPx - marginPx).coerceAtLeast(marginPx))

        val belowY = selectionRect.bottom + marginPx
        val aboveY = selectionRect.top - barHeightPx - marginPx
        val desiredY = when {
            belowY + barHeightPx <= screenH - bottomSafePx -> belowY
            aboveY >= topSafePx -> aboveY
            else -> (screenH - barHeightPx - bottomSafePx).coerceAtLeast(topSafePx)
        }

        AnimatedVisibility(
            visible = !isDragging && selectionRect.width() > 10f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .offset { IntOffset(desiredX.roundToInt(), desiredY.roundToInt()) }
                .onSizeChanged { actionBarSize = it }
        ) {
            Row(
                modifier = Modifier
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        isOverlay = true,
                        accentGlow = CyanElectric
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CropPillButton(
                    label = "Tanya AI",
                    icon = Icons.Rounded.AutoAwesome,
                    background = CyanElectric,
                    contentColor = ObsidianBackground,
                    borderColor = Color.White.copy(alpha = 0.55f),
                    onClick = { sendCropToMiniBrowser() }
                )
                CropPillButton(
                    label = "Google",
                    icon = Icons.Rounded.ImageSearch,
                    background = IndigoElectric.copy(alpha = 0.28f),
                    contentColor = SlateTextPrimary,
                    borderColor = IndigoElectric.copy(alpha = 0.55f),
                    onClick = {
                        val cropped = getValidCrop() ?: return@CropPillButton
                        val (_, uri) = CropShareHelper.saveCropToCache(context, cropped)
                        onDismiss()
                        CropShareHelper.sendCropToGoogleAi(context, uri, preferDirectGoogle = true)
                    }
                )
                CropPillButton(
                    label = "Kirim",
                    icon = Icons.Rounded.Share,
                    background = Color(0x1CFFFFFF),
                    contentColor = SlateTextPrimary,
                    borderColor = Color.White.copy(alpha = 0.26f),
                    onClick = {
                        val cropped = getValidCrop() ?: return@CropPillButton
                        val (_, uri) = CropShareHelper.saveCropToCache(context, cropped)
                        onDismiss()
                        CropShareHelper.sendCropToGoogleAi(context, uri, preferDirectGoogle = false)
                    }
                )
                CropPillButton(
                    label = "Terjemah",
                    icon = Icons.Rounded.Translate,
                    background = EmeraldMint.copy(alpha = 0.24f),
                    contentColor = EmeraldMint,
                    borderColor = EmeraldMint.copy(alpha = 0.50f),
                    onClick = {
                        val cropped = getValidCrop() ?: return@CropPillButton
                        onTranslateCrop(cropped)
                    }
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(RoseCoral.copy(alpha = 0.16f))
                        .border(1.dp, RoseCoral.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Batal",
                        tint = RoseCoral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CropPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(borderColor, Color.White.copy(alpha = 0.10f))),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.size(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}
