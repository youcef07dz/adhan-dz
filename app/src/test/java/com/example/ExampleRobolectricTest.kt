package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PrefsStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals(context.getString(R.string.app_name), appName)
  }

  @Test
  fun `follow system sound profile defaults on and persists`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("adhan_algeria_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    val storage = PrefsStorage(context)
    assertTrue(storage.loadSettings().followSystemSoundProfile)
    storage.saveSettings(storage.loadSettings().copy(followSystemSoundProfile = false))
    assertFalse(storage.loadSettings().followSystemSoundProfile)
  }
}
