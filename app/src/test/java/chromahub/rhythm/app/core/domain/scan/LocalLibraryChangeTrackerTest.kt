/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.scan

import chromahub.rhythm.app.features.local.data.database.entity.SongEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalLibraryChangeTrackerTest {

    private fun entity(id: String, title: String, modified: Long) = SongEntity(
        id = id,
        title = title,
        artist = "Artist",
        album = "Album",
        albumId = "alb",
        duration = 180_000L,
        uri = "content://media/$id",
        artworkUri = null,
        trackNumber = 1,
        year = 2024,
        genre = null,
        dateAdded = 1000L,
        dateModified = modified,
        albumArtist = null,
        bitrate = null,
        sampleRate = null,
        channels = null,
        codec = null,
        discNumber = 1,
        path = "/Music/$id.flac"
    )

    @Test
    fun computeIncrementalDiff_detectsOnlyChangedAddedAndRemovedRows() {
        val e1 = entity("1", "Unchanged", 100L)
        val e2 = entity("2", "Modified Old", 200L)
        val e3 = entity("3", "Deleted", 300L)

        val e1Same = entity("1", "Unchanged", 100L)
        val e2Updated = entity("2", "Modified New", 250L)
        val e4Added = entity("4", "Added", 400L)

        val diff = LocalLibraryChangeTracker.computeIncrementalDiff(
            existingSongsById = mapOf("1" to e1, "2" to e2, "3" to e3),
            scannedSongs = listOf(e1Same, e2Updated, e4Added)
        )

        assertTrue(diff.hasChanges)
        assertEquals(1, diff.unchangedCount)
        assertEquals(listOf("2", "4"), diff.toUpsert.map { it.id })
        assertEquals(listOf("3"), diff.removedIds)

        val noOpDiff = LocalLibraryChangeTracker.computeIncrementalDiff(
            existingSongsById = mapOf("1" to e1),
            scannedSongs = listOf(e1Same)
        )
        assertFalse(noOpDiff.hasChanges)
        assertEquals(1, noOpDiff.unchangedCount)
    }

    @Test
    fun isSameFileVersion_onlyWhenEverythingMediaStoreReportsIsUnchanged() {
        val existing = entity("1", "Title", 1_700_000_000_000L)
        fun same(
            path: String = "/Music/1.flac",
            dateModified: Long = 1_700_000_000_000L,
            title: String = "Title",
            artist: String = "Artist",
            album: String = "Album",
            albumId: String = "alb",
            duration: Long = 180_000L
        ) = LocalLibraryChangeTracker.isSameFileVersion(
            existing, path, dateModified, title, artist, album, albumId, duration
        )

        assertTrue(same())
        assertFalse("retagged at the same size", same(dateModified = 1_700_000_001_000L))
        assertFalse("renamed or moved, which keeps the modified date", same(path = "/Music/new/1.flac"))
        assertFalse("id taken over by another file", same(title = "Other"))
        assertFalse(same(artist = "Other"))
        assertFalse(same(album = "Other"))
        assertFalse(same(albumId = "other"))
        assertFalse(same(duration = 181_000L))
        assertFalse(
            "unknown modified date",
            LocalLibraryChangeTracker.isSameFileVersion(
                entity("1", "Title", 0L), "/Music/1.flac", 0L, "Title", "Artist", "Album", "alb", 180_000L
            )
        )
    }
}
