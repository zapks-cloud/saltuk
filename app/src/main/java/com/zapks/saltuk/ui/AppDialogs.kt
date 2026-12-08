package com.zapks.saltuk.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zapks.saltuk.BuildConfig
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SettingsRepository
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.ui.theme.*
import com.zapks.saltuk.update.Updater

/** هل التطبيق مستثنى من تقييد البطارية؟ */
fun isIgnoringBatteryOptimizations(ctx: Context): Boolean {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(ctx.packageName)
}

/** يفتح شاشة إعدادات تقييد البطارية في النظام (لا يحتاج إذناً إضافياً). */
fun openBatterySettings(ctx: Context) {
    runCatching {
        ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** إطار نافذة موحد بنمط التطبيق: بطاقة داكنة، أيقونة دائرية، عنوان، نص، وأزرار. */
@Composable
private fun AppDialog(
    icon: ImageVector, iconTint: Color, title: String, body: String?,
    onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = DarkCard)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconCircle(icon, tint = iconTint, bg = Color.White, size = 56.dp)
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                if (body != null) {
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = OnDarkMuted, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(16.dp))
                content()
            }
        }
    }
}

/**
 * نافذة استثناء تقييد البطارية: تظهر عند تفعيل الأذان لأول مرة، لأن
 * تقييد البطارية قد يؤخر الأذان عن وقته. تظهر مرة واحدة فقط.
 */
@Composable
fun BatteryOptDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AppDialog(
        Icons.Filled.BatterySaver, GoldDark,
        stringResource(R.string.batt_title), stringResource(R.string.batt_body),
        onDismiss = onDismiss
    ) {
        PrimaryButton(stringResource(R.string.batt_open), Icons.Filled.BatterySaver, onClick = { openBatterySettings(ctx); onDismiss() })
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_later), color = OnDarkMuted) }
    }
}

/**
 * «ما الجديد» بعد التحديث: تظهر مرة واحدة عند أول تشغيل بعد تغيّر رقم
 * الإصدار، وتجلب ملاحظات الإصدار الحالي من GitHub إن توفر الإنترنت.
 */
@Composable
fun WhatsNewCheck(vm: SettingsViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val ar = isArabic()
    var notes by remember { mutableStateOf<String?>(null) }
    var show by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val seen = vm.rawPrefsNow()[SettingsRepository.KEY_SEEN_VERSION]
        if (seen != BuildConfig.VERSION_NAME) {
            vm.set(SettingsRepository.KEY_SEEN_VERSION, BuildConfig.VERSION_NAME)
            // ملاحظات الإصدار الحالي إن كان هو الأحدث المنشور؛ وإلا نص عام
            val info = runCatching { Updater.fetchLatest() }.getOrNull()
            notes = if (info != null && !Updater.isNewer(info.version) && info.notes.isNotBlank()) info.notes.trim() else null
            show = true
        }
    }
    if (!show) return
    AppDialog(
        Icons.Filled.NewReleases, Teal,
        stringResource(R.string.whatsnew_title, BuildConfig.VERSION_NAME.localDigits(ar)),
        notes ?: stringResource(R.string.whatsnew_body_generic),
        onDismiss = { show = false }
    ) {
        PrimaryButton(stringResource(R.string.whatsnew_ok), Icons.Filled.NewReleases, onClick = { show = false })
    }
}

/**
 * نافذة اختيار موحدة بنمط التطبيق (بطاقة داكنة، أيقونة، قائمة خيارات بعلامة اختيار، وزر إلغاء).
 * تُغلق باللمس خارجها أو بزر الرجوع أو الإلغاء أو باختيار عنصر، ولا تتكدس مع غيرها.
 * [searchHint] غير null يضيف حقل بحث يصفّي الخيارات.
 */
@Composable
fun <T> ChoiceDialog(
    icon: ImageVector, title: String, options: List<T>, label: (T) -> String, isSelected: (T) -> Boolean,
    onPick: (T) -> Unit, onDismiss: () -> Unit, searchHint: String? = null
) {
    var q by remember { mutableStateOf("") }
    val shown = remember(q, options) { if (searchHint == null || q.isBlank()) options else options.filter { label(it).contains(q.trim(), ignoreCase = true) } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 24.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = DarkCard)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconCircle(icon, tint = GoldDark, bg = Color.White, size = 48.dp)
                Spacer(Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                if (searchHint != null) {
                    OutlinedTextField(
                        q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text(searchHint, color = OnDarkMuted) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Gold,
                            focusedBorderColor = Teal, unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    items(shown) { o ->
                        val sel = isSelected(o)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) Teal.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { onPick(o) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label(o), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (sel) Color.White else OnDarkMuted)
                            if (sel) Icon(Icons.Filled.CheckCircle, null, tint = Gold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = OnDarkMuted) }
            }
        }
    }
}
