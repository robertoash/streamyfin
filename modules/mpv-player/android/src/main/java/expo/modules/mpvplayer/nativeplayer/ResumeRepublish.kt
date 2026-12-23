package expo.modules.mpvplayer.nativeplayer

/**
 * The media session is published as playing at an unpause, a restart (start,
 * seek) and the end of a buffering stall, from where playback stood, but mpv
 * starts moving a few hundred ms later, so the session runs ahead of the
 * picture. The first time-pos that has moved past that position is mpv's real
 * clock: the session is republished from it, once per (re)start.
 */
internal class ResumeRepublish {
    private var resumedAt: Double? = null

    fun onPauseChanged(isPaused: Boolean, position: Double) {
        if (isPaused) resumedAt = null else onStarted(position)
    }

    /** Playback goes on from [position] after a restart or a buffering stall. */
    fun onStarted(position: Double) {
        resumedAt = position
    }

    /** True for the first tick that has moved past the position playback resumed from. */
    fun shouldRepublish(position: Double): Boolean {
        val from = resumedAt ?: return false
        if (position == from) return false
        resumedAt = null
        return true
    }
}
