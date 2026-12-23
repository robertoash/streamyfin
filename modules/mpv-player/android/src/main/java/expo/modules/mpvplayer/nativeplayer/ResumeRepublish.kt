package expo.modules.mpvplayer.nativeplayer

import kotlin.math.abs

/**
 * The media session is published as playing at an unpause, a restart (start,
 * seek) and the end of a buffering stall, from where playback stood, but mpv
 * starts moving a few hundred ms later, so the session runs ahead of the
 * picture. The first time-pos that has moved past that position is mpv's real
 * clock: the session is republished from it, once per (re)start.
 *
 * A rate change (speed menu, hold-to-speed) is published at the new rate from
 * mpv's clock at the change, but mpv goes on at the old rate for a moment
 * (audio already queued), so the session settles off the picture by that much.
 * The first tick that has moved at the new rate since the one before is
 * republished, once per change.
 */
internal class ResumeRepublish {
    private class Tick(val position: Double, val atMs: Long)

    private var resumedAt: Double? = null
    private var newRate: Double? = null
    private var rateTick: Tick? = null

    fun onPauseChanged(isPaused: Boolean, position: Double) {
        if (isPaused) {
            resumedAt = null
            newRate = null
        } else {
            onStarted(position)
        }
    }

    /** Playback goes on from [position] after a restart or a buffering stall. */
    fun onStarted(position: Double) {
        resumedAt = position
    }

    /** Playback goes on at [rate] from now. */
    fun onRateChanged(rate: Double) {
        newRate = rate
        rateTick = null
    }

    /** True for the first tick of a (re)start or a rate change that shows mpv's real clock. */
    fun shouldRepublish(position: Double, atMs: Long): Boolean {
        val moved = movedSinceStart(position)
        val settled = settledAtNewRate(position, atMs)
        return moved || settled
    }

    private fun movedSinceStart(position: Double): Boolean {
        val from = resumedAt ?: return false
        if (position == from) return false
        resumedAt = null
        return true
    }

    private fun settledAtNewRate(position: Double, atMs: Long): Boolean {
        val rate = newRate ?: return false
        val previous = rateTick
        if (previous == null) {
            rateTick = Tick(position, atMs)
            return false
        }
        val elapsedSec = (atMs - previous.atMs) / 1000.0
        if (elapsedSec < MIN_RATE_WINDOW_SEC) return false
        rateTick = Tick(position, atMs)
        val measured = (position - previous.position) / elapsedSec
        if (abs(measured - rate) > rate * RATE_TOLERANCE) return false
        newRate = null
        return true
    }

    private companion object {
        // Ticks closer than this (a duration change, a restart) measure frame
        // jitter, not a rate; time-pos ticks come once a second.
        const val MIN_RATE_WINDOW_SEC = 0.5
        const val RATE_TOLERANCE = 0.15
    }
}
