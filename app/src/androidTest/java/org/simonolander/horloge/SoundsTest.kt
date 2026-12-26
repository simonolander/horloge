package org.simonolander.horloge

import android.content.Context
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.simonolander.horloge.model.Sound
import org.simonolander.horloge.model.Sounds

@RunWith(AndroidJUnit4::class)
class SoundsTest {
    // Android may silence apps that have no visible activity.
    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun everySoundIsPlayable() {
        val unplayable = Sounds.ALL.filterNot(::isPlayable).map { it.name }
        assertEquals("Unplayable sounds", emptyList<String>(), unplayable)
    }

    /** Plays the sound silently until the playback position moves. */
    private fun isPlayable(sound: Sound): Boolean {
        val player = MediaPlayer.create(context, sound.resourceId) ?: return false
        try {
            player.setVolume(0f, 0f)
            player.start()
            val deadline = SystemClock.elapsedRealtime() + TIMEOUT_MS
            while (SystemClock.elapsedRealtime() < deadline) {
                if (player.currentPosition > 0) return true
                SystemClock.sleep(10)
            }
            return false
        } finally {
            player.release()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 3_000L
    }
}
