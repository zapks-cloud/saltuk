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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

@Composable
private fun EmptyState(
    text: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    hint: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.SearchOff
) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = Outline, modifier = Modifier.size(48.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant, textAlign = TextAlign.Center)
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MutedText, textAlign = TextAlign.Center)
        if (action != null && onAction != null) SecondaryButton(action, onClick = onAction)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)) {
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
                IconButton(onClick = onBookmarks) { Icon(Icons.Filled.Bookmarks, stringResource(R.string.qa_bookmarks_title), tint = Primary) }
            })
        }, containerColor = Surface
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            item {
                Surface(
                    Modifier.fillMaxWidth().padding(Spacing.page).heightIn(min = 52.dp).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onSearch).testTag("qa_search_field"),
                    shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)
                ) {
                    Row(Modifier.padding(horizontal = Spacing.page), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Search, null, tint = Outline)
                        Text(stringResource(R.string.qa_search_hint), color = Outline, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                // سطر واحد بدل بطاقتين كبيرتين تأخذان مساحة بلا فائدة
                Text(
                    digits(androidx.compose.ui.res.pluralStringResource(R.plurals.qa_home_count_pl, st.total, st.total, digits(st.tree.size))),
                    Modifier.padding(horizontal = Spacing.page, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant
                )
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
            shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)
        ) {
            Row(Modifier.padding(horizontal = Spacing.page), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(categoryTitle(node.cat, ar), Modifier.weight(1f), style = contentStyle(MaterialTheme.typography.titleMedium), color = OnSurface)
                CountChip(node.count)
                if (hasKids) Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Primary)
            }
        }
        if (open && hasKids) {
            Text(
                stringResource(R.string.qa_view_all, categoryTitle(node.cat, ar)),
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onCategory(node.cat.id) }.padding(horizontal = Spacing.page, vertical = 12.dp),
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
    // الحقل نفسه، يأخذ التركيز فور فتح الشاشة
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.qa_search_title), onBack) }, containerColor = Surface) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (st.sample) item { SampleBanner() }
            item {
                OutlinedTextField(
                    value = q, onValueChange = vm::setQuery, singleLine = true, shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.page).focusRequester(focus).testTag("qa_search_input"),
                    placeholder = { Text(stringResource(R.string.qa_search_hint)) },
                    trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.qa_clear)) } }
                )
            }
            item { MadhabFilterRow(st.madhab, vm::setMadhab); Spacer(Modifier.height(8.dp)) }
            if (!st.searched) {
                items(st.tree, key = { it.cat.id }) { CategoryRow(it, ar, onCategory) }
            } else if (st.results.isEmpty()) {
                item {
                    // حالة «لا نتائج» تذكر نص البحث وتقترح مسحه
                    EmptyState(
                        stringResource(R.string.qa_no_results_for, q.ifBlank { st.query }),
                        stringResource(R.string.qa_clear_search), { vm.setQuery("") }
                    )
                }
            } else {
                item { Text(com.zapks.saltuk.ui.digits(stringResource(R.string.qa_results_count, st.results.size)), Modifier.padding(horizontal = Spacing.page, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant) }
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
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.page, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(sel == null, { vm.choose(null) }, label = { Text(stringResource(R.string.qa_filter_all)) })
                    st.children.forEach { c ->
                        FilterChip(sel == c.cat.id, { vm.choose(c.cat.id) }, label = { Text(categoryTitle(c.cat, ar) + " (" + digits(c.count) + ")") })
                    }
                }
            }
            item {
                val shown = categoryTitle(st.titles[sel ?: ""] ?: st.category, ar)
                Text(com.zapks.saltuk.ui.digits(androidx.compose.ui.res.pluralStringResource(R.plurals.qa_showing_pl, st.questions.size, st.questions.size, shown)), Modifier.padding(horizontal = Spacing.page, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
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
private fun TextCard(label: String, picked: PickedText, ar: Boolean, modifier: Modifier = Modifier, container: Color = MaterialTheme.colorScheme.surfaceContainer) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = container, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Primary)
            if (picked.isArabicFallback) Text(stringResource(R.string.qa_arabic_fallback), style = MaterialTheme.typography.labelSmall, color = Outline)
            Text(picked.text, style = contentStyle(), color = OnSurface)
        }
    }
}

