package com.example

import com.example.safety.CommandRouter
import com.example.safety.SafetyController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun prohibitedCommands_areBlocked() {
    assertTrue(CommandRouter.isProhibitedCommand("delete file silently"))
    assertTrue(CommandRouter.isProhibitedCommand("transfer money via upi"))
    assertFalse(CommandRouter.isProhibitedCommand("open wifi settings"))
  }

  @Test
  fun emergencyStop_togglesSafetyState() {
    SafetyController.triggerEmergencyStop()
    assertTrue(SafetyController.isEmergencyStopped.value)
    SafetyController.resumeAutomation()
    assertFalse(SafetyController.isEmergencyStopped.value)
  }
}
