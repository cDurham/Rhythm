/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.icons

import chromahub.rhythm.app.core.domain.library.LibraryGridScale
import chromahub.rhythm.app.shared.presentation.screens.player.SeekIntervalPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IconFontCoverageTest {

    private val fontIcons: Set<String> =
        checkNotNull(javaClass.classLoader?.getResource("icon_font_names.txt"))
            .readText().lines().filter { it.isNotBlank() }.toSet()

    @Test
    fun everyIconNamedInTheCodeIsInTheFont() {
        val sources = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val call = Regex("""MaterialSymbolIcon\(((?:[^()]|\([^()]*\))*)\)""")
        val name = Regex(""""([a-z0-9_]+)"""")
        val used = sources.walkTopDown().filter { it.extension == "kt" }
            .flatMap { file -> call.findAll(file.readText()).flatMap { name.findAll(it.groupValues[1]) } }
            .map { it.groupValues[1] }
            .toSet()

        assertTrue("found only ${used.size} icons", used.size > 300)
        assertEquals(
            "Not in the icon font. Check the name, then run scripts/trim_icon_font.py",
            emptySet<String>(),
            used - fontIcons
        )
    }

    @Test
    fun iconsChosenAtRuntimeAreInTheFont() {
        val names = LibraryGridScale.entries.map { LibraryGridScale.symbolName(it) } +
            SeekIntervalPolicy.VALID_INTERVALS_SECONDS.flatMap {
                listOf(SeekIntervalPolicy.forwardSymbolName(it), SeekIntervalPolicy.replaySymbolName(it))
            }
        assertEquals(emptySet<String>(), names.toSet() - fontIcons)
    }
}