/** شاشة السؤال بالترتيب: سؤال، جواب مختصر، تفصيل، مصدر ومراجع، مقارنة المذاهب، أسئلة ذات صلة، تنبيه ثابت. */
@Composable
fun QaQuestionScreen(onBack: () -> Unit, onQuestion: (String) -> Unit, vm: QaQuestionViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ar = isArabic()
    val ctx = LocalContext.current
    val q = st.q
    var scale by rememberSaveable { mutableStateOf(1f) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            SaltukTopBar(stringResource(R.string.qa_question_title), onBack, actions = {
                if (q != null) {
                    // حجم النص: ثلاث درجات داخل شاشة السؤال
                    IconButton(onClick = { scale = when (scale) { 1f -> 1.15f; 1.15f -> 1.3f; else -> 1f } }) {
                        Icon(Icons.Filled.FormatSize, stringResource(R.string.qa_text_size), tint = Primary)
                    }
                    IconButton(onClick = {
                        vm.toggle(!st.bookmarked)
                        scope.launch {
                            snack.showSnackbar(ctx.getString(if (st.bookmarked) R.string.qa_bookmark_removed else R.string.qa_bookmark_added))
                        }
                    }) {
                        Icon(if (st.bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            stringResource(if (st.bookmarked) R.string.qa_bookmark_remove else R.string.qa_bookmark_add), tint = Primary)
                    }
                    IconButton(onClick = {
                        val short = pickText(q.answerShortAr, q.answerShortEn, ar)?.text.orEmpty()
                        val src = listOf(q.sourceTitle, q.sourceReference).filter { it.isNotBlank() }.joinToString(" - ")
                        // حالة المراجعة تُذكر دائماً: «غير مراجَع» جزء من النص المشترك
                        val review = when (val b = reviewBadge(q.reviewer, q.reviewedDate, q.placeholder)) {
                            is ReviewBadge.Reviewed -> ctx.getString(R.string.qa_reviewed_by, b.reviewer, b.date)
                            else -> ctx.getString(R.string.qa_unreviewed_badge)
                        }
                        val text = listOf(questionTitle(q, ar), short, src, review, ctx.getString(R.string.qa_note))
                            .filter { it.isNotBlank() }.joinToString("\n\n")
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
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, base.fontScale * scale)) {
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (st.sample) SampleBanner()
            Column(Modifier.padding(horizontal = Spacing.page), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.madhabList().forEach { MadhabBadge(it) }
                }
                Text(questionTitle(q, ar), style = contentStyle(MaterialTheme.typography.headlineSmall), color = OnSurface)
                val path = pathText(q, st.titles, ar)
                if (path.isNotBlank()) Text(path, style = contentStyle(MaterialTheme.typography.bodySmall), color = AccessibleTeal)
                if (short != null) TextCard(stringResource(R.string.qa_short_answer), short, ar, container = SecondaryContainer.copy(alpha = 0.5f))
                // الشارة أعلى الجواب: «غير مراجَع» أو اسم المراجع وتاريخه
                ReviewLine(q)
            }
            // بطاقة لكل مذهب عند وجود أجوبة منفصلة، وإلا بطاقة واحدة (عام أو المذهب المذكور)
            Column(Modifier.padding(horizontal = Spacing.page), verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                if (answers.isNotEmpty()) {
                    Text(stringResource(R.string.qa_compare_title), style = MaterialTheme.typography.titleMedium, color = AccessibleTeal)
                    if (detail != null) AnswerCard(generalTitle(q), detail, null, q.sourceTitle, q.sourceReference, ar)
                    answers.forEach { a ->
                        val detailText = pickText(a.answerDetailAr, a.answerDetailEn, ar)
                        val shortText = pickText(a.answerShortAr, a.answerShortEn, ar)
                        // بطاقة بلا نص جواب لا تُعرض
                        if (detailText != null || shortText != null) {
                            AnswerCard(
                                madhabLabel(a.madhab), detailText ?: shortText,
                                shortText.takeIf { a.answerDetailAr.isNotBlank() || a.answerDetailEn.isNotBlank() },
                                a.sourceTitle, a.sourceReference, ar
                            )
                        }
                    }
                } else if (detail != null || q.sourceTitle.isNotBlank() || q.sourceReference.isNotBlank()) {
                    AnswerCard(generalTitle(q), detail, null, q.sourceTitle, q.sourceReference, ar)
                }
            }
            if (st.related.isNotEmpty()) {
                Text(stringResource(R.string.qa_related), Modifier.padding(horizontal = Spacing.page), style = MaterialTheme.typography.titleMedium, color = Primary)
                st.related.forEach { r -> QuestionCard(r, st.titles, ar, null, null, { onQuestion(r.id) }) }
            }
            // إبلاغ عن خطأ: يفتح مسودة بريد فيها معرّف السؤال ونصه
            OutlinedButton(
                onClick = {
                    val body = ctx.getString(R.string.qa_report_body, q.id, questionTitle(q, ar))
                    val draft = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:"))
                        .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.qa_report_subject))
                        .putExtra(Intent.EXTRA_TEXT, body)
                    runCatching { ctx.startActivity(draft) }
                },
                modifier = Modifier.padding(horizontal = Spacing.page).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.Flag, null, Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.qa_report))
            }
            Text(
                stringResource(R.string.qa_note) + if (!ar) "\n" + stringResource(R.string.qa_note_en) else "",
                Modifier.padding(horizontal = Spacing.page), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant
            )
        }
        }
    }
}

