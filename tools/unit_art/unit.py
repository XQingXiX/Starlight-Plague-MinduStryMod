"""Generate editable Mindustry units and export their layered Aseprite sources."""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
from tempfile import TemporaryDirectory

from PIL import Image, ImageChops, ImageDraw, ImageOps

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
LOCAL = ROOT / "build/aseprite-cli/aseprite"
GAME = Path(os.getenv("GAME_DIR", Path.home()/".local/share/Steam/steamapps/common/Mindustry"))
ENV = {k:v for k,v in os.environ.items() if k not in ("DISPLAY", "WAYLAND_DISPLAY")}


def run_ase(mode, work, source):
    ase = os.getenv("ASEPRITE") or (LOCAL if LOCAL.exists() else shutil.which("aseprite"))
    if not ase:
        raise SystemExit("Set ASEPRITE or run bash tools/unit_art/setup.sh")
    cmd = [ase, "-b"]
    for k,v in dict(mode=mode, dir=work, source=source).items():
        cmd += ["--script-param", f"{k}={v}"]
    subprocess.run(cmd + ["--script", HERE/"layers.lua"], check=True, env=ENV)


def paint(cfg, work):
    colors = {k:bytes.fromhex(v) for k,v in cfg["palette"].items()}
    with (work/"palette.gpl").open("w") as f:
        print("GIMP Palette\nName: Lumen\nColumns: 5\n#", file=f)
        for key, rgb in colors.items():
            print(*rgb, key, file=f)
    for layer, shapes in cfg["layers"].items():
        if layer not in ("frame","armor","trim","cell","barrel","housing","rail"):
            raise ValueError(layer)
        w,h = cfg["body" if layer in ("frame","armor","trim","cell") else "weapon"]
        if w % 2 or h % 2:
            raise ValueError("Use even canvas sizes for centered pairs")
        out = Image.new("RGBA", (w,h))
        for color,*points in shapes:
            if len(points)<6 or len(points)%2:
                raise ValueError(points)
            half = Image.new("L", (w//2,h))
            ImageDraw.Draw(half).polygon(points, fill=255)
            mask = Image.new("L", out.size)
            mask.paste(half, (w//2,0))
            mask.paste(ImageOps.mirror(half))
            if color != "bevel":
                out.paste(tuple(colors[color]), mask=mask)
                continue
            # Cast a short shadow from the top edge and bevel away the lower rim.
            depth = min(5, max(2, h//36))
            out.paste(tuple(colors["plate"]), mask=mask)
            for step,key in ((depth,"light"),(-depth,"shadow")):
                shifted = Image.new("L", out.size)
                shifted.paste(mask, (0,step))
                out.paste(tuple(colors[key]), mask=ImageChops.subtract(mask, shifted))
        out.save(work/(layer+".png"))


def validate(cfg, work):
    for part in ("body","cell","weapon"):
        im = Image.open(work/(part+".png")).convert("RGBA")
        if im.size != tuple(cfg["weapon" if part=="weapon" else "body"]):
            raise ValueError(f"{part} canvas changed")
        allowed = {"ffffff","dcc6c6"} if part=="cell" else set(cfg["palette"].values())
        used = set()
        for r,g,b,a in im.get_flattened_data() if hasattr(im,"get_flattened_data") else im.getdata():
            if a not in (0,255):
                raise ValueError(f"{part} contains translucent pixels")
            if a:
                used.add(bytes((r,g,b)).hex())
        if not used or used-allowed:
            raise ValueError(f"{part} empty or outside palette {used-allowed}")
        x,y,r,b = im.getbbox()
        if min(x,y,im.width-r,im.height-b)<4:
            raise ValueError(f"{part} needs four pixels of clearance")
        print(part, im.size, len(used), "colors", "symmetric" if im==ImageOps.mirror(im) else "asymmetric")


def review(cfg, work):
    args = [p for key in ("body","weapon") for p in
            (work/(key+".png"),work/(key+"-outline.png"))]
    subprocess.run(["java","-cp",GAME/"jre/desktop.jar",HERE/"Outline.java", *args],
                   env=ENV, check=True)
    body,cell,gun = [Image.open(work/(k+".png")).convert("RGBA")
                     for k in ("body-outline","cell","weapon-outline")]
    dx,dy = cfg["mount"]
    side = max(*body.size, 2*max(abs(dx),abs(dy))+sum(gun.size))+20
    sheet = Image.new("RGBA",(3*side,2*side+60),"#1c1d27")
    for row,team in enumerate(((255,211,127),(248,78,84))):
        tint = ImageChops.multiply(cell, Image.new("RGBA",cell.size,team))
        for col,angle in enumerate((0,27,90)):
            frame = Image.new("RGBA",(side,side))
            c = side//2
            frame.alpha_composite(Image.alpha_composite(body,tint),(c-body.width//2,c-body.height//2))
            for sign in (-1,1):
                turret = (gun if sign==1 else ImageOps.mirror(gun)).rotate(-sign*angle,expand=True)
                frame.alpha_composite(turret,(c+sign*dx-turret.width//2,c-dy-turret.height//2))
            if row:
                sheet.paste("#858794",(col*side,side,(col+1)*side,2*side))
            sheet.alpha_composite(frame,(col*side,row*side))
            if not row and not col:
                frame.save(work/"full.png")
                sheet.alpha_composite(frame.resize((48,48),Image.Resampling.LANCZOS),(8,2*side+6))
                sheet.alpha_composite(frame.crop((c-16,c-25,c+16,c-11)).resize((128,56),0),(80,2*side+2))
    sheet.save(work/"preview.png")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode",choices=("init","export"))
    parser.add_argument("path",type=Path,help="JSON template for init, project directory for export")
    parser.add_argument("--stage", type=Path, help="also stage raw sprites in a package directory")
    a = parser.parse_args()
    init = a.mode=="init"
    cfg = json.loads((a.path if init else a.path/"unit.json").read_text())
    name = cfg["name"]
    if not re.fullmatch("[a-z][a-z0-9-]*",name):
        raise ValueError(name)
    source = ROOT/"art"/name if init else a.path.resolve()
    if init and source.exists():
        raise SystemExit(f"{source} already exists. Use export or change the name.")
    with TemporaryDirectory() as tmp:
        work = Path(tmp)
        if init:
            paint(cfg,work)
            run_ase("init",work,work)
        run_ase("export",work,work if init else source)
        validate(cfg,work)
        review(cfg,work)
        if init:
            source.mkdir(parents=True)
            shutil.copyfile(a.path,source/"unit.json")
            for f in ("body.aseprite","weapon.aseprite","palette.gpl"):
                shutil.copyfile(work/f,source/f)
        dest = ROOT/"build/unit_art"/name
        dest.mkdir(parents=True,exist_ok=True)
        assets = {"body":name+".png", "cell":name+"-cell.png", "weapon":name+"-weapon.png"}
        if a.stage:
            for filename in assets.values():
                if any(a.stage.rglob(filename)):
                    raise SystemExit(f"Sprite already exists in package: {filename}")
            a.stage.mkdir(parents=True,exist_ok=True)
        for layer,filename in assets.items():
            shutil.copyfile(work/(layer+".png"),dest/filename)
            if a.stage:
                shutil.copyfile(work/(layer+".png"),a.stage/filename)
        for f in ("preview.png","full.png"):
            shutil.copyfile(work/f,dest/f)
        x,y = cfg["mount"]
        print(source, dest/"preview.png", sep="\n")
        print(f"Weapon x={x/4}, y={y/4}, shootY={cfg['shootY']/4}, mirror=true")


if __name__=="__main__":
    main()
