package com.zapks.saltuk.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zapks.saltuk.R
import com.zapks.saltuk.feature.P2Routes
import com.zapks.saltuk.feature.phase2Graph
import com.zapks.saltuk.qa.QaRoutes
import com.zapks.saltuk.qa.qaGraph
import com.zapks.saltuk.ui.screens.*
import com.zapks.saltuk.ui.theme.*

internal object Routes {
    const val SPLASH = "splash"; const val ONBOARDING = "onboarding"; const val CITIES = "cities"
    const val HOME = "home"; const val TIMETABLE = "timetable"; const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"; const val ABOUT = "about"; const val PERMISSIONS = "permissions"
    const val UPDATE = "update"; const val ERROR = "error"; const val REFRESH = "refresh"
}

private fun NavHostController.toHomeClearing() = navigate(Routes.HOME) { popUpTo(0) { inclusive = true } }

/** التبويبات الخمسة بالترتيب (من اليمين لليسار في الواجهة العربية)، أيقونة ممتلئة للمحدد ومحدّدة لغيره. */
internal fun mainTabs(): List<Triple<String, Int, Pair<ImageVector, ImageVector>>> = listOf(
    Triple(Routes.HOME, R.string.nav_tab_prayer, Icons.Filled.Schedule to Icons.Outlined.Schedule),
    Triple(Routes.TIMETABLE, R.string.nav_tab_timetable, Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
    Triple(QaRoutes.HOME, R.string.nav_tab_questions, Icons.Filled.QuestionAnswer to Icons.Outlined.QuestionAnswer),
    Triple(P2Routes.MORE, R.string.nav_tab_more, Icons.Filled.MoreHoriz to Icons.Outlined.MoreHoriz),
    Triple(Routes.SETTINGS, R.string.nav_tab_settings, Icons.Filled.Settings to Icons.Outlined.Settings)
)

/** الشريط السفلي: خمس تبويبات بتسميات من سطر واحد (مستخرج ليُختبر مستقلاً). */
@Composable
fun MainNavigationBar(current: String?, onNavigate: (String) -> Unit) {
    NavigationBar(containerColor = DarkCard) {
        mainTabs().forEach { (r, label, icons) ->
            NavigationBarItem(
                selected = current == r,
                onClick = { onNavigate(r) },
                icon = { Icon(if (current == r) icons.first else icons.second, null) },
                // تسمية من كلمة واحدة، سطر واحد دائماً، والحذف بنقاط هو الحل الأخير فقط
                label = { Text(stringResource(label), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DarkCard, selectedTextColor = Color.White,
                    indicatorColor = Gold, unselectedIconColor = OnDarkMuted, unselectedTextColor = OnDarkMuted
                )
            )
        }
    }
}

/** الملاحة بين الشاشات الإحدى عشرة، مع شريط سفلي لثلاث شاشات رئيسية. */
@Composable
fun SaltukNav(openUpdate: Boolean = false) {
    val nav = rememberNavController()
    val route by nav.currentBackStackEntryAsState()
    val current = route?.destination?.route
    val tabs = mainTabs()
    Scaffold(
        containerColor = Surface,
        bottomBar = {
            if (tabs.any { it.first == current }) {
                MainNavigationBar(current) { r -> nav.navigate(r) { popUpTo(Routes.HOME); launchSingleTop = true } }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = Routes.SPLASH, modifier = Modifier.padding(if (tabs.any { it.first == current }) pad else androidx.compose.foundation.layout.PaddingValues())) {
            composable(Routes.SPLASH) {
                SplashScreen(onDone = { has ->
                    nav.navigate(if (has) Routes.HOME else Routes.ONBOARDING) { popUpTo(Routes.SPLASH) { inclusive = true } }
                    // جاء من إشعار التحديث: افتح صفحة التحديث مباشرة
                    if (has && openUpdate) nav.navigate(Routes.UPDATE)
                })
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = { nav.toHomeClearing() }, onSearchCity = { nav.navigate(Routes.CITIES) })
            }
            composable(Routes.CITIES) { CityScreen(onBack = { nav.popBackStack() }, onSelected = { nav.toHomeClearing() }) }
            composable(Routes.HOME) {
                HomeScreen(onChangeCity = { nav.navigate(Routes.CITIES) }, onRefresh = { nav.navigate(Routes.REFRESH) },
                    onNoCity = { nav.navigate(Routes.ERROR) { popUpTo(0) { inclusive = true } } })
                // فحص التحديث عند دخول التطبيق، ونافذة «ما الجديد» بعد التحديث
                StartupUpdateCheck()
                WhatsNewCheck()
            }
            composable(Routes.TIMETABLE) { TimetableScreen(onNoCity = { nav.navigate(Routes.ERROR) { popUpTo(0) { inclusive = true } } }) }
            composable(Routes.SETTINGS) {
                SettingsScreen(onPermissions = { nav.navigate(Routes.PERMISSIONS) },
                    onRefresh = { nav.navigate(Routes.REFRESH) }, onUpdate = { nav.navigate(Routes.UPDATE) }, onAbout = { nav.navigate(Routes.ABOUT) },
                    onAdhan = { nav.navigate(com.zapks.saltuk.feature.P2Routes.ADHAN) }, onReminder = { nav.navigate(com.zapks.saltuk.feature.P2Routes.REMINDER) })
            }
            qaGraph(nav)
            phase2Graph(nav)
            composable(Routes.UPDATE) { UpdateScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.PERMISSIONS) { PermissionsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.REFRESH) { RefreshScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.ERROR) { ErrorScreen(onManual = { nav.navigate(Routes.CITIES) }, onDone = { nav.toHomeClearing() }) }
        }
    }
}
