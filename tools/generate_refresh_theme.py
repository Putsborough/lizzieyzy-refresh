"""Build the static assets of the Refresh theme.

Requires Pillow + numpy. Re-run from any directory:

    python tools/generate_refresh_theme.py

The board and stones intentionally reuse the original theme artwork. Only
the background, accent colors and typography-facing metadata are refreshed.
"""

from __future__ import annotations

import json
import shutil
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter


ROOT = Path(__file__).resolve().parents[1]
THEME_DIR = ROOT / "theme" / "Refresh"
ASSETS_DIR = ROOT / "src" / "main" / "resources" / "assets"


def build_background(width: int = 1600, height: int = 1000) -> Image.Image:
    y, x = np.mgrid[0:height, 0:width].astype(np.float32)
    nx = x / width
    ny = y / height

    # Deep ink-teal base, with one soft jade glow and one warm corner.
    top = np.array([9, 19, 31], dtype=np.float32)
    bottom = np.array([14, 37, 44], dtype=np.float32)
    base = top[None, None, :] * (1.0 - ny[..., None]) + bottom[None, None, :] * ny[..., None]

    jade = np.exp(-((nx - 0.79) / 0.34) ** 2 - ((ny - 0.23) / 0.38) ** 2)
    amber = np.exp(-((nx - 0.08) / 0.28) ** 2 - ((ny - 0.96) / 0.25) ** 2)
    vignette = np.clip(1.0 - 0.38 * (((nx - 0.5) / 0.5) ** 2 + ((ny - 0.5) / 0.5) ** 2), 0.45, 1.0)

    jade_color = np.array([25, 146, 133], dtype=np.float32)
    amber_color = np.array([113, 72, 31], dtype=np.float32)
    rgb = base + jade[..., None] * jade_color * 0.34 + amber[..., None] * amber_color * 0.24
    rgb *= vignette[..., None]

    # Fine, deterministic grain avoids a clinical flat fill after JPEG encoding.
    rng = np.random.default_rng(20261231)
    grain = rng.normal(0.0, 1.0, (height, width, 1)).astype(np.float32)
    rgb = np.clip(rgb + grain, 0, 255).astype(np.uint8)
    image = Image.fromarray(rgb, "RGB")

    # A restrained horizon line adds depth without competing with the board.
    overlay = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    from PIL import ImageDraw

    draw = ImageDraw.Draw(overlay)
    draw.line([(width * 0.52, height * 1.04), (width * 1.02, height * 0.45)], fill=(138, 228, 210, 24), width=2)
    overlay = overlay.filter(ImageFilter.GaussianBlur(1.2))
    return Image.alpha_composite(image.convert("RGBA"), overlay).convert("RGB")


def main() -> None:
    THEME_DIR.mkdir(parents=True, exist_ok=True)
    build_background().save(THEME_DIR / "background.jpg", quality=93, subsampling=0)

    shutil.copyfile(ASSETS_DIR / "board.png", THEME_DIR / "board.png")
    shutil.copyfile(ASSETS_DIR / "black0.png", THEME_DIR / "black.png")
    shutil.copyfile(ASSETS_DIR / "white0.png", THEME_DIR / "white.png")

    theme = {
        "comment-font-size": 0,
        "shadow-size": 80,
        "stone-indicator-type": 0,
        "ui-font-name": "Lizzie Default",
        "blunder-bar-color": [45, 212, 191, 170],
        "use-pure-stone": False,
        "winrate-stroke-width": 1.8,
        "comment-node-color": [94, 234, 212],
        "background-image": "background.jpg",
        "winrate-line-color": [45, 212, 191],
        "comment-font-color": [226, 232, 240],
        "blunder-node-colors": [
            [245, 158, 11],
            [239, 68, 68],
            [234, 88, 12],
            [202, 138, 4],
            [34, 197, 94],
            [16, 185, 129],
            [6, 182, 212],
        ],
        "best-move-color": [20, 184, 166, 235],
        "blunder-winrate-thresholds": [-24, -12, -6, -3, -1, 3, 100],
        "pure-board-color": [217, 165, 101],
        "winrate-font-name": "Lizzie Default",
        "minimum-blunder-bar-width": 1,
        "show-stone-shadow": True,
        "winrate-miss-line-color": [167, 139, 250],
        "background-filter": 24,
        "comment-background-color": [15, 23, 42, 220],
        "board-image": "board.png",
        "pure-background-color": [15, 23, 42],
        "scoremean-line-color": [251, 191, 36],
        "font-name": "Lizzie Default",
        "use-pure-background": False,
        "show-comment-node-color": True,
        "use-pure-board": False,
    }
    (THEME_DIR / "theme.txt").write_text(
        json.dumps(theme, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )


if __name__ == "__main__":
    main()
