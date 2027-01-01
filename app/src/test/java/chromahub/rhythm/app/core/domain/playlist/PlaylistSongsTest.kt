/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistSongsTest {

    private fun song(id: String, title: String = "Track $id") = Song(
        id = id,
        title = title,
        artist = "Artist",
        album = "Album",
        duration = 180_000L,
        uri = TestUri("content", "/media/external/audio/media/$id"),
        dateAdded = 1L,
        dateModified = 1L
    )

    // Reused because the stubbed Uri.equals is always false in unit tests
    private val a = song("a")
    private val b = song("b")
    private val smart = Playlist("3", "Most Played", listOf(a, b), 1L, 1L)
    private val user = Playlist("mine", "Mine", listOf(b), 1L, 1L)
    private val playlists = listOf(smart, user)

    @Test
    fun sameSongsInTheSameOrderLeaveTheListUntouched() {
        assertSame(playlists, playlists.withPlaylistSongs("3", listOf(a, b)))
    }

    @Test
    fun changedOrderReplacesOnlyThatPlaylist() {
        val updated = playlists.withPlaylistSongs("3", listOf(b, a))
        assertEquals(listOf("b", "a"), updated[0].songs.map { it.id })
        assertTrue(updated[0].dateModified > 1L)
        assertSame(user, updated[1])
    }

    @Test
    fun editedMetadataStillPropagatesWhenIdsMatch() {
        val updated = playlists.withPlaylistSongs("3", listOf(song("a", title = "Renamed"), b))
        assertEquals("Renamed", updated[0].songs[0].title)
    }

    @Test
    fun emptyingAPlaylistIsAChange() {
        assertTrue(playlists.withPlaylistSongs("3", emptyList())[0].songs.isEmpty())
    }

    @Test
    fun missingPlaylistIsNotAdded() {
        assertSame(playlists, playlists.withPlaylistSongs("4", listOf(a)))
    }
}
