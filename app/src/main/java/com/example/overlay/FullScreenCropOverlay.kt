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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.capture.CropShareHelper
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
        CropShareHelper.copyCropUriToClipboard(context, uri)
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

        // Subtle instruction header + Auto-on-release toggle at top
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 38.dp),
            shape = RoundedCornerShape(50),
            color = ObsidianSurface.copy(alpha = 0.90f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = purposeLabel,
                    style = MaterialTheme.typography.labelMedium,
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
                    color = if (autoSendOnRelease) ObsidianBackground else CyanElectric,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (autoSendOnRelease) CyanElectric else ObsidianCardElevated)
                        .clickable { autoSendOnRelease = !autoSendOnRelease }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Dynamic Action Pill directly beneath (or above) the selection rectangle
        val barWidthPx = actionBarSize.width.takeIf { it > 0 } ?: with(density) { 330.dp.roundToPx() }
        val barHeightPx = actionBarSize.height.takeIf { it > 0 } ?: with(density) { 64.dp.roundToPx() }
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
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface.copy(alpha = 0.96f),
                modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CropPillButton(
                        label = "Tanya AI",
                        icon = Icons.Rounded.AutoAwesome,
                        background = CyanElectric,
                        contentColor = ObsidianBackground,
                        onClick = { sendCropToMiniBrowser() }
                    )
                    CropPillButton(
                        label = "Google",
                        icon = Icons.Rounded.ImageSearch,
                        background = IndigoElectric.copy(alpha = 0.25f),
                        contentColor = SlateTextPrimary,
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
                        background = ObsidianCardElevated,
                        contentColor = SlateTextPrimary,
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
                        background = EmeraldMint.copy(alpha = 0.22f),
                        contentColor = EmeraldMint,
                        onClick = {
                            val cropped = getValidCrop() ?: return@CropPillButton
                            onTranslateCrop(cropped)
                        }
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Batal",
                            tint = RoseCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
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
            color = contentColor
        )
    }
}
