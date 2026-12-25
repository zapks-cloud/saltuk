package com.zapks.saltuk.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/** زخرفة النجمة الثمانية الإسلامية الخفيفة، تُرسم فوق الخلفيات الفيروزية. */
@Composable
fun StarPattern(modifier: Modifier = Modifier, color: Color = Color.White.copy(alpha = 0.05f), cell: Dp = 56.dp) {
    Canvas(modifier) {
        val step = cell.toPx()
        val r = step * 0.30f
        var row = 0
        var y = 0f
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2
            while (x < size.width + step) {
                val path = Path()
                for (i in 0 until 16) {
                    val ang = Math.PI / 8 * i
                    val rad = if (i % 2 == 0) r else r * 0.42f
                    val px = (x + rad * cos(ang)).toFloat()
                    val py = (y + rad * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, color)
                x += step
            }
            y += step
            row++
        }
    }
}

/** شريط علوي بنمط التصميم: عنوان بخط العناوين في المنتصف وأزرار دائرية فاتحة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaltukTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    CenterAlignedTopAppBar(
        title = { Text(title, color = InkText, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            if (onBack != null) Surface(
                shape = CircleShape, color = DarkCard, border = BorderStroke(1.dp, CardLine),
                modifier = Modifier.padding(start = 12.dp).size(40.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = InkText)
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MintBg)
    )
}

/** الزر الأساسي: كبسولة فيروزية كاملة العرض. */
@Composable
fun PrimaryButton(text: String, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Teal, disabledContainerColor = Teal.copy(alpha = 0.4f))
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, icon: ImageVector? = null, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = CircleShape, border = BorderStroke(1.5.dp, Teal)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp), tint = Teal); Spacer(Modifier.width(8.dp)) }
        Text(text, color = Teal, style = MaterialTheme.typography.labelLarge)
    }
}

/** بطاقة فاتحة عادية. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, container: Color = DarkCard, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, CardLine)
    ) { Column(Modifier.padding(16.dp), content = content) }
}

/** البطاقة الداكنة المميزة للتصميم الجديد. */
@Composable
fun DarkCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard)
    ) { Column(Modifier.padding(18.dp), content = content) }
}

/** أيقونة داخل دائرة، بنمط التصميم. */
@Composable
fun IconCircle(icon: ImageVector, tint: Color = Teal, bg: Color = MintCard, size: Dp = 44.dp) {
    Box(Modifier.size(size).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color = Teal, bg: Color = MintCard) = IconCircle(icon, tint, bg)

/** شارة ذهبية صغيرة. */
@Composable
fun GoldChip(text: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = Gold) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = DarkCard, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MutedText, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

/** اتجاه الواجهة الحالي: العربية من اليمين إلى اليسار. */
@Composable
fun isRtlLayout(): Boolean = LocalLayoutDirection.current == LayoutDirection.Rtl

/** سهم «إلى الأمام» في صفوف القوائم: يشير يميناً في الإنجليزية ويساراً في العربية. */
@Composable
fun chevronForward(): ImageVector =
    if (isRtlLayout()) Icons.Filled.KeyboardArrowLeft else Icons.Filled.KeyboardArrowRight

/** سهم «السابق» في الجداول: عكس سهم الأمام في الاتجاهين. */
@Composable
fun chevronBack(): ImageVector =
    if (isRtlLayout()) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowLeft

/** مفتاح تبديل واحد بنمط موحد في كل الشاشات: فيروزي عند التشغيل، ورمادي واضح عند الإيقاف. */
@Composable
fun SaltukSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = AppBgDeep, checkedTrackColor = Teal, checkedBorderColor = Teal,
            uncheckedThumbColor = MutedTextStrong, uncheckedTrackColor = CardLine,
            uncheckedBorderColor = Outline,
            disabledUncheckedTrackColor = CardLine.copy(alpha = 0.6f), disabledUncheckedThumbColor = MutedText
        )
    )
}
