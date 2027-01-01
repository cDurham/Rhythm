/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LibraryMatches(
    val query: String = "",
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList()
)

/**
 * Searches the local library off the main thread. The accent-folded text is built once per list
 * and reused for every query until that list changes.
 */
class LibrarySearch {
    private val mutex = Mutex()
    private var songIndex = songSearchIndex(emptyList())
    private var albumIndex = albumSearchIndex(emptyList())
    private var artistIndex = artistSearchIndex(emptyList())
    private var playlistIndex = playlistSearchIndex(emptyList())

    suspend fun search(
        query: String,
        songs: List<Song>,
        albums: List<Album>,
        artists: List<Artist>,
        playlists: List<Playlist>
    ): LibraryMatches = mutex.withLock {
        withContext(Dispatchers.Default) {
            if (songIndex.items !== songs) songIndex = songSearchIndex(songs)
            ensureActive()
            if (albumIndex.items !== albums) albumIndex = albumSearchIndex(albums)
            ensureActive()
            if (artistIndex.items !== artists) artistIndex = artistSearchIndex(artists)
            if (playlistIndex.items !== playlists) playlistIndex = playlistSearchIndex(playlists)
            ensureActive()
            LibraryMatches(
                query = query,
                songs = songIndex.matching(query),
                albums = albumIndex.matching(query),
                artists = artistIndex.matching(query),
                playlists = playlistIndex.matching(query)
            )
        }
    }
}

internal class SearchText(val fields: List<String>, val genres: List<String> = emptyList())

internal class SearchIndex<T>(val items: List<T>, textOf: (T) -> SearchText) {
    private val texts = items.map(textOf)

    fun matching(query: String): List<T> {
        if (query.isBlank()) return emptyList()
        val foldedQuery = query.foldForSearch()
        val genreQuery = foldedQuery.trim()
        return items.filterIndexed { index, _ ->
            val text = texts[index]
            text.fields.any { it.contains(foldedQuery) } ||
                (genreQuery.isNotEmpty() && text.genres.any { it.contains(genreQuery) })
        }
    }
}

internal fun songSearchIndex(songs: List<Song>) = SearchIndex(songs) { song ->
    SearchText(
        fields = listOf(song.title.foldForSearch(), song.artist.foldForSearch(), song.album.foldForSearch()),
        genres = GenreUtils.splitGenres(song.genre).map { it.foldForSearch() }
    )
}

internal fun albumSearchIndex(albums: List<Album>) = SearchIndex(albums) { album ->
    SearchText(
        listOf(album.title.foldForSearch(), album.artist.foldForSearch()) +
            album.songs.map { it.title.foldForSearch() }
    )
}

internal fun artistSearchIndex(artists: List<Artist>) =
    SearchIndex(artists) { SearchText(listOf(it.name.foldForSearch())) }

internal fun playlistSearchIndex(playlists: List<Playlist>) =
    SearchIndex(playlists) { SearchText(listOf(it.name.foldForSearch())) }
