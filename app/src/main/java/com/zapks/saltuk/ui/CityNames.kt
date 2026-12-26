package com.zapks.saltuk.ui

/** عزل الاتجاه: يبقي الاسم اللاتيني من اليسار لليمين داخل سطر عربي دون كسر التخطيط. */
private const val LRI = "\u2066"
private const val PDI = "\u2069"

/**
 * اسم المدينة للعرض: العربي إن وُجد في القاعدة، وإلا الإنجليزي (معزول الاتجاه في الواجهة العربية).
 * في الواجهة الإنجليزية يُعرض الاسم الإنجليزي دائماً.
 */
fun cityDisplayName(nameAr: String?, name: String, uiArabic: Boolean, country: String = ""): String = when {
    !uiArabic -> name
    else -> arabicCityName(nameAr, name, country) ?: (LRI + name + PDI)
}

/**
 * الاسم العربي الآمن للعرض: تجاوز مُراجَع للمدن الكبرى، وإلا اسم القاعدة إن كان
 * بالحروف العربية الفصحى. أي اسم بحروف فارسية أو كردية أو أردية (ئاممان، دبئی)
 * يُرفض ويُعرض الاسم الإنجليزي بدلاً منه.
 */
fun arabicCityName(nameAr: String?, name: String, country: String): String? {
    CityNameOverrides.arabic(name, country)?.let { return it }
    val clean = nameAr?.trim().orEmpty()
    if (clean.isEmpty()) return null
    if (clean.any { it in FOREIGN_ARABIC_LETTERS }) return null
    return clean
}

/** حروف بشكل عربي لكنها فارسية أو كردية أو أردية، ولا تظهر في الأسماء العربية الفصحى. */
val FOREIGN_ARABIC_LETTERS: Set<Char> = "یکۆێەڕڵھۀےۍېۓݣگچپژڤ".toSet()

/** تطبيع نص البحث: التشكيل، الهمزات، ة/ه، ى/ي، والتطويل. */
fun normalizeCityQuery(q: String): String {
    val sb = StringBuilder(q.length)
    for (ch in q) {
        val c = when (ch) {
            'أ', 'إ', 'آ', 'ٱ' -> 'ا'
            'ة' -> 'ه'
            'ى' -> 'ي'
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> continue
            else -> ch.lowercaseChar()
        }
        sb.append(c)
    }
    return sb.toString().trim()
}

/** أسماء عربية مُراجَعة لمدن كبرى، تُقرأ من assets/city_names_ar.csv عند بدء التطبيق. */
object CityNameOverrides {
    private var map: Map<String, String> = emptyMap()

    fun load(reader: () -> java.io.InputStream?) {
        val out = HashMap<String, String>()
        runCatching {
            reader()?.bufferedReader(Charsets.UTF_8)?.useLines { lines ->
                lines.forEach { line ->
                    val t = line.trim()
                    if (t.isEmpty() || t.startsWith("#")) return@forEach
                    val parts = t.split(',')
                    if (parts.size >= 3) out[parts[0].trim() + "|" + parts[1].trim().uppercase()] = parts[2].trim()
                }
            }
        }
        map = out
    }

    fun arabic(name: String, country: String): String? = map[name + "|" + country.uppercase()]
}

/** سطر ثانوي: الاسم الآخر عند اختلافه، وإلا فارغ. */
fun cityAltName(nameAr: String?, name: String, uiArabic: Boolean): String {
    val alt = if (uiArabic) name else nameAr.orEmpty()
    val primary = if (uiArabic) (nameAr?.takeIf { it.isNotBlank() } ?: name) else name
    return if (alt.isBlank() || alt == primary) "" else if (uiArabic) LRI + alt + PDI else alt
}
