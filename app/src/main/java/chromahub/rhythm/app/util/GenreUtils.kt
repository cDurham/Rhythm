/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import java.util.TreeMap

/**
 * Utility methods for parsing and matching multi-genre metadata.
 *
 * Supports comma, semicolon, and newline-separated values, e.g.:
 * - "Mahur, Shur"
 * - "Mahur;Shur"
 * - "Mahur\nShur"
 */
object GenreUtils {
    private val genreSplitRegex = Regex("[,;\\n\\r]+")

    fun splitGenres(rawGenre: String?): List<String> {
        if (rawGenre.isNullOrBlank()) return emptyList()

        // Some tags use NUL separators; normalize them to newline before splitting.
        val normalized = rawGenre.replace('\u0000', '\n')
        val seen = LinkedHashSet<String>()
        val genres = mutableListOf<String>()

        normalized
            .split(genreSplitRegex)
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) && it != "-" }
            .forEach { genre ->
                val key = genre.lowercase()
                if (seen.add(key)) {
                    genres.add(genre)
                }
            }

        return genres
    }

    /**
     * Every genre with the number of songs tagged with it, sorted by name. Case is ignored and the
     * first spelling seen is the one shown: local songs, then [categoryNames], then streaming songs.
     */
    fun countSongsByGenre(
        localGenres: List<String?>,
        categoryNames: List<String> = emptyList(),
        streamingGenres: List<String?> = emptyList()
    ): List<Pair<String, Int>> {
        val counts = TreeMap<String, Int>(String.CASE_INSENSITIVE_ORDER)

        fun tally(rawGenres: List<String?>): List<String> =
            rawGenres.groupingBy { it }.eachCount().flatMap { (rawGenre, songCount) ->
                val genres = splitGenres(rawGenre)
                genres.toSortedSet(String.CASE_INSENSITIVE_ORDER).forEach { genre ->
                    counts[genre] = (counts[genre] ?: 0) + songCount
                }
                genres
            }

        return (tally(localGenres) + categoryNames + tally(streamingGenres))
            .distinctBy { it.lowercase() }
            .sortedByLowercase { it }
            .map { it to (counts[it.trim()] ?: 0) }
    }

    fun matchesGenreQuery(rawGenre: String?, query: String): Boolean {
        val normalizedQuery = query.trim().foldForSearch()
        if (normalizedQuery.isEmpty()) return false

        return splitGenres(rawGenre).any { genre ->
            val normalizedGenre = genre.foldForSearch()
            normalizedGenre == normalizedQuery ||
                normalizedGenre.startsWith(normalizedQuery) ||
                normalizedGenre.contains(normalizedQuery)
        }
    }
}
