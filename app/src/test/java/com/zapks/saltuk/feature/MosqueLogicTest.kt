package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.mosques.MosqueLogic
import org.junit.Assert.*
import org.junit.Test

class MosqueLogicTest {

    @Test fun `cache key rounds to 3 decimals and includes radius`() {
        assertEquals("33.573,-7.590,3", MosqueLogic.cacheKey(33.5731, -7.5898, 3))
        assertNotEquals(MosqueLogic.cacheKey(33.5731, -7.5898, 1), MosqueLogic.cacheKey(33.5731, -7.5898, 10))
    }

    @Test fun `freshness respects 7 day ttl`() {
        val t = 1_000_000L
        assertTrue(MosqueLogic.isFresh(t, t + MosqueLogic.TTL_MS - 1))
        assertFalse(MosqueLogic.isFresh(t, t + MosqueLogic.TTL_MS))
    }

    @Test fun `haversine is roughly right`() {
        val d = MosqueLogic.distanceM(33.5731, -7.5898, 33.5731, -7.5898)
        assertEquals(0, d)
        val d2 = MosqueLogic.distanceM(33.5731, -7.5898, 33.5831, -7.5898) // ~1.1 كم شمالاً
        assertTrue(d2 in 1000..1250)
    }

    @Test fun `overpass query targets amenity place_of_worship muslim`() {
        val q = MosqueLogic.overpassQuery(33.5, -7.5, 3)
        assertTrue(q.contains("around:3000"))
        assertTrue(q.contains("place_of_worship"))
    }

    @Test fun `parse reads nodes with tags and center fallback`() {
        val json = """{"elements":[
            |{"type":"node","id":1,"lat":33.574,"lon":-7.59,"tags":{"name":"مسجد التقوى","addr:street":"شارع 1"}},
            |{"type":"way","id":2,"center":{"lat":33.58,"lon":-7.60},"tags":{}},
            |{"type":"node","id":3}]}""".trimMargin()
        val ms = MosqueLogic.parse(json, 33.573, -7.590, "UNNAMED")
        assertEquals(2, ms.size) // العنصر بلا إحداثيات يُهمل
        assertEquals("مسجد التقوى", ms[0].name)
        assertEquals("شارع 1", ms[0].address)
        assertEquals("UNNAMED", ms[1].name)
        assertTrue(ms.zipWithNext().all { it.first.distanceM <= it.second.distanceM }) // مرتبة بالمسافة
    }

    @Test fun `parse bad json yields empty`() {
        assertTrue(MosqueLogic.parse("nope", 0.0, 0.0, "U").isEmpty())
    }
}
