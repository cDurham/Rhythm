/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import chromahub.rhythm.app.shared.data.model.MediaScanMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterPolicyTest {

    @Test
    fun hidesEverything_onlyInWhitelistModeWithNothingWhitelisted() {
        assertTrue(LibraryFilterPolicy.hidesEverything(MediaScanMode.WHITELIST, emptyList(), emptyList()))
        assertFalse(LibraryFilterPolicy.hidesEverything(MediaScanMode.WHITELIST, listOf("1"), emptyList()))
        assertFalse(LibraryFilterPolicy.hidesEverything(MediaScanMode.WHITELIST, emptyList(), listOf("/Music")))
        assertFalse(LibraryFilterPolicy.hidesEverything(MediaScanMode.BLACKLIST, emptyList(), emptyList()))
    }
}
