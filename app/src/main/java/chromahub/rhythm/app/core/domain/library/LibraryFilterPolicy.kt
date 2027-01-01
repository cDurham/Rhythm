/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import chromahub.rhythm.app.shared.data.model.MediaScanMode

object LibraryFilterPolicy {

    /** Returns `true` when whitelist mode is on with nothing whitelisted, so no song is shown. */
    fun hidesEverything(
        mediaScanMode: MediaScanMode,
        whitelistedSongs: List<String>,
        whitelistedFolders: List<String>
    ): Boolean {
        return mediaScanMode == MediaScanMode.WHITELIST &&
            whitelistedSongs.isEmpty() &&
            whitelistedFolders.isEmpty()
    }
}
