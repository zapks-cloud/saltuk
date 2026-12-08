package com.zapks.saltuk.feature

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zapks.saltuk.R
import com.zapks.saltuk.feature.dhikr.*
import com.zapks.saltuk.feature.mosques.MosquesScreen
import com.zapks.saltuk.feature.settings.Phase2SettingsScreen
import com.zapks.saltuk.ui.SaltukTopBar
import com.zapks.saltuk.ui.SoftCard
import com.zapks.saltuk.ui.IconBadge
import com.zapks.saltuk.ui.theme.*

/** مسارات المرحلة الثانية. للدمج: استدعِ phase2Graph(nav) داخل NavHost. */
object P2Routes {
    const val MORE = "more"
    const val SETTINGS = "p2/settings"
    const val DHIKR = "p2/dhikr"
    const val DHIKR_CAT = "p2/dhikr/cat/{id}"
    const val DHIKR_COUNTER = "p2/dhikr/counter/{id}"
    const val CONTENT = "p2/content"
    const val CONTENT_ITEM = "p2/content/{id}"
    const val MOSQUES = "p2/mosques"
    const val ADHAN = "p2/adhan"
    const val REMINDER = "p2/reminder"
    fun e(s: String) = android.net.Uri.encode(s)
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    SoftCard(Modifier.padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(icon)
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = Outline)
        }
    }
}

/** تبويب "المزيد": مدخل ميزات المرحلة الثانية. تظهر كل ميزة بحسب مفتاحها في FeatureFlags. */
@Composable
fun MoreScreen(nav: NavHostController) {
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.nav_more)) }, containerColor = Surface) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MoreRow(Icons.Filled.Campaign, stringResource(R.string.adhan_page_title)) { nav.navigate(P2Routes.ADHAN) }
            MoreRow(Icons.Filled.NotificationsActive, stringResource(R.string.rem_page_title)) { nav.navigate(P2Routes.REMINDER) }
            MoreRow(Icons.Filled.Tune, stringResource(R.string.p2_settings_title)) { nav.navigate(P2Routes.SETTINGS) }
            if (FeatureFlags.DHIKR) {
                MoreRow(Icons.Filled.TouchApp, stringResource(R.string.dhikr_title)) { nav.navigate(P2Routes.DHIKR) }
                MoreRow(Icons.Filled.MenuBook, stringResource(R.string.content_title)) { nav.navigate(P2Routes.CONTENT) }
            }
            if (FeatureFlags.MOSQUES) MoreRow(Icons.Filled.Mosque, stringResource(R.string.mosques_title)) { nav.navigate(P2Routes.MOSQUES) }
        }
    }
}

fun NavGraphBuilder.phase2Graph(nav: NavHostController) {
    composable(P2Routes.MORE) { MoreScreen(nav) }
    composable(P2Routes.SETTINGS) { Phase2SettingsScreen(onBack = { nav.popBackStack() }) }
    composable(P2Routes.DHIKR) { DhikrCategoriesScreen(onBack = { nav.popBackStack() }, onCategory = { nav.navigate("p2/dhikr/cat/" + P2Routes.e(it)) }) }
    composable(P2Routes.DHIKR_CAT, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
        DhikrListScreen(onBack = { nav.popBackStack() }, onItem = { nav.navigate("p2/dhikr/counter/" + P2Routes.e(it)) }, categoryId = e.arguments?.getString("id").orEmpty())
    }
    composable(P2Routes.DHIKR_COUNTER, arguments = listOf(navArgument("id") { type = NavType.StringType })) { DhikrCounterScreen(onBack = { nav.popBackStack() }) }
    composable(P2Routes.CONTENT) { ContentListScreen(onBack = { nav.popBackStack() }, onItem = { nav.navigate("p2/content/" + P2Routes.e(it)) }) }
    composable(P2Routes.CONTENT_ITEM, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
        ContentDetailScreen(onBack = { nav.popBackStack() }, itemId = e.arguments?.getString("id").orEmpty())
    }
    composable(P2Routes.ADHAN) { com.zapks.saltuk.ui.screens.AdhanSettingsScreen(onBack = { nav.popBackStack() }) }
    composable(P2Routes.REMINDER) { com.zapks.saltuk.ui.screens.ReminderSettingsScreen(onBack = { nav.popBackStack() }) }
    composable(P2Routes.MOSQUES) { MosquesScreen(onBack = { nav.popBackStack() }) }
}
