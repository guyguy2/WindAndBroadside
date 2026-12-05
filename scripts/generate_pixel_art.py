#!/usr/bin/env python3
"""
Deterministic 16-bit SNES/Amiga Age of Sail pixel-art synthesizer for Wind & Broadside.
Generates:
- 6 widescreen 16:9 backdrops (1024x576) saved as <name>_synth.jpg
- 44 isolated 1:1 sprites (512x512 on flat #FF00FF magenta, zero pink/magenta on subjects,
  crisp dark outlines) saved as <name>_synth.jpg
Intended to feed scripts/process_sprites.py for alpha-cut, despill, resize, and QA contact sheets.
"""

from __future__ import annotations

import math
import os
import random
import numpy as np
from PIL import Image, ImageDraw

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/475f1d4b-8b2d-46a2-aac6-0c193058a267"
MAGENTA = (255, 0, 255)
OUTLINE = (14, 19, 32)


def save_jpg(img: Image.Image, name: str) -> None:
    os.makedirs(ART_DIR, exist_ok=True)
    path = os.path.join(ART_DIR, f"{name}_synth.jpg")
    img.convert("RGB").save(path, quality=97)


def make_grid(size: int = 64) -> tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGB", (size, size), MAGENTA)
    return img, ImageDraw.Draw(img)


def add_dark_outline(img: Image.Image) -> Image.Image:
    """Adds a crisp 1px dark pixel outline around all non-magenta pixels."""
    arr = np.array(img, dtype=np.uint8)
    is_bg = (arr[:, :, 0] > 210) & (arr[:, :, 2] > 210) & (arr[:, :, 1] < 60)
    fg = ~is_bg
    nbr_fg = (
        np.roll(fg, -1, axis=0)
        | np.roll(fg, 1, axis=0)
        | np.roll(fg, -1, axis=1)
        | np.roll(fg, 1, axis=1)
    )
    outline_mask = is_bg & nbr_fg
    arr[outline_mask] = OUTLINE
    return Image.fromarray(arr, mode="RGB")


def export_pixel_sprite(img: Image.Image, name: str, outline: bool = True) -> None:
    g = add_dark_outline(img) if outline else img
    up = g.resize((512, 512), Image.Resampling.NEAREST)
    save_jpg(up, name)


# ---------------------------------------------------------------------------
# 6 Widescreen 16:9 Backdrops (drawn at 256x144 pixel grid -> 1024x576 NEAREST)
# ---------------------------------------------------------------------------

def gen_sea_backdrop(
    name: str,
    c_deep: tuple[int, int, int],
    c_mid: tuple[int, int, int],
    c_crest: tuple[int, int, int],
    seed: int,
    sunset: bool = False,
    storm: bool = False,
    reef: bool = False,
    fog: bool = False,
) -> None:
    w, h = 256, 144
    rng = random.Random(seed)
    arr = np.zeros((h, w, 3), dtype=np.float32)
    yy, xx = np.mgrid[0:h, 0:w]
    grad = yy / float(h - 1)
    for ch in range(3):
        arr[:, :, ch] = c_deep[ch] * (0.75 + 0.35 * grad) + c_mid[ch] * (0.25 - 0.15 * grad)

    if sunset:
        horizon_band = np.exp(-((yy - 16.0) / 22.0) ** 2)
        shimmer = np.exp(-((xx - 128.0) / 56.0) ** 2) * (1.0 - grad * 0.65)
        arr[:, :, 0] += 135 * horizon_band + 65 * shimmer
        arr[:, :, 1] += 78 * horizon_band + 36 * shimmer
        arr[:, :, 2] += 18 * horizon_band

    if storm:
        cloud = np.maximum(0.0, 1.0 - yy / 26.0)
        arr[:, :, 0] = arr[:, :, 0] * (1.0 - 0.45 * cloud) + 28 * cloud
        arr[:, :, 1] = arr[:, :, 1] * (1.0 - 0.35 * cloud) + 42 * cloud
        arr[:, :, 2] = arr[:, :, 2] * (1.0 - 0.25 * cloud) + 56 * cloud

    if reef:
        # Subtle turquoise shallow rings near corners/margins, clear center
        edge_dist = np.sqrt(((xx - 128.0) / 128.0) ** 2 + ((yy - 72.0) / 72.0) ** 2)
        shallow = np.clip((edge_dist - 0.72) * 1.4, 0.0, 0.65)
        arr[:, :, 0] = arr[:, :, 0] * (1 - shallow) + 32 * shallow
        arr[:, :, 1] = arr[:, :, 1] * (1 - shallow) + 168 * shallow
        arr[:, :, 2] = arr[:, :, 2] * (1 - shallow) + 172 * shallow

    if fog:
        edge = np.clip((np.abs(xx - 128.0) / 128.0) ** 2 * 0.45 + (np.abs(yy - 72.0) / 72.0) ** 2 * 0.35, 0.0, 0.55)
        arr[:, :, 0] = arr[:, :, 0] * (1 - edge) + 150 * edge
        arr[:, :, 1] = arr[:, :, 1] * (1 - edge) + 172 * edge
        arr[:, :, 2] = arr[:, :, 2] * (1 - edge) + 190 * edge

    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), mode="RGB")
    draw = ImageDraw.Draw(img)

    # Subtle 16-bit wavelets & whitecap dither
    for _ in range(190):
        wx = rng.randint(4, w - 18)
        wy = rng.randint(10, h - 8)
        ln = rng.randint(5, 14)
        col = c_mid if rng.random() < 0.7 else c_crest
        draw.line([(wx, wy), (wx + ln, wy)], fill=col)
        if rng.random() < 0.25:
            draw.line([(wx + 2, wy - 1), (wx + ln - 3, wy - 1)], fill=c_crest)

    if storm:
        for _ in range(18):
            wx = rng.randint(10, w - 30)
            wy = rng.randint(24, h - 10)
            draw.line([(wx, wy), (wx + 16, wy - 3)], fill=(185, 215, 228))

    up = img.resize((1024, 576), Image.Resampling.NEAREST)
    save_jpg(up, name)


