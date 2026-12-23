"""Publish a staged JAR, bumping the patch version only for changed content."""
import re
import sys
from pathlib import Path
from zipfile import ZipFile

version = re.compile(rb'(?m)^version:\s*"(\d+\.\d+\.\d+)"')


def same_content(previous, stage):
    files = {p.relative_to(stage).as_posix() for p in stage.rglob("*") if p.is_file()}
    entries = {e.filename for e in previous.infolist() if not e.is_dir()}
    entries.discard("META-INF/MANIFEST.MF")
    return files == entries and all(previous.read(name) == (stage / name).read_bytes() for name in files)


def publish(stage, out, source):
    import subprocess
    import tempfile

    meta = stage / "mod.hjson"
    data = meta.read_bytes()
    updated = data
    if out.exists():
        with ZipFile(out) as previous:
            old = version.search(previous.read("mod.hjson"))
            current = version.search(data)
            if old and current and old[1] == current[1]:
                if same_content(previous, stage):
                    print("Unchanged package, keeping", current[1].decode())
                    return
                prefix, patch = current[1].rsplit(b".", 1)
                new = prefix + b"." + str(int(patch) + 1).encode()
                updated = data[:current.start(1)] + new + data[current.end(1):]
                meta.write_bytes(updated)
                print("New package version", new.decode())

    with tempfile.TemporaryDirectory(dir=out.parent) as tmp:
        jar = Path(tmp) / out.name
        subprocess.run(["jar", "cf", str(jar.resolve()), "."], cwd=stage, check=True)
        if updated != data:
            source.write_bytes(updated)
        jar.replace(out)


if __name__ == "__main__":
    publish(*map(Path, sys.argv[1:]))
