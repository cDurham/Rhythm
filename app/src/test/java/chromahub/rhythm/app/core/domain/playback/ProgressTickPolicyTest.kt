/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTickPolicyTest {

    @Test
    fun foreground_alwaysTicks() {
        assertTrue(shouldTick(isUiForeground = true))
        assertTrue(shouldTick(isUiForeground = true, hasSyncedLyrics = true))
    }

    @Test
    fun background_syncedLyricsAloneDoNotTick() {
        assertFalse(shouldTick(hasSyncedLyrics = true))
        assertFalse(shouldTick(hasSyncedLyrics = true, isBroadcastStatusEnabled = true))
    }

    @Test
    fun background_syncedLyricsTickForEachConsumer() {
        assertTrue(shouldTick(hasSyncedLyrics = true, hasLyricsWidget = true))
        assertTrue(shouldTick(hasSyncedLyrics = true, isStatusBarTickerEnabled = true))
        assertTrue(shouldTick(hasSyncedLyrics = true, isBluetoothLyricsEnabled = true))
    }

    @Test
    fun background_consumersWithoutSyncedLyricsDoNotTick() {
        assertFalse(
            shouldTick(
                hasLyricsWidget = true,
                isStatusBarTickerEnabled = true,
                isBluetoothLyricsEnabled = true
            )
        )
    }

    @Test
    fun background_bluetoothLyricsBroadcastTicksWithoutSyncedLyrics() {
        assertTrue(shouldTick(isBluetoothLyricsEnabled = true, isBroadcastStatusEnabled = true))
    }

    private fun shouldTick(
        isUiForeground: Boolean = false,
        hasSyncedLyrics: Boolean = false,
        hasLyricsWidget: Boolean = false,
        isStatusBarTickerEnabled: Boolean = false,
        isBluetoothLyricsEnabled: Boolean = false,
        isBroadcastStatusEnabled: Boolean = false
    ): Boolean = ProgressTickPolicy.shouldTick(
        isUiForeground = isUiForeground,
        hasSyncedLyrics = hasSyncedLyrics,
        hasLyricsWidget = hasLyricsWidget,
        isStatusBarTickerEnabled = isStatusBarTickerEnabled,
        isBluetoothLyricsEnabled = isBluetoothLyricsEnabled,
        isBroadcastStatusEnabled = isBroadcastStatusEnabled
    )
}
