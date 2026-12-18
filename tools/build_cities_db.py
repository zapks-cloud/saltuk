#!/usr/bin/env python3
"""بناء قاعدة بيانات المدن cities.db من ملف GeoNames.

الاستخدام:
    python3 tools/build_cities_db.py [cities15000.zip] [app/src/main/assets/cities.db]

إذا لم يوجد ملف zip يتم تنزيله تلقائياً من GeoNames (رخصة CC BY 4.0).
"""
import os
import re
import sqlite3
import sys
import urllib.request
import zipfile

GEONAMES_URL = "https://download.geonames.org/export/dump/cities500.zip"
DEFAULT_ZIP = "cities500.zip"
# الدول ذات الأغلبية المسلمة (منظمة التعاون الإسلامي): نضمّ كل أماكنها المأهولة مهما صغرت
OIC = ("AF AL AZ BH BD BJ BN BF CM TD KM CI DJ EG GA GM GN GW GY ID IR IQ JO KZ KW KG LB LY MY MV ML "
       "MR MA MZ NE NG OM PK PS QA SA SN SL SO SD SR SY TJ TG TN TR TM AE UZ YE").split()
# أماكن تاريخية أو مهجورة لا تفيد المستخدم
EXCLUDED_CODES = {"PPLH", "PPLQ"}
DEFAULT_OUT = os.path.join("app", "src", "main", "assets", "cities.db")
ARABIC_RE = re.compile(r"[\u0600-\u06FF]")
# أعمدة ملف GeoNames: 1 الاسم، 3 الأسماء البديلة، 4 خط العرض، 5 خط الطول،
# 6 فئة المعرف، 7 رمز المعرف، 8 رمز الدولة، 14 عدد السكان، 17 المنطقة الزمنية
COL_NAME, COL_ALT, COL_LAT, COL_LON, COL_FC, COL_FCODE, COL_CC, COL_POP, COL_TZ = 1, 3, 4, 5, 6, 7, 8, 14, 17

# المخطط يجب أن يطابق كيان Room (CityEntity) تماماً لأن التطبيق يستخدم createFromAsset
SCHEMA = """
CREATE TABLE cities (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    name_ar TEXT,
    alt_ar TEXT,
    country_code TEXT NOT NULL,
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    timezone TEXT NOT NULL,
    population INTEGER NOT NULL
)
"""


# تصحيحات يدوية لأسماء عربية شائعة يختلف فيها GeoNames عن الاستخدام المعتاد
OVERRIDES = {
    ("Casablanca", "MA"): "الدار البيضاء",
    # قرية إسكسي (إقليم أزيلال): GeoNames لا يحمل لها اسماً عربياً.
    # المصدر: ويكيبيديا العربية «إسكسي» (32.2333N 6.2833W) وهي نفس القرية في GeoNames 32.22981N 6.27661W.
    ("Isseksi", "MA"): "إسكسي",
}


def arabic_names(alternates: str):
    """يعيد كل الأسماء العربية من الأسماء البديلة (بدون تكرار)."""
    out = []
    for alt in alternates.split(","):
        alt = alt.strip()
        if alt and ARABIC_RE.search(alt) and alt not in out:
            out.append(alt)
    return out


def read_rows(zip_path, only_places=False):
    """يقرأ الملف مباشرة من zip دون فك الضغط يدوياً.
    مع only_places يُكتفى بالأماكن المأهولة (فئة P) مع استبعاد التاريخية والمهجورة."""
    with zipfile.ZipFile(zip_path) as zf:
        member = next(n for n in zf.namelist() if n.endswith(".txt") and n != "readme.txt")
        with zf.open(member) as fh:
            for raw in fh:
                cols = raw.decode("utf-8").rstrip("\n").split("\t")
                if len(cols) < 18:
                    continue
                if only_places and (cols[COL_FC] != "P" or cols[COL_FCODE] in EXCLUDED_CODES):
                    continue
                if not cols[COL_TZ]:
                    continue  # بلا منطقة زمنية لا يمكن حساب المواقيت
                try:
                    names = arabic_names(cols[COL_ALT])
                    main_ar = OVERRIDES.get((cols[COL_NAME], cols[COL_CC])) or (names[0] if names else None)
                    yield {
                        "name": cols[COL_NAME],
                        "name_ar": main_ar,
                        "alt_ar": "|".join(names) if names else None,
                        "country_code": cols[COL_CC],
                        "latitude": float(cols[COL_LAT]),
                        "longitude": float(cols[COL_LON]),
                        "timezone": cols[COL_TZ],
                        "population": int(cols[COL_POP] or 0),
                    }
                except ValueError:
                    continue


def build(zip_path, out_path, oic_dir=None):
    rows = list(read_rows(zip_path))
    if oic_dir:
        for cc in OIC:
            f = os.path.join(oic_dir, cc + ".zip")
            if os.path.exists(f):
                rows.extend(read_rows(f, only_places=True))
    rows.sort(key=lambda r: r["population"], reverse=True)
    # إزالة المكرر: نفس الاسم + الدولة + إحداثيات متقاربة (3 منازل عشرية)
    seen, unique = set(), []
    for r in rows:
        key = (r["name"].lower(), r["country_code"], round(r["latitude"], 2), round(r["longitude"], 2))
        if key in seen:
            continue
        seen.add(key)
        unique.append(r)

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    if os.path.exists(out_path):
        os.remove(out_path)
    con = sqlite3.connect(out_path)
    con.execute(SCHEMA)
    con.executemany(
        "INSERT INTO cities (name, name_ar, alt_ar, country_code, latitude, longitude, timezone, population) "
        "VALUES (:name, :name_ar, :alt_ar, :country_code, :latitude, :longitude, :timezone, :population)",
        unique,
    )
    # أسماء الفهارس يجب أن تطابق ما يتوقعه Room
    con.execute("CREATE INDEX index_cities_name ON cities (name)")
    con.execute("CREATE INDEX index_cities_country_code ON cities (country_code)")
    con.commit()
    con.execute("VACUUM")
    con.close()

    with_ar = sum(1 for r in unique if r["name_ar"])
    size = os.path.getsize(out_path)
    print(f"Cities included:         {len(unique)}")
    print(f"Cities with Arabic name: {with_ar}")
    print(f"Output file size:        {size} bytes ({size / 1024 / 1024:.2f} MB)")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    oic_dir = None
    for a in sys.argv[1:]:
        if a.startswith("--oic-dir="):
            oic_dir = a.split("=", 1)[1]
    zip_path = args[0] if len(args) > 0 else DEFAULT_ZIP
    out_path = args[1] if len(args) > 1 else DEFAULT_OUT
    if not os.path.exists(zip_path):
        print(f"Downloading {GEONAMES_URL} ...")
        urllib.request.urlretrieve(GEONAMES_URL, zip_path)
    build(zip_path, out_path, oic_dir)


if __name__ == "__main__":
    main()
