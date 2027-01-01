/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

/** The system draws the seconds, so only a new end time or a new whole minute needs a repost. */
internal object SleepTimerNotificationPolicy {
    data class PostKey(val endTimeMs: Long, val remainingMinutes: Long)

    fun postKey(endTimeMs: Long, remainingMs: Long): PostKey =
        PostKey(endTimeMs, (remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L)
}
