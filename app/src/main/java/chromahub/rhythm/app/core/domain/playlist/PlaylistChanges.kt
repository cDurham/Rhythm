/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import chromahub.rhythm.app.features.local.data.database.entity.PlaylistEntity
import chromahub.rhythm.app.features.local.data.database.entity.PlaylistSongEntity
import chromahub.rhythm.app.shared.data.model.Playlist

/** Rows to write so that Room matches memory. [songs] holds the full new list of each playlist. */
data class PlaylistChanges(
    val playlists: List<PlaylistEntity>,
    val songs: Map<String, List<PlaylistSongEntity>>
)

/**
 * Compares with what Room holds now, not with the last save: backup restore, folder sync and the
 * single-song writes all change these tables without going through a full save.
 */
fun playlistChanges(
    playlists: List<Playlist>,
    storedPlaylists: List<PlaylistEntity>,
    storedSongs: List<PlaylistSongEntity>
): PlaylistChanges {
    val storedById = storedPlaylists.associateBy { it.id }
    val storedSongsById = storedSongs.groupBy { it.playlistId }
    // A repeated playlist or song id keeps its last entry, as REPLACE does
    val currentById = playlists.associateBy { it.id }

    val changedPlaylists = currentById.values.map { playlist ->
        PlaylistEntity(
            id = playlist.id,
            name = playlist.name,
            dateCreated = playlist.dateCreated,
            dateModified = playlist.dateModified,
            artworkUri = playlist.artworkUri?.toString()
        )
    }.filter { it != storedById[it.id] }

    val changedSongs = currentById
        .mapValues { (playlistId, playlist) ->
            playlist.songs
                .mapIndexed { index, song -> PlaylistSongEntity(playlistId, song.id, index) }
                .associateBy { it.songId }
                .values
                .sortedBy { it.orderIndex }
        }
        .filter { (playlistId, rows) ->
            rows != storedSongsById[playlistId].orEmpty().sortedBy { it.orderIndex }
        }

    return PlaylistChanges(changedPlaylists, changedSongs)
}
