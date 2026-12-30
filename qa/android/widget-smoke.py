"""Opt-in UI smoke on a fresh, disposable Android emulator with synthetic widgets only."""
import json
import os
import re
import subprocess as sp
import sys
import time
from pathlib import Path
import xml.etree.ElementTree as ET

PKG = "com.vanilletee.kanso"
PROVIDER = "AA Kanso QA widget"
OUT = Path(os.environ.get("RUNNER_TEMP", ".")) / "kanso-ui-evidence"


def add_test_provider():
    # The provider lives in the instrumentation APK, not in the launcher APK.
    root = Path("app/src/androidTest")
    files = {
        "AndroidManifest.xml": '''<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:label="AA Kanso QA">
<receiver android:name="com.vanilletee.kanso.fixture.Widget" android:label="AA Kanso QA widget" android:exported="false">
<intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE"/></intent-filter>
<meta-data android:name="android.appwidget.provider" android:resource="@xml/qa_widget"/>
</receiver></application></manifest>''',
        "res/xml/qa_widget.xml": '''<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android" android:minWidth="116dp" android:minHeight="116dp" android:initialLayout="@layout/qa_widget" android:updatePeriodMillis="0" android:widgetCategory="home_screen" android:resizeMode="horizontal|vertical"/>''',
        "res/layout/qa_widget.xml": '''<TextView xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="match_parent" android:layout_height="match_parent" android:background="#227755" android:textColor="#ffffff" android:text="QA tile"/>''',
        "java/com/vanilletee/kanso/fixture/Widget.java": '''package com.vanilletee.kanso.fixture;
public final class Widget extends android.appwidget.AppWidgetProvider {}''',
    }
    for name, value in files.items():
        dest = root / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        with dest.open("x") as f:
            f.write(value)


def adb(*args, raw=False):
    data = sp.check_output(["adb", "-s", "emulator-5554", *map(str, args)], timeout=25)
    return data if raw else data.decode("utf-8", errors="replace").strip()


def shell(*args):
    return adb("shell", *args)


def nodes():
    # Android can report success before its first accessibility hierarchy is ready.
    # Unique paths prevent a failed dump from being mistaken for a prior screen.
    problem = None
    for _ in range(3):
        path = f"/sdcard/kanso-qa-{time.monotonic_ns()}.xml"
        try:
            shell("uiautomator", "dump", path)
            data = adb("exec-out", "cat", path, raw=True)
            tree = ET.fromstring(data)
            items = list(tree.iter("node"))
            if tree.tag != "hierarchy" or not items:
                raise ValueError("No accessible window")
            (OUT / "last.xml").write_bytes(data)
            return items
        except (ET.ParseError, ValueError, sp.SubprocessError) as error:
            problem = error
            time.sleep(.6)
    raise RuntimeError("No valid Android UI hierarchy after three fresh dumps") from problem


def locate(items, label):
    return [n for n in items if n.get("text") == label or n.get("content-desc") == label]


def center(n):
    x, y, x1, y1 = map(int, re.findall(r"\d+", n.get("bounds")))
    return (x+x1)//2, (y+y1)//2


def await_nodes(label, count=1):
    for _ in range(5):
        ns = locate(nodes(), label)
        if len(ns) >= count:
            return ns
    raise AssertionError(f"UI element missing: {label}")


def tap(label, index=0):
    shell("input", "tap", *center(await_nodes(label, index+1)[index]))
    time.sleep(.5)


def capture(name):
    (OUT / (name+".png")).write_bytes(adb("exec-out", "screencap", "-p", raw=True))
    nodes()
    (OUT / (name+".xml")).write_bytes((OUT/"last.xml").read_bytes())


def layout():
    raw = adb("exec-out", "run-as", PKG, "cat", "files/datastore/widget_data.preferences_pb", raw=True)
    start = raw.index(b"[{")
    widgets, _ = json.JSONDecoder().raw_decode(raw[start:].decode("utf-8", errors="ignore"))
    return widgets


def separate(a, b):
    return (a["gridX"]+a["spanX"] <= b["gridX"] or b["gridX"]+b["spanX"] <= a["gridX"]
            or a["gridY"]+a["spanY"] <= b["gridY"] or b["gridY"]+b["spanY"] <= a["gridY"])


