/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

/**
 * Pure rule deciding whether the 100ms playback progress loop has anyone to tick for.
 */
internal object ProgressTickPolicy {
    fun shouldTick(
        isUiForeground: Boolean,
        hasSyncedLyrics: Boolean,
        hasLyricsWidget: Boolean,
        isStatusBarTickerEnabled: Boolean,
        isBluetoothLyricsEnabled: Boolean,
        isBroadcastStatusEnabled: Boolean
    ): Boolean {
        if (isUiForeground) return true
        if (isBluetoothLyricsEnabled && isBroadcastStatusEnabled) return true
        // The service still broadcasts synced lines for Bluetooth lyrics when status broadcasts are off.
        return hasSyncedLyrics &&
            (hasLyricsWidget || isStatusBarTickerEnabled || isBluetoothLyricsEnabled)
    }
}
