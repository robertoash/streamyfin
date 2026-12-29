package expo.modules.mpvplayer.nativeplayer

import expo.modules.mpvplayer.nativeplayer.engine.RecordingLocalEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

/** What the media session is told of the rate when a hold-to-speed meets a group join or a picked speed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HoldSpeedRepublishTest {
    // Joining a group clears the hold, so the last thing published must be the cleared rate.
    @Test
    fun joiningAGroupDuringAHoldEndsPublishedAtTheBaseSpeed() {
        val viewModel = PlayerViewModel()
        val rates = mutableListOf<Double>()
        viewModel.onPlaybackStateSync = { rates += viewModel.playbackRate }

        viewModel.startHoldSpeed()
        viewModel.updateSyncPlay(SyncPlayStateRecord().apply {
            groupId = "group"
            connected = true
        })

        assertEquals(1.0, viewModel.playbackRate, 0.0)
        assertEquals(1.0, rates.last(), 0.0)
    }

    // mpv plays out its queued audio at the hold rate first: the join is republished from the
    // first tick that moves at 1x, as a rate change is.
    @Test
    fun joiningAGroupDuringAHoldIsRepublishedOnceTheBaseSpeedRuns() {
        val viewModel = PlayerViewModel()
        val engine = RecordingLocalEngine().apply { currentPosition = 100.0 }
        viewModel.engine = engine
        viewModel.onPositionChanged(100.0, 3600.0, 0.0)
        viewModel.onPauseChanged(isPaused = false)
        viewModel.onPositionChanged(100.04, 3600.0, 0.0)
        viewModel.startHoldSpeed()
        viewModel.updateSyncPlay(SyncPlayStateRecord().apply {
            groupId = "group"
            connected = true
        })
        var publishes = 0
        viewModel.onPlaybackStateSync = { publishes++ }

        ShadowSystemClock.advanceBy(Duration.ofMillis(1000))
        viewModel.onPositionChanged(101.0, 3600.0, 0.0)
        ShadowSystemClock.advanceBy(Duration.ofMillis(1000))
        viewModel.onPositionChanged(102.0, 3600.0, 0.0)

        assertEquals(1, publishes)
    }

    // A speed picked during a hold wins at once: the hold ends, and lifting the finger changes nothing.
    @Test
    fun aSpeedPickedDuringAHoldReplacesTheHold() {
        val viewModel = PlayerViewModel()
        val engine = RecordingLocalEngine()
        viewModel.engine = engine
        val rates = mutableListOf<Double>()
        viewModel.onPlaybackStateSync = { rates += viewModel.playbackRate }

        viewModel.startHoldSpeed()
        viewModel.setSpeed(1.5)

        assertFalse(viewModel.isHoldSpeedActive)
        assertEquals(1.5, viewModel.playbackRate, 0.0)
        assertEquals(1.5, rates.last(), 0.0)

        viewModel.stopHoldSpeed()

        assertEquals(1.5, viewModel.playbackRate, 0.0)
        assertEquals(listOf("setSpeed ${viewModel.uiOptions.holdToSpeedRate}", "setSpeed 1.5"), engine.speeds)
    }
}
