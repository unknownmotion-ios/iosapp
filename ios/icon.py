"""Write the three iOS app-icon appearances from the shared Unknown Motion mark."""

from __future__ import annotations

import os
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0, str(ROOT / "tools" / "icon"))
import make_icon as m

SIZE = 1024
OUT = HERE / "App" / "UnknownMotion" / "Assets.xcassets" / "AppIcon.appiconset"


def main() -> None:
    for name, mode in (
        ("icon-1024.png", "default"),
        ("icon-1024-dark.png", "dark"),
        ("icon-1024-tinted.png", "tinted"),
    ):
        m.raster(SIZE, mode).save(OUT / name, optimize=True)
    print(OUT)


if __name__ == "__main__":
    main()
