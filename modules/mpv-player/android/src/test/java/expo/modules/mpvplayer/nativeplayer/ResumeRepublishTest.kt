package expo.modules.mpvplayer.nativeplayer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeRepublishTest {
    @Test
    fun republishesOnceWhenTheClockMovesAfterAResume() {
        val republish = ResumeRepublish()
        republish.onPauseChanged(isPaused = false, position = 100.0)
        assertFalse(republish.shouldRepublish(100.0, atMs = 0))
        assertTrue(republish.shouldRepublish(100.04, atMs = 40))
        assertFalse(republish.shouldRepublish(101.04, atMs = 1040))
    }

    @Test
    fun aPauseBeforeTheClockMovesCancelsIt() {
        val republish = ResumeRepublish()
        republish.onPauseChanged(isPaused = false, position = 100.0)
        republish.onPauseChanged(isPaused = true, position = 100.0)
        assertFalse(republish.shouldRepublish(100.5, atMs = 500))
    }

    @Test
    fun republishesOnceWhenTheClockMovesAfterARestart() {
        val republish = ResumeRepublish()
        republish.onStarted(position = 600.0)
        assertFalse(republish.shouldRepublish(600.0, atMs = 0))
        assertTrue(republish.shouldRepublish(600.04, atMs = 40))
        assertFalse(republish.shouldRepublish(601.04, atMs = 1040))
    }

    @Test
    fun ticksWithoutAResumeDoNotRepublish() {
        assertFalse(ResumeRepublish().shouldRepublish(42.0, atMs = 0))
    }

    // Hold-to-speed released at 2x: mpv plays out its queued audio at 2x first.
    @Test
    fun republishesOnceTheClockRunsAtTheNewRate() {
        val republish = ResumeRepublish()
        republish.onRateChanged(1.0)
        assertFalse(republish.shouldRepublish(200.0, atMs = 0))
        assertFalse(republish.shouldRepublish(201.5, atMs = 1000))
        assertTrue(republish.shouldRepublish(202.5, atMs = 2000))
        assertFalse(republish.shouldRepublish(203.5, atMs = 3000))
    }

    @Test
    fun ticksTooCloseTogetherDoNotMeasureTheRate() {
        val republish = ResumeRepublish()
        republish.onRateChanged(2.0)
        assertFalse(republish.shouldRepublish(300.0, atMs = 0))
        assertFalse(republish.shouldRepublish(300.04, atMs = 20))
        assertTrue(republish.shouldRepublish(302.0, atMs = 1000))
    }

    @Test
    fun aPauseCancelsARateChange() {
        val republish = ResumeRepublish()
        republish.onRateChanged(1.0)
        assertFalse(republish.shouldRepublish(400.0, atMs = 0))
        republish.onPauseChanged(isPaused = true, position = 400.2)
        assertFalse(republish.shouldRepublish(401.2, atMs = 1200))
    }
}
