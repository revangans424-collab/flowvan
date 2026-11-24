package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ScanRecordEntity
import com.example.scanner.DocumentPdfHelper
import com.example.scanner.QrCodeAnalyzer
import com.example.system.DeviceControlHelper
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
import java.io.File
import java.util.concurrent.Executors

@Composable
fun ScannerSubScreen(
    cameraGranted: Boolean,
    scans: List<ScanRecordEntity>,
    summarizingScanId: Long?,
    onRefreshPermissions: () -> Unit,
    onQrDetected: (String) -> Unit,
    onCaptureDocument: (Bitmap, Boolean) -> Unit,
    onPickDocumentUri: (Uri, Boolean) -> Unit,
    onDeleteScan: (Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var qrMode by remember { mutableStateOf(true) }
    var exportAsPdf by remember { mutableStateOf(true) }
    var latestQr by remember { mutableStateOf<String?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val docPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onPickDocumentUri(it, exportAsPdf) }
    }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassChip(
                    selected = qrMode,
                    onClick = { qrMode = true },
                    label = "QR & Barcode",
                    leadingIcon = Icons.Rounded.QrCodeScanner
                )
                LiquidGlassChip(
                    selected = !qrMode,
                    onClick = { qrMode = false },
                    label = "Doc Scanner",
                    leadingIcon = Icons.Rounded.DocumentScanner
                )
                Spacer(Modifier.weight(1f))
                LiquidGlassChip(
                    selected = exportAsPdf,
                    onClick = { exportAsPdf = !exportAsPdf },
                    label = if (exportAsPdf) "PDF" else "JPG",
                    accent = EmeraldMint
                )
            }
        }

        item {
            if (!cameraGranted) {
                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    accentGlow = CyanElectric,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassSquircleIcon(
                            icon = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            accent = CyanElectric,
                            size = 52.dp,
                            iconSize = 26.dp
                        )
                        Text(
                            text = "Camera permission needed for live QR & Document scanning",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassButton(
                                onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                accent = CyanElectric,
                                modifier = Modifier.testTag("grant_camera_scanner_button")
                            ) {
                                Text("Enable Camera", color = MidnightBlack, fontWeight = FontWeight.Bold)
                            }
                            LiquidGlassButton(
                                onClick = {
                                    docPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                outlined = true
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Doc")
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val cap = ImageCapture.Builder().build()
                                imageCapture = cap
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .apply {
                                        setAnalyzer(
                                            cameraExecutor,
                                            QrCodeAnalyzer { detected ->
                                                if (qrMode) {
                                                    latestQr = detected
                                                    onQrDetected(detected)
                                                }
                                            }
                                        )
                                    }
                                try {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        cap,
                                        analysis
                                    )
                                } catch (e: Exception) {
                                    Log.e("ScannerSubScreen", "Camera bind failed", e)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                isOverlay = true
                            )
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = {
                                val cap = imageCapture ?: return@LiquidGlassButton
                                cap.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToBitmap(image)
                                            image.close()
                                            if (bmp != null) {
                                                onCaptureDocument(bmp, exportAsPdf)
                                                Toast.makeText(
                                                    context,
                                                    "Document saved as ${if (exportAsPdf) "PDF" else "JPG"}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            Toast.makeText(
                                                context,
                                                "Capture failed: ${exception.message}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            },
                            accent = EmeraldMint,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = MidnightBlack, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan to ${if (exportAsPdf) "PDF" else "JPG"}", color = MidnightBlack, fontWeight = FontWeight.Bold)
                        }
                        LiquidGlassButton(
                            onClick = {
                                docPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            outlined = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (latestQr != null) {
            item {
                val qrText = latestQr!!
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    tintColor = EmeraldMint.copy(alpha = 0.16f),
                    accentGlow = EmeraldMint,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("QR Detected", style = MaterialTheme.typography.labelSmall, color = EmeraldMint)
                            Text(qrText, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = {
                            DeviceControlHelper.copyToClipboard(context, "QR", qrText)
                        }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy QR", tint = CyanElectric)
                        }
                        if (qrText.startsWith("http://") || qrText.startsWith("https://")) {
                            IconButton(onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(qrText))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }) {
                                Icon(Icons.Rounded.OpenInBrowser, "Open Link", tint = IndigoElectric)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Scan History (${scans.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (scans.isEmpty()) {
            item {
                Text(
                    text = "No QR codes or scanned documents yet. Scan with camera or pick a document photo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(scans, key = { it.id }) { scan ->
                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${scan.type} • ${scan.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanElectric
                            )
                            Text(
                                text = scan.contentOrPath,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        if (scan.type == "QR") {
                            IconButton(onClick = {
                                DeviceControlHelper.copyToClipboard(context, "QR", scan.contentOrPath)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, "Copy", tint = CyanElectric)
                            }
                        } else {
                            IconButton(onClick = {
                                val file = File(scan.contentOrPath)
                                if (file.exists()) {
                                    val mime = if (scan.type == "DOC_PDF") "application/pdf" else "image/jpeg"
                                    DocumentPdfHelper.shareFile(context, file, mime)
                                }
                            }) {
                                Icon(Icons.Rounded.Share, "Share document", tint = EmeraldMint)
                            }
                        }
                        IconButton(onClick = { onDeleteScan(scan.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = RoseCoral)
                        }
                    }
                    if (summarizingScanId == scan.id) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanElectric)
                            Spacer(Modifier.width(6.dp))
                            Text("Summarizing document with Gemini...", style = MaterialTheme.typography.labelSmall)
                        }
                    } else if (scan.aiSummary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "AI Summary: ${scan.aiSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
