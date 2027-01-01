"""Overlay patched boardsync classes/resources + FlatLaf into the readboard shaded JAR.

The readboard tool ships as one existing shaded JAR (BoofCV/OpenCV/JSON dependencies included).
Recompiling the whole dependency tree is unnecessary: only the UI classes (ToolFrame,
SettingsFrame, BoardSyncTool, UiTheme), the board-sync l10n resources and FlatLaf classes need to
be replaced/added. Everything else in the base JAR stays byte-for-byte intact.

Usage:
  python overlay_readboard_jar.py \
      --base-jar  <existing readboard-1.6.2-shaded.jar> \
      --classes-dir  <ECJ output dir containing boardsync/*.class> \
      --resources-dir <tools/readboard_java_src/resources containing l10n/*.properties> \
      --flatlaf-jar  <vendor/flatlaf-3.8.1.jar> \
      --output-jar <new readboard-1.6.2-shaded.jar>

Passing a pristine 1.6.2 jar as --base-jar reproduces the patched jar from scratch; the default
build uses the current asset jar as base and replaces the previous overlay (idempotent).
"""

from __future__ import annotations

import argparse
import re
import sys
import zipfile
from pathlib import Path

# Top-level classes compiled from tools/readboard_java_src/boardsync. Older inner classes
# (ToolFrame$14$1 etc.) from the decompiled UI must be removed so no stale anon classes remain.
RECOMPILED_TOP_LEVEL = (
    "ToolFrame",
    "SettingsFrame",
    "BoardSyncTool",
    "ScreenShotDialog",
    "UiTheme",
)
RECOMPILED_RE = re.compile(
    r"^boardsync/(?:" + "|".join(RECOMPILED_TOP_LEVEL) + r")(?:\$.*)?\.class$"
)


def collect_new_entries(classes_dir: Path, resources_dir: Path, flatlaf_jar: Path) -> dict[str, bytes]:
    entries: dict[str, bytes] = {}

    if not (classes_dir / "boardsync").is_dir():
        raise SystemExit(f"missing compiled classes under {classes_dir / 'boardsync'}")
    for path in sorted((classes_dir / "boardsync").glob("*.class")):
        entries["boardsync/" + path.name] = path.read_bytes()

    for path in sorted(resources_dir.rglob("*")):
        if path.is_file():
            entries[path.relative_to(resources_dir).as_posix()] = path.read_bytes()

    # Bundle FlatLaf (base classes + properties + native libs, but not the multi-release /
    # module-info entries). The readboard jar is launched directly with `java -jar`, so it must
    # carry its own FlatLaf; the main app's FlatLaf cannot be assumed on the classpath.
    with zipfile.ZipFile(flatlaf_jar) as flat:
        for info in flat.infolist():
            name = info.filename
            if info.is_dir() or not name.startswith("com/formdev/"):
                continue
            entries[name] = flat.read(name)
    return entries


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-jar", required=True)
    parser.add_argument("--classes-dir", required=True)
    parser.add_argument("--resources-dir", required=True)
    parser.add_argument("--flatlaf-jar", required=True)
    parser.add_argument("--output-jar", required=True)
    args = parser.parse_args()

    base = Path(args.base_jar)
    out = Path(args.output_jar)
    if not base.is_file():
        raise SystemExit(f"missing base jar: {base}")
    new_entries = collect_new_entries(
        Path(args.classes_dir), Path(args.resources_dir), Path(args.flatlaf_jar)
    )

    # Sanity check the UI sources/resources that must be present in the overlay.
    needed = [
        "boardsync/BoardSyncTool.class",
        "boardsync/ToolFrame.class",
        "boardsync/SettingsFrame.class",
        "boardsync/ScreenShotDialog.class",
        "boardsync/UiTheme.class",
        "l10n/DisplayStrings.properties",
        "l10n/DisplayStrings_zh_CN.properties",
        "com/formdev/flatlaf/FlatDarkLaf.class",
    ]
    missing = [name for name in needed if name not in new_entries]
    if missing:
        raise SystemExit("overlay is missing required entries: " + ", ".join(missing))

    out.parent.mkdir(parents=True, exist_ok=True)
    tmp = out.with_suffix(out.suffix + ".tmp")
    removed = 0
    kept = 0
    with zipfile.ZipFile(base) as zin, zipfile.ZipFile(
        tmp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6
    ) as zout:
        written: set[str] = set()
        for info in zin.infolist():
            name = info.filename
            if name in new_entries or RECOMPILED_RE.match(name):
                removed += 1
                continue
            if name in written:
                continue
            zout.writestr(info, zin.read(name))
            written.add(name)
            kept += 1
        for name in sorted(new_entries):
            if name in written:
                continue
            zout.writestr(name, new_entries[name])
            written.add(name)
            kept += 1

    with zipfile.ZipFile(tmp) as check:
        bad = check.testzip()
        if bad is not None:
            raise SystemExit(f"zip integrity failure at {bad}")
        names = set(check.namelist())
        for required in needed:
            if required not in names:
                raise SystemExit(f"output jar missing {required}")

    if out.exists():
        out.unlink()
    tmp.replace(out)
    print(
        "readboard jar: %s (%s bytes, %s entries; %s new/overwritten, %s old entries replaced)"
        % (out, f"{out.stat().st_size:,}", len(written), len(new_entries), removed)
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
