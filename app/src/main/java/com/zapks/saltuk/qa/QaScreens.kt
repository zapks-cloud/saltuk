package com.zapks.saltuk.qa

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

@Composable
private fun EmptyState(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.SearchOff, null, tint = Outline, modifier = Modifier.size(48.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant)
        if (action != null && onAction != null) SecondaryButton(action, onClick = onAction)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = Primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
        }
    }
}

private typealias Color = androidx.compose.ui.graphics.Color

/** الشاشة الرئيسية للأسئلة: شريط بحث وشجرة تصنيفات قابلة للتوسيع. */
@Composable
fun QaCategoriesScreen(onSearch: () -> Unit, onBookmarks: () -> Unit, onCategory: (String) -> Unit, vm: QaHomeViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ar = isArabic()
    Scaffold(
        topBar = {
            SaltukTopBar(stringResource(R.string.qa_title), actions = {
                IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.qa_search_title), tint = Primary) }
                IconButton(onClick = onBookmarks) { Icon(Icons.Filled.Bookmarks, stringResource(R.string.qa_bookmarks_title), tint = Primary) }
            })
        }, containerColor = Surface
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            item {
                Surface(
                    Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp).clickable(onClick = onSearch),
                    shape = CircleShape, color = Color.White, border = BorderStroke(1.dp, OutlineVariant)
                ) {
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Search, null, tint = Outline)
                        Text(stringResource(R.string.qa_search_hint), color = Outline, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(stringResource(R.string.qa_stat_questions), digits(st.total), Modifier.weight(1f))
                    StatCard(stringResource(R.string.qa_stat_categories), digits(st.tree.size), Modifier.weight(1f))
                }
            }
            if (!st.loading && st.tree.isEmpty()) item { EmptyState(stringResource(R.string.qa_empty_data)) }
            items(st.tree, key = { it.cat.id }) { node -> CategoryRow(node, ar, onCategory) }
        }
    }
}

@Composable
private fun CategoryRow(node: CategoryNode, ar: Boolean, onCategory: (String) -> Unit, depth: Int = 0) {
    var open by remember { mutableStateOf(false) }
    val hasKids = node.children.isNotEmpty()
    Column(Modifier.padding(start = (16 + depth * 16).dp, end = 16.dp, top = 6.dp)) {
        Surface(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { if (hasKids) open = !open else onCategory(node.cat.id) },
            shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)
        ) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(categoryTitle(node.cat, ar), Modifier.weight(1f), style = contentStyle(MaterialTheme.typography.titleMedium), color = OnSurface)
                CountChip(node.count)
                if (hasKids) Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Primary)
            }
        }
        if (open && hasKids) {
            Text(
                stringResource(R.string.qa_view_all, categoryTitle(node.cat, ar)),
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onCategory(node.cat.id) }.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge, color = Primary
            )
            node.children.forEach { CategoryRow(it, ar, onCategory, depth + 1) }
        }
    }
}

