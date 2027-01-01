/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.data.repository

import chromahub.rhythm.app.shared.data.model.Song
import java.util.TreeMap

/**
 * State shared by the batches of one artist image pass.
 * @param ignoreRememberedMisses search online even for artists recently found to have no image
 */
class ArtistImagePass(internal val ignoreRememberedMisses: Boolean = false) {
    internal var songIndex: LocalArtistSongIndex? = null

    /** True once a lookup in this pass went out to an online service. */
    var networkRequested: Boolean = false
}

/** True only when every enabled service was asked and answered that it has no image. */
internal fun isConfirmedArtistImageMiss(
    deezerAnswered: Boolean,
    ytMusicEnabled: Boolean,
    ytMusicAnswered: Boolean
): Boolean = deezerAnswered && (ytMusicAnswered || !ytMusicEnabled)

/** Groups library songs by the artist names they are filed under, ignoring case. */
internal class LocalArtistSongIndex(
    songs: List<Song>,
    groupByAlbumArtist: Boolean,
    splitArtistNames: (String) -> List<String>
) {
    // Same comparison as equals(ignoreCase = true); lowercase() keys would differ for some letters
    private val songsByArtist = TreeMap<String, MutableList<Song>>(String.CASE_INSENSITIVE_ORDER)

    init {
        for (song in songs) {
            val explicitAlbumArtist = song.albumArtist?.trim().orEmpty()
            val useAlbumArtist = groupByAlbumArtist && explicitAlbumArtist.isNotBlank() &&
                !explicitAlbumArtist.equals("<unknown>", ignoreCase = true)
            splitArtistNames(if (useAlbumArtist) explicitAlbumArtist else song.artist)
                .toSortedSet(String.CASE_INSENSITIVE_ORDER)
                .forEach { name -> songsByArtist.getOrPut(name) { mutableListOf() }.add(song) }
        }
    }

    fun songsFor(artistName: String): List<Song> = songsByArtist[artistName.trim()].orEmpty()
}