def gen_boarding_cutaway_deck() -> None:
    w, h = 256, 144
    img = Image.new("RGB", (w, h), (16, 28, 56))
    draw = ImageDraw.Draw(img)

    # Twilight sky & distant sea horizon
    for y in range(0, 74):
        t = y / 74.0
        col = (int(16 + 32 * t), int(26 + 44 * t), int(52 + 64 * t))
        draw.line([(0, y), (w - 1, y)], fill=col)
    for y in range(74, h):
        t = (y - 74) / float(h - 74)
        col = (int(12 + 10 * t), int(48 - 16 * t), int(92 - 22 * t))
        draw.line([(0, y), (w - 1, y)], fill=col)

    # Stars
    rng = random.Random(1805)
    for _ in range(28):
        draw.point((rng.randint(4, w - 5), rng.randint(4, 46)), fill=(220, 232, 250))

    # Hull lower cross-section (oak outer planks + dark ribs below decks)
    draw.polygon([(14, 72), (242, 60), (234, 134), (22, 134)], fill=(78, 48, 28), outline=OUTLINE)
    for rx in range(28, 232, 18):
        draw.rectangle([rx, 86, rx + 5, 130], fill=(56, 34, 19))
    # Lower gun deck plank shadow + cannon ports
    draw.rectangle([24, 96, 228, 124], fill=(42, 26, 18), outline=OUTLINE)
    for gx in range(36, 212, 30):
        draw.rectangle([gx, 103, gx + 14, 114], fill=(20, 14, 14), outline=(112, 74, 42))
        draw.rectangle([gx + 4, 106, gx + 12, 111], fill=(70, 76, 86))

    # Main Deck (center wide oak floor at y=84)
    draw.rectangle([16, 78, 152, 86], fill=(154, 104, 58), outline=OUTLINE)
    draw.line([(17, 79), (151, 79)], fill=(196, 144, 86))
    for px in range(20, 150, 12):
        draw.line([(px, 78), (px, 85)], fill=(108, 68, 36))

    # Left Boarding Railing (x=8..36, y=62..82)
    draw.rectangle([8, 64, 18, 86], fill=(122, 78, 42), outline=OUTLINE)
    draw.rectangle([10, 62, 34, 67], fill=(168, 118, 66), outline=OUTLINE)
    for bx in range(14, 34, 6):
        draw.rectangle([bx, 67, bx + 2, 78], fill=(122, 78, 42), outline=OUTLINE)

    # Quarterdeck (raised mid-right x=150..202, y=68)
    draw.rectangle([150, 66, 204, 78], fill=(144, 96, 52), outline=OUTLINE)
    draw.line([(151, 67), (203, 67)], fill=(190, 140, 84))
    # Wooden stairs connecting Main Deck to Quarterdeck
    for s in range(4):
        draw.rectangle([140 + s * 3, 76 - s * 3, 148 + s * 3, 79 - s * 3], fill=(168, 118, 66), outline=OUTLINE)

    # Poop Deck & Stern Gallery (high stern far right x=202..246, y=54)
    draw.rectangle([202, 54, 246, 67], fill=(154, 104, 58), outline=OUTLINE)
    draw.rectangle([206, 67, 242, 86], fill=(96, 60, 34), outline=OUTLINE)
    # Cabin stained glass windows + golden stern lantern
    for wx in (212, 224, 234):
        draw.rectangle([wx, 70, wx + 7, 81], fill=(235, 178, 64), outline=OUTLINE)
    draw.rectangle([240, 40, 248, 52], fill=(246, 198, 72), outline=OUTLINE)
    draw.rectangle([242, 43, 246, 49], fill=(255, 242, 160))

    # Masts, Yardarms & Rigging Shrouds (upper left & center)
    for mx in (78, 176):
        draw.rectangle([mx - 3, 4, mx + 3, 78], fill=(128, 82, 44), outline=OUTLINE)
        draw.rectangle([mx - 28, 22, mx + 28, 25], fill=(144, 96, 52), outline=OUTLINE)
        # Crow's nest
        draw.rectangle([mx - 10, 14, mx + 10, 19], fill=(112, 72, 38), outline=OUTLINE)
        # Furled sail bundle on yard
        draw.rectangle([mx - 24, 25, mx + 24, 30], fill=(226, 220, 200), outline=OUTLINE)
        # Diagonal rope shrouds & ratlines
        for sx in (-16, -8, 8, 16):
            draw.line([(mx, 18), (mx + sx, 76)], fill=(182, 152, 104))
        for ry in range(28, 74, 8):
            span = int((ry - 18) * 0.25) + 4
            draw.line([(mx - span, ry), (mx + span, ry)], fill=(150, 122, 82))

    # Sea foam along hull waterline
    for x in range(16, 240, 8):
        draw.line([(x, 134), (x + 5, 134)], fill=(186, 226, 246))

    up = img.resize((1024, 576), Image.Resampling.NEAREST)
    save_jpg(up, "bg_boarding_cutaway_deck")


