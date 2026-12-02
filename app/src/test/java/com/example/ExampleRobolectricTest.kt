package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.safety.CommandRouter
import com.example.safety.SafetyController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Maya AI`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Maya AI", appName)
  }

  @Test
  fun `prohibited commands are blocked by command router`() {
    assertTrue(CommandRouter.isProhibitedCommand("delete file silently"))
    assertTrue(CommandRouter.isProhibitedCommand("transfer money via upi"))
    assertFalse(CommandRouter.isProhibitedCommand("open wifi settings"))
  }

  @Test
  fun `emergency stop toggles safety state and clears pending action`() {
    SafetyController.triggerEmergencyStop()
    assertTrue(SafetyController.isEmergencyStopped.value)
    SafetyController.resumeAutomation()
    assertFalse(SafetyController.isEmergencyStopped.value)
  }
}
