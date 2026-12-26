package com.zapks.saltuk.feature.dhikr

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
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

/** صف ذكر في القائمة: أربعة أسطر ثم «المزيد»، والضغط على الصف يفتح العدّاد. */
@Composable
private fun DhikrRow(text: String, sub: String, onClick: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val long = text.length > 120
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content), color = OnSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis
            )
            if (long) {
                Text(
                    stringResource(if (expanded) R.string.dhikr_less else R.string.dhikr_more),
                    style = MaterialTheme.typography.labelLarge, color = AccessibleTeal,
                    modifier = Modifier.clickable { expanded = !expanded }.padding(vertical = 4.dp)
                )
            }
            Text(sub, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), color = OnSurfaceVariant)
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
                    Row2(catTitle(c, ar), com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.dhikr_items_pl, n, n))) { onCategory(c.id) }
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
                val mark = if (done >= it2.repeat) " ✓" else ""
                DhikrRow(it2.textAr, com.zapks.saltuk.ui.digits(stringResource(R.string.dhikr_progress_today, done, it2.repeat)) + mark) { onItem(it2.id) }
            }
        }
    }
}

/**
 * شاشة العدّاد: النص في مساحته القابلة للتمرير والعدّاد مثبّت أسفل الشاشة،
 * يتوقف عند الهدف (لا يزيد عنه)، ويعلن الحالة المكتملة ثم يقترح «التالي».
 */
@Composable
fun DhikrCounterScreen(onBack: () -> Unit, onNext: ((String) -> Unit)? = null, vm: DhikrViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState(); val ar = isArabic()
    val item = st.data?.items?.firstOrNull { it.id == vm.id }
    val view = LocalView.current
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.dhikr_counter_title), onBack) }, containerColor = Surface) { pad ->
        if (item == null) { Box(Modifier.padding(pad)) { Empty(stringResource(R.string.dhikr_not_found)) }; return@Scaffold }
        val count = st.today[item.id] ?: 0
        val target = item.repeat.coerceAtLeast(1)
        val done = count >= target
        // موضع الذكر بين أذكار تصنيفه، وسطر «3 من 24»
        val siblings = st.data?.items?.filter { it.categoryId == item.categoryId } ?: emptyList()
        val index = siblings.indexOfFirst { it.id == item.id }
        val nextId = siblings.getOrNull(index + 1)?.id
        var confirmReset by remember { mutableStateOf(false) }
        val a11y = stringResource(R.string.dhikr_counter_a11y) + " " + digits(count) + " / " + digits(target)
        // الشاشة تبقى مضاءة ما دام العدّاد مفتوحاً
        DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
        Column(Modifier.padding(pad).fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // منطقة النص: تمرير مع تلاشٍ سفلي خفيف يدل على وجود بقية
            Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftCard {
                    // درجة أصغر من صفحة الأذكار: نص الذكر يُقرأ مع العدّاد في شاشة واحدة
                    Text(item.textAr, style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content, lineHeight = 32.sp), color = OnSurface)
                    if (item.transliteration.isNotBlank()) Text(item.transliteration, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = OnSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    val tr = if (ar) item.translationAr.ifBlank { item.translationEn } else item.translationEn.ifBlank { item.translationAr }
                    if (tr.isNotBlank()) Text(tr, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), modifier = Modifier.padding(top = 8.dp))
                    Text(stringResource(R.string.dhikr_source, item.source), style = MaterialTheme.typography.labelMedium, color = Primary, modifier = Modifier.padding(top = 8.dp))
                }
                if (siblings.size > 1) Text(stringResource(R.string.dhikr_position, digits(index + 1), digits(siblings.size)), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
            }
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Surface)))
            )
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                Modifier.size(200.dp)
                    .semantics { contentDescription = a11y }
                    .clickable {
                        if (!done) {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            vm.setCount(item.id, (count + 1).coerceAtMost(target))
                            if (count + 1 >= target) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        }
                    },
                shape = CircleShape, color = if (done) PrimaryContainer else Primary
            ) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (done) Icon(Icons.Filled.Check, null, tint = OnPrimaryContainer, modifier = Modifier.size(56.dp))
                    else Text(digits(count), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.dhikr_counter_of, digits(count), digits(target)), style = MaterialTheme.typography.titleLarge, color = if (done) OnPrimaryContainer else OnPrimaryContainer)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (done) stringResource(R.string.dhikr_completed) else stringResource(R.string.dhikr_tap_hint),
                style = MaterialTheme.typography.bodySmall, color = if (done) GoldLight else OnSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = CircleShape) {
                    Text(stringResource(R.string.dhikr_reset), color = Teal)
                }
                if (done && nextId != null && onNext != null) {
                    Button(onClick = { onNext(nextId) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = CircleShape) {
                        Text(stringResource(R.string.dhikr_next))
                    }
                }
            }
        }
        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text(stringResource(R.string.dhikr_reset_confirm_title), color = OnSurface) },
                text = { Text(stringResource(R.string.dhikr_reset_confirm_body), color = OnSurfaceVariant) },
                confirmButton = { TextButton(onClick = { confirmReset = false; vm.setCount(item.id, 0) }) { Text(stringResource(R.string.dhikr_reset)) } },
                dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.common_cancel)) } },
                containerColor = DarkCard
            )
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
                    item(key = "h_" + cat.id) { Box(Modifier.padding(horizontal = 16.dp)) { SectionLabel(catTitle(cat, ar)) } }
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
    var scale by rememberSaveable { mutableStateOf(1f) }
    // عنوان الشاشة: رقم الحديث عندما يكون العنصر من الأربعين، وإلا عنوان المجموعة
    val screenTitle = if (ar && it2 != null && it2.id.startsWith("hadith")) stringResource(R.string.content_hadith_title, digits(it2.id.filter { ch -> ch.isDigit() }))
        else stringResource(R.string.content_title)
    Scaffold(
        topBar = {
            SaltukTopBar(screenTitle, onBack, actions = {
                IconButton(onClick = { scale = when (scale) { 1f -> 1.15f; 1.15f -> 1.3f; else -> 1f } }) {
                    Icon(Icons.Filled.FormatSize, stringResource(R.string.qa_text_size), tint = Teal)
                }
            })
        }, containerColor = Surface
    ) { pad ->
        if (it2 == null) { Box(Modifier.padding(pad)) { Empty(stringResource(R.string.content_not_found)) }; return@Scaffold }
        val title = if (ar) it2.titleAr.ifBlank { it2.titleEn } else it2.titleEn.ifBlank { it2.titleAr }
        val body = if (ar) it2.bodyAr.ifBlank { it2.bodyEn } else it2.bodyEn.ifBlank { it2.bodyAr }
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, base.fontScale * scale)) {
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content), color = OnSurface)
            // 18sp وسطر 1.7 لقراءة مريحة، ويكبر مع تحكم الحجم
            Text(body, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content, fontSize = 18.sp, lineHeight = 30.6.sp), color = OnSurface)
            SoftCard {
                Text(stringResource(R.string.content_author, it2.author), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.content_source, it2.source), style = MaterialTheme.typography.bodyMedium)
            }
        }
        }
    }
}
