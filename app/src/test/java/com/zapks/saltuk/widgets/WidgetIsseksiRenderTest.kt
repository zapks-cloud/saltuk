package com.zapks.saltuk.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.zapks.saltuk.R
import com.zapks.saltuk.feature.widgets.widgetDate
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/** يرسم الودجات الأربعة بأحجام مختلفة، وودجت الساعة من تخطيطه الحقيقي. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xhdpi")
class WidgetIsseksiRenderTest {

    // نفس السبب: الكتابة داخل مجلد البناء بدل مسار مطلق لا وجود له في CI
    private val out = File(System.getProperty("saltuk.render.dir")?.let { "$it-193" } ?: "build/widget-render-193").apply { mkdirs() }
    private val density = RuntimeEnvironment.getApplication().resources.displayMetrics.density

    private fun shoot(v: View, wDp: Int, hDp: Int, name: String) {
        val w = (wDp * density).toInt(); val h = (hDp * density).toInt()
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        FileOutputStream(File(out, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("RENDERED $name ${wDp}x$hDp")
    }

    private fun preview(layout: Int): View =
        LayoutInflater.from(RuntimeEnvironment.getApplication()).inflate(layout, null)

    /** ودجت الساعة الحقيقي: نفس تخطيط RemoteViews المستخدم على الجهاز، بنصوص حقيقية. */
    private fun realClock(wDp: Int, hDp: Int, name: String) {
        val ctx = RuntimeEnvironment.getApplication()
        val date = widgetDate(LocalDate.now(), true, false)
        val jumada = widgetDate(LocalDate.of(2026, 11, 25), true, true)
        println("DATE_TODAY=$date")
        println("DATE_JUNADA=$jumada")
        assertTrue("اسم شهر جمادى كامل: $jumada", jumada.contains("جمادى الآخرة"))

        val inner = LayoutInflater.from(ctx).inflate(R.layout.widget_clock_text, null) as ViewGroup
        inner.findViewById<TextView>(R.id.widget_date).text = date
        inner.findViewById<TextView>(R.id.widget_city).text = "إسكسي"
        inner.findViewById<TextView>(R.id.widget_clock).text = "18:37"

        val card = FrameLayout(ctx).apply {
            setBackgroundColor(Color.parseColor("#12302D"))
            setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
            addView(inner, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        shoot(card, wDp, hDp, name)
    }

    @Test fun clockSizes() {
        realClock(110, 110, "clock-2x2")
        realClock(170, 170, "clock-3x3")
        realClock(250, 110, "clock-4x2")
    }

    @Test fun nextSizes() {
        shoot(preview(R.layout.widget_preview_next), 110, 110, "next-2x2")
        shoot(preview(R.layout.widget_preview_next), 170, 170, "next-3x3")
        shoot(preview(R.layout.widget_preview_next), 250, 110, "next-4x2")
    }

    @Test fun rowSizes() {
        shoot(preview(R.layout.widget_preview_row), 250, 110, "row-4x2")
        shoot(preview(R.layout.widget_preview_row), 320, 110, "row-5x2")
        shoot(preview(R.layout.widget_preview_row), 390, 110, "row-6x2")
    }

    @Test fun allSizes() {
        shoot(preview(R.layout.widget_preview_all), 180, 140, "all-3x3")
        shoot(preview(R.layout.widget_preview_all), 250, 180, "all-4x3")
        shoot(preview(R.layout.widget_preview_all), 320, 220, "all-5x4")
    }
}
