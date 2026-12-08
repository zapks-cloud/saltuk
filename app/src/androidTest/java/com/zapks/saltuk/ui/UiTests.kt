package com.zapks.saltuk.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zapks.saltuk.qa.SampleBanner
import com.zapks.saltuk.ui.theme.SaltukTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BottomNavLabelsTest {
    @get:Rule val rule = createComposeRule()

    private fun check(fontScale: Float) {
        rule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                SaltukTheme { MainNavigationBar(current = "home", onNavigate = {}) }
            }
        }
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        listOf(com.zapks.saltuk.R.string.nav_tab_prayer, com.zapks.saltuk.R.string.nav_tab_timetable, com.zapks.saltuk.R.string.nav_tab_questions,
            com.zapks.saltuk.R.string.nav_tab_more, com.zapks.saltuk.R.string.nav_tab_settings).forEach { id ->
            val node = rule.onNodeWithText(ctx.getString(id)).fetchSemanticsNode()
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            assertEquals(1, results.first().lineCount)
            assertFalse(results.first().didOverflowWidth)
        }
    }

    @Test fun singleLineAt100Percent() = check(1f)
    @Test fun singleLineAt200Percent() = check(2f)
}

@RunWith(AndroidJUnit4::class)
class SampleBannerTest {
    @get:Rule val rule = createComposeRule()

    @Test fun shownWhenPlaceholderLoadedInDebug() {
        rule.setContent { SaltukTheme { SampleBanner(hasPlaceholder = true, isDebug = true) } }
        rule.onNodeWithTag("sample_banner").assertIsDisplayed()
    }
    @Test fun absentWithoutPlaceholder() {
        rule.setContent { SaltukTheme { SampleBanner(hasPlaceholder = false, isDebug = true) } }
        rule.onNodeWithTag("sample_banner").assertDoesNotExist()
    }
    @Test fun absentInRelease() {
        rule.setContent { SaltukTheme { SampleBanner(hasPlaceholder = true, isDebug = false) } }
        rule.onNodeWithTag("sample_banner").assertDoesNotExist()
    }
}
