package com.zapks.saltuk.ui.screens

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer

/**
 * صفحة تنبيه الصلاة: خلفية فوتوغرافية لكل صلاة، ولون مميز وشكل بطاقة يتبعان الوقت نفسه.
 * كل الألوان من عائلة التطبيق.
 */

/** لوحة سماء واحدة: التدرج واللون المميز ولون البطاقة. */
internal data class Sky(
    val accent: Color,
    val cardFill: Color,
    val borderAlpha: Float = 0.55f
)

// ألوان السموات الخمس
private val DawnAccent = Color(0xFFFFD9B0)
private val DayAccent = Color(0xFFFFE08A)
private val AsrAccent = Color(0xFFFFD79A)
private val DuskAccent = Color(0xFFFFC98A)
private val NightAccent = Color(0xFF9CC8FF)

/** لوحة كل صلاة: من الفجر إلى العشاء. */
internal fun skyFor(prayer: Prayer?): Sky = when (prayer) {
    Prayer.FAJR, Prayer.SUNRISE -> Sky(accent = DawnAccent, cardFill = Color(0xFF1A1230).copy(alpha = 0.78f))
    Prayer.DHUHR -> Sky(accent = DayAccent, cardFill = Color(0xFF0E3A36).copy(alpha = 0.88f), borderAlpha = 0.75f)
    Prayer.ASR -> Sky(accent = AsrAccent, cardFill = Color(0xFF16323A).copy(alpha = 0.84f), borderAlpha = 0.7f)
    Prayer.MAGHRIB -> Sky(accent = DuskAccent, cardFill = Color(0xFF2A1220).copy(alpha = 0.80f))
    else -> Sky(accent = NightAccent, cardFill = Color(0xFF061320).copy(alpha = 0.82f))
}

/**
 * صورة خلفية واحدة لكل صلاة. الملفات ثابتة الأسماء في res/drawable-nodpi
 * (bg_fajr.jpg، bg_dhuhr.jpg، bg_asr.jpg، bg_maghrib.jpg، bg_isha.jpg)
 * بمقاس 1080×2340، فيمكن استبدال أي واحدة بنفس الاسم دون تغيير الشيفرة.
 */
fun alertBackground(prayer: Prayer?): Int = when (prayer) {
    Prayer.FAJR, Prayer.SUNRISE -> R.drawable.bg_fajr
    Prayer.DHUHR -> R.drawable.bg_dhuhr
    Prayer.ASR -> R.drawable.bg_asr
    Prayer.MAGHRIB -> R.drawable.bg_maghrib
    else -> R.drawable.bg_isha
}

/** بطاقة بقوس علوي عريض وضحل وزوايا سفلية مستديرة، كما في التصميم. */
internal class ArchCardShape(private val cornerPx: Float, private val archPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = cornerPx.coerceAtMost(h / 2f)
        val a = archPx.coerceAtMost(h / 2f)
        val p = Path().apply {
            moveTo(0f, h - r)
            lineTo(0f, a)
            cubicTo(w * 0.10f, a * 0.74f, w * 0.34f, 0f, w * 0.5f, 0f)
            cubicTo(w * 0.66f, 0f, w * 0.90f, a * 0.74f, w, a)
            lineTo(w, h - r)
            quadraticBezierTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticBezierTo(0f, h, 0f, h - r)
            close()
        }
        return Outline.Generic(p)
    }
}
