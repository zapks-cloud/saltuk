package com.zapks.saltuk.ui

import org.junit.Assert.*
import org.junit.Test

class DigitFormatterTest {
    @Test fun westernKeepsLatin() { assertEquals("12:45 م", DigitFormatter.convert("12:45 م", DigitSystem.WESTERN)) }
    @Test fun westernConvertsEastern() { assertEquals("31 سؤال", DigitFormatter.convert("٣١ سؤال", DigitSystem.WESTERN)) }
    @Test fun easternConvertsLatin() { assertEquals("٠١:٢٣:٤٥", DigitFormatter.convert("01:23:45", DigitSystem.EASTERN)) }
    @Test fun lettersUntouched() { assertEquals("Fajr ٥", DigitFormatter.convert("Fajr 5", DigitSystem.EASTERN)) }
    @Test fun numbers() {
        assertEquals("1446", DigitFormatter.number(1446, DigitSystem.WESTERN))
        assertEquals("١٤٤٦", DigitFormatter.number(1446, DigitSystem.EASTERN))
    }
    @Test fun parseDefaultsToWestern() {
        assertEquals(DigitSystem.WESTERN, DigitSystem.parse(null))
        assertEquals(DigitSystem.WESTERN, DigitSystem.parse("junk"))
        assertEquals(DigitSystem.EASTERN, DigitSystem.parse("eastern"))
    }
}

class CityNameTest {
    private val lri = "\u2066"; private val pdi = "\u2069"
    @Test fun arabicNameInArabicUi() { assertEquals("الدار البيضاء", cityDisplayName("الدار البيضاء", "Casablanca", true)) }
    @Test fun fallbackIsLtrIsolated() { assertEquals(lri + "Smallville" + pdi, cityDisplayName(null, "Smallville", true)) }
    @Test fun blankArabicFallsBack() { assertEquals(lri + "X" + pdi, cityDisplayName("  ", "X", true)) }
    @Test fun englishUiUsesEnglish() { assertEquals("Casablanca", cityDisplayName("الدار البيضاء", "Casablanca", false)) }
    @Test fun altNameOnlyWhenDifferent() {
        assertEquals(lri + "Casablanca" + pdi, cityAltName("الدار البيضاء", "Casablanca", true))
        assertEquals("", cityAltName(null, "Smallville", true))
    }
}
