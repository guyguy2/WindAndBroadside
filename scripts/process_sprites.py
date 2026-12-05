#!/usr/bin/env python3
"""
16-bit Sprite & Backdrop Processor for Wind & Broadside.
- Backdrops (6 bg_*): resized to 1024x576, 0.72x brightness attenuation + edge vignette.
- Sprites (44 foreground assets): corner-seeded 4-neighbor BFS #FF00FF flood-fill alpha-cut,
  enclosed interior magenta cutout pass, 2px edge despill, tight-crop + 2px pad + aspect-preserving
  resize, and dark checkerboard (#1C1412 / #2C201C) QA contact sheets.
"""

from __future__ import annotations

import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/475f1d4b-8b2d-46a2-aac6-0c193058a267"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sprites")
SCRATCH_DIR = os.path.join(ART_DIR, "scratch")
SPRITE_CONTACT_PATH = os.path.join(SCRATCH_DIR, "sprite_contact_sheet.png")
BACKDROP_CONTACT_PATH = os.path.join(SCRATCH_DIR, "backdrop_contact_sheet.png")

BACKDROPS = [
    "bg_sea_azure",
    "bg_sea_storm",
    "bg_sea_trafalgar_sunset",
    "bg_sea_caribbean_reef",
    "bg_sea_fog_strait",
    "bg_boarding_cutaway_deck",
]

# Target height in pixels (aspect ratio preserved)
SPRITES: dict[str, int] = {
    # Strategic Chart Icons & Ports (10)
    "port_repair_blue": 52,
    "port_repair_red": 52,
    "port_supply_blue": 52,
    "port_supply_red": 52,
    "crown_white": 52,
    "crown_black": 52,
    "coastal_battery": 52,
    "island_rock": 52,
    "reef_shoal": 52,
    "wind_cherub_compass": 52,
    # Top-Down Warships & Merchant (14)
    "ship_frigate_blue": 64,
    "ship_frigate_blue_damaged": 64,
    "ship_frigate_red": 64,
    "ship_frigate_red_damaged": 64,
    "ship_line_blue": 76,
    "ship_line_blue_damaged": 76,
    "ship_line_red": 76,
    "ship_line_red_damaged": 76,
    "ship_flagship_blue": 88,
    "ship_flagship_blue_damaged": 88,
    "ship_flagship_red": 88,
    "ship_flagship_red_damaged": 88,
    "ship_merchant_white": 64,
    "ship_wake_foam": 64,
    # Cutaway Boarding Crew (8)
    "sailor_blue_cutlass": 54,
    "sailor_blue_slash": 54,
    "sailor_red_cutlass": 54,
    "sailor_red_slash": 54,
    "marine_blue_musket": 54,
    "marine_blue_fire": 54,
    "marine_red_musket": 54,
    "marine_red_fire": 54,
    # Naval FX & Projectiles (6)
    "fx_cannonball": 24,
    "fx_chain_shot": 28,
    "fx_grape_scatter": 28,
    "fx_water_plume": 40,
    "fx_cannon_smoke": 40,
    "fx_grapple_hook": 32,
    # Admiral Portraits (6)
    "admiral_thor_foote": 72,
    "admiral_medina": 72,
    "admiral_blackbeard": 72,
    "admiral_tromp": 72,
    "admiral_jpjones": 72,
    "admiral_nelson": 72,
}


def find_latest(name: str) -> str:
    matches = sorted(glob.glob(os.path.join(ART_DIR, f"{name}_*.jpg")))
    if not matches:
        matches = sorted(glob.glob(os.path.join(ART_DIR, f"{name}*.jpg")))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    return matches[-1]


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((1024, 576), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.72)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.30 * (nx * nx * 0.55 + ny * ny * 0.45), 0.55, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, target_h: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    # 1. Seed perimeter pixels and run 4-neighbor BFS flood-fill
    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    # 2. Enclosed interior pure-magenta pass (rigging gaps, spokes, port arches)
    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 3. 2-pixel edge despill to remove pink JPEG anti-aliasing halos
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    # 4. Tight-crop with 2px pad and resize to target height
    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if out.height > 0:
        nw = max(1, int(round(out.width * (target_h / float(out.height)))))
        out = out.resize((nw, target_h), Image.Resampling.LANCZOS)
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_checkerboard(width: int, height: int, tile: int = 12) -> Image.Image:
    img = Image.new("RGBA", (width, height), (28, 20, 18, 255))
    draw = ImageDraw.Draw(img)
    for y in range(0, height, tile):
        for x in range(0, width, tile):
            if ((x // tile) + (y // tile)) % 2 == 1:
                draw.rectangle([x, y, x + tile - 1, y + tile - 1], fill=(44, 32, 28, 255))
    return img


def render_sprite_contact_sheet(processed: list[tuple[str, Image.Image]]) -> None:
    cols = 8
    cell_w = 190
    cell_h = 155
    rows = (len(processed) + cols - 1) // cols
    sheet = build_checkerboard(cols * cell_w, rows * cell_h)
    draw = ImageDraw.Draw(sheet)

    for idx, (name, spr) in enumerate(processed):
        r = idx // cols
        c = idx % cols
        ox = c * cell_w
        oy = r * cell_h
        draw.rectangle([ox, oy, ox + cell_w - 1, oy + cell_h - 1], outline=(70, 60, 56, 255))
        scale = min(104.0 / max(1, spr.width), 104.0 / max(1, spr.height))
        tw = max(1, int(round(spr.width * scale)))
        th = max(1, int(round(spr.height * scale)))
        thumb = spr.resize((tw, th), Image.Resampling.NEAREST)
        px = ox + (cell_w - tw) // 2
        py = oy + 10 + (110 - th) // 2
        sheet.alpha_composite(thumb, (px, py))
        draw.text((ox + 6, oy + cell_h - 22), f"{name}\n{spr.width}x{spr.height}", fill=(248, 250, 252, 255))

    sheet.save(SPRITE_CONTACT_PATH, optimize=True)


def render_backdrop_contact_sheet(backdrops: list[tuple[str, Image.Image]]) -> None:
    cols = 3
    cell_w = 360
    cell_h = 220
    rows = (len(backdrops) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (11, 16, 32))
    draw = ImageDraw.Draw(sheet)
    for idx, (name, img) in enumerate(backdrops):
        r = idx // cols
        c = idx % cols
        ox = c * cell_w
        oy = r * cell_h
        thumb = img.resize((340, 191), Image.Resampling.LANCZOS)
        sheet.paste(thumb, (ox + 10, oy + 6))
        draw.text((ox + 12, oy + 202), name, fill=(248, 250, 252))
    sheet.save(BACKDROP_CONTACT_PATH, optimize=True)


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(SCRATCH_DIR, exist_ok=True)

    bgs: list[tuple[str, Image.Image]] = []
    for name in BACKDROPS:
        bgs.append((name, process_backdrop(name)))
    render_backdrop_contact_sheet(bgs)

    sprs: list[tuple[str, Image.Image]] = []
    for name, target_h in SPRITES.items():
        sprs.append((name, process_sprite(name, target_h)))
    render_sprite_contact_sheet(sprs)

    print(f"Processed {len(bgs)} backdrops and {len(sprs)} sprites -> {OUT_DIR}")
    print(f"Contact sheets: {SPRITE_CONTACT_PATH} and {BACKDROP_CONTACT_PATH}")


if __name__ == "__main__":
    main()
