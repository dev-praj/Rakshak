#!/usr/bin/env python3
"""Audit app source/resource colors against Rakshak's approved palette."""

from __future__ import annotations

import colorsys
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "app" / "src"

PALETTE = {
    "0E0E0D", "171716", "20201E", "2D2C2A", "F5F1EA", "918D86",
    "FFFFFF", "EDE8DE", "DDD6C8", "151517", "6B665E", "F04A1A",
    "1F5FE8", "E5B100", "1BA5D6", "C9150C",
    "FF5C33", "2F7BFF", "FFE14D", "4CC9F0", "E8261C",
    "000000",
}

HEX_PATTERN = re.compile(
    r"(?<![A-Za-z0-9_])#(?:[0-9A-Fa-f]{3,4}|[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})\b"
    r"|(?<![A-Za-z0-9_])0x[0-9A-Fa-f]{6,8}\b"
)
NAMED_PATTERN = re.compile(
    r"\bColor\.(Green|Magenta|Cyan|Blue|Red|Pink|Purple|Yellow|Gray|LightGray|DarkGray|Black|White|Transparent)\b"
)
NAMED_RGB = {
    "Green": "008000",
    "Magenta": "FF00FF",
    "Cyan": "00FFFF",
    "Blue": "0000FF",
    "Red": "FF0000",
    "Pink": "FFC0CB",
    "Purple": "800080",
    "Yellow": "FFFF00",
    "Gray": "808080",
    "LightGray": "D3D3D3",
    "DarkGray": "A9A9A9",
    "Black": "000000",
    "White": "FFFFFF",
}


def rgb_for_literal(value: str) -> str:
    value = value.removeprefix("#")
    if value.lower().startswith("0x"):
        value = value[2:]
    if len(value) == 3:
        return "".join(char * 2 for char in value).upper()
    if len(value) == 4:
        return "".join(char * 2 for char in value[1:]).upper()
    if len(value) == 8:
        return value[2:].upper()
    return value.upper()


def hsl(rgb: str) -> tuple[float, float, float]:
    red, green, blue = (int(rgb[index:index + 2], 16) / 255 for index in (0, 2, 4))
    hue, lightness, saturation = colorsys.rgb_to_hls(red, green, blue)
    return hue * 360, saturation * 100, lightness * 100


def banned(rgb: str) -> bool:
    hue, saturation, lightness = hsl(rgb)
    if saturation <= 0.01:
        return False
    return (
        70 <= hue <= 185 and saturation > 15
        or 240 <= hue <= 350 and saturation > 8
        or (hue >= 350 or hue <= 10) and lightness > 65 and saturation > 40
    )


def is_color_resource(path: Path) -> bool:
    return path.parent.name.startswith("values") and path.name == "colors.xml"


def audit() -> int:
    files = sorted(path for path in SOURCE.rglob("*") if path.suffix in {".kt", ".xml"})
    failures: list[str] = []
    literal_count = 0
    named_count = 0

    for path in files:
        text = path.read_text(encoding="utf-8")
        for match in HEX_PATTERN.finditer(text):
            literal_count += 1
            literal = match.group()
            rgb = rgb_for_literal(literal)
            line = text.count("\n", 0, match.start()) + 1
            relative = path.relative_to(ROOT)
            if rgb not in PALETTE:
                failures.append(f"{relative}:{line}: unapproved color {literal} -> #{rgb}")
            if path.name != "Color.kt" and not is_color_resource(path):
                failures.append(f"{relative}:{line}: hex literal belongs in Color.kt or values/colors.xml")
            if banned(rgb):
                failures.append(f"{relative}:{line}: banned hue {literal} (HSL {hsl(rgb)[0]:.1f}, {hsl(rgb)[1]:.1f}%, {hsl(rgb)[2]:.1f}%)")

        for match in NAMED_PATTERN.finditer(text):
            named_count += 1
            name = match.group(1)
            line = text.count("\n", 0, match.start()) + 1
            relative = path.relative_to(ROOT)
            if name not in {"Black", "White", "Transparent"}:
                rgb = NAMED_RGB[name]
                failures.append(f"{relative}:{line}: use palette token instead of Color.{name} (#{rgb})")
            elif name in NAMED_RGB and banned(NAMED_RGB[name]):
                failures.append(f"{relative}:{line}: banned named color Color.{name}")

    if failures:
        print("PALETTE AUDIT FAILED")
        for failure in failures:
            print(f"- {failure}")
        return 1

    print(f"PALETTE AUDIT CLEAN: {len(files)} Kotlin/XML files, {literal_count} approved literals, {named_count} approved named color references.")
    return 0


if __name__ == "__main__":
    sys.exit(audit())
