package com.zapks.saltuk.ui

/** عزل الاتجاه: يبقي الاسم اللاتيني من اليسار لليمين داخل سطر عربي دون كسر التخطيط. */
private const val LRI = "\u2066"
private const val PDI = "\u2069"

/**
 * اسم المدينة للعرض: العربي إن وُجد في القاعدة، وإلا الإنجليزي (معزول الاتجاه في الواجهة العربية).
 * في الواجهة الإنجليزية يُعرض الاسم الإنجليزي دائماً.
 */
fun cityDisplayName(nameAr: String?, name: String, uiArabic: Boolean): String = when {
    !uiArabic -> name
    !nameAr.isNullOrBlank() -> nameAr
    else -> LRI + name + PDI
}

/** سطر ثانوي: الاسم الآخر عند اختلافه، وإلا فارغ. */
fun cityAltName(nameAr: String?, name: String, uiArabic: Boolean): String {
    val alt = if (uiArabic) name else nameAr.orEmpty()
    val primary = if (uiArabic) (nameAr?.takeIf { it.isNotBlank() } ?: name) else name
    return if (alt.isBlank() || alt == primary) "" else if (uiArabic) LRI + alt + PDI else alt
}
