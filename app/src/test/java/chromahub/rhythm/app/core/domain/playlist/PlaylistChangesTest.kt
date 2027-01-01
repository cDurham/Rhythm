/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import android.net.TestUri
import chromahub.rhythm.app.features.local.data.database.entity.PlaylistEntity
import chromahub.rhythm.app.features.local.data.database.entity.PlaylistSongEntity
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaylistChangesTest {

    /** Applies changes the way MusicViewModel does, with the tables' primary keys. */
    private class Room {
        val playlists = linkedMapOf<String, PlaylistEntity>()
        val songs = linkedMapOf<Pair<String, String>, PlaylistSongEntity>()

        fun save(current: List<Playlist>): PlaylistChanges {
            val changes = playlistChanges(current, playlists.values.toList(), songs.values.toList())
            changes.playlists.forEach { playlists[it.id] = it }
            changes.songs.forEach { (id, rows) ->
                songs.keys.removeAll { it.first == id }
                rows.forEach { songs[it.playlistId to it.songId] = it }
            }
            return changes
        }

        /** What every save wrote before: all playlists, all songs. */
        fun rewriteAll(current: List<Playlist>) {
            current.forEach { playlist ->
                playlists[playlist.id] = PlaylistEntity(
                    playlist.id, playlist.name, playlist.dateCreated, playlist.dateModified,
                    playlist.artworkUri?.toString()
                )
                songs.keys.removeAll { it.first == playlist.id }
                playlist.songs.forEachIndexed { index, song ->
                    songs[playlist.id to song.id] = PlaylistSongEntity(playlist.id, song.id, index)
                }
            }
        }

        fun songIds(id: String) =
            songs.values.filter { it.playlistId == id }.sortedBy { it.orderIndex }.map { it.songId }
    }

    private fun song(id: String) = Song(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        duration = 180_000L,
        uri = TestUri("content", "/media/external/audio/media/$id"),
        dateAdded = 1L,
        dateModified = 1L
    )

    private fun playlist(id: String, vararg songIds: String, name: String = "List $id", modified: Long = 1L) =
        Playlist(id, name, songIds.map(::song), dateCreated = 1L, dateModified = modified)

    private fun PlaylistChanges.isEmpty() = playlists.isEmpty() && songs.isEmpty()

    private val first = playlist("x", "a", "b", "c")
    private val second = playlist("y", "b", "d")

    @Test
    fun firstSaveWritesEverythingAndTheNextWritesNothing() {
        val room = Room()
        room.save(listOf(first, second))
        assertEquals(listOf("a", "b", "c"), room.songIds("x"))
        assertEquals(listOf("b", "d"), room.songIds("y"))
        assertTrue(room.save(listOf(first, second)).isEmpty())
    }

    @Test
    fun onlyTheChangedPlaylistIsWritten() {
        val room = Room().apply { save(listOf(first, second)) }
        val changes = room.save(listOf(first, playlist("y", "d", "b", modified = 2L)))
        assertEquals(listOf("y"), changes.playlists.map { it.id })
        assertEquals(setOf("y"), changes.songs.keys)
        assertEquals(listOf("d", "b"), room.songIds("y"))
        assertEquals(listOf("a", "b", "c"), room.songIds("x"))
    }

    @Test
    fun reorderIsWrittenEvenWithTheSameModifiedDate() {
        val room = Room().apply { save(listOf(first)) }
        room.save(listOf(playlist("x", "c", "a", "b")))
        assertEquals(listOf("c", "a", "b"), room.songIds("x"))
    }

    @Test
    fun renameAndArtworkWriteThePlaylistRowButNotItsSongs() {
        val room = Room().apply { save(listOf(first)) }
        val renamed = first.copy(name = "New")
        assertEquals(emptySet<String>(), room.save(listOf(renamed)).songs.keys)
        assertEquals("New", room.playlists.getValue("x").name)

        val withArtwork = renamed.copy(artworkUri = TestUri("file", "/playlist_images/x.jpg"))
        assertEquals(1, room.save(listOf(withArtwork)).playlists.size)
        assertEquals(1, room.save(listOf(renamed)).playlists.size)
        assertEquals(null, room.playlists.getValue("x").artworkUri)
        assertEquals(listOf("a", "b", "c"), room.songIds("x"))
    }

    @Test
    fun clearedPlaylistIsEmptied() {
        val room = Room().apply { save(listOf(first, second)) }
        room.save(listOf(playlist("x"), second))
        assertEquals(emptyList<String>(), room.songIds("x"))
        assertEquals(listOf("b", "d"), room.songIds("y"))
    }

    @Test
    fun songsLostFromRoomBehindOurBackAreRestored() {
        val room = Room().apply { save(listOf(first, second)) }
        room.songs.keys.removeAll { it.first == "x" }
        assertEquals(setOf("x"), room.save(listOf(first, second)).songs.keys)
        assertEquals(listOf("a", "b", "c"), room.songIds("x"))
    }

    @Test
    fun playlistsReplacedByARestoreAreWrittenAgain() {
        val room = Room().apply { save(listOf(first, second)) }
        room.playlists.clear()
        room.songs.clear()
        room.rewriteAll(listOf(playlist("x", "z")))
        room.save(listOf(first, second))
        assertEquals(listOf("a", "b", "c"), room.songIds("x"))
        assertEquals(listOf("b", "d"), room.songIds("y"))
    }

    @Test
    fun playlistMissingFromMemoryIsLeftToTheDeletionSafeguard() {
        val room = Room().apply { save(listOf(first, second)) }
        assertTrue(room.save(listOf(first)).isEmpty())
        assertEquals(listOf("b", "d"), room.songIds("y"))
    }

    @Test
    fun repeatedSongKeepsItsLastPlaceAndIsNotRewrittenEveryTime() {
        val repeated = playlist("x", "a", "b", "a")
        val room = Room()
        room.save(listOf(repeated))
        assertEquals(listOf("b", "a"), room.songIds("x"))
        assertTrue(room.save(listOf(repeated)).isEmpty())
    }

    @Test
    fun anySequenceOfEditsEndsWhereRewritingEverythingWould() {
        val random = Random(7)
        repeat(300) {
            val diffed = Room()
            val rewritten = Room()
            repeat(8) { step ->
                val current = (1..random.nextInt(1, 6)).map {
                    playlist(
                        "p${random.nextInt(5)}",
                        *Array(random.nextInt(6)) { "s${random.nextInt(6)}" },
                        name = "n${random.nextInt(2)}",
                        modified = random.nextLong(2)
                    )
                }
                if (random.nextInt(4) == 0) {
                    val id = "p${random.nextInt(5)}"
                    diffed.songs.keys.removeAll { it.first == id }
                    rewritten.songs.keys.removeAll { it.first == id }
                }
                diffed.save(current)
                rewritten.rewriteAll(current)
                assertEquals("step $step", rewritten.playlists, diffed.playlists)
                assertEquals("step $step", rewritten.songs, diffed.songs)
            }
        }
    }
}
