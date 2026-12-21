#!/usr/bin/env python3
"""Copies the Compose app's Material Symbols into the iOS asset catalog, as template SVGs.

Usage: python3 iosApp/scripts/icons.py
Reads shared/src/commonMain/composeResources/drawable/ic_*.xml (Android vector drawables) and
writes iosApp/iosApp/Assets.xcassets/Icons/<name>.imageset, named as in Compose without "ic_".
Rerun it after adding or changing an icon there.
"""
import json
import pathlib
import shutil
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]
SOURCE = ROOT / "shared/src/commonMain/composeResources/drawable"
TARGET = ROOT / "iosApp/iosApp/Assets.xcassets/Icons"
ANDROID = "{http://schemas.android.com/apk/res/android}"

shutil.rmtree(TARGET, ignore_errors=True)
TARGET.mkdir(parents=True)
(TARGET / "Contents.json").write_text(json.dumps({"info": {"author": "xcode", "version": 1}, "properties": {"provides-namespace": False}}, indent=2) + "\n")

for xml in sorted(SOURCE.glob("ic_*.xml")):
    root = ET.parse(xml).getroot()
    width, height = root.get(ANDROID + "viewportWidth"), root.get(ANDROID + "viewportHeight")
    paths = "".join(f'<path d="{p.get(ANDROID + "pathData")}"/>' for p in root.iter("path"))
    name = xml.stem.removeprefix("ic_")
    imageset = TARGET / f"{name}.imageset"
    imageset.mkdir()
    (imageset / f"{name}.svg").write_text(
        f'<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 {width} {height}">{paths}</svg>\n'
    )
    (imageset / "Contents.json").write_text(json.dumps({
        "images": [{"filename": f"{name}.svg", "idiom": "universal"}],
        "info": {"author": "xcode", "version": 1},
        "properties": {"preserves-vector-representation": True, "template-rendering-intent": "template"},
    }, indent=2) + "\n")
    print(name)
