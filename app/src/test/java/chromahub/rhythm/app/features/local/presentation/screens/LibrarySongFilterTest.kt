/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens

import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertSame
import org.junit.Test

class LibrarySongFilterTest {

    @Test
    fun allCategoryReturnsTheSameListSoTheScreenCanSkipFiltering() {
        val songs = arrayListOf<Song>()

        assertSame(songs, filterSongsByCategory(songs, "All", setOf("downloaded")))
    }
}
