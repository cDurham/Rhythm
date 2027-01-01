/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SleepTimerNotificationPolicyTest {

    private val endTimeMs = 1_800_000_000_000L

    @Test
    fun postKey_changesOncePerMinuteOverAWholeTimer() {
        val totalMs = 30 * 60_000L
        val posts = (totalMs downTo 1_000L step 1_000L)
            .map { SleepTimerNotificationPolicy.postKey(endTimeMs, it) }
            .distinct()

        assertEquals((30L downTo 1L).toList(), posts.map { it.remainingMinutes })
    }

    @Test
    fun postKey_roundsPartMinutesUp() {
        assertEquals(30L, SleepTimerNotificationPolicy.postKey(endTimeMs, 30 * 60_000L - 5L).remainingMinutes)
        assertEquals(29L, SleepTimerNotificationPolicy.postKey(endTimeMs, 29 * 60_000L).remainingMinutes)
        assertEquals(1L, SleepTimerNotificationPolicy.postKey(endTimeMs, 1L).remainingMinutes)
        assertEquals(0L, SleepTimerNotificationPolicy.postKey(endTimeMs, -50L).remainingMinutes)
    }

    @Test
    fun postKey_changesWhenTheTimerIsExtendedWithinTheSameMinute() {
        assertNotEquals(
            SleepTimerNotificationPolicy.postKey(endTimeMs, 5 * 60_000L - 10_000L),
            SleepTimerNotificationPolicy.postKey(endTimeMs + 10_000L, 5 * 60_000L)
        )
    }
}
