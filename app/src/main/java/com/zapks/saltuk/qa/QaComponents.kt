package com.zapks.saltuk.qa

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.Verified
import com.zapks.saltuk.ui.digits
import com.zapks.saltuk.ui.chevronForward
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.theme.*

/** نمط نص البيانات: اتجاه النص يتبع المحتوى لمعالجة العربي والإنجليزي المختلطين. */
@Composable
fun contentStyle(base: TextStyle = MaterialTheme.typography.bodyLarge): TextStyle = base.copy(textDirection = TextDirection.Content)

@Composable
fun madhabLabel(id: String): String = when (id) {
    "general" -> stringResource(R.string.madhab_general)
    "hanafi" -> stringResource(R.string.madhab_hanafi)
    "maliki" -> stringResource(R.string.madhab_maliki)
    "shafii" -> stringResource(R.string.madhab_shafii)
    "hanbali" -> stringResource(R.string.madhab_hanbali)
    else -> id
}

val MADHABS = listOf("general", "hanafi", "maliki", "shafii", "hanbali")

fun categoryTitle(c: CategoryEntity?, ar: Boolean, fallback: String = ""): String =
    c?.let { pickText(it.titleAr, it.titleEn, ar)?.text ?: pickText(it.titleAr, it.titleEn, false)?.text } ?: fallback

fun questionTitle(q: QuestionEntity, ar: Boolean): String =
    pickText(q.questionAr, q.questionEn, ar)?.text ?: q.questionEn.ifBlank { q.questionAr }.ifBlank { q.id }

fun pathText(q: QuestionEntity, titles: Map<String, CategoryEntity>, ar: Boolean): String =
    q.pathIds().joinToString("  ›  ") { categoryTitle(titles[it], ar, it) }

/** شريط البيانات التجريبية: يظهر كلما حُمّلت مدخلات placeholder، في نسخة debug فقط. */
@Composable
fun SampleBanner(hasPlaceholder: Boolean = true, isDebug: Boolean = com.zapks.saltuk.BuildConfig.DEBUG) {
    if (!shouldShowSampleBanner(hasPlaceholder, isDebug)) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.page, vertical = Spacing.s).testTag("sample_banner")
            .background(WarningContainer, RoundedCornerShape(16.dp)).padding(Spacing.m),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Icon(Icons.Filled.Info, null, tint = OnWarningContainer)
        Text(stringResource(R.string.qa_sample_banner), style = MaterialTheme.typography.bodyMedium, color = OnWarningContainer)
    }
}

/** شارة المراجعة: لون محايد، ولون تنبيه فقط للبيانات التجريبية. تعرض المراجع والتاريخ عند وجودهما. */
@Composable
fun ReviewBadgeView(state: ReviewBadge) {
    val (container, content, icon) = when (state) {
        ReviewBadge.Placeholder -> Triple(WarningContainer, OnWarningContainer, Icons.Filled.Info)
        ReviewBadge.Unreviewed -> Triple(SurfaceHighest, InkText, Icons.Filled.Info)
        is ReviewBadge.Reviewed -> Triple(SecondaryContainer, OnTeal, Icons.Filled.Verified)
    }
    val label = when (state) {
        ReviewBadge.Placeholder -> stringResource(R.string.qa_sample_banner)
        ReviewBadge.Unreviewed -> stringResource(R.string.qa_unreviewed_badge)
        is ReviewBadge.Reviewed -> stringResource(R.string.qa_reviewed_by, state.reviewer, digits(state.date))
    }
    Surface(shape = CircleShape, color = container) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, Modifier.size(14.dp), tint = content)
            Text(label, style = MaterialTheme.typography.labelSmall, color = content)
        }
    }
}

@Composable
fun MadhabBadge(id: String) {
    val label = madhabLabel(id)
    val desc = stringResource(R.string.qa_madhab_desc, label)
    // تباين مقروء: نص بلون الواجهة الفاتح وحدّ واضح بدل النص الباهت على الداكن
    Surface(
        shape = CircleShape, color = SecondaryContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, AccessibleTeal.copy(alpha = 0.55f)),
        modifier = Modifier.semantics { contentDescription = desc }
    ) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium, color = OnSurface)
    }
}

/** شرائح تصفية المذهب في صف أفقي قابل للتمرير: الكل، عام، حنفي، مالكي، شافعي، حنبلي. */
@Composable
fun MadhabFilterRow(selected: String?, onSelect: (String?) -> Unit) {
    val all = stringResource(R.string.qa_filter_all)
    LazyRow(Modifier.fillMaxWidth().testTag("madhab_chips"), contentPadding = PaddingValues(horizontal = Spacing.page), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        item(key = "all") { MadhabChip(all, selected == null) { onSelect(null) } }
        items(MADHABS, key = { it }) { m -> MadhabChip(madhabLabel(m), selected == m) { onSelect(m) } }
    }
}

@Composable
private fun MadhabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val desc = stringResource(R.string.qa_filter_desc, label)
    FilterChip(
        selected, onClick, label = { Text(label, maxLines = 1) },
        // حجم الشريحة يمنح هدف لمس 48dp على الأقل (الحد الأدنى للمكوّنات التفاعلية في Material 3)
        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = desc },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Primary, selectedLabelColor = OnTeal),
        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = Outline, selectedBorderColor = Primary)
    )
}

@Composable
fun CountChip(n: Int) {
    Surface(shape = CircleShape, color = PrimaryFixed) {
        Text(com.zapks.saltuk.ui.digits(n), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium, color = Primary)
    }
}

/** بطاقة سؤال، تُستخدم في البحث وقائمة التصنيف والمحفوظات. */
@Composable
fun QuestionCard(
    q: QuestionEntity, titles: Map<String, CategoryEntity>, ar: Boolean,
    bookmarked: Boolean?, onBookmark: (() -> Unit)?, onClick: () -> Unit, footer: String? = null
) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.page, vertical = Spacing.cardGap / 2).clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, OutlineVariant), tonalElevation = 0.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.madhabList().forEach { MadhabBadge(it) }
                }
                if (onBookmark != null && bookmarked != null) {
                    IconButton(onClick = onBookmark, modifier = Modifier.semantics { role = Role.Button }) {
                        Icon(
                            if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            stringResource(if (bookmarked) R.string.qa_bookmark_remove else R.string.qa_bookmark_add),
                            tint = Primary
                        )
                    }
                }
            }
            Text(questionTitle(q, ar), style = contentStyle(MaterialTheme.typography.titleMedium), color = OnSurface)
            val path = pathText(q, titles, ar)
            if (path.isNotBlank()) Text(path, style = contentStyle(MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)), color = AccessibleTeal)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(footer ?: stringResource(R.string.qa_show_answer), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                Icon(chevronForward(), stringResource(R.string.qa_open_question), tint = Primary)
            }
        }
    }
}

/**
 * «حُفظ الآن» أو زمن نسبي بصيغة الجمع العربية الصحيحة، بدل «حُفظ قبل 0 دقيقة».
 */
@androidx.compose.runtime.Composable
fun savedAgoText(ts: Long): String {
    val minutes = ((System.currentTimeMillis() - ts) / 60000L).toInt()
    return when {
        minutes <= 0 -> stringResource(R.string.qa_saved_now)
        minutes < 60 -> digits(androidx.compose.ui.res.pluralStringResource(R.plurals.qa_minutes_ago_pl, minutes, minutes))
        else -> {
            val hours = minutes / 60
            digits(androidx.compose.ui.res.pluralStringResource(R.plurals.qa_hours_ago_pl, hours, hours))
        }
    }
}
