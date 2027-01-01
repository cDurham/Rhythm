/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsScrollTest {

    @Test
    fun `requests no further frames when there is nothing to follow`() = runBlocking {
        val clock = BroadcastFrameClock()
        val job = launch(clock) {
            LazyListState().followLyricsAnchor(
                targetIndex = { -1 },
                timeToNextLineMs = { 1_000L },
                shouldFollow = { true },
                noAnimation = { false }
            )
        }
        yield()
        assertTrue(clock.hasAwaiters)

        clock.sendFrame(16_000_000L)
        repeat(5) { yield() }
        assertFalse(clock.hasAwaiters)

        job.cancelAndJoin()
    }
}
