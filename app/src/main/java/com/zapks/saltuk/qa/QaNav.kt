package com.zapks.saltuk.qa

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

/** مسارات وحدة الأسئلة والأجوبة. للدمج: استدعِ qaGraph(nav) داخل NavHost. */
object QaRoutes {
    const val HOME = "qa"
    const val SEARCH = "qa/search"
    const val BOOKMARKS = "qa/bookmarks"
    const val CATEGORY = "qa/category/{id}"
    const val QUESTION = "qa/question/{id}"
    fun category(id: String) = "qa/category/${android.net.Uri.encode(id)}"
    fun question(id: String) = "qa/question/${android.net.Uri.encode(id)}"
}

fun NavGraphBuilder.qaGraph(nav: NavHostController) {
    composable(QaRoutes.HOME) {
        QaCategoriesScreen(onSearch = { nav.navigate(QaRoutes.SEARCH) }, onBookmarks = { nav.navigate(QaRoutes.BOOKMARKS) },
            onCategory = { nav.navigate(QaRoutes.category(it)) })
    }
    composable(QaRoutes.SEARCH) {
        QaSearchScreen(onBack = { nav.popBackStack() }, onQuestion = { nav.navigate(QaRoutes.question(it)) }, onCategory = { nav.navigate(QaRoutes.category(it)) })
    }
    composable(QaRoutes.CATEGORY, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
        QaCategoryScreen(onBack = { nav.popBackStack() }, onSearch = { nav.navigate(QaRoutes.SEARCH) }, onQuestion = { nav.navigate(QaRoutes.question(it)) })
    }
    composable(QaRoutes.QUESTION, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
        QaQuestionScreen(onBack = { nav.popBackStack() }, onQuestion = { nav.navigate(QaRoutes.question(it)) })
    }
    composable(QaRoutes.BOOKMARKS) {
        QaBookmarksScreen(onBack = { nav.popBackStack() }, onSearch = { nav.navigate(QaRoutes.SEARCH) }, onQuestion = { nav.navigate(QaRoutes.question(it)) })
    }
}
