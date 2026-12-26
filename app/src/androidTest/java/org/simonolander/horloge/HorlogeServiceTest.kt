package org.simonolander.horloge

import android.app.ActivityManager
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.simonolander.horloge.model.Beat
import org.simonolander.horloge.model.Chime
import org.simonolander.horloge.model.Sounds
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Runs the real service and watches the system's list of active audio players.
 * That list covers the whole device, so nothing else may be playing audio.
 */
@RunWith(AndroidJUnit4::class)
class HorlogeServiceTest {
    // The app starts the service from a visible activity, so the test does too.
    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val audioManager = context.getSystemService(AudioManager::class.java)

    // The sound lasts 0.9 seconds, which leaves a silent gap between beats.
    private val chime =
        Chime(
            id = Chime.randomId(),
            name = "Test chime",
            beats =
                listOf(
                    Beat(
                        id = Beat.randomId(),
                        sound = Sounds.ALL.first { it.resourceId == R.raw.benboncan__stainless_steel_bowl },
                        period = PERIOD,
                        delay = Duration.ZERO,
                        volume = 0.1,
                    ),
                ),
            volume = 1.0,
        )

    @Before
    fun requireSilence() {
        assertTrue("Other audio is playing on the device", waitUntil(5.seconds) { !isAudioPlaying() })
    }

    @After
    fun stopService() {
        context.stopService(HorlogeService.createStartIntent(context, chime))
        waitUntil(5.seconds) { !isAudioPlaying() }
    }

    @Test
    fun playsChimeRepeatedlyInForeground() {
        startChime()

        assertEquals("Number of beats played", 3, countBeats(atMost = 3, within = PERIOD * 5))
        assertTrue("Service is not in the foreground", isServiceInForeground())
    }

    @Test
    fun stopIntentStopsChime() {
        startChime()
        assertEquals("Number of beats played", 1, countBeats(atMost = 1, within = PERIOD * 3))

        context.startService(HorlogeService.createStopIntent(context))

        assertTrue("Service is still running", waitUntil(5.seconds) { runningService() == null })
        assertTrue("Last beat never ended", waitUntil(5.seconds) { !isAudioPlaying() })
        assertEquals("Beats played after stop", 0, countBeats(atMost = 1, within = PERIOD * 2))
    }

    private fun startChime() {
        context.startForegroundService(HorlogeService.createStartIntent(context, chime))
    }

    /** Counts transitions from silence to playing, returning early at [atMost]. */
    private fun countBeats(
        atMost: Int,
        within: Duration,
    ): Int {
        var beats = 0
        var wasPlaying = false
        waitUntil(within) {
            val isPlaying = isAudioPlaying()
            if (isPlaying && !wasPlaying) beats++
            wasPlaying = isPlaying
            beats >= atMost
        }
        return beats
    }

    private fun isAudioPlaying(): Boolean = audioManager.activePlaybackConfigurations.isNotEmpty()

    private fun isServiceInForeground(): Boolean = runningService()?.foreground == true

    // Deprecated for inspecting other apps, but still returns the caller's own services.
    @Suppress("DEPRECATION")
    private fun runningService(): ActivityManager.RunningServiceInfo? =
        context
            .getSystemService(ActivityManager::class.java)
            .getRunningServices(Int.MAX_VALUE)
            .find { it.service.className == HorlogeService::class.java.name }

    private fun waitUntil(
        timeout: Duration,
        condition: () -> Boolean,
    ): Boolean {
        val deadline = SystemClock.elapsedRealtime() + timeout.inWholeMilliseconds
        while (SystemClock.elapsedRealtime() < deadline) {
            if (condition()) return true
            SystemClock.sleep(20)
        }
        return false
    }

    private companion object {
        val PERIOD = 2_000.milliseconds
    }
}
