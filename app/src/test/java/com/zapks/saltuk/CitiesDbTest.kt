package com.zapks.saltuk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager
import org.tukaani.xz.XZInputStream

/** اختبارات قاعدة المدن المرفقة (app/src/main/assets/cities.db) عبر SQLite مباشرة. */
class CitiesDbTest {
    // القاعدة مضغوطة xz في الأصول؛ تُفك إلى ملف مؤقت للاختبار
    private val dbFile: File by lazy {
        val gz = listOf("src/main/assets/citiesdb.bin", "app/src/main/assets/citiesdb.bin").map(::File).first { it.exists() }
        val out = File.createTempFile("cities-test", ".db")
        XZInputStream(gz.inputStream().buffered()).use { g -> out.outputStream().use { g.copyTo(it) } }
        out
    }

    private fun <T> query(sql: String, args: List<String> = emptyList(), read: (java.sql.ResultSet) -> T): T =
        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { c ->
            c.prepareStatement(sql).use { st ->
                args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                st.executeQuery().use(read)
            }
        }

    private fun search(q: String) = query(
        "SELECT name FROM cities WHERE name LIKE '%' || ? || '%' OR name_ar LIKE '%' || ? || '%' OR alt_ar LIKE '%' || ? || '%'",
        listOf(q, q, q)
    ) { rs -> buildList { while (rs.next()) add(rs.getString(1)) } }

    @Test fun searchCairoEnglish() = assertTrue(search("Cairo").contains("Cairo"))

    @Test fun searchCairoArabic() = assertTrue(search("القاهرة").contains("Cairo"))

    @Test fun coordinatesAreInValidRange() {
        val bad = query("SELECT COUNT(*) FROM cities WHERE latitude < -90 OR latitude > 90 OR longitude < -180 OR longitude > 180") { it.next(); it.getInt(1) }
        assertEquals(0, bad)
    }

    @Test fun majorCitiesHaveTimezone() {
        listOf("Cairo", "Riyadh", "Istanbul", "London", "Casablanca", "Jakarta").forEach { name ->
            val tz = query("SELECT timezone FROM cities WHERE name = ? ORDER BY population DESC LIMIT 1", listOf(name)) { it.next(); it.getString(1) }
            assertTrue("$name has no timezone", !tz.isNullOrBlank())
        }
    }

    @Test fun villageLookupArabic() {
        // قرى وبلدات صغيرة في دول إسلامية يجب أن تكون موجودة
        assertTrue("قرية مغربية", query("SELECT COUNT(*) FROM cities WHERE country_code = 'MA' AND population >= 0") { it.next(); it.getInt(1) } > 30000)
        assertTrue("قرية إندونيسية", query("SELECT COUNT(*) FROM cities WHERE country_code = 'ID'") { it.next(); it.getInt(1) } > 100000)
        assertTrue("قرية تركية", query("SELECT COUNT(*) FROM cities WHERE country_code = 'TR'") { it.next(); it.getInt(1) } > 30000)
    }

    @Test fun noEmptyTimezoneAnywhere() {
        val empty = query("SELECT COUNT(*) FROM cities WHERE timezone IS NULL OR timezone = ''") { it.next(); it.getInt(1) }
        assertEquals(0, empty)
    }
}
