/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.data.repository

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.util.ArtistSeparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalArtistSongIndexTest {

    private val delimiters = ArtistSeparator.parseDelimiters(ArtistSeparator.DEFAULT_DELIMITERS)

    private val songs = listOf(
        song("1", "Daft Punk feat. Pharrell Williams"),
        song("2", "daft punk", albumArtist = "Various Artists"),
        song("3", "Kendrick Lamar; SZA", albumArtist = "Kendrick Lamar"),
        song("4", "AC\\/DC"),
        song("5", "AC/DC"),
        song("6", "SZA", albumArtist = "<unknown>"),
        song("7", "ABBA; Abba", albumArtist = "  "),
        song("8", "İstanbul"),
        song("9", "ΣΊΣΥΦΟΣ"),
        song("10", "  Björk  ", albumArtist = " BJÖRK "),
        song("11", ""),
        song("12", "Simon & Garfunkel", albumArtist = "Simon & Garfunkel")
    )

    private val lookups = songs.flatMap { song ->
        listOf(song.artist, song.albumArtist.orEmpty()) + split(song.artist, delimiters)
    }.filter { it.isNotBlank() }.flatMap { listOf(it, it.uppercase(), it.lowercase(), " $it ") } +
        listOf("istanbul", "σίσυφος", "AC", "Missing Artist", "<unknown>")

    @Test
    fun `index returns the same songs in the same order as scanning the library`() {
        for (groupByAlbumArtist in listOf(true, false)) {
            for (tokens in listOf(delimiters, emptyList())) {
                val index = LocalArtistSongIndex(songs, groupByAlbumArtist) { split(it, tokens) }
                for (name in lookups) {
                    assertEquals(
                        "name=$name groupByAlbumArtist=$groupByAlbumArtist tokens=$tokens",
                        scan(name, groupByAlbumArtist, tokens).map { it.id },
                        index.songsFor(name).map { it.id }
                    )
                }
            }
        }
    }

    @Test
    fun `each song is split once however many artists are looked up`() {
        var splits = 0
        val index = LocalArtistSongIndex(songs, groupByAlbumArtist = false) {
            splits++
            split(it, delimiters)
        }
        lookups.forEach { index.songsFor(it) }

        assertEquals(songs.size, splits)
        assertTrue(index.songsFor("sza").isNotEmpty())
    }

    /** The per-artist library scan the index replaced. */
    private fun scan(artistName: String, groupByAlbumArtist: Boolean, tokens: List<String>): List<Song> {
        val normalizedArtistName = artistName.trim()
        return songs.filter { song ->
            val explicitAlbumArtist = song.albumArtist?.trim().orEmpty()
            val names = if (groupByAlbumArtist) {
                if (explicitAlbumArtist.isNotBlank() && !explicitAlbumArtist.equals("<unknown>", ignoreCase = true)) {
                    split(explicitAlbumArtist, tokens)
                } else {
                    split(song.artist, tokens)
                }
            } else {
                split(song.artist, tokens)
            }
            names.any { it.equals(normalizedArtistName, ignoreCase = true) }
        }
    }

    private fun split(artist: String, tokens: List<String>) =
        ArtistSeparator.splitArtistNames(artist, tokens, tokens.isNotEmpty())

    private fun song(id: String, artist: String, albumArtist: String? = null) = Song(
        id = id,
        title = "Title $id",
        artist = artist,
        album = "Album",
        duration = 1000L,
        uri = TestUri("file", "/music/$id.mp3"),
        albumArtist = albumArtist
    )
}
