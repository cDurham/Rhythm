/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song

/**
 * Replaces one playlist's songs. Returns this same list when they are already equal, song
 * metadata included, so callers can skip the save.
 */
fun List<Playlist>.withPlaylistSongs(playlistId: String, songs: List<Song>): List<Playlist> {
    if (none { it.id == playlistId && it.songs != songs }) return this
    return map { playlist ->
        if (playlist.id == playlistId) {
            playlist.copy(songs = songs, dateModified = System.currentTimeMillis())
        } else {
            playlist
        }
    }
}
