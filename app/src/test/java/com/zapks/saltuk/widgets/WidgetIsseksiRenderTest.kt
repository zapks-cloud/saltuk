package com.zapks.saltuk.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

/** يرسم ودجت الساعة بالتاريخ الهجري الحقيقي واسم القرية العربي «إسكسي». */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xhdpi")
class WidgetIsseksiRenderTest {

    @Test fun clockWithIsseksi() {
        val ctx = RuntimeEnvironment.getApplication()
        val date = LocalDate.now()
        val short = widgetDate(date, true, false)
        val full = widgetDate(date, true, true)
        println("DATE_SHORT=$short")
        println("DATE_FULL=$full")
        val jumada = widgetDate(LocalDate.of(2026, 11, 25), true, true)
        println("JUNADA_SAMPLE=$jumada")
        assertTrue("جمادى الآخرة بأسمائها الصحيحة: $jumada", jumada.contains("جمادى الآخرة"))

        val density = ctx.resources.displayMetrics.density
        val w = (110 * density).toInt(); val h = (110 * density).toInt()
        val view = LayoutInflater.from(ctx).inflate(R.layout.widget_preview_clock, null) as View
        view.layoutParams = ViewGroup.LayoutParams(w, h)
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)

        val texts = ArrayList<TextView>()
        fun collect(v: View) {
            if (v is TextView) texts.add(v)
            if (v is ViewGroup) for (i in 0 until v.childCount) collect(v.getChildAt(i))
        }
        collect(view)
        texts.getOrNull(1)?.text = short
        texts.getOrNull(2)?.text = "إسكسي"

        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val out = File("/downloads/widget-render").apply { mkdirs() }
        FileOutputStream(File(out, "5-clock-isseksi.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("RENDERED $out/5-clock-isseksi.png")
    }
}
