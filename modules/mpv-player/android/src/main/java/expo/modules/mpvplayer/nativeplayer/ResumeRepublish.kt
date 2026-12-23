package expo.modules.mpvplayer.nativeplayer

/**
 * The media session is published at an unpause from the paused position, but
 * mpv starts moving a few hundred ms later, so the session runs ahead of the
 * picture. The first time-pos that has moved past the position playback
 * resumed from is mpv's real clock: the session is republished from it, once
 * per resume.
 */
internal class ResumeRepublish {
    private var resumedAt: Double? = null

    fun onPauseChanged(isPaused: Boolean, position: Double) {
        resumedAt = if (isPaused) null else position
    }

    /** True for the first tick that has moved past the position playback resumed from. */
    fun shouldRepublish(position: Double): Boolean {
        val from = resumedAt ?: return false
        if (position == from) return false
        resumedAt = null
        return true
    }
}
