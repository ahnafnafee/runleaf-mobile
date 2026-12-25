#!/usr/bin/env python3
"""Frontier-advisor rung-0 probe for Runleaf Mobile Android launcher icons.

Methodology (frontier_advisor.consult()): a result only counts as expected
if rung 0 passes. There is exactly one rung here -- the literal icon
artifacts in the Android source tree, checked verbatim. No reframe, no
weaker oracle. A PASS at rung 0 is PASS; anything else is FAIL.

Probes (all must pass at rung 0):
  1. Source mark .github/assets/mark.png exists and is 512x512 RGBA.
  2. Every density (mdpi 48, hdpi 72, xhdpi 96, xxhdpi 144, xxxhdpi 192)
     has both ic_launcher.png and ic_launcher_round.png with exact sizes.
  3. Adaptive foreground (drawable-xxxhdpi/ic_launcher_foreground.png) is
     432x432 RGBA and does not conflict with an upstream vector XML.
  4. Adaptive monochrome (432x432), splash icon (432x432), and Play Store
     icon (512x512) exist with exact dimensions.
  5. Adaptive XMLs, values/ic_launcher_background.xml (#101713),
     drawable/ic_launcher_background.xml, and AndroidManifest.xml are valid
     and wired to Runleaf icons.
  6. Hash check: every mipmap launcher icon and the Play Store icon differs
     by SHA-256 from the upstream OpenCode icons.

Usage: python mobile/runleaf-mobile/tests/icon_probe.py
Exit 0 = RUNG-0 PASS, 1 = RUNG-0 FAIL.
"""
from __future__ import annotations

import hashlib
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
MOBILE_ROOT = HERE.parent
REPO_ROOT = MOBILE_ROOT.parent.parent
MARK_PATH = REPO_ROOT / ".github" / "assets" / "mark.png"
MAIN_DIR = MOBILE_ROOT / "android" / "app" / "src" / "main"
RES_DIR = MAIN_DIR / "res"

DENSITY_SPECS: dict[str, int] = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}

# Recorded SHA-256 digests of the replaced upstream OpenCode icons.
UPSTREAM_OPENCODE_HASHES: dict[str, str] = {
    "ic_launcher-playstore.png": "e63f6b27f0c3fb3bc5e0883f338d55355481890eccc16f08c02aabb2d7c13760",
    "res/mipmap-mdpi/ic_launcher.png": "dddf94b97c5dc0d5a879020177c442181acce6798eaac0bdafec1e5d792adafc",
    "res/mipmap-mdpi/ic_launcher_round.png": "dddf94b97c5dc0d5a879020177c442181acce6798eaac0bdafec1e5d792adafc",
    "res/mipmap-hdpi/ic_launcher.png": "7c12f809c26f732306a08ff1fb12943b78686dcc7adc926801309a0f22307b04",
    "res/mipmap-hdpi/ic_launcher_round.png": "7c12f809c26f732306a08ff1fb12943b78686dcc7adc926801309a0f22307b04",
    "res/mipmap-xhdpi/ic_launcher.png": "eb48ed151dfba636e1a45837ff0fbe509c7a1b698c4891a3e28823f36d562158",
    "res/mipmap-xhdpi/ic_launcher_round.png": "eb48ed151dfba636e1a45837ff0fbe509c7a1b698c4891a3e28823f36d562158",
    "res/mipmap-xxhdpi/ic_launcher.png": "e87206fddeb4cbea92902296fdfe97f488fb21163588ef9d08388aff54e1c782",
    "res/mipmap-xxhdpi/ic_launcher_round.png": "e87206fddeb4cbea92902296fdfe97f488fb21163588ef9d08388aff54e1c782",
    "res/mipmap-xxxhdpi/ic_launcher.png": "b58d2c6f77605af8160fc16bf73552d2effb9cae3f057a4354e1dda82825578b",
    "res/mipmap-xxxhdpi/ic_launcher_round.png": "b58d2c6f77605af8160fc16bf73552d2effb9cae3f057a4354e1dda82825578b",
}

EXPECTED_BG_HEX = "#101713"
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"


@dataclass
class ProbeResult:
    name: str
    ok: bool
    detail: str = ""

    def line(self) -> str:
        return f"[{'PASS' if self.ok else 'FAIL'}] rung-0 {self.name}: {self.detail}"


