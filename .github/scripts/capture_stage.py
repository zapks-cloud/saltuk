#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""لقطات حقيقية لشاشات المرحلة على محاكي أندرويد (API 33).

يفتح التطبيق، يتنقل بالنقر على نصوص uiautomator، ويلتقط كل شاشة تأثرت
بتعديلات المرحلة بـ adb exec-out screencap -p.
"""
import json
import os
import re
import sqlite3
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.zapks.saltuk"
OUT = "stage-shots"
os.makedirs(OUT, exist_ok=True)
taken, misses = [], []


def run(cmd, timeout=180, **kw):
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout, **kw)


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
        return [n.attrib for n in ET.fromstring(xml).iter("node")]
    except ET.ParseError:
        return []


def center(b):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return ((x1 + x2) // 2, (y1 + y2) // 2, y2)


def find(text, bottommost=False, xml=None):
    hits = []
    for a in all_nodes(xml if xml is not None else dump()):
        label = (a.get("text") or "").strip() or (a.get("content-desc") or "").strip()
        if label and text in label:
            c = center(a.get("bounds"))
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
    if os.path.getsize(path) > 20000:
        taken.append(name)
        print("[shot] " + name, flush=True)
        return True
    misses.append("shot:" + name)
    print("[shot-empty] " + name, flush=True)
    return False


def back(wait=1.5):
    adb("shell", "input", "keyevent", "4")
    time.sleep(wait)


def dismiss_dialogs():
    for label in ("حسناً", "لاحقاً", "موافق"):
        c = find(label)
        if c:
            tap(c[0], c[1], 0.8)


def wait_for(text, timeout=25):
    end = time.time() + timeout
    while time.time() < end:
        if find(text):
            return True
        time.sleep(1.2)
    return False


def start_app():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", PKG + "/.MainActivity")


def pull_db():
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1.0)
    with open("/tmp/user.db", "wb") as f:
        subprocess.run(["adb", "exec-out", "run-as", PKG, "cat", "databases/user.db"], stdout=f, timeout=120)


def push_db():
    adb("push", "/tmp/user.db", "/data/local/tmp/user.db")
    adb("shell", "run-as", PKG, "sh", "-c", "cat /data/local/tmp/user.db > databases/user.db")
    adb("shell", "run-as", PKG, "rm", "-f", "databases/user.db-wal", "databases/user.db-shm")


def simulate_update():
    """يجعل الإصدار السابق «مرئياً» في الإعدادات، فتُفتح نافذة ما الجديد بعد التحديث."""
    try:
        pull_db()
        con = sqlite3.connect("/tmp/user.db")
        con.execute("INSERT OR REPLACE INTO prefs (key, value) VALUES ('seen_version', '1.9.3')")
        con.commit()
        con.close()
        push_db()
        start_app()
        time.sleep(3.5)
        return wait_for("ما الجديد", 15)
    except Exception as e:  # noqa: BLE001
        misses.append("whats-new: %s" % e)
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
        head = find("نتائج البحث") or find("المدن المقترحة")
        if head:
            tap(head[0], head[2] + 90, 2.5)
            if wait_for("الصلاة القادمة", 12):
                return True
    return False


def main():
    start_app()
    shot("01-splash.png", 0.9)
    time.sleep(3.0)
    dismiss_dialogs()
    tap_text("تخطي", 1.6)
    tap_text("البحث عن مدينة", 2.2)
    if not pick_city():
        print("[nav] city selection failed", flush=True)
    dismiss_dialogs()
    shot("02-home.png", 1.8)

    # 00-global: الإعدادات (صيغة الوقت، المفاتيح الموحدة، السهم)
    tap_text("الإعدادات", 2.2, bottommost=True)
    shot("03-settings.png")
    tap_text("الأذونات", 2.2, scroll=2)
    shot("04-permissions.png")
    back()
    tap_text("حول التطبيق", 2.2, scroll=2)
    shot("05-about.png")
    back()

    # إعدادات الأذان: بطاقة التحذير لا تظهر مع أن الإذن ممنوح
    tap_text("المزيد", 2.2, bottommost=True)
    shot("06-more.png")
    tap_text("إعدادات الأذان", 2.4)
    shot("07-adhan-settings.png")
    adb("shell", "input", "swipe", "540", "1700", "540", "900", "300")
    shot("08-adhan-settings-lower.png", 1.2)
    back()
    tap_text("تنبيه بقرب موعد الأذان", 2.4)
    shot("09-reminders.png")
    back()

    # الأذكار والعداد
    tap_text("الأذكار", 2.4)
    shot("10-dhikr-categories.png")
    tap_text("سبحان", 2.4)
    shot("11-dhikr-list.png")
    back()
    back()

    # الأسئلة: البطاقات البيضاء صارت داكنة والنص مقروء
    tap_text("الأسئلة", 2.2, bottommost=True)
    shot("12-qa-categories.png")
    tap_text("الصلاة", 2.4)
    shot("13-qa-list.png")
    back()

    # الجدول: أسهم السابق/التالي في الاتجاه الصحيح
    tap_text("الجدول", 2.2, bottommost=True)
    shot("14-timetable.png")

    # ما الجديد بعد التحديث
    if simulate_update():
        shot("15-whats-new.png", 1.2)
        dismiss_dialogs()

    shot("16-home-after.png", 1.0)

    manifest = {
        "package": PKG,
        "captured_at_utc": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "device": {k: adb("shell", "getprop", k).stdout.strip() for k in
                   ("ro.product.model", "ro.build.version.sdk", "ro.build.version.release")},
        "screenshots": taken,
        "missing": misses,
    }
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
    print("\n=== SUMMARY ===", flush=True)
    print("captured %d: %s" % (len(taken), ", ".join(taken)), flush=True)
    print("missed: %s" % (", ".join(misses) if misses else "none"), flush=True)
    return 0 if len(taken) >= 8 else 1


if __name__ == "__main__":
    sys.exit(main())