# ---------------------------------------------------------------------------
# 10 Strategic Chart Icons & Ports
# ---------------------------------------------------------------------------

def gen_port_repair(name: str, is_blue: bool) -> None:
    img, d = make_grid(48)
    flag_col = (44, 126, 232) if is_blue else (214, 48, 56)
    flag_hi = (108, 184, 255) if is_blue else (246, 98, 92)
    # Stone dock quay
    d.rectangle([8, 28, 40, 38], fill=(122, 130, 144))
    d.rectangle([10, 26, 38, 29], fill=(166, 174, 188))
    # Stone drydock bastion + dark archway
    d.rectangle([10, 14, 28, 27], fill=(142, 148, 162))
    d.rectangle([12, 12, 16, 15], fill=(166, 174, 188))
    d.rectangle([22, 12, 26, 15], fill=(166, 174, 188))
    d.rectangle([15, 19, 22, 27], fill=(38, 44, 58))
    # Oak repair crane arm
    d.rectangle([30, 12, 33, 28], fill=(146, 96, 48))
    d.line([(24, 16), (37, 10)], fill=(168, 114, 58), width=2)
    d.line([(36, 11), (36, 22)], fill=(208, 180, 120))
    # Brass hammer / anchor badge
    d.rectangle([33, 21, 39, 24], fill=(242, 186, 52))
    # Pennant mast & flag
    d.line([(19, 4), (19, 14)], fill=(180, 132, 72))
    d.polygon([(20, 4), (32, 7), (20, 10)], fill=flag_col)
    d.line([(20, 5), (29, 7)], fill=flag_hi)
    export_pixel_sprite(img, name)


def gen_port_supply(name: str, is_blue: bool) -> None:
    img, d = make_grid(48)
    flag_col = (44, 126, 232) if is_blue else (214, 48, 56)
    # Wooden pier & pilings
    d.rectangle([8, 28, 40, 33], fill=(154, 104, 54))
    for px in (11, 20, 29, 36):
        d.rectangle([px, 33, px + 2, 39], fill=(98, 64, 32))
    # Stacked supply crates
    d.rectangle([11, 18, 21, 28], fill=(188, 134, 68))
    d.line([(11, 18), (21, 28)], fill=(134, 88, 42))
    d.rectangle([14, 10, 22, 18], fill=(208, 154, 84))
    # Gunpowder barrels
    d.rectangle([25, 17, 34, 28], fill=(118, 72, 36))
    d.line([(25, 20), (34, 20)], fill=(170, 178, 192))
    d.line([(25, 25), (34, 25)], fill=(170, 178, 192))
    # Mast & flag
    d.line([(36, 6), (36, 28)], fill=(168, 118, 66))
    d.polygon([(24, 6), (35, 9), (24, 12)], fill=flag_col)
    export_pixel_sprite(img, name)