def sha256_file(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def probe_source_mark() -> ProbeResult:
    if not MARK_PATH.is_file():
        return ProbeResult("source-mark", False, f"missing: {MARK_PATH}")
    with Image.open(MARK_PATH) as im:
        ok = im.size == (512, 512) and im.mode == "RGBA"
        return ProbeResult("source-mark", ok, f"{MARK_PATH.name} {im.size} {im.mode}")


def probe_density_mipmaps() -> list[ProbeResult]:
    results: list[ProbeResult] = []
    for density, expected_px in DENSITY_SPECS.items():
        for filename in ("ic_launcher.png", "ic_launcher_round.png"):
            path = RES_DIR / f"mipmap-{density}" / filename
            probe_name = f"mipmap-{density}/{filename}"
            if not path.is_file():
                results.append(ProbeResult(probe_name, False, f"missing: {path}"))
                continue
            with Image.open(path) as im:
                size_ok = im.size == (expected_px, expected_px)
                results.append(
                    ProbeResult(
                        probe_name,
                        size_ok,
                        f"size={im.size} want=({expected_px}, {expected_px}) mode={im.mode}",
                    )
                )
    return results


def probe_adaptive_foreground() -> ProbeResult:
    fg = RES_DIR / "drawable-xxxhdpi" / "ic_launcher_foreground.png"
    obsolete_xml = RES_DIR / "drawable" / "ic_launcher_foreground.xml"
    if not fg.is_file():
        return ProbeResult("adaptive-foreground", False, f"missing: {fg}")
    if obsolete_xml.exists():
        return ProbeResult("adaptive-foreground", False, f"duplicate resource conflict: {obsolete_xml}")
    with Image.open(fg) as im:
        ok = im.size == (432, 432) and im.mode == "RGBA"
        return ProbeResult("adaptive-foreground", ok, f"{fg.name} size={im.size} want=(432, 432) mode={im.mode}")


def probe_monochrome_splash_play() -> list[ProbeResult]:
    checks = [
        ("adaptive-monochrome", RES_DIR / "drawable-xxxhdpi" / "ic_launcher_monochrome.png", (432, 432),
         RES_DIR / "drawable" / "ic_launcher_monochrome.xml"),
        ("splash-icon", RES_DIR / "drawable-xxxhdpi" / "ic_splash.png", (432, 432),
         RES_DIR / "drawable" / "ic_splash.xml"),
        ("playstore-icon", MAIN_DIR / "ic_launcher-playstore.png", (512, 512), None),
    ]
    results: list[ProbeResult] = []
    for name, path, want_size, obsolete in checks:
        if not path.is_file():
            results.append(ProbeResult(name, False, f"missing: {path}"))
            continue
        if obsolete is not None and obsolete.exists():
            results.append(ProbeResult(name, False, f"duplicate resource conflict: {obsolete}"))
            continue
        with Image.open(path) as im:
            ok = im.size == want_size
            results.append(ProbeResult(name, ok, f"{path.name} size={im.size} want={want_size} mode={im.mode}"))
    return results


def probe_xml_and_manifest() -> list[ProbeResult]:
    results: list[ProbeResult] = []

    bg_values = RES_DIR / "values" / "ic_launcher_background.xml"
    if not bg_values.is_file():
        results.append(ProbeResult("values-bg-color", False, f"missing: {bg_values}"))
    else:
        tree = ET.parse(bg_values)
        color_el = tree.find("./color[@name='ic_launcher_background']")
        val = (color_el.text or "").strip().upper() if color_el is not None else ""
        results.append(ProbeResult("values-bg-color", val == EXPECTED_BG_HEX, f"color={val} want={EXPECTED_BG_HEX}"))

    bg_drawable = RES_DIR / "drawable" / "ic_launcher_background.xml"
    if not bg_drawable.is_file():
        results.append(ProbeResult("drawable-bg-xml", False, f"missing: {bg_drawable}"))
    else:
        txt = bg_drawable.read_text(encoding="utf-8")
        ok = EXPECTED_BG_HEX in txt.upper() and "#3DDC84" not in txt.upper()
        results.append(ProbeResult("drawable-bg-xml", ok, f"contains {EXPECTED_BG_HEX}, no #3DDC84 placeholder"))

    for xml_name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        p = RES_DIR / "mipmap-anydpi-v26" / xml_name
        if not p.is_file():
            results.append(ProbeResult(f"adaptive-xml/{xml_name}", False, f"missing: {p}"))
            continue
        root = ET.parse(p).getroot()
        bg = root.find("background")
        fg = root.find("foreground")
        mono = root.find("monochrome")
        ok = (
            root.tag == "adaptive-icon"
            and bg is not None and bg.attrib.get(f"{ANDROID_NS}drawable") == "@color/ic_launcher_background"
            and fg is not None and fg.attrib.get(f"{ANDROID_NS}drawable") == "@drawable/ic_launcher_foreground"
            and mono is not None and mono.attrib.get(f"{ANDROID_NS}drawable") == "@drawable/ic_launcher_monochrome"
        )
        results.append(ProbeResult(f"adaptive-xml/{xml_name}", ok, "background+foreground+monochrome wired"))

    manifest = MAIN_DIR / "AndroidManifest.xml"
    if not manifest.is_file():
        results.append(ProbeResult("manifest-icons", False, f"missing: {manifest}"))
    else:
        root = ET.parse(manifest).getroot()
        app = root.find("application")
        icon = app.attrib.get(f"{ANDROID_NS}icon") if app is not None else None
        round_icon = app.attrib.get(f"{ANDROID_NS}roundIcon") if app is not None else None
        ok = icon == "@mipmap/ic_launcher" and round_icon == "@mipmap/ic_launcher_round"
        results.append(ProbeResult("manifest-icons", ok, f"icon={icon} roundIcon={round_icon}"))

    return results


def probe_differs_from_upstream() -> list[ProbeResult]:
    results: list[ProbeResult] = []
    for rel, upstream_hash in UPSTREAM_OPENCODE_HASHES.items():
        path = MAIN_DIR / rel
        if not path.is_file():
            results.append(ProbeResult(f"hash-diff/{rel}", False, f"missing: {path}"))
            continue
        actual_hash = sha256_file(path)
        ok = actual_hash != upstream_hash
        results.append(
            ProbeResult(
                f"hash-diff/{rel}",
                ok,
                f"sha256={actual_hash[:12]} != upstream={upstream_hash[:12]}",
            )
        )
    return results


def main() -> int:
    results: list[ProbeResult] = [
        probe_source_mark(),
        *probe_density_mipmaps(),
        probe_adaptive_foreground(),
        *probe_monochrome_splash_play(),
        *probe_xml_and_manifest(),
        *probe_differs_from_upstream(),
    ]
    for r in results:
        print(r.line())
    passed = all(r.ok for r in results)
    print(f"\nRUNG-0 {'PASS' if passed else 'FAIL'} ({sum(r.ok for r in results)}/{len(results)} probes)")
    return 0 if passed else 1


if __name__ == "__main__":
    raise SystemExit(main())
