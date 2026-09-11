package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.camera.SampleTextureTheme
import com.example.camera.TextureAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    assertEquals("TexturePlay", appName)
  }

  @Test
  fun `texture analyzer generates world from sample texture`() {
    val bitmap = TextureAnalyzer.createSampleTexture(SampleTextureTheme.CYBER_NEON)
    assertNotNull(bitmap)

    val world = TextureAnalyzer.processBitmap(bitmap, "Test Cyber")
    assertEquals("Test Cyber", world.title)
    assertTrue(world.tiles.isNotEmpty())
    assertNotNull(world.palette)
  }
}