def gen_crown(name: str, white_crown: bool) -> None:
    img, d = make_grid(48)
    body = (242, 240, 228) if white_crown else (44, 48, 62)
    shade = (196, 190, 172) if white_crown else (24, 26, 36)
    trim = (245, 182, 42) if white_crown else (214, 48, 58)
    gem = (34, 211, 238) if white_crown else (245, 158, 11)
    # Crown base band
    d.rectangle([10, 29, 38, 36], fill=trim)
    d.rectangle([11, 21, 37, 30], fill=body)
    d.rectangle([11, 26, 37, 30], fill=shade)
    # 3 Crown points
    d.polygon([(11, 21), (13, 11), (19, 21)], fill=body)
    d.polygon([(20, 21), (24, 8), (28, 21)], fill=body)
    d.polygon([(29, 21), (35, 11), (37, 21)], fill=body)
    # Orbs & gems
    for ox, oy in ((13, 10), (24, 7), (35, 10)):
        d.ellipse([ox - 2, oy - 2, ox + 2, oy + 2], fill=trim)
    for gx in (16, 24, 32):
        d.rectangle([gx - 1, 31, gx + 1, 34], fill=gem)
    export_pixel_sprite(img, name)


def gen_coastal_battery() -> None:
    img, d = make_grid(48)
    d.polygon([(8, 35), (13, 18), (35, 18), (40, 35)], fill=(124, 132, 146))
    d.rectangle([11, 14, 37, 20], fill=(162, 170, 184))
    # Two brass cannons pointing left & up-left
    d.rectangle([6, 15, 18, 19], fill=(214, 162, 48))
    d.rectangle([30, 15, 42, 19], fill=(214, 162, 48))
    d.rectangle([21, 9, 27, 20], fill=(192, 140, 38))
    d.rectangle([18, 24, 30, 35], fill=(96, 62, 34))
    export_pixel_sprite(img, "coastal_battery")


def gen_island_rock() -> None:
    img, d = make_grid(48)
    # Sandy shore + rugged sea cliff + green pines
    d.ellipse([7, 24, 41, 40], fill=(214, 188, 128))
    d.polygon([(10, 31), (16, 15), (27, 12), (38, 22), (38, 33)], fill=(108, 114, 124))
    d.polygon([(15, 22), (24, 14), (34, 21), (32, 28), (16, 27)], fill=(54, 134, 74))
    d.polygon([(19, 19), (24, 10), (29, 19)], fill=(74, 166, 92))
    d.polygon([(27, 21), (32, 13), (36, 21)], fill=(64, 148, 82))
    export_pixel_sprite(img, "island_rock")


def gen_reef_shoal() -> None:
    img, d = make_grid(48)
    # Turquoise shoal sandbar + jagged coral heads + white foam flecks
    d.ellipse([8, 18, 40, 35], fill=(56, 188, 194))
    d.ellipse([12, 21, 36, 32], fill=(210, 186, 122))
    d.polygon([(14, 26), (17, 16), (22, 25)], fill=(142, 118, 88))
    d.polygon([(25, 27), (29, 15), (34, 26)], fill=(132, 108, 80))
    for fx, fy in ((10, 24), (21, 19), (35, 28), (18, 33)):
        d.rectangle([fx, fy, fx + 3, fy + 1], fill=(238, 248, 255))
    export_pixel_sprite(img, "reef_shoal")


def gen_wind_cherub_compass() -> None:
    img, d = make_grid(48)
    # Brass bezel & dark nautical face
    d.ellipse([6, 6, 42, 42], fill=(216, 164, 46))
    d.ellipse([10, 10, 38, 38], fill=(22, 34, 62))
    # 4-point star compass rose (cyan North pointer!)
    d.polygon([(24, 8), (27, 24), (21, 24)], fill=(34, 211, 238))
    d.polygon([(24, 40), (27, 24), (21, 24)], fill=(232, 236, 244))
    d.polygon([(8, 24), (24, 21), (24, 27)], fill=(182, 192, 210))
    d.polygon([(40, 24), (24, 21), (24, 27)], fill=(182, 192, 210))
    d.ellipse([21, 21, 27, 27], fill=(246, 198, 72))
    export_pixel_sprite(img, "wind_cherub_compass")


# ---------------------------------------------------------------------------
# 14 Top-Down Warships & Merchant (ALL facing UP / NORTH)
# ---------------------------------------------------------------------------

