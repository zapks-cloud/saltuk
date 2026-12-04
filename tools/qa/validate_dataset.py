#!/usr/bin/env python3
"""فحص ملفات بيانات الأسئلة. الاستخدام: python3 tools/qa/validate_dataset.py [--release] categories.json questions.json"""
import json, sys

REQUIRED = ["id", "category_path", "question_ar", "answer_short_ar", "answer_detail_ar", "madhab",
            "source_title", "source_reference", "reviewer", "reviewed_date"]
MADHABS = {"general", "hanafi", "maliki", "shafii", "hanbali"}

def check(cats, qs, release=False):
    errors, warns = [], []
    cat_ids = {c.get("id") for c in cats}
    parents = {c.get("id"): c.get("parent_id") for c in cats}
    ids = [q.get("id") for q in qs]
    for q in qs:
        i = q.get("id", "?")
        if ids.count(q.get("id")) > 1: errors.append(f"{i}: معرّف مكرر")
        for f in REQUIRED:
            if f not in q: errors.append(f"{i}: الحقل {f} غير موجود"); continue
            v = q[f]
            if isinstance(v, str) and v != "" and not v.strip(): errors.append(f"{i}: {f} مسافات فقط")
            if v in ("", [], None):
                if f == "answer_short_ar" and q.get("madhab_answers"): continue
                (errors if release else warns).append(f"{i}: {f} فارغ")
        path = q.get("category_path") or []
        for n, c in enumerate(path):
            if c not in cat_ids: errors.append(f"{i}: تصنيف غير معروف {c}")
            elif n > 0 and parents.get(c) != path[n - 1]: errors.append(f"{i}: {c} ليس فرعاً من {path[n-1]}")
        for r in q.get("related_ids") or []:
            if r not in ids: errors.append(f"{i}: related_id غير موجود {r}")
        ms = q.get("madhab") or []
        for m in (ms if isinstance(ms, list) else [ms]):
            if m and m not in MADHABS: errors.append(f"{i}: مذهب غير معروف {m}")
        if release and q.get("placeholder"): errors.append(f"{i}: placeholder غير مسموح في release")
    return errors, warns

def main(argv):
    release = "--release" in argv
    files = [a for a in argv if not a.startswith("--")]
    if len(files) != 2: print(__doc__); return 2
    cats = json.load(open(files[0], encoding="utf-8")); qs = json.load(open(files[1], encoding="utf-8"))
    e, w = check(cats, qs, release)
    for x in w: print("تحذير:", x)
    for x in e: print("خطأ:", x)
    print(f"{len(qs)} سؤال، {len(e)} أخطاء، {len(w)} تحذيرات")
    return 1 if e else 0

if __name__ == "__main__": sys.exit(main(sys.argv[1:]))
