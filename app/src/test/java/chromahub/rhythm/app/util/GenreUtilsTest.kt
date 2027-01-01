/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class GenreUtilsTest {

    private fun countPerGenre(
        local: List<String?>,
        categories: List<String> = emptyList(),
        streaming: List<String?> = emptyList()
    ): List<Pair<String, Int>> {
        val genres = (local.flatMap { GenreUtils.splitGenres(it) } + categories +
            streaming.flatMap { GenreUtils.splitGenres(it) })
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
        return genres.map { genre ->
            val target = genre.trim()
            genre to (local + streaming).count { raw ->
                target.isNotEmpty() && GenreUtils.splitGenres(raw).any { it.equals(target, ignoreCase = true) }
            }
        }
    }

    @Test
    fun countSongsByGenre_matchesCountingEachGenreSeparately() {
        val local = listOf(
            "Rock", "rock; Pop", "ROCK, rock", "Pop\u0000Électronique", "électronique\nJazz", "Electronique",
            null, "", "   ", "-", "Unknown", "unknown;Folk", " Hip-Hop ,, R&B ", "Rock", "İlahi", "ilahi", "ΡΟΚΣ", "ροκσ"
        )
        val categories = listOf("Jazz", "K-Pop", " Folk ", "", "POP")
        val streaming = listOf("k-pop", "Rock;Ambient", null, "jazz")

        assertEquals(countPerGenre(local), GenreUtils.countSongsByGenre(local))
        assertEquals(
            countPerGenre(local, categories, streaming),
            GenreUtils.countSongsByGenre(local, categories, streaming)
        )
        assertEquals(emptyList<Pair<String, Int>>(), GenreUtils.countSongsByGenre(listOf(null, " ")))
    }

    @Test
    fun countSongsByGenre_countsASongOnceAndKeepsTheFirstSpelling() {
        assertEquals(
            listOf("Jazz" to 1, "rock" to 3),
            GenreUtils.countSongsByGenre(listOf("rock, ROCK", "Rock;Jazz", "ROCK"))
        )
    }
}