def gen_warship_topdown(
    name: str,
    hull_len: int,
    hull_half_w: int,
    masts: int,
    is_blue: bool,
    damaged: bool,
    is_flagship: bool = False,
    is_merchant: bool = False,
) -> None:
    img, d = make_grid(64)
    cx, cy = 32, 32

    if is_merchant:
        hull_col = (212, 174, 114)
        deck_col = (232, 206, 156)
        sail_col = (248, 248, 245)
        trim_col = (224, 178, 68)
    elif is_blue:
        hull_col = (128, 82, 42) if not damaged else (88, 56, 30)
        deck_col = (168, 116, 66) if not damaged else (118, 80, 46)
        sail_col = (242, 238, 224) if not damaged else (186, 178, 160)
        trim_col = (44, 132, 236)
    else:
        hull_col = (94, 52, 32) if not damaged else (66, 38, 24)
        deck_col = (132, 78, 48) if not damaged else (94, 56, 36)
        sail_col = (224, 212, 196) if not damaged else (158, 146, 134)
        trim_col = (214, 44, 52)

    top_y = cy - hull_len // 2
    bot_y = cy + hull_len // 2

    # Bowsprit sticking straight UP (North)
    d.rectangle([cx - 1, top_y - 7, cx + 1, top_y + 2], fill=(148, 98, 52))

    # Hull polygon pointed UP
    hull_pts = [
        (cx, top_y),
        (cx + hull_half_w - 2, top_y + 10),
        (cx + hull_half_w, cy + 4),
        (cx + hull_half_w - 2, bot_y - 3),
        (cx - hull_half_w + 2, bot_y - 3),
        (cx - hull_half_w, cy + 4),
        (cx - hull_half_w + 2, top_y + 10),
    ]
    d.polygon(hull_pts, fill=hull_col)
    # Inner lighter deck
    deck_pts = [
        (cx, top_y + 3),
        (cx + hull_half_w - 4, top_y + 11),
        (cx + hull_half_w - 2, bot_y - 5),
        (cx - hull_half_w + 2, bot_y - 5),
        (cx - hull_half_w + 4, top_y + 11),
    ]
    d.polygon(deck_pts, fill=deck_col)

    # Cannon gunport dots on flanks (except unarmed Merchant)
    if not is_merchant:
        for gy in range(top_y + 13, bot_y - 7, 5):
            d.point((cx - hull_half_w + 1, gy), fill=(26, 28, 34))
            d.point((cx + hull_half_w - 1, gy), fill=(26, 28, 34))

    # Stern gallery trim / gold poop deck on Flagships
    if is_flagship:
        d.rectangle([cx - hull_half_w + 2, bot_y - 8, cx + hull_half_w - 2, bot_y - 4], fill=(242, 186, 48))

    # Square-rigged billowing sails perpendicular to North bow
    mast_ys = (
        [cy - 6, cy + 7] if masts == 2 else
        [cy - 12, cy, cy + 12]
    )
    for idx, my in enumerate(mast_ys):
        sw = hull_half_w + (6 if idx == 1 or masts == 2 else 3)
        if damaged and idx == 0:
            sw = max(4, sw - 4)
        # Yardarm spar
        d.rectangle([cx - sw - 2, my - 1, cx + sw + 2, my + 1], fill=(116, 74, 38))
        # Billowing sail curving forward (UP)
        sail_top = my - 6 if not damaged else my - 4
        d.polygon([
            (cx - sw, my + 1),
            (cx - sw + 2, sail_top),
            (cx + sw - 2, sail_top),
            (cx + sw, my + 1),
        ], fill=sail_col)
        # Faction stripe / heraldry band across sail
        if not damaged:
            d.line([(cx - sw + 3, my - 2), (cx + sw - 3, my - 2)], fill=trim_col, width=2)
        else:
            # Tattered sail notches & scorch marks
            d.rectangle([cx - 2, sail_top, cx + 1, my], fill=deck_col)
            d.rectangle([cx + 3, my - 3, cx + 5, my - 1], fill=(42, 34, 30))

    # Masthead pennant
    if is_flagship or not is_merchant:
        pen_y = mast_ys[1 if len(mast_ys) > 1 else 0]
        d.polygon([(cx, pen_y - 7), (cx + 7, pen_y - 5), (cx, pen_y - 3)], fill=trim_col)

    export_pixel_sprite(img, name)


