/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySearchTest {

    private fun song(id: Int, title: String, artist: String, album: String, genre: String?) = Song(
        id = "$id", title = title, artist = artist, album = album, duration = 1000L,
        uri = TestUri("file", "/music/$id.mp3"), genre = genre, dateAdded = 0L, dateModified = 0L
    )

    private val songs = listOf(
        song(1, "Darío's Song", "Darío Gómez", "Éxitos", "Música Popular; Ranchera"),
        song(2, "CAFÉ del Mar", "Energy 52", "Single", "Trance\u0000Électronique"),
        song(3, "夜に駆ける", "YOASOBI", "THE BOOK", "J-Pop"),
        song(4, "", "  ", "Untitled", null),
        song(5, "Rock the Casbah", "The Clash", "Combat Rock", "Punk,Rock"),
        song(6, "Cafe Racer", "Dario", "Exitos", "   "),
        song(7, "İstanbul", "Straße", "ΡΟΚΣ", "unknown; -"),
        song(8, "Cafe\u0301", "Na\u00EFve", "a  b", "Hip Hop;R&B")
    )
    private val albums = songs.groupBy { it.album }.entries.map { (title, tracks) ->
        Album(id = title, title = title, artist = tracks.first().artist, songs = tracks, dateModified = 0L)
    }
    private val artists = songs.map { Artist(id = it.id, name = it.artist) }
    private val playlists = listOf("Café mix", "ROCK", "Été", " ").map {
        Playlist(id = it, name = it, dateCreated = 0L, dateModified = 0L)
    }

    private fun referenceSearch(query: String, songs: List<Song>): LibraryMatches {
        if (query.isBlank()) return LibraryMatches(query)
        val folded = query.foldForSearch()
        return LibraryMatches(
            query = query,
            songs = songs.filter {
                it.title.foldForSearch().contains(folded) ||
                    it.artist.foldForSearch().contains(folded) ||
                    it.album.foldForSearch().contains(folded) ||
                    GenreUtils.matchesGenreQuery(it.genre, folded)
            },
            albums = albums.filter { album ->
                album.title.foldForSearch().contains(folded) ||
                    album.artist.foldForSearch().contains(folded) ||
                    album.songs.any { it.title.foldForSearch().contains(folded) }
            },
            artists = artists.filter { it.name.foldForSearch().contains(folded) },
            playlists = playlists.filter { it.name.foldForSearch().contains(folded) }
        )
    }

    private val queries = listOf(
        "", " ", "c", "ca", "caf", "cafe", "CAFÉ", "cafe\u0301", "dario", "Darío", "exitos", "rock", "Rock ", " rock",
        "  ", "a  b", "electronique", "trance", "e;r", "-", "unknown", "夜", "i", "İ", "ß", "ς", "σ", "r&b", "\u0301", "zzz"
    )

    @Test
    fun search_matchesFoldingEveryFieldPerQuery() = runBlocking {
        val search = LibrarySearch()
        queries.forEach { query ->
            assertEquals(
                "query <$query>",
                referenceSearch(query, songs),
                search.search(query, songs, albums, artists, playlists)
            )
        }
    }

    @Test
    fun search_picksUpAChangedLibrary() = runBlocking {
        val search = LibrarySearch()
        search.search("cafe", songs, albums, artists, playlists)

        val changed = songs.drop(2) + song(9, "Café Noir", "New", "New", null)
        assertEquals(
            referenceSearch("cafe", changed),
            search.search("cafe", changed, albums, artists, playlists)
        )
    }
}
