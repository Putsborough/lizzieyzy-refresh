"""Merge refreshed classes/resources and FlatLaf into the original fat JAR.

Inputs (all local to this repository):
  build/classes                     compiled by ECJ from src/main/java
  src/main/resources                refreshed resources (titles, etc.)
  vendor/lizzie-yzy2.5.3-shaded.jar original LizzieYzy dependencies and JCEF assets
  vendor/flatlaf-3.8.1.jar          the only added runtime dependency

Output:
  dist/lizzieyzy-refresh.jar
"""

from __future__ import annotations

import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
BASE_JAR = ROOT / "vendor" / "lizzie-yzy2.5.3-shaded.jar"
FLATLAF_JAR = ROOT / "vendor" / "flatlaf-3.8.1.jar"
CLASSES = ROOT / "build" / "classes"
RESOURCES = ROOT / "src" / "main" / "resources"
OUT = ROOT / "dist" / "lizzieyzy-refresh.jar"

MANIFEST = (
    "Manifest-Version: 1.0\r\n"
    "Main-Class: featurecat.lizzie.Lizzie\r\n"
    "Implementation-Title: LizzieYzy Refresh\r\n"
    "Implementation-Version: refresh-1.0\r\n"
    "Created-By: LizzieYzy Refresh build\r\n"
    "\r\n"
).encode("utf-8")


def add_jar_entries(entries: dict[str, bytes], jar_path: Path) -> None:
    with zipfile.ZipFile(jar_path) as archive:
        for info in archive.infolist():
            if info.is_dir() or info.filename == "META-INF/MANIFEST.MF":
                continue
            entries[info.filename] = archive.read(info.filename)


def add_directory(entries: dict[str, bytes], directory: Path) -> None:
    for path in directory.rglob("*"):
        if path.is_file():
            entries[path.relative_to(directory).as_posix()] = path.read_bytes()


def main() -> None:
    if not BASE_JAR.is_file():
        raise SystemExit(f"missing {BASE_JAR}")
    if not FLATLAF_JAR.is_file():
        raise SystemExit(f"missing {FLATLAF_JAR}")
    if not (CLASSES / "featurecat" / "lizzie" / "ui" / "refresh" / "RefreshTheme.class").is_file():
        raise SystemExit("build/classes is missing RefreshTheme.class; compile first")

    entries: dict[str, bytes] = {}
    add_jar_entries(entries, BASE_JAR)
    add_jar_entries(entries, FLATLAF_JAR)
    # Do not leak the third-party module-info descriptor into the merged classpath.
    entries.pop("module-info.class", None)
    entries.pop("META-INF/versions/9/module-info.class", None)
    add_directory(entries, CLASSES)
    add_directory(entries, RESOURCES)
    entries["META-INF/MANIFEST.MF"] = MANIFEST

    OUT.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(OUT, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
        for name in sorted(entries):
            archive.writestr(name, entries[name])
    print(f"{OUT} ({OUT.stat().st_size:,} bytes, {len(entries)} entries)")


if __name__ == "__main__":
    main()