/** البحث: حقل، تصفية المذهب، ونتائج مرتبة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QaSearchScreen(onBack: () -> Unit, onQuestion: (String) -> Unit, onCategory: (String) -> Unit, vm: QaSearchViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val q by vm.queryText.collectAsState()
    val ar = isArabic()
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.qa_search_title), onBack) }, containerColor = Surface) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            item {
                OutlinedTextField(
                    value = q, onValueChange = vm::setQuery, singleLine = true, shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    placeholder = { Text(stringResource(R.string.qa_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.qa_clear)) } }
                )
            }
            item { MadhabFilterRow(st.madhab, vm::setMadhab); Spacer(Modifier.height(8.dp)) }
            if (!st.searched) {
                items(st.tree, key = { it.cat.id }) { CategoryRow(it, ar, onCategory) }
            } else if (st.results.isEmpty()) {
                item { EmptyState(stringResource(R.string.qa_no_results), stringResource(R.string.qa_browse)) { vm.setQuery("") } }
            } else {
                item { Text(com.zapks.saltuk.ui.digits(stringResource(R.string.qa_results_count, st.results.size)), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant) }
                items(st.results, key = { it.id }) { r -> QuestionCard(r, st.titles, ar, null, null, { onQuestion(r.id) }) }
            }
        }
    }
}

/** أسئلة تصنيف واحد مع شرائح التصنيفات الفرعية. */
@Composable
fun QaCategoryScreen(onBack: () -> Unit, onSearch: () -> Unit, onQuestion: (String) -> Unit, vm: QaCategoryViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val sel by vm.selected.collectAsState()
    val ar = isArabic()
    val title = categoryTitle(st.category, ar)
    Scaffold(
        topBar = { SaltukTopBar(title, onBack, actions = { IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.qa_search_title), tint = Primary) } }) },
        containerColor = Surface
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            if (st.children.isNotEmpty()) item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(sel == null, { vm.choose(null) }, label = { Text(stringResource(R.string.qa_filter_all)) })
                    st.children.forEach { c ->
                        FilterChip(sel == c.cat.id, { vm.choose(c.cat.id) }, label = { Text(categoryTitle(c.cat, ar) + " (" + digits(c.count) + ")") })
                    }
                }
            }
            item {
                val shown = categoryTitle(st.titles[sel ?: ""] ?: st.category, ar)
                Text(com.zapks.saltuk.ui.digits(stringResource(R.string.qa_showing, st.questions.size, shown)), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
            }
            if (st.questions.isEmpty()) item { EmptyState(stringResource(R.string.qa_empty_category)) }
            items(st.questions, key = { it.id }) { q ->
                val b = q.id in st.saved
                QuestionCard(q, st.titles, ar, b, { vm.toggle(q.id, !b) }, { onQuestion(q.id) })
            }
        }
    }
}

@Composable
private fun TextCard(label: String, picked: PickedText, ar: Boolean, modifier: Modifier = Modifier, container: Color = Color.White) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = container, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Primary)
            if (picked.isArabicFallback) Text(stringResource(R.string.qa_arabic_fallback), style = MaterialTheme.typography.labelSmall, color = Outline)
            Text(picked.text, style = contentStyle(), color = OnSurface)
        }
    }
}

@Composable
private fun SourceRow(label: String, value: String) {
    if (value.isBlank()) return // الحقول الفارغة تُخفى
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Outline)
        Text(value, style = contentStyle(MaterialTheme.typography.bodyMedium), color = OnSurface)
    }
}

