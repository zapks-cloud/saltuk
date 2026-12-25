package com.zapks.saltuk.feature.dhikr

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DhikrUiState(val data: DhikrData? = null, val content: ContentData? = null, val today: Map<String, Int> = emptyMap())

@HiltViewModel
class DhikrViewModel @Inject constructor(private val repo: DhikrRepository, handle: SavedStateHandle) : ViewModel() {
    private val itemId: String = handle["id"] ?: ""
    private val loaded = MutableStateFlow(DhikrUiState())
    init { viewModelScope.launch { loaded.value = loaded.value.copy(data = repo.dhikr(), content = repo.content()) } }
    val state: StateFlow<DhikrUiState> = combine(loaded, repo.today()) { l, t -> l.copy(today = t.associate { it.itemId to it.count }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DhikrUiState())
    fun setCount(id: String, n: Int) { viewModelScope.launch { repo.setCount(id, n) } }
    val id get() = itemId
}

private fun catTitle(c: DhikrCategory?, ar: Boolean) = c?.let { if (ar) it.titleAr.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleAr } } ?: ""

@Composable
private fun Empty(text: String) = Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant, textAlign = TextAlign.Center)
}

@Composable
private fun Row2(title: String, sub: String?, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp).heightIn(min = 40.dp), verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = OnSurface)
            if (!sub.isNullOrBlank()) Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = OnSurfaceVariant, maxLines = 2)
        }
    }
}

/** فئات الأذكار من dhikr.json. بلا ملف أو بلا عناصر تظهر رسالة فارغة. */
@Composable
fun DhikrCategoriesScreen(onBack: () -> Unit, onCategory: (String) -> Unit, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.dhikr_title), onBack) }, containerColor = Surface) { pad ->
        val d = st.data
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (d != null && d.items.isEmpty()) item { Empty(stringResource(R.string.dhikr_empty)) }
            if (d != null) {
                val cats = d.categories.filter { c -> d.items.any { it.categoryId == c.id } }
                items(cats, key = { it.id }) { c ->
                    val n = d.items.count { it.categoryId == c.id }
                    Row2(catTitle(c, ar), com.zapks.saltuk.ui.digits(stringResource(R.string.dhikr_count_items, n))) { onCategory(c.id) }
                }
            }
        }
    }
}

@Composable
fun DhikrListScreen(onBack: () -> Unit, onItem: (String) -> Unit, categoryId: String, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    val d = st.data
    Scaffold(topBar = { SaltukTopBar(catTitle(d?.categories?.firstOrNull { it.id == categoryId }, ar), onBack) }, containerColor = Surface) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            items(d?.items?.filter { it.categoryId == categoryId } ?: emptyList(), key = { it.id }) { it2 ->
                val done = st.today[it2.id] ?: 0
                Row2(it2.textAr, com.zapks.saltuk.ui.digits(stringResource(R.string.dhikr_progress_today, done, it2.repeat))) { onItem(it2.id) }
            }
        }
    }
}

/** شاشة العدّاد: مساحة لمس كبيرة، اهتزاز خفيف، إعادة تعيين، وحفظ تقدم اليوم في Room. */
@Composable
fun DhikrCounterScreen(onBack: () -> Unit, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    val item = st.data?.items?.firstOrNull { it.id == vm.id }
    val view = LocalView.current
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.dhikr_counter_title), onBack) }, containerColor = Surface) { pad ->
        if (item == null) { Box(Modifier.padding(pad)) { Empty(stringResource(R.string.dhikr_not_found)) }; return@Scaffold }
        val count = st.today[item.id] ?: 0
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftCard {
                Text(item.textAr, style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content), color = OnSurface)
                if (item.transliteration.isNotBlank()) Text(item.transliteration, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = OnSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                val tr = if (ar) item.translationAr.ifBlank { item.translationEn } else item.translationEn.ifBlank { item.translationAr }
                if (tr.isNotBlank()) Text(tr, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), modifier = Modifier.padding(top = 8.dp))
                Text(stringResource(R.string.dhikr_source, item.source), style = MaterialTheme.typography.labelMedium, color = Primary, modifier = Modifier.padding(top = 8.dp))
            }
            Surface(
                Modifier.size(220.dp).clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    vm.setCount(item.id, count + 1)
                }, shape = CircleShape, color = if (count >= item.repeat) PrimaryContainer else Primary
            ) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(com.zapks.saltuk.ui.digits(count), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text("/ " + com.zapks.saltuk.ui.digits(item.repeat), style = MaterialTheme.typography.titleLarge, color = OnPrimaryContainer)
                }
            }
            Text(stringResource(R.string.dhikr_tap_hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            SecondaryButton(stringResource(R.string.dhikr_reset), Icons.Filled.Refresh, onClick = { vm.setCount(item.id, 0) })
        }
    }
}

/** المحتوى الديني: مقالات ودروس قصيرة من content.json، المصدر والمؤلف ظاهران لكل عنصر. */
@Composable
fun ContentListScreen(onBack: () -> Unit, onItem: (String) -> Unit, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    val c = st.content
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.content_title), onBack) }, containerColor = Surface) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (c != null && c.items.isEmpty()) item { Empty(stringResource(R.string.content_empty)) }
            if (c != null) {
                val cats = c.categories.filter { cat -> c.items.any { it.categoryId == cat.id } }
                cats.forEach { cat ->
                    item(key = "h_" + cat.id) { SectionLabel(catTitle(cat, ar)) }
                    items(c.items.filter { it.categoryId == cat.id }, key = { it.id }) { it2 ->
                        Row2(if (ar) it2.titleAr.ifBlank { it2.titleEn } else it2.titleEn.ifBlank { it2.titleAr }, it2.author) { onItem(it2.id) }
                    }
                }
                val uncategorized = c.items.filter { i -> c.categories.none { it.id == i.categoryId } }
                items(uncategorized, key = { "u_" + it.id }) { it2 -> Row2(if (ar) it2.titleAr.ifBlank { it2.titleEn } else it2.titleEn.ifBlank { it2.titleAr }, it2.author) { onItem(it2.id) } }
            }
        }
    }
}

@Composable
fun ContentDetailScreen(onBack: () -> Unit, itemId: String, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    val it2 = st.content?.items?.firstOrNull { it.id == itemId }
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.content_title), onBack) }, containerColor = Surface) { pad ->
        if (it2 == null) { Box(Modifier.padding(pad)) { Empty(stringResource(R.string.content_not_found)) }; return@Scaffold }
        val title = if (ar) it2.titleAr.ifBlank { it2.titleEn } else it2.titleEn.ifBlank { it2.titleAr }
        val body = if (ar) it2.bodyAr.ifBlank { it2.bodyEn } else it2.bodyEn.ifBlank { it2.bodyAr }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content), color = OnSurface)
            Text(body, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content), color = OnSurface)
            SoftCard {
                Text(stringResource(R.string.content_author, it2.author), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.content_source, it2.source), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
