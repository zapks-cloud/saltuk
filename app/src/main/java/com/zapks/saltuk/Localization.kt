package com.zapks.saltuk

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** لغة التطبيق مخزنة نسخة سريعة في SharedPreferences لتطبيقها قبل رسم الواجهة. */
fun appLanguage(ctx: Context): String =
    ctx.getSharedPreferences("boot", Context.MODE_PRIVATE).getString("lang", "ar") ?: "ar"

/** يعيد Context بلغة التطبيق المختارة (وليس لغة النظام). */
fun localized(ctx: Context): Context {
    val loc = Locale(appLanguage(ctx))
    Locale.setDefault(loc)
    val cfg = Configuration(ctx.resources.configuration)
    cfg.setLocale(loc)
    cfg.setLayoutDirection(loc)
    return ctx.createConfigurationContext(cfg)
}
