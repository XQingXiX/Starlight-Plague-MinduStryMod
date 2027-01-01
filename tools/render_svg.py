#!/usr/bin/env python3
"""Rasterize the SVG artwork in svg/ into the PNG sprites used by the mod.

Supersample units and all building layers before reducing to native size.
Falls back to cairosvg if rsvg-convert is unavailable.
"""
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SVG = ROOT / "svg"
SPRITES = ROOT / "sprites"
SPRITES.mkdir(exist_ok=True)
# Include every block's overlays and moving parts, including future JSON blocks.
BLOCKS = {p.stem for p in (ROOT / "content/blocks").glob("*.json")} | {"blight-mat"}
BLOCK_LAYERS = tuple(name + "-" for name in BLOCKS)



def svg_size(path: Path):
    text = path.read_text(encoding="utf-8")[:400]
    w = re.search(r'width="([0-9]+)"', text)
    h = re.search(r'height="([0-9]+)"', text)
    return int(w.group(1)), int(h.group(1))


def render_one(path: Path, out: Path, size):
    w, h = size
    # Integrate subpixel coverage before the game rotates the individual layers.
    name = path.stem
    smooth = (name == "icon" or name in BLOCKS or name.startswith(BLOCK_LAYERS)
              or name.startswith(("core-spore", "core-tumor", "core-pith", "astral-cliff", "bullet-core", "pilot-", "astral-", "ore-solid-water", "ore-mortarian-tungsten", "ore-nova-slag", "ore-stellar-flare-ore", "blight-factory-", "blight-node")) or name in {"eclipse-sap", "purge-fluid", "rime-slow", "dust-slow", "mortarian", "dormant-spore", "fungal-mass", "living-hypha", "lumen-fiber", "lumen-gel", "flare-alloy", "nova-slag", "stellar-flare-ore", "stardust", "staralloy", "stellar-remnant", "solid-water"})
    scale = 8 if smooth else 1
    tw, th = w * scale, h * scale
    with tempfile.TemporaryDirectory() as td:
        tmp = Path(td) / "out.png"
        if shutil.which("rsvg-convert"):
            subprocess.run(["rsvg-convert", "-w", str(tw), "-h", str(th), str(path), "-o", str(tmp)],
                           check=True)
        else:
            import cairosvg
            cairosvg.svg2png(url=str(path), write_to=str(tmp), output_width=tw, output_height=th)
        im = Image.open(tmp).convert("RGBA")
        if im.size != (w, h):
            im = im.resize((w, h), Image.Resampling.BOX if smooth else Image.Resampling.LANCZOS)
        if smooth:
            # Keep RGB behind transparent texels to avoid black interpolation fringes.
            from PIL import ImageFilter
            alpha = im.getchannel("A")
            bleed = im.convert("RGB").filter(ImageFilter.MaxFilter(3))
            im = Image.composite(im.convert("RGB"), bleed, alpha.point(lambda a: 255 if a else 0))
            im.putalpha(alpha)
        out.parent.mkdir(parents=True, exist_ok=True)
        im.save(out)


def main():
    only = sys.argv[1:] if len(sys.argv) > 1 else None
    # Aseprite owns these layers. Some SVG generators still emit the earlier
    # versions alongside material sprites that are used by the new machines.
    factory_layers = set((ROOT / "art/factories/outputs.txt").read_text().splitlines())
    for key in factory_layers:
        if not (SPRITES / f"{key}.png").is_file():
            raise FileNotFoundError(f"Missing {key}.png, see art/factories/README.md")
    count = 0
    for svg_path in sorted(SVG.glob("*.svg")):
        name = svg_path.stem
        if name in factory_layers or (only and name not in only):
            continue
        size = svg_size(svg_path)
        if name.startswith(('astral-prop-', 'astral-colossal-tree')) or re.fullmatch(r'(?:astral-(?:hollow|fork|crooked|giant)-tree(?:-shadow)?|(?:astral-(sand|water|shoal|bloom-shoal|deep-sea|bloom-deep-sea|grass|slate|cliff-?|tainted-sand|bloom-water|spore-moss|vein-slate|cyst-crag-?|reef-crag-?)|ore-(?:pyrite|graphite|solid-water|mortarian-tungsten|nova-slag|stellar-flare-ore))[0-9]+)', name):
            out = SPRITES / "blocks/environment" / (name + ".png")
        elif name == "icon":
            out = ROOT / "icon.png"
        else:
            out = SPRITES / f"{name}.png"
        render_one(svg_path, out, size)
        count += 1
    print(f"rendered {count} SVG files to PNG")


if __name__ == "__main__":
    main()
