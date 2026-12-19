#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""لقطات شاشة حقيقية لتطبيق صلاتك على محاكي أندرويد.

يفتح التطبيق، يتنقل بين الشاشات بالبحث عن نص الأزرار في uiautomator dump،
وينقر مركز العنصر (لا إحداثيات ثابتة إلا لصفوف القوائم)، ثم يلتقط كل شاشة
بـ adb exec-out screencap -p.
"""
import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.zapks.saltuk"
OUT = "screenshots"
os.makedirs(OUT, exist_ok=True)

taken = []
misses = []


def run(cmd, timeout=180):
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)


def adb(*args, timeout=180):
    return run(["adb", *args], timeout=timeout)


def dump(retries=8):
    for _ in range(retries):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", timeout=120)
        r = run(["adb", "exec-out", "cat", "/sdcard/ui.xml"])
        text = r.stdout.strip()
        if text.startswith("<?xml") or "<hierarchy" in text:
            return text
        time.sleep(1.2)
    return ""


def all_nodes(xml):
    if not xml:
        return []
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return []
    return [n.attrib for n in root.iter("node")]


def bounds_center(b):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return ((x1 + x2) // 2, (y1 + y2) // 2, y2)


def find(text, bottommost=False, xml=None):
    nodes = all_nodes(xml if xml is not None else dump())
    hits = []
    for a in nodes:
        label = (a.get("text") or "").strip() or (a.get("content-desc") or "").strip()
        if not label:
            continue
        if text in label:
            c = bounds_center(a.get("bounds"))
            if c:
                hits.append(c)
    if not hits:
        return None
    return max(hits, key=lambda c: c[1]) if bottommost else hits[0]


def tap(x, y, wait=1.6):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)


def tap_text(text, wait=1.8, bottommost=False, scroll=0):
    c = find(text, bottommost)
    tries = 0
    while c is None and tries < scroll:
        adb("shell", "input", "swipe", "540", "1800", "540", "1050", "300")
        time.sleep(0.9)
        c = find(text, bottommost)
        tries += 1
    if c is None:
        misses.append("tap:" + text)
        print("[miss] " + text, flush=True)
        return False
    tap(c[0], c[1], wait)
    print("[tap] %s -> %d,%d" % (text, c[0], c[1]), flush=True)
    return True


def shot(name, wait=1.0):
    time.sleep(wait)
    path = os.path.join(OUT, name)
    with open(path, "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f, timeout=180)
    size = os.path.getsize(path)
    if size > 20000:
        taken.append(name)
        print("[shot] %s (%d bytes)" % (name, size), flush=True)
        return True
    misses.append("shot:" + name)
    print("[shot-empty] %s (%d bytes)" % (name, size), flush=True)
    return False


def back(wait=1.5):
    adb("shell", "input", "keyevent", "4")
    time.sleep(wait)


def dismiss_dialogs():
    for label in ("حسناً", "لاحقاً", "موافق"):
        c = find(label)
        if c:
            tap(c[0], c[1], 0.8)
            print("[dialog] dismissed: " + label, flush=True)


def wait_for(text, timeout=25):
    end = time.time() + timeout
    while time.time() < end:
        if find(text):
            return True
        time.sleep(1.2)
    return False


def pick_city():
    label = find("المدن المقترحة")
    if label:
        tap(label[0], label[2] + 90, 2.5)
        if wait_for("الصلاة القادمة", 12):
            return True
    field = find("ابحث عن مدينة")
    if field:
        tap(field[0], field[1], 0.8)
        adb("shell", "input", "text", "Cairo")
        time.sleep(2.5)
        shot("04b-city-search.png", 0.3)
        head = find("نتائج البحث") or find("المدن المقترحة")
        if head:
            tap(head[0], head[2] + 90, 2.5)
            if wait_for("الصلاة القادمة", 12):
                return True
    return False


def main():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", PKG + "/.MainActivity")
    shot("01-splash.png", 0.9)
    time.sleep(3.0)
    dismiss_dialogs()
    shot("02-onboarding-1.png", 0.4)

    tap_text("تخطي", 1.6)
    shot("03-onboarding-city.png", 0.5)
    tap_text("البحث عن مدينة", 2.2)
    shot("04-cities.png", 0.8)

    if pick_city():
        print("[nav] city selected", flush=True)
    else:
        print("[nav] could not select a city", flush=True)
    dismiss_dialogs()
    shot("05-home.png", 1.8)

    tap_text("الجدول", 2.2, bottommost=True)
    shot("06-timetable.png")
    tap_text("الأسئلة", 2.2, bottommost=True)
    shot("07-questions.png")
    tap_text("المزيد", 2.2, bottommost=True)
    shot("08-more.png")

    tap_text("إعدادات الأذان", 2.2)
    shot("09-adhan-settings.png")
    back()
    tap_text("تنبيه بقرب موعد الأذان", 2.2)
    shot("10-prayer-alert.png")
    back()
    tap_text("الأذكار", 2.4)
    shot("11-dhikr.png")
    back()
    tap_text("مقالات", 2.4)
    shot("12-articles.png")
    back()

    tap_text("الإعدادات", 2.2, bottommost=True)
    shot("13-settings.png")
    tap_text("الأذونات", 2.2, scroll=2)
    shot("14-permissions.png")
    back()
    tap_text("حول التطبيق", 2.2, scroll=2)
    shot("15-about.png")
    back()
    tap_text("تحديث التطبيق", 2.2, scroll=2)
    shot("16-update.png")
    back()

    props = {}
    for key in ("ro.product.model", "ro.build.version.sdk", "ro.build.version.release"):
        props[key] = adb("shell", "getprop", key).stdout.strip()
    manifest = {
        "package": PKG,
        "captured_at_utc": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "device": props,
        "screenshots": taken,
        "missing": misses,
    }
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)

    lines = ["# لقطات شاشة صلاتك", "", "لقطات حقيقية من التطبيق على محاكي أندرويد (API 33)، التُقطت بـ adb screencap.", ""]
    for name in taken:
        lines.append("- [%s](%s)" % (name, name))
    with open(os.path.join(OUT, "README.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")

    print("\n=== SUMMARY ===", flush=True)
    print("captured %d screenshots: %s" % (len(taken), ", ".join(taken)), flush=True)
    print("missed: %s" % (", ".join(misses) if misses else "none"), flush=True)
    if len(taken) < 6:
        print("ERROR: too few screenshots captured", flush=True)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
