#!/usr/bin/env python3
"""
Zeichnet die Texturen der Lichter (weiß, die Mod färbt sie): Schein, Lampe, Flamme und Lichtkegel.

Aufruf aus dem Repo-Hauptordner: ``python3 scripts/light_textures.py``. Nur Standardbibliothek.
"""

import math
import struct
import zlib
from pathlib import Path

TARGET = Path(__file__).resolve().parent.parent / "src/main/resources/assets/cyberente_addon/textures/item/light"


def smooth(value: float) -> float:
    value = min(1.0, max(0.0, value))
    return value * value * (3 - 2 * value)


def glow(u: float, v: float) -> float:
    return smooth(1 - 2 * math.hypot(u - 0.5, v - 0.5)) ** 1.6


def lamp(u: float, v: float) -> float:
    return 1.0


def flame(u: float, v: float) -> float:
    """Oben die Düse, unten die Spitze."""
    width = (1 - v) ** 0.7 * (0.62 + 0.38 * smooth(v * 5))
    return smooth(1.15 - 2 * abs(u - 0.5) / max(width, 0.01)) * (1 - v) ** 0.8 * 0.6


def beam(u: float, v: float) -> float:
    """Oben der Scheinwerfer, unten wird der Kegel breit und schwach."""
    width = 0.16 + 0.84 * v
    return 0.24 * smooth(1 - 2 * abs(u - 0.5) / width) * (1 - v) ** 1.5 * smooth(v * 12 + 0.4)


def chunk(kind: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))


def write(name: str, width: int, height: int, alpha) -> None:
    rows = b"".join(
        b"\0" + b"".join(bytes((255, 255, 255, round(255 * min(1, max(0, alpha((x + 0.5) / width, (y + 0.5) / height)))))) for x in range(width))
        for y in range(height)
    )
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    picture = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")
    TARGET.mkdir(parents=True, exist_ok=True)
    (TARGET / f"{name}.png").write_bytes(picture)


if __name__ == "__main__":
    write("glow", 32, 32, glow)
    write("lamp", 16, 16, lamp)
    write("flame", 32, 64, flame)
    write("beam", 32, 64, beam)
