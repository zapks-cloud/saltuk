package com.zapks.saltuk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * نصوص الإصدار التي يراها المستخدم: لا رموز Markdown ولا مصطلحات برمجية،
 * وأسطر «ما الجديد» قصيرة ومحدودة.
 */
class ReleaseTextTest {

    private fun block(file: String, name: String): String? {
        val text = File("src/main/res/$file").readText()
        return Regex("<string-array name=\"$name\">(.*?)</string-array>", RegexOption.DOT_MATCHES_ALL)
            .find(text)?.groupValues?.get(1)
    }

    private fun items(file: String, name: String): List<String> =
        Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
            .findAll(block(file, name) ?: "").map { it.groupValues[1].trim() }.toList()

    @Test
    fun whatsNewHasNoMarkdownOrDeveloperTerms() {
        for (file in listOf("values/strings.xml", "values-ar/strings.xml")) {
            val body = block(file, "whatsnew_current")
            assertNotNull("whatsnew_current missing in $file", body)
            for (bad in listOf("#", "*", "`", "minResizeWidth", "resizeMode", "##")) {
                assertFalse("$file contains $bad", body!!.contains(bad))
            }
        }
    }

    @Test
    fun whatsNewIsAtMostThreeLines() {
        for (file in listOf("values/strings.xml", "values-ar/strings.xml")) {
            val lines = items(file, "whatsnew_current")
            assertTrue("$file has ${lines.size} lines", lines.size in 1..3)
            for (line in lines) assertTrue("$file has an empty line", line.isNotBlank())
        }
    }

    @Test
    fun arabicTimeFormatStringsExist() {
        val ar = File("src/main/res/values-ar/strings.xml").readText()
        for (key in listOf("set_time_format", "set_time_12", "set_time_24", "set_time_system")) {
            assertTrue("missing $key in Arabic", ar.contains("name=\"$key\""))
        }
    }
}
