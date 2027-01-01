/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartedPlayTest {

    private fun countedTransitions(play: StartedPlay?, vararg transitions: Pair<String, Long>): List<String> =
        transitions.filterNot { (id, atMs) -> play?.isEcho(id, atMs) == true }.map { it.first }

    @Test
    fun crossfadeSkip_reportsNothingMoreToCount() {
        val play = StartedPlay(fromMediaId = "a", toMediaId = "b", startedAtMs = 1_000L)

        assertEquals(
            emptyList<String>(),
            countedTransitions(play, "b" to 1_000L, "a" to 1_015L, "b" to 1_320L)
        )
    }

    @Test
    fun automaticAndNotificationChanges_areStillCounted() {
        val play = StartedPlay(fromMediaId = "a", toMediaId = "b", startedAtMs = 1_000L)

        assertEquals(listOf("c"), countedTransitions(play, "b" to 1_000L, "c" to 1_500L))
        assertEquals(listOf("b", "a"), countedTransitions(play, "b" to 200_000L, "a" to 400_000L))
        assertEquals(listOf("a", "b"), countedTransitions(null, "a" to 1_000L, "b" to 1_500L))
    }

    @Test
    fun queueReplacement_isTakenOnceAndOnlyForItsSong() {
        val play = StartedPlay("a", "a", startedAtMs = 0L, replacesQueue = true)

        assertFalse(play.takeQueueReplacement("b"))
        assertTrue(play.takeQueueReplacement("a"))
        assertFalse(play.takeQueueReplacement("a"))
        assertFalse(StartedPlay("a", "a", startedAtMs = 0L).takeQueueReplacement("a"))
    }
}
