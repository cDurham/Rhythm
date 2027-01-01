#!/usr/bin/env python3
"""Trim the Material Symbols font to the icons the app names in its code.

The full font holds over 4,000 icons (10 MB) and is unpacked on the main thread while the first
screen is drawn. Run this again after using a new icon, then commit the font and the name list.

Every quoted word in the code that is also an icon name is kept, so names chosen at runtime
(`if (x) "pause" else "play_arrow"`) survive. All style axes (fill, weight, grade, size) are kept.

Usage (needs `pip install fonttools`):
    python3 scripts/trim_icon_font.py path/to/MaterialSymbolsOutlined.ttf

Full font: https://github.com/google/material-design-icons/tree/master/variablefont
"""

import re
import sys
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "app/src/main/java"
FONT = ROOT / "app/src/main/res/font/material_symbols_outlined.ttf"
NAMES = ROOT / "app/src/test/resources/icon_font_names.txt"
NAME_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789_"


def lookup_tables(font):
    for lookup in font["GSUB"].table.LookupList.Lookup:
        for table in lookup.SubTable:
            yield getattr(table, "ExtSubTable", table)


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    font = TTFont(sys.argv[1])
    cmap = font.getBestCmap()
    letters = {cmap[ord(c)]: c for c in NAME_CHARS}

    icons = {}
    for table in lookup_tables(font):
        for first, ligatures in getattr(table, "ligatures", {}).items():
            for ligature in ligatures:
                parts = [first, *ligature.Component]
                if all(part in letters for part in parts):
                    icons["".join(letters[part] for part in parts)] = ligature.LigGlyph

    code = "".join(path.read_text(encoding="utf-8") for path in sorted(SOURCES.rglob("*.kt")))
    used = sorted(set(re.findall(r'"([a-z0-9_]+)"', code)) & set(icons))
    if len(used) < 100:
        sys.exit(f"Only {len(used)} icons found: is this the full font?")

    # Filled and other styles swap in their own glyphs, which the names alone do not reach.
    glyphs = {icons[name] for name in used}
    size = 0
    while size != len(glyphs):
        size = len(glyphs)
        for table in lookup_tables(font):
            mapping = getattr(table, "mapping", {})
            glyphs |= {new for old, new in mapping.items() if old in glyphs}

    options = subset.Options()
    options.layout_features = ["*"]
    options.layout_closure = False
    options.notdef_outline = True
    options.name_IDs = ["*"]
    subsetter = subset.Subsetter(options)
    subsetter.populate(glyphs=glyphs | set(letters) | {cmap[ord(" ")]})
    subsetter.subset(font)
    font.save(FONT)
    NAMES.parent.mkdir(parents=True, exist_ok=True)
    NAMES.write_text("\n".join(used) + "\n", encoding="utf-8")
    print(f"Kept {len(used)} icons, {FONT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
