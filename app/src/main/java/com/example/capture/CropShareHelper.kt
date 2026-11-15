package com.example.capture

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object CropShareHelper {

    fun saveCropToCache(context: Context, croppedBitmap: Bitmap): Pair<File, Uri> {
        context.cacheDir.mkdirs()
        // Clean previous temp crop files so cache stays lightweight
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("vanflow_crop_") && file.name.endsWith(".jpg")) {
                runCatching { file.delete() }
            }
        }

        val outFile = File(context.cacheDir, "vanflow_crop_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { stream ->
            croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 94, stream)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        return outFile to uri
    }

    fun copyCropUriToClipboard(context: Context, uri: Uri) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "VanFlow Crop", uri))
        }
    }

    fun bitmapToJpegBase64(bitmap: Bitmap, maxDim: Int = 1280): String {
        val largest = max(bitmap.width, bitmap.height)
        val scaled = if (largest > maxDim && largest > 0) {
            val ratio = maxDim.toFloat() / largest.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
                (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, baos)
        if (scaled !== bitmap) scaled.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Sends the cropped image URI directly via Android ACTION_SEND / Google Lens / Google App / Chrome
     * without requiring any login inside VanFlow.
     */
    fun sendCropToGoogleAi(context: Context, uri: Uri, preferDirectGoogle: Boolean = false) {
        val targetPackages = listOf(
            "com.google.ar.lens",
            "com.google.android.googlequicksearchbox",
            "com.google.android.apps.bard",
            "com.android.chrome"
        )

        targetPackages.forEach { pkg ->
            runCatching {
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val baseSendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Jelaskan / cari informasi dari gambar ini")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (preferDirectGoogle) {
            val pm = context.packageManager
            for (pkg in targetPackages) {
                val targeted = Intent(baseSendIntent).setPackage(pkg)
                val resolved = pm.queryIntentActivities(targeted, PackageManager.MATCH_DEFAULT_ONLY)
                if (resolved.isNotEmpty()) {
                    runCatching {
                        context.startActivity(targeted)
                        return
                    }
                }
            }
        }

        val chooser = Intent.createChooser(baseSendIntent, "Kirim hasil crop ke Google / AI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(
                context,
                "Tidak ada aplikasi penerima gambar yang tersedia",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