/**
 * عنوان بطاقة الجواب العام: «الجواب» فقط.
 * أسماء المذاهب تظهر في الشرائح أعلى السؤال، فلا تتكرر في رأس البطاقة.
 */
@Composable
private fun generalTitle(q: QuestionEntity): String = stringResource(R.string.qa_answer)

/** بطاقة جواب واحدة: اسم المذهب في الرأس ثم الجواب ثم المصدر. الحقول الفارغة تُخفى، ولا يُعلَّم مذهب بأنه الصحيح. */
@Composable
private fun AnswerCard(title: String, main: PickedText?, lead: PickedText?, sourceTitle: String, sourceReference: String, ar: Boolean) {
    val src = parseSource(sourceReference)
    val ctx = LocalContext.current
    if (main == null && lead == null && sourceTitle.isBlank() && src.text.isBlank() && src.httpsUrl == null) return
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant)) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            // لا بطاقة جواب فارغة: عند غياب نص الجواب تصير البطاقة بطاقة مصدر فقط
            val hasAnswer = main != null || lead != null
            Text(
                if (hasAnswer) title else stringResource(R.string.qa_source),
                style = MaterialTheme.typography.titleMedium, color = AccessibleTeal
            )
            if (lead != null) Text(lead.text, style = contentStyle(MaterialTheme.typography.titleSmall), color = OnSurface)
            if (main != null) {
                // الجواب المفصّل قسم قابل للطي، ويظهر فقط عندما تكون البيانات فيه
                var open by rememberSaveable { mutableStateOf(false) }
                if (lead != null) {
                    TextButton(onClick = { open = !open }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(if (open) R.string.qa_hide_detail else R.string.qa_detailed_answer))
                    }
                }
                if (lead == null || open) {
                    if (main.isArabicFallback) Text(stringResource(R.string.qa_arabic_fallback), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                    Text(main.text, style = contentStyle(), color = OnSurface)
                }
            }
            if (sourceTitle.isNotBlank() || src.text.isNotBlank() || src.httpsUrl != null) {
                if (hasAnswer) {
                    HorizontalDivider(color = OutlineVariant)
                    Text(stringResource(R.string.qa_source), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                }
                // عنوان المصدر كاملاً بلا اقتطاع وبحجم 14sp على الأقل
                if (sourceTitle.isNotBlank()) Text(sourceTitle, style = contentStyle(MaterialTheme.typography.bodyMedium), color = OnSurface)
                if (src.text.isNotBlank()) Text(src.text, style = contentStyle(MaterialTheme.typography.bodyMedium), color = OnSurfaceVariant)
                if (src.httpsUrl != null) {
                    OutlinedButton(
                        onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(src.httpsUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.s))
                        Text(stringResource(R.string.qa_open_source))
                    }
                }
            }
        }
    }
}

/** سطر المراجعة: الشارة وحدها، مع المراجع والتاريخ كنص عادي (14sp) عند وجودهما. */
@Composable
private fun ReviewLine(q: QuestionEntity) {
    val badge = reviewBadge(q.reviewer, q.reviewedDate, q.placeholder)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ReviewBadgeView(badge)
        if (badge is ReviewBadge.Reviewed) {
            Text(stringResource(R.string.qa_reviewer) + ": " + badge.reviewer, style = MaterialTheme.typography.bodyMedium, color = OnSurface)
            Text(stringResource(R.string.qa_reviewed_date) + ": " + digits(badge.date), style = MaterialTheme.typography.bodyMedium, color = OnSurface)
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
            // لا مرشّحات مذهب حين لا توجد أسئلة محفوظة
            if (rows.isNotEmpty()) item { MadhabFilterRow(st.madhab, vm::setMadhab); Spacer(Modifier.height(8.dp)) }
            if (rows.isEmpty()) item {
                EmptyState(
                    stringResource(R.string.qa_bookmarks_empty),
                    stringResource(R.string.qa_browse), onSearch,
                    hint = stringResource(R.string.qa_bookmarks_empty_hint),
                    icon = Icons.Filled.BookmarkBorder
                )
            }
            items(rows, key = { it.q.id }) { r ->
                QuestionCard(r.q, st.titles, ar, true, { vm.remove(r.q.id) }, { onQuestion(r.q.id) },
                    footer = savedAgoText(r.savedAt))
            }
        }
    }
}
