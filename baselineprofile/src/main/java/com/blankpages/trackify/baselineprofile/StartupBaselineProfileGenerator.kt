package com.blankpages.trackify.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupBaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun startupAndCriticalJourneys() = baselineProfileRule.collect(
        packageName = "com.blankpages.trackify",
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        device.waitForIdle()

        // (Journey) > Scroll home content.
        runCatching {
            val scrollable = device.findObject(By.scrollable(true))
            scrollable?.scroll(Direction.DOWN, 0.8f)
            device.waitForIdle()
            scrollable?.scroll(Direction.UP, 0.8f)
            device.waitForIdle()
        }

        // (Journey) > Open main tabs.
        val tabLabels = listOf("Rekap", "Lokasi", "Catatan", "Home")
        for (label in tabLabels) {
            runCatching {
                val tab = device.wait(Until.findObject(By.descContains(label)), 1_500)
                    ?: device.wait(Until.findObject(By.textContains(label)), 1_000)
                tab?.click()
                device.waitForIdle()
            }
        }
    }
}
