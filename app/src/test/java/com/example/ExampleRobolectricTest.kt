package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.capture.CropShareHelper
import com.example.capture.ScreenCaptureCoordinator
import com.example.data.preferences.BrowserBookmark
import com.example.data.preferences.OverlaySettings
import com.example.system.CapturePurpose
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("R Space", appName)
  }

  @Test
  fun `overlay settings expose expected R Space defaults`() {
    val defaults = OverlaySettings()
    assertEquals("BUBBLE", defaults.bubbleStyle)
    assertEquals(8f, defaults.edgeWidthDp)
    assertEquals(68f, defaults.edgeHeightDp)
    assertEquals("CROP_TO_AI", defaults.bubbleDoubleTapAction)
    assertEquals("HIDE_BUBBLE", defaults.bubbleLongPressAction)
    assertTrue(defaults.customBookmarks.isEmpty())

    val bookmark = BrowserBookmark("Perplexity", "https://www.perplexity.ai")
    assertEquals("Perplexity", bookmark.title)
    assertEquals("https://www.perplexity.ai", bookmark.url)
  }

  @Test
  fun `crop cache and bridge state work correctly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
    val (file, uri) = CropShareHelper.saveCropToCache(context, bmp)
    assertTrue(file.exists())
    assertTrue(file.length() > 0L)
    assertTrue(uri.toString().contains("fileprovider"))

    val b64 = CropShareHelper.bitmapToJpegBase64(bmp)
    assertTrue(b64.isNotEmpty())

    OverlayBridge.setLatestCropResult(bmp, uri)
    assertEquals(uri, OverlayBridge.latestCropCacheUri.value)
    assertNotNull(OverlayBridge.pendingCroppedAiBitmap.value)

    OverlayBridge.clearCropAttachment()
    assertNull(OverlayBridge.latestCropCacheUri.value)
    assertNull(OverlayBridge.pendingCroppedAiBitmap.value)
  }

  @Test
  fun `capture coordinator maps purposes to overlay modes`() {
    assertEquals(
      FloatingToolMode.CROP_TO_AI,
      ScreenCaptureCoordinator.targetModeFor(CapturePurpose.CROP_TO_AI)
    )
    assertEquals(
      FloatingToolMode.CROP_TO_TRANSLATE,
      ScreenCaptureCoordinator.targetModeFor(CapturePurpose.CROP_TO_TRANSLATE)
    )
    assertEquals(
      FloatingToolMode.CROP_TO_SEARCH,
      ScreenCaptureCoordinator.targetModeFor(CapturePurpose.CROP_TO_SEARCH)
    )
    assertEquals(
      FloatingToolMode.COLOR_PICKER,
      ScreenCaptureCoordinator.targetModeFor(CapturePurpose.COLOR_PICKER)
    )
  }
}
