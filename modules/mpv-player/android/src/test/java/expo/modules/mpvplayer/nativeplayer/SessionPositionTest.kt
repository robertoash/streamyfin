package expo.modules.mpvplayer.nativeplayer

import expo.modules.mpvplayer.nativeplayer.engine.RecordingLocalEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The position the media session publishes, for apps that follow it (subtitle overlays, lock screen). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SessionPositionTest {
    // The frame callback stops at a stall and the position then moves only on the once-a-second
    // tick, so it lags mpv's clock; joining forces 1x, and its publish starts from that clock.
    @Test
    fun joiningAGroupIsPublishedFromTheEngineClock() {
        val viewModel = PlayerViewModel()
        val engine = RecordingLocalEngine()
        viewModel.engine = engine
        viewModel.onPositionChanged(100.0, 3600.0, 0.0)
        engine.currentPosition = 100.8
        val published = mutableListOf<Double>()
        viewModel.onPlaybackStateSync = { published += viewModel.displayPosition }

        viewModel.updateSyncPlay(SyncPlayStateRecord().apply {
            groupId = "group"
            connected = true
        })

        assertEquals(listOf(100.8), published)
    }

    // A paused seek lands while a finger drags the bar: the session gets the landing, the bar
    // stays under the finger, and a drag cancelled there leaves the session on the landing.
    @Test
    fun aLandingDuringADragIsPublishedAndTheBarStaysUnderTheFinger() {
        val viewModel = PlayerViewModel()
        val session = MediaSessionController(RuntimeEnvironment.getApplication(), viewModel) {}
        val published = mutableListOf<Double>()
        viewModel.onPlaybackStateSync = { published += session.target.positionSeconds }

        viewModel.seekLocal(100.0)
        viewModel.startScrubbing()
        viewModel.updateScrub(300.0)
        viewModel.onSeekCompleted(requestId = 1, position = 96.5, duration = 3600.0, cacheSeconds = 0.0)
        viewModel.onPlaybackRestarted(position = 96.5, duration = 3600.0, cacheSeconds = 0.0)

        assertEquals(listOf(100.0, 96.5), published)
        assertEquals(300.0, viewModel.barPosition, 0.0)

        viewModel.endScrubDrag(seeks = false)
        assertEquals(96.5, session.target.positionSeconds, 0.0)
    }
}
