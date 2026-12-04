package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.dhikr.ContentJson
import com.zapks.saltuk.feature.dhikr.DhikrJson
import org.junit.Assert.*
import org.junit.Test

class JsonLoadersTest {

    @Test fun `adhan manifest parses valid entries`() {
        val json = """[{"id":"makkah","title_ar":"أذان","title_en":"Adhan","file_name":"makkah","type":"regular"},
            |{"id":"tb","title_ar":"x","title_en":"y","file_name":"tb","type":"takbir"}]""".trimMargin()
        val items = AdhanManifest.parse(json)
        assertEquals(2, items.size)
        assertEquals("makkah", items[0].id)
        assertEquals("regular", items[0].type)
        assertEquals("takbir", items[1].type)
    }

    @Test fun `adhan manifest skips entries without id or file`() {
        val json = """[{"id":"","title_ar":"a","title_en":"b","file_name":"f","type":"regular"},
            |{"id":"ok","title_ar":"a","title_en":"b","file_name":"f2","type":"regular"}]""".trimMargin()
        val items = AdhanManifest.parse(json)
        assertEquals(1, items.size)
        assertEquals("ok", items[0].id)
    }

    @Test fun `adhan manifest empty and invalid json`() {
        assertTrue(AdhanManifest.parse("[]").isEmpty())
        assertTrue(AdhanManifest.parse("not json").isEmpty())
    }

    @Test fun `dhikr drops items missing source`() {
        val warns = mutableListOf<String>()
        val json = """{"categories":[{"id":"morning","title_ar":"أ","title_en":"M"}],
            |"items":[{"id":"d1","category_id":"morning","text_ar":"نص","repeat":3,"source":"كتاب"},
            |{"id":"d2","category_id":"morning","text_ar":"نص٢","repeat":1}]}""".trimMargin()
        val data = DhikrJson.parse(json) { warns.add(it) }
        assertEquals(1, data.categories.size)
        assertEquals(1, data.items.size)
        assertEquals("d1", data.items[0].id)
        assertEquals(3, data.items[0].repeat)
        assertEquals(1, data.droppedNoSource)
        assertEquals(1, warns.size)
    }

    @Test fun `dhikr drops items missing id or text`() {
        val json = """{"categories":[],"items":[{"id":"","text_ar":"x","source":"s"},{"id":"a","text_ar":"","source":"s"}]}"""
        val data = DhikrJson.parse(json)
        assertTrue(data.items.isEmpty())
        assertEquals(0, data.droppedNoSource)
    }

    @Test fun `content drops items missing source or author`() {
        val json = """{"categories":[],"items":[
            |{"id":"c1","title_ar":"ت","title_en":"T","body_ar":"ج","author":"مؤلف","source":"مصدر"},
            |{"id":"c2","title_ar":"ت","body_ar":"ج","author":"مؤلف"},
            |{"id":"c3","title_ar":"ت","body_ar":"ج","source":"مصدر"}]}""".trimMargin()
        val data = ContentJson.parse(json)
        assertEquals(1, data.items.size)
        assertEquals("c1", data.items[0].id)
        assertEquals(2, data.dropped)
    }

    @Test fun `empty containers parse to empty`() {
        val d = DhikrJson.parse("""{"categories":[],"items":[]}""")
        assertTrue(d.categories.isEmpty() && d.items.isEmpty() && d.droppedNoSource == 0)
        val c = ContentJson.parse("""{"categories":[],"items":[]}""")
        assertTrue(c.items.isEmpty() && c.dropped == 0)
    }
}
