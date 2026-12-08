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

/** شريط البيانات التجريبية: يظهر كلما حُمّلت مدخلات placeholder. */
@Composable
fun SampleBanner() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color(0xFFFFDDB8), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Filled.Info, null, tint = Tertiary)
        Text(stringResource(R.string.qa_sample_banner), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF2C1600))
    }
}


/** شارة «غير مراجَع»: تظهر على كل فتوى لم يراجعها عالم بعد (review_status != reviewed). */
@Composable
fun UnreviewedBadge() {
    Surface(shape = CircleShape, color = Color(0xFFFFDDB8)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.Info, null, Modifier.size(12.dp), tint = Color(0xFF7A4A00))
            Text(stringResource(R.string.qa_unreviewed_badge), style = MaterialTheme.typography.labelSmall, color = Color(0xFF2C1600))
        }
    }
}

@Composable
fun MadhabBadge(id: String) {
    Surface(shape = CircleShape, color = SecondaryContainer) {
        Text(madhabLabel(id), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF00201D))
    }
}

/** شرائح تصفية المذهب: الكل ثم المذاهب. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MadhabFilterRow(selected: String?, onSelect: (String?) -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected == null, { onSelect(null) }, label = { Text(stringResource(R.string.qa_filter_all)) })
        MADHABS.forEach { m -> FilterChip(selected == m, { onSelect(m) }, label = { Text(madhabLabel(m)) }) }
    }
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
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant), tonalElevation = 0.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.madhabList().forEach { MadhabBadge(it) }
                }
                if (onBookmark != null && bookmarked != null) {
                    IconButton(onClick = onBookmark) {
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
            if (path.isNotBlank()) Text(path, style = contentStyle(MaterialTheme.typography.bodySmall), color = Primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(footer ?: stringResource(R.string.qa_show_answer), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.qa_open_question), tint = Primary)
            }
        }
    }
}

fun relativeSaved(ts: Long): String =
    DateUtils.getRelativeTimeSpanString(ts, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
