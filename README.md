# SALTUK

Arabic (RTL) Android app that shows Islamic prayer times. Phase 1: location or manual city selection, daily and weekly/monthly timetable, calculation settings, per-prayer alerts, permissions page, in-app update page. Works fully offline (the internet is used only by the update page).

- Kotlin, Jetpack Compose, Material 3, Room, Hilt, Coroutines/Flow, Navigation Compose
- minSdk 23, targetSdk 35
- Prayer times: [Adhan](https://github.com/batoulapps/adhan-java) (calculated on the device)
- Cities: GeoNames `cities15000` (CC BY 4.0), bundled as `app/src/main/assets/cities.db`

## Setup

1. Install JDK 17 and the Android SDK (platform 35, build-tools 35).
2. Create `local.properties` with `sdk.dir=/path/to/android/sdk`.
3. Debug build: `./gradlew :app:assembleDebug`
4. Release build (signed): put the signing values in `local.properties` or in environment variables, never in code:
   `SALTUK_KEYSTORE`, `SALTUK_STORE_PASSWORD`, `SALTUK_KEY_ALIAS`, optionally `SALTUK_KEY_PASSWORD`, then `./gradlew :app:assembleRelease`.
5. Tests: `./gradlew :app:testDebugUnitTest`

## Rebuilding the city database

When GeoNames publishes a new dump:

```bash
python3 tools/build_cities_db.py                      # downloads cities15000.zip if missing
# or with your own file:
python3 tools/build_cities_db.py path/to/cities15000.zip app/src/main/assets/cities.db
```

The script reads the zip directly, keeps name, Arabic name (from alternatenames), country code, latitude, longitude, timezone and population, sorts by population (descending), removes duplicates, writes `cities.db` with indexes on `name` and `country_code`, and prints the number of cities, the number with an Arabic name, and the file size. The schema matches the Room entity `CityEntity` exactly because the app uses `createFromAsset`. If you change the schema, change `CityEntity` too.
After replacing `cities.db`, bump the Room database name in `di/AppModule.kt` (for example `cities_room_v2.db`) or reinstall, so devices copy the new file.

## Adding a city manually

Open `cities.db` (for example with `sqlite3 app/src/main/assets/cities.db`) and insert a row:

```sql
INSERT INTO cities (name, name_ar, alt_ar, country_code, latitude, longitude, timezone, population)
VALUES ('Example City', 'مدينة مثال', 'مدينة مثال', 'MA', 33.5731, -7.5898, 'Africa/Casablanca', 1000);
```

To make it permanent across rebuilds, add it to `OVERRIDES` or append a row in `tools/build_cities_db.py` after the insert step. Use a valid IANA timezone, latitude in [-90, 90] and longitude in [-180, 180]; the unit tests check this.

## Permissions

| Permission | Why |
|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Find the nearest city and calculate times for the current position. Optional: you can pick a city manually. |
| `POST_NOTIFICATIONS` | Show prayer alerts (Android 13+). |
| `SCHEDULE_EXACT_ALARM` | Fire alerts at the exact minute. The user grants it in system settings. |
| `RECEIVE_BOOT_COMPLETED` | Re-schedule alerts after the phone restarts. |
| `INTERNET` | Only the update page: HTTPS to the GitHub API and release download. |
| `REQUEST_INSTALL_PACKAGES` | Install the update APK the user chose to download. |

HTTPS only: cleartext traffic is disabled (`network_security_config.xml`). No analytics, ads or data-collection SDKs. No API keys in the code.

## Updates

Settings, then "App update", checks the latest GitHub release of `zapks-cloud/saltuk`, shows the notes, downloads the APK inside the app and opens the installer. Releases must contain one `.apk` asset and a tag like `v1.0.1`.

## Later phases (Phase 2 in progress)

Adhan service with lock-screen alert, silent mode, Glance widgets, Fajr alarm with snooze, nearby mosques, daily dhikr.

## License

GPL-3.0, see `LICENSE`. Data and libraries: see `NOTICE`.

## وحدة الأسئلة والأجوبة (Q&A) — v1.1.0

حزمة منفصلة: `app/src/main/java/com/zapks/saltuk/qa`. تعمل دون اتصال، وقاعدة بياناتها منفصلة (`qa.db`).

### سياسة المحتوى
- التطبيق لا يولّد أحكاماً ولا أجوبة. كل المحتوى الشرعي يُقدَّم من المالك بعد مراجعة أهل العلم.
- نسخة release تحتوي ملفي بيانات فارغين (`[]`). مدخلات `placeholder: true` تُحمَّل في نسخة debug فقط ويظهر معها شريط "بيانات تجريبية".
- الحقول الفارغة تُخفى. تُعرض المصادر والمذهب والمراجع وتاريخ المراجعة.
- التنبيه الثابت: «هذه المعلومات للتعلم العام. للمسائل الخاصة والمعقدة، راجع أهل العلم.»

### الملفات
- `app/src/main/assets/qa/categories.json`: `id, title_ar, title_en, parent_id, sort_order`.
- `app/src/main/assets/qa/questions.json`: `id, category_path, question_ar/en, answer_short_ar/en, answer_detail_ar/en, madhab, source_title, source_reference, reviewer, reviewed_date, keywords_ar, related_ids, version`.
- حقل اختياري `madhab_answers`: قائمة `{madhab, answer_short_ar/en, answer_detail_ar/en, source_title, source_reference}` لعرض جواب كل مذهب جنباً إلى جنب.
- قيم المذهب: `general, hanafi, maliki, shafii, hanbali`.

### التحقق من البيانات
```
python3 tools/qa/validate_dataset.py --release app/src/main/assets/qa/categories.json app/src/main/assets/qa/questions.json
python3 tools/qa/test_validate_dataset.py
```

### إضافة سؤال
أضف التصنيفات ثم السؤال إلى الملفين، شغّل المدقق بخيار `--release`، ثم ابنِ التطبيق. تتم إعادة الاستيراد تلقائياً عند تغيّر الملفات، والمفضلة تبقى.

### البحث
تطبيع عربي (توحيد الألف، ة إلى ه، ى إلى ي، حذف التشكيل) ثم FTS4 بالبادئة، ثم ترتيب: العنوان، الكلمات المفتاحية، نص الجواب. اخترنا FTS4 لأن Room لا يدعم FTS5 ولأن FTS5 غير مضمون على minSdk 23.

### الدمج
`QaRoutes` و`NavGraphBuilder.qaGraph(nav)` في `SaltukNav.kt`، وتبويب رابع في الشريط السفلي. النصوص تُولَّد بـ `python3 tools/gen_qa_strings.py`.
