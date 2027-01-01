/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

/**
 * A play the app itself started and counts itself. The player reports it back as one or more media
 * item transitions: a crossfade skip goes to the new song, back to the old one until the players
 * swap, then to the new one again.
 */
internal class StartedPlay(
    private val fromMediaId: String?,
    private val toMediaId: String,
    private val startedAtMs: Long,
    private var replacesQueue: Boolean = false
) {
    fun isEcho(mediaId: String, nowMs: Long): Boolean =
        nowMs - startedAtMs < ECHO_WINDOW_MS && (mediaId == toMediaId || mediaId == fromMediaId)

    /** True once, when a replaced queue starts on [mediaId], even if that song was already current. */
    fun takeQueueReplacement(mediaId: String): Boolean {
        if (!replacesQueue || mediaId != toMediaId) return false
        replacesQueue = false
        return true
    }

    companion object {
        const val ECHO_WINDOW_MS = 2_000L
    }
}