def gen_wake_foam() -> None:
    img, d = make_grid(64)
    # V-shaped white/cyan wake facing UP (bow at top)
    d.polygon([(32, 10), (16, 52), (21, 52), (32, 19), (43, 52), (48, 52)], fill=(214, 242, 255))
    d.polygon([(32, 14), (21, 48), (24, 48), (32, 22), (40, 48), (43, 48)], fill=(246, 252, 255))
    export_pixel_sprite(img, "ship_wake_foam", outline=False)


# ---------------------------------------------------------------------------
# 8 Side-View Cutaway Boarding Crew (Blue faces RIGHT, Red faces LEFT)
# ---------------------------------------------------------------------------

def gen_crew_sprite(name: str, is_blue: bool, is_marine: bool, action: bool) -> None:
    img, d = make_grid(48)
    coat = (38, 98, 206) if is_blue else (198, 42, 48)
    coat_hi = (82, 152, 246) if is_blue else (234, 86, 86)
    trim = (242, 196, 68) if is_blue else (238, 232, 218)
    skin = (232, 186, 144)
    pants = (232, 228, 216) if not is_marine else (52, 58, 72)

    # Draw facing RIGHT first, then flip horizontally if Red
    # Boots & legs
    d.rectangle([16, 33, 21, 41], fill=(38, 30, 26))
    d.rectangle([25, 33, 30, 41], fill=(38, 30, 26))
    d.rectangle([17, 27, 22, 34], fill=pants)
    d.rectangle([24, 27, 29, 34], fill=pants)

    # Torso
    d.rectangle([16, 16, 29, 28], fill=coat)
    d.rectangle([18, 17, 27, 23], fill=coat_hi)
    # Crossbelt / sash
    d.line([(17, 17), (28, 27)], fill=trim, width=2)
    d.rectangle([16, 25, 29, 27], fill=(42, 32, 24))

    # Head & hat
    d.rectangle([19, 9, 27, 16], fill=skin)
    d.point((25, 12), fill=(24, 28, 40)) # eye facing right
    if is_marine:
        # Tall Marine shako/bicorn with brass badge
        d.rectangle([17, 4, 28, 10], fill=(28, 34, 52))
        d.rectangle([22, 6, 25, 8], fill=(242, 196, 68))
        d.rectangle([18, 9, 30, 10], fill=(20, 24, 36))
    else:
        # Sailor bandana / knit cap
        d.rectangle([18, 6, 27, 10], fill=trim if not is_blue else (26, 72, 168))
        d.line([(16, 9), (18, 11)], fill=trim)

    # Weapon arm & weapon facing RIGHT
    if is_marine:
        # Musket barrel & wooden stock
        d.rectangle([23, 19, 32, 22], fill=(136, 84, 42))
        d.rectangle([29, 18, 41, 20], fill=(176, 186, 202))
        if action:
            # Bright orange-yellow muzzle flash!
            d.polygon([(41, 19), (46, 15), (44, 19), (46, 23)], fill=(255, 198, 54))
            d.rectangle([41, 18, 44, 20], fill=(255, 246, 180))
    else:
        # Sailor cutlass
        d.rectangle([24, 19, 30, 22], fill=skin)
        if action:
            # Overhead forward slash arc
            d.line([(29, 20), (41, 12)], fill=(224, 234, 246), width=2)
            d.line([(36, 9), (43, 18)], fill=(246, 214, 96))
        else:
            d.line([(29, 21), (39, 14)], fill=(214, 226, 240), width=2)
            d.rectangle([28, 19, 30, 22], fill=(238, 186, 56))

    if not is_blue:
        img = img.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    export_pixel_sprite(img, name)


# ---------------------------------------------------------------------------
# 6 Naval FX & Projectiles
# ---------------------------------------------------------------------------