def run():
    assert shell("getprop","ro.kernel.qemu") == "1" or shell("getprop","ro.boot.qemu") == "1"
    assert os.environ.get("GITHUB_ACTIONS") == "true", "Use an isolated Actions emulator"
    OUT.mkdir(exist_ok=True)
    # This is a new emulator, never a personal HOME/profile.
    shell("wm", "size", "720x1280")
    shell("wm", "density", "240")
    shell("appwidget", "grantbind", "--package", PKG)
    assert "Success" in shell("cmd", "package", "set-home-activity", PKG+"/.MainActivity")
    shell("input", "keyevent", "KEYCODE_HOME")
    time.sleep(2)
    ui = nodes()
    if locate(ui, "Skip for Now"):
        tap("Skip for Now")
    ui = nodes()
    assert any(n.get("package")==PKG for n in ui) and not locate(ui, "Skip for Now"), "Kanso HOME is not visible after onboarding"
    capture("home")
    print("PASS: actual Android HOME launched Kanso", flush=True)
    shell("input", "swipe", 85, 595, 650, 595, 450)
    for count in (1, 2):
        tap("Add widget")
        tap(PROVIDER)
        ui = nodes()
        for label in ("CREATE","Create","ALLOW","Allow"):
            if locate(ui,label):
                tap(label)
                break
        await_nodes("QA tile",count)
    tap("Edit widgets")
    before = layout()
    assert len(before)==2 and separate(*before), before
    grips = sorted((center(n) for n in await_nodes("Drag to move",2)))
    assert len(grips)==2 and grips[0][1]==grips[1][1] and before[0]["gridX"] < before[1]["gridX"], (grips,before)
    cell = (grips[1][0]-grips[0][0])/(before[1]["gridX"]-before[0]["gridX"])
    capture("before")
    x,y=grips[0]
    # An offset that is not a full cell must snap to one logical row.
    shell("input","swipe",x,y,x,round(y+1.23*cell),550)
    time.sleep(1)
    moved=layout()
    assert moved[0]==dict(before[0],gridY=before[0]["gridY"]+1) and moved[1]==before[1], (before,moved)
    next_grips = sorted(center(n) for n in await_nodes("Drag to move",2))
    nx,ny=next_grips[0]
    assert abs((ny-y)-cell) < 5 and abs(nx-x) < 4, (grips,next_grips,cell)
    capture("snapped")
    print("PASS: visible drag snapped to one cell", flush=True)
    tx,ty=next_grips[1]
    shell("input","swipe",nx,ny,tx,ty,550)
    time.sleep(1)
    assert layout()==moved, "occupied target must retain previous coordinates"
    print("PASS: overlap rejected", flush=True)
    # Target the leftmost widget, not whichever accessibility node is first.
    def tile_widths():
        rects = [list(map(int, re.findall(r"\d+", n.get("bounds"))))
                 for n in await_nodes(PROVIDER, 2)]
        return [r[2] - r[0] for r in sorted(rects)]

    old_widths = tile_widths()
    left_resize = min(center(n) for n in await_nodes("Resize widget", 2))
    shell("input", "tap", *left_resize)
    await_nodes("Resize Widget")
    ui = nodes()
    assert locate(ui, "2 columns"), "Fixture must start two columns wide"
    sliders = sorted((n for n in ui if n.get("class") == "android.widget.SeekBar"),
                     key=lambda n: center(n)[1])
    assert len(sliders) == 2, "Width and height controls must both be exposed"
    sx, sy, ex, ey = map(int, re.findall(r"\d+", sliders[0].get("bounds")))
    y = (sy + ey) // 2
    # Compare the previous boundary tap with a drag inside the visible track.
    # Accessibility bounds can include padding; do not assume tapping their edge moved the thumb.
    shell("input", "tap", sx + 2, y)
    time.sleep(.5)
    after_edge = nodes()
    if not locate(after_edge, "1 columns"):
        assert locate(after_edge, "2 columns"), "Unexpected width after edge tap"
        print("OBSERVED: old edge tap left width at two columns", flush=True)
        capture("resize-edge")
        shell("input", "swipe", sx + (ex - sx) // 3, y,
              sx + (ex - sx) // 12, y, 500)
    await_nodes("1 columns")
    capture("resize-selected")
    tap("Done")
    expected = [dict(moved[0], spanX=1), moved[1]]
    for _ in range(10):
        resized = layout()
        if resized == expected:
            break
        time.sleep(.25)
    assert resized == expected and separate(*resized), (expected, resized)
    widths = tile_widths()
    assert abs(old_widths[0] - widths[0] - cell) < 5 and widths[1] == old_widths[1], (old_widths, widths, cell)
    capture("resized")
    shell("am", "force-stop", PKG)
    shell("am", "start", "-W", "-n", PKG + "/.MainActivity",
          "-a", "android.intent.action.MAIN", "-c", "android.intent.category.HOME")
    time.sleep(2)
    if not locate(nodes(), "QA tile"):
        shell("input", "swipe", 85, 595, 650, 595, 450)
    await_nodes("QA tile", 2)
    assert layout() == resized and tile_widths() == widths
    capture("relaunched")
    print("PASS: visible resize and persisted placement after HOME relaunch", flush=True)
    print(json.dumps({"before":before,"moved":moved,"resized":resized}))


if __name__=="__main__":
    if sys.argv[1:] == ["--prepare-test-apk"]:
        add_test_provider()
    elif sys.argv[1:]==["--run"]:
        try:
            run()
        except Exception:
            if OUT.exists():
                try: capture("failure")
                except Exception: pass
            raise
    else:
        sys.exit("Specify --prepare-test-apk or --run")
