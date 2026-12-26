package com.zapks.saltuk.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.zapks.saltuk.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xhdpi")
class WidgetRenderTest {

    // صور الودجات تُكتب داخل مجلد البناء، لا في مسار مطلق على جهاز المطوّر:
    // هكذا يعمل الاختبار في أي بيئة، ويمكن توجيهه بمِلكية saltuk.render.dir عند الحاجة.
    private val out = File(System.getProperty("saltuk.render.dir") ?: "build/widget-render").apply { mkdirs() }

    private fun render(layout: String, wDp: Int, hDp: Int, name: String) {
        val ctx = RuntimeEnvironment.getApplication()
        val density = ctx.resources.displayMetrics.density
        val w = (wDp * density).toInt()
        val h = (hDp * density).toInt()
        val id = when (layout) {
            "clock" -> R.layout.widget_preview_clock
            "next" -> R.layout.widget_preview_next
            "row" -> R.layout.widget_preview_row
            else -> R.layout.widget_preview_all
        }
        val view = LayoutInflater.from(ctx).inflate(id, null) as View
        view.layoutParams = ViewGroup.LayoutParams(w, h)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFF000000.toInt())
        view.draw(canvas)
        FileOutputStream(File(out, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("RENDERED $name ${w}x$h -> $out/$name.png")
    }

    @Test fun clock() = render("clock", 110, 110, "1-clock")
    @Test fun next() = render("next", 110, 110, "2-next-prayer")
    @Test fun row() = render("row", 250, 110, "3-prayer-row")
    @Test fun all() = render("all", 250, 180, "4-all-prayers")
}