def gen_fx_sprites() -> None:
    # 1. fx_cannonball
    img, d = make_grid(32)
    d.ellipse([9, 9, 23, 23], fill=(46, 52, 66))
    d.ellipse([11, 11, 18, 18], fill=(118, 130, 152))
    d.point((13, 13), fill=(220, 230, 246))
    export_pixel_sprite(img, "fx_cannonball")

    # 2. fx_chain_shot
    img, d = make_grid(32)
    d.line([(10, 16), (22, 16)], fill=(186, 198, 218), width=2)
    d.ellipse([5, 11, 13, 21], fill=(54, 62, 78))
    d.ellipse([19, 11, 27, 21], fill=(54, 62, 78))
    d.point((8, 14), fill=(210, 222, 240))
    d.point((22, 14), fill=(210, 222, 240))
    export_pixel_sprite(img, "fx_chain_shot")

    # 3. fx_grape_scatter
    img, d = make_grid(32)
    for gx, gy in ((9, 11), (16, 8), (22, 13), (12, 19), (20, 21), (15, 15)):
        d.ellipse([gx - 2, gy - 2, gx + 2, gy + 2], fill=(64, 72, 90))
        d.point((gx - 1, gy - 1), fill=(246, 178, 56))
    export_pixel_sprite(img, "fx_grape_scatter")

    # 4. fx_water_plume
    img, d = make_grid(48)
    d.polygon([(14, 38), (19, 16), (24, 8), (29, 16), (34, 38)], fill=(124, 214, 248))
    d.polygon([(18, 36), (21, 18), (24, 11), (27, 18), (30, 36)], fill=(232, 248, 255))
    d.ellipse([11, 34, 37, 41], fill=(196, 238, 255))
    export_pixel_sprite(img, "fx_water_plume")

    # 5. fx_cannon_smoke
    img, d = make_grid(48)
    for cx, cy, r, col in (
        (18, 26, 10, (148, 156, 170)),
        (28, 24, 11, (166, 174, 188)),
        (23, 18, 10, (216, 222, 232)),
        (23, 25, 5, (246, 164, 52)),
    ):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
    export_pixel_sprite(img, "fx_cannon_smoke")

    # 6. fx_grapple_hook
    img, d = make_grid(48)
    d.line([(10, 38), (26, 22)], fill=(188, 152, 96), width=3)
    d.line([(24, 24), (34, 14)], fill=(176, 188, 206), width=3)
    # 3 grappling prongs
    d.line([(34, 14), (24, 10)], fill=(214, 224, 238), width=2)
    d.line([(34, 14), (38, 24)], fill=(214, 224, 238), width=2)
    d.line([(34, 14), (38, 10)], fill=(214, 224, 238), width=2)
    export_pixel_sprite(img, "fx_grapple_hook")


# ---------------------------------------------------------------------------
# 6 Historical/Fictional Admiral Portraits (Medallion Busts)
# ---------------------------------------------------------------------------

def gen_admiral_portrait(
    name: str,
    coat: tuple[int, int, int],
    trim: tuple[int, int, int],
    hat: tuple[int, int, int],
    hair: tuple[int, int, int],
    beard: tuple[int, int, int] | None,
    has_eyepatch: bool = False,
    has_gold_medal: bool = False,
) -> None:
    img, d = make_grid(64)
    # Ornate brass & dark-navy circular medallion
    d.ellipse([4, 4, 60, 60], fill=(208, 156, 46))
    d.ellipse([8, 8, 56, 56], fill=(22, 34, 60))

    # Shoulders & uniform coat + gold epaulets
    d.polygon([(14, 53), (20, 37), (44, 37), (50, 53)], fill=coat)
    d.rectangle([17, 36, 24, 41], fill=trim)
    d.rectangle([40, 36, 47, 41], fill=trim)
    # Shirt cravat
    d.polygon([(28, 37), (36, 37), (32, 48)], fill=(242, 244, 248))
    if has_gold_medal:
        d.ellipse([23, 43, 28, 48], fill=(246, 202, 58))

    # Face & neck
    d.rectangle([28, 32, 36, 38], fill=(224, 178, 138))
    d.ellipse([23, 18, 41, 36], fill=(234, 190, 148))
    # Hair sideburns
    d.rectangle([22, 20, 25, 30], fill=hair)
    d.rectangle([39, 20, 42, 30], fill=hair)
    # Eyes
    d.rectangle([27, 25, 29, 27], fill=(22, 26, 36))
    if has_eyepatch:
        d.line([(25, 21), (40, 27)], fill=(20, 20, 24), width=2)
        d.rectangle([34, 24, 38, 28], fill=(20, 20, 24))
    else:
        d.rectangle([35, 25, 37, 27], fill=(22, 26, 36))

    # Beard / Mustache
    if beard is not None:
        d.polygon([(23, 29), (41, 29), (38, 39), (32, 41), (26, 39)], fill=beard)
        if name == "admiral_blackbeard":
            # Glowing slow-match sparks at beard tips
            d.point((24, 36), fill=(255, 164, 38))
            d.point((40, 36), fill=(255, 164, 38))
    else:
        d.line([(29, 31), (35, 31)], fill=(156, 98, 76))

    # Cocked Tricorn / Bicorn Hat
    d.polygon([(14, 21), (32, 9), (50, 21), (44, 23), (20, 23)], fill=hat)
    d.line([(16, 20), (32, 10)], fill=trim, width=2)
    d.line([(48, 20), (32, 10)], fill=trim, width=2)
    d.ellipse([30, 14, 34, 18], fill=trim)

    export_pixel_sprite(img, name)


