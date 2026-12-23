package expo.modules.mpvplayer.nativeplayer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeRepublishTest {
    @Test
    fun republishesOnceWhenTheClockMovesAfterAResume() {
        val republish = ResumeRepublish()
        republish.onPauseChanged(isPaused = false, position = 100.0)
        assertFalse(republish.shouldRepublish(100.0))
        assertTrue(republish.shouldRepublish(100.04))
        assertFalse(republish.shouldRepublish(101.04))
    }

    @Test
    fun aPauseBeforeTheClockMovesCancelsIt() {
        val republish = ResumeRepublish()
        republish.onPauseChanged(isPaused = false, position = 100.0)
        republish.onPauseChanged(isPaused = true, position = 100.0)
        assertFalse(republish.shouldRepublish(100.5))
    }

    @Test
    fun republishesOnceWhenTheClockMovesAfterARestart() {
        val republish = ResumeRepublish()
        republish.onStarted(position = 600.0)
        assertFalse(republish.shouldRepublish(600.0))
        assertTrue(republish.shouldRepublish(600.04))
        assertFalse(republish.shouldRepublish(601.04))
    }

    @Test
    fun ticksWithoutAResumeDoNotRepublish() {
        assertFalse(ResumeRepublish().shouldRepublish(42.0))
    }
}
