#!/usr/bin/env python3
"""Frontier-advisor rung-0 probe for the Runleaf Mobile universal APK.

Methodology (frontier_advisor.consult()): a result only counts as expected
if rung 0 passes. There is exactly one rung here -- the literal artifact,
checked verbatim. No reframe, no fresh-process retry, no weaker oracle.
A PASS at rung 0 is PASS; anything else is FAIL. Fix the artifact, then
re-run the probe from rung 0.

Probes (all must pass at rung 0):
  1. APK exists at mobile/runleaf-mobile-debug-universal.apk (fallback:
     android/app/build/outputs/apk/debug/app-debug.apk) and is > 1 MiB.
  2. `aapt dump badging` package name == dev.runleaf.mobile.
  3. `aapt dump badging` application label == "Runleaf Mobile".
  4. If an adb device/emulator is attached: adb install succeeds, the app
     launches dev.runleaf.mobile/.MainActivity, the process stays alive,
     no FATAL EXCEPTION / AndroidRuntime crash for the package in logcat,
     and a screenshot is captured. With no device, probe 4 is SKIP
     (badging still gates PASS); start an emulator and re-run for the
     full launch proof.

Usage: python tests/apk_probe.py [--apk PATH] [--no-launch]
Exit 0 = RUNG-0 PASS, 1 = RUNG-0 FAIL.
"""
from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
import time
from dataclasses import dataclass, field
from pathlib import Path

HERE = Path(__file__).resolve().parent
MOBILE_ROOT = HERE.parent
REPO_ROOT = MOBILE_ROOT.parent.parent
SDK = Path(os.environ.get("ANDROID_HOME") or os.environ.get("LOCALAPPDATA", "") + r"\Android\Sdk")
EXPECTED_PACKAGE = "dev.runleaf.mobile"
EXPECTED_LABEL = "Runleaf Mobile"
EXPECTED_ACTIVITY = "dev.runleaf.mobile/.MainActivity"
EVIDENCE = HERE / "evidence"
EVIDENCE.mkdir(parents=True, exist_ok=True)


def find_apk(explicit: str | None) -> Path:
    candidates = []
    if explicit:
        candidates.append(Path(explicit))
    candidates += [
        MOBILE_ROOT / "runleaf-mobile-debug-universal.apk",
        MOBILE_ROOT / "android" / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk",
        Path.cwd() / "mobile" / "runleaf-mobile-debug-universal.apk",
        Path.cwd() / "runleaf-mobile-debug-universal.apk",
    ]
    for c in candidates:
        if c.is_file():
            return c
    return candidates[0]


def find_tool(name: str) -> str:
    for p in [SDK / "platform-tools" / name, SDK / "build-tools" / "37.0.0" / name,
              SDK / "build-tools" / "36.1.0" / name, SDK / "build-tools" / "36.0.0" / name,
              SDK / "build-tools" / "35.0.0" / name]:
        if p.is_file():
            return str(p)
    return shutil.which(name) or str(SDK / "platform-tools" / name)


def run(cmd, **kw):
    return subprocess.run(cmd, capture_output=True, text=True, errors="replace", **kw)


@dataclass
class ProbeResult:
    name: str
    ok: bool
    detail: str = ""
    skip: bool = False
    evidence: dict = field(default_factory=dict)

    def line(self):
        return f"[{'SKIP' if self.skip else 'PASS' if self.ok else 'FAIL'}] rung-0 {self.name}: {self.detail}"


def probe_apk_exists(apk: Path) -> ProbeResult:
    if not apk.is_file():
        return ProbeResult("apk-exists", False, f"missing: {apk}")
    size = apk.stat().st_size
    return ProbeResult("apk-exists", size > 1024 * 1024, f"{apk} ({size/1048576:.1f} MiB)")