/** شاشة السؤال بالترتيب: سؤال، جواب مختصر، تفصيل، مصدر ومراجع، مقارنة المذاهب، أسئلة ذات صلة، تنبيه ثابت. */
@Composable
fun QaQuestionScreen(onBack: () -> Unit, onQuestion: (String) -> Unit, vm: QaQuestionViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ar = isArabic()
    val ctx = LocalContext.current
    val q = st.q
    Scaffold(
        topBar = {
            SaltukTopBar(stringResource(R.string.qa_question_title), onBack, actions = {
                if (q != null) {
                    IconButton(onClick = { vm.toggle(!st.bookmarked) }) {
                        Icon(if (st.bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            stringResource(if (st.bookmarked) R.string.qa_bookmark_remove else R.string.qa_bookmark_add), tint = Primary)
                    }
                    IconButton(onClick = {
                        val short = pickText(q.answerShortAr, q.answerShortEn, ar)?.text.orEmpty()
                        val src = listOf(q.sourceTitle, q.sourceReference).filter { it.isNotBlank() }.joinToString(" - ")
                        val text = listOf(questionTitle(q, ar), short, src).filter { it.isNotBlank() }.joinToString("\n\n")
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                    }) { Icon(Icons.Filled.Share, stringResource(R.string.qa_share), tint = Primary) }
                }
            })
        }, containerColor = Surface
    ) { pad ->
        if (q == null) {
            if (st.loaded) Box(Modifier.padding(pad)) { EmptyState(stringResource(R.string.qa_not_found)) }
            return@Scaffold
        }
        var detailOpen by remember { mutableStateOf(false) }
        val short = pickText(q.answerShortAr, q.answerShortEn, ar)
        val detail = pickText(q.answerDetailAr, q.answerDetailEn, ar)
        val answers = remember(q.madhabAnswersJson) { QaJson.answersFromJson(q.madhabAnswersJson) }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (st.sample) SampleBanner()
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.madhabList().forEach { MadhabBadge(it) }
                    if (q.reviewStatus != "reviewed") UnreviewedBadge()
                }
                Text(questionTitle(q, ar), style = contentStyle(MaterialTheme.typography.headlineSmall), color = OnSurface)
                val path = pathText(q, st.titles, ar)
                if (path.isNotBlank()) Text(path, style = contentStyle(MaterialTheme.typography.bodySmall), color = Primary)
                if (short != null) TextCard(stringResource(R.string.qa_short_answer), short, ar, container = SecondaryContainer.copy(alpha = 0.5f))
                if (detail != null) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)) {
                        Column(Modifier.animateContentSize()) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { detailOpen = !detailOpen }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.qa_detailed_answer), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Primary)
                                Icon(if (detailOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Primary)
                            }
                            if (detailOpen) {
                                if (detail.isArabicFallback) Text(stringResource(R.string.qa_arabic_fallback), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelSmall, color = Outline)
                                Text(detail.text, Modifier.padding(16.dp), style = contentStyle(), color = OnSurface)
                            }
                        }
                    }
                }
                if (listOf(q.sourceTitle, q.sourceReference, q.reviewer, q.reviewedDate).any { it.isNotBlank() }) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.qa_source_card), style = MaterialTheme.typography.labelMedium, color = Primary)
                            SourceRow(stringResource(R.string.qa_source), q.sourceTitle)
                            SourceRow(stringResource(R.string.qa_reference), q.sourceReference)
                            SourceRow(stringResource(R.string.qa_madhab), q.madhabList().map { madhabLabel(it) }.joinToString("، "))
                            SourceRow(stringResource(R.string.qa_reviewer), q.reviewer)
                            SourceRow(stringResource(R.string.qa_reviewed_date), q.reviewedDate)
                        }
                    }
                }
            }
            if (answers.isNotEmpty()) {
                Text(stringResource(R.string.qa_compare_title), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium, color = Primary)
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    answers.forEach { a -> MadhabCard(a, ar) }
                }
            }
            if (st.related.isNotEmpty()) {
                Text(stringResource(R.string.qa_related), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium, color = Primary)
                st.related.forEach { r -> QuestionCard(r, st.titles, ar, null, null, { onQuestion(r.id) }) }
            }
            Text(
                stringResource(R.string.qa_note) + if (!ar) "\n" + stringResource(R.string.qa_note_en) else "",
                Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun MadhabCard(a: MadhabAnswer, ar: Boolean) {
    val short = pickText(a.answerShortAr, a.answerShortEn, ar)
    val detail = pickText(a.answerDetailAr, a.answerDetailEn, ar)
    Surface(Modifier.width(280.dp), shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MadhabBadge(a.madhab)
            if (short != null) Text(short.text, style = contentStyle(MaterialTheme.typography.titleSmall), color = OnSurface)
            if (detail != null) Text(detail.text, style = contentStyle(MaterialTheme.typography.bodyMedium), color = OnSurface)
            SourceRow(stringResource(R.string.qa_source), a.sourceTitle)
            SourceRow(stringResource(R.string.qa_reference), a.sourceReference)
        }
    }
}

/** المحفوظات: تصفية بالمذهب و"حُفظ منذ ...". */
@Composable
fun QaBookmarksScreen(onBack: () -> Unit, onSearch: () -> Unit, onQuestion: (String) -> Unit, vm: QaBookmarksViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ar = isArabic()
    val rows = st.rows.filter { st.madhab == null || st.madhab in it.q.madhabList() }
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.qa_bookmarks_title), onBack) }, containerColor = Surface) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            item { MadhabFilterRow(st.madhab, vm::setMadhab); Spacer(Modifier.height(8.dp)) }
            if (rows.isEmpty()) item { EmptyState(stringResource(R.string.qa_bookmarks_empty), stringResource(R.string.qa_search_title), onSearch) }
            items(rows, key = { it.q.id }) { r ->
                QuestionCard(r.q, st.titles, ar, true, { vm.remove(r.q.id) }, { onQuestion(r.q.id) },
                    footer = com.zapks.saltuk.ui.digits(stringResource(R.string.qa_saved_ago, relativeSaved(r.savedAt))))
            }
        }
    }
}