def main() -> None:
    # 6 Backdrops
    gen_sea_backdrop("bg_sea_azure", (14, 52, 118), (28, 92, 168), (168, 224, 250), 101)
    gen_sea_backdrop("bg_sea_storm", (18, 44, 62), (34, 72, 94), (154, 198, 216), 202, storm=True)
    gen_sea_backdrop("bg_sea_trafalgar_sunset", (18, 38, 86), (44, 72, 134), (242, 194, 128), 303, sunset=True)
    gen_sea_backdrop("bg_sea_caribbean_reef", (14, 78, 128), (34, 136, 174), (192, 244, 250), 404, reef=True)
    gen_sea_backdrop("bg_sea_fog_strait", (26, 54, 84), (58, 92, 124), (186, 212, 232), 505, fog=True)
    gen_boarding_cutaway_deck()

    # 10 Strategic Chart Icons & Ports
    gen_port_repair("port_repair_blue", True)
    gen_port_repair("port_repair_red", False)
    gen_port_supply("port_supply_blue", True)
    gen_port_supply("port_supply_red", False)
    gen_crown("crown_white", True)
    gen_crown("crown_black", False)
    gen_coastal_battery()
    gen_island_rock()
    gen_reef_shoal()
    gen_wind_cherub_compass()

    # 14 Top-Down Warships & Merchant
    gen_warship_topdown("ship_frigate_blue", 40, 8, 2, True, False)
    gen_warship_topdown("ship_frigate_blue_damaged", 40, 8, 2, True, True)
    gen_warship_topdown("ship_frigate_red", 40, 8, 2, False, False)
    gen_warship_topdown("ship_frigate_red_damaged", 40, 8, 2, False, True)
    gen_warship_topdown("ship_line_blue", 46, 10, 3, True, False)
    gen_warship_topdown("ship_line_blue_damaged", 46, 10, 3, True, True)
    gen_warship_topdown("ship_line_red", 46, 10, 3, False, False)
    gen_warship_topdown("ship_line_red_damaged", 46, 10, 3, False, True)
    gen_warship_topdown("ship_flagship_blue", 50, 12, 3, True, False, is_flagship=True)
    gen_warship_topdown("ship_flagship_blue_damaged", 50, 12, 3, True, True, is_flagship=True)
    gen_warship_topdown("ship_flagship_red", 50, 12, 3, False, False, is_flagship=True)
    gen_warship_topdown("ship_flagship_red_damaged", 50, 12, 3, False, True, is_flagship=True)
    gen_warship_topdown("ship_merchant_white", 38, 9, 2, True, False, is_merchant=True)
    gen_wake_foam()

    # 8 Cutaway Boarding Crew
    gen_crew_sprite("sailor_blue_cutlass", True, False, False)
    gen_crew_sprite("sailor_blue_slash", True, False, True)
    gen_crew_sprite("sailor_red_cutlass", False, False, False)
    gen_crew_sprite("sailor_red_slash", False, False, True)
    gen_crew_sprite("marine_blue_musket", True, True, False)
    gen_crew_sprite("marine_blue_fire", True, True, True)
    gen_crew_sprite("marine_red_musket", False, True, False)
    gen_crew_sprite("marine_red_fire", False, True, True)

    # 6 Naval FX
    gen_fx_sprites()

    # 6 Admiral Portraits
    gen_admiral_portrait("admiral_thor_foote", (88, 64, 44), (224, 152, 42), (48, 36, 30), (192, 74, 34), (192, 74, 34))
    gen_admiral_portrait("admiral_medina", (26, 28, 38), (238, 192, 62), (24, 24, 32), (186, 192, 204), (186, 192, 204))
    gen_admiral_portrait("admiral_blackbeard", (142, 32, 36), (228, 178, 52), (26, 24, 30), (24, 24, 30), (20, 20, 26))
    gen_admiral_portrait("admiral_tromp", (34, 68, 134), (240, 210, 94), (32, 40, 56), (118, 86, 56), (118, 86, 56))
    gen_admiral_portrait("admiral_jpjones", (28, 58, 128), (242, 196, 62), (24, 38, 72), (82, 52, 34), None)
    gen_admiral_portrait("admiral_nelson", (24, 48, 108), (248, 212, 72), (20, 32, 66), (210, 212, 222), None, has_eyepatch=True, has_gold_medal=True)

    print("Synthesized 6 backdrops and 44 sprites cleanly!")


if __name__ == "__main__":
    main()