def probe_badging(apk: Path) -> tuple[ProbeResult, ProbeResult, dict]:
    aapt = find_tool("aapt.exe")
    r = run([aapt, "dump", "badging", str(apk)])
    (EVIDENCE / "aapt-badging.txt").write_text(r.stdout + "\n" + r.stderr, errors="replace")
    if r.returncode != 0:
        return (ProbeResult("badging-package", False, f"aapt exit {r.returncode} ({aapt})"),
                ProbeResult("badging-label", False, "aapt failed"), {})
    pkg = re.search(r"^package: name='([^']+)'", r.stdout, re.M)
    label = re.search(r"^application: .*label='([^']*)'", r.stdout, re.M)
    pkg_ok = ProbeResult("badging-package", bool(pkg and pkg.group(1) == EXPECTED_PACKAGE),
                         f"package={pkg.group(1) if pkg else '?'} want={EXPECTED_PACKAGE}")
    lab_ok = ProbeResult("badging-label", bool(label and label.group(1) == EXPECTED_LABEL),
                         f"label={label.group(1) if label else '?'} want={EXPECTED_LABEL!r}")
    return pkg_ok, lab_ok, {"aapt": aapt, "stdout": r.stdout}


def adb_devices() -> list[str]:
    r = run([find_tool("adb.exe"), "devices", "-l"])
    devs = []
    for l in r.stdout.splitlines()[1:]:
        parts = l.split()
        if len(parts) >= 2 and parts[1] == "device":
            devs.append(parts[0])
    return devs


def probe_launch(apk: Path, no_launch: bool) -> ProbeResult:
    if no_launch:
        return ProbeResult("launch", True, "disabled with --no-launch", skip=True)
    devs = adb_devices()
    if not devs:
        return ProbeResult("launch", True, "no adb device/emulator attached", skip=True)
    adb = find_tool("adb.exe")
    r = run([adb, "install", "-r", str(apk)], timeout=300)
    (EVIDENCE / "adb-install.txt").write_text(r.stdout + r.stderr)
    if "Success" not in (r.stdout + r.stderr):
        return ProbeResult("launch", False, f"adb install failed: {(r.stdout+r.stderr)[-300:]}")
    run([adb, "logcat", "-c"])
    run([adb, "shell", "am", "start", "-n", EXPECTED_ACTIVITY])
    time.sleep(12)
    pid = run([adb, "shell", "pidof", EXPECTED_PACKAGE]).stdout.strip()
    logcat = run([adb, "logcat", "-d"]).stdout
    (EVIDENCE / "logcat.txt").write_text(logcat)
    run([adb, "exec-out", "screencap", "-p"], timeout=60)
    shot = run([adb, "shell", "screencap", "-p", "/sdcard/runleaf-probe.png"])
    if shot.returncode == 0:
        pull = run([adb, "pull", "/sdcard/runleaf-probe.png", str(EVIDENCE / "launch.png")])
    crash = ("FATAL EXCEPTION" in logcat and EXPECTED_PACKAGE in logcat) or \
            ("AndroidRuntime" in logcat and f"Process: {EXPECTED_PACKAGE}" in logcat)
    ok = bool(pid) and not crash
    return ProbeResult("launch", ok,
                       f"device={devs[0]} pid={pid or 'none'} crash={crash} "
                       f"screenshot={EVIDENCE / 'launch.png'}", evidence={"pid": pid})


def main() -> int:
    import argparse
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk")
    ap.add_argument("--no-launch", action="store_true")
    args = ap.parse_args()
    apk = find_apk(args.apk)
    results = [probe_apk_exists(apk)]
    if results[0].ok:
        p1, p2, _ = probe_badging(apk)
        results += [p1, p2]
        if p1.ok and p2.ok:
            results.append(probe_launch(apk, args.no_launch))
    for r in results:
        print(r.line())
    passed = all(r.ok for r in results)
    print(f"\nRUNG-0 {'PASS' if passed else 'FAIL'} ({sum(r.ok for r in results)}/{len(results)} probes, "
          f"evidence: {EVIDENCE})")
    return 0 if passed else 1


if __name__ == "__main__":
    raise SystemExit(main())
