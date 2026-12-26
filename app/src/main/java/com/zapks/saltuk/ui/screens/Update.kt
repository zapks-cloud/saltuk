package com.zapks.saltuk.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.zapks.saltuk.BuildConfig
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import com.zapks.saltuk.update.ReleaseInfo
import com.zapks.saltuk.update.Updater
import kotlinx.coroutines.launch
import java.io.File

private enum class UpdError { OFFLINE, NETWORK, BAD_HASH, BAD_SIGNATURE }

private sealed interface UpdState {
    data object Idle : UpdState
    data object Checking : UpdState
    data object UpToDate : UpdState
    data class Error(val reason: UpdError) : UpdState
    data class Available(val info: ReleaseInfo) : UpdState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdState
    data class Verifying(val info: ReleaseInfo) : UpdState
    data class Ready(val info: ReleaseInfo, val file: File) : UpdState
}

/** إزالة رموز Markdown من ملاحظات الإصدار: تُعرض عربية بسيطة كما هي. */
private fun plainNotes(text: String): String = text
    .replace(Regex("```[\\s\\S]*?```"), "")
    .replace(Regex("[#*`>]"), "")
    .replace(Regex("(?m)^\\s*[-+]\\s+"), "• ")
    .trim()

/** صفحة التحديث داخل التطبيق: فحص آخر إصدار على GitHub، الملاحظات، التنزيل والتثبيت. */
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ar = isArabic()
    var state by remember { mutableStateOf<UpdState>(UpdState.Idle) }
    var needInstallPermission by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val prefs = remember { ctx.getSharedPreferences("update_state", android.content.Context.MODE_PRIVATE) }
    var lastCheck by remember { mutableStateOf(prefs.getLong("last_check", 0L)) }

    fun online(): Boolean = runCatching {
        val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val n = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(n) ?: return false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    fun check() {
        if (!online()) { state = UpdState.Error(UpdError.OFFLINE); return }
        state = UpdState.Checking
        scope.launch {
            state = runCatching { Updater.fetchLatest() }.fold(
                onSuccess = { i ->
                    lastCheck = System.currentTimeMillis()
                    prefs.edit().putLong("last_check", lastCheck).apply()
                    if (i != null && Updater.isNewer(i.version)) UpdState.Available(i) else UpdState.UpToDate
                },
                onFailure = { UpdState.Error(UpdError.NETWORK) }
            )
        }
    }
    fun download(i: ReleaseInfo) {
        state = UpdState.Downloading(i, 0f)
        job = scope.launch {
            val file = runCatching { Updater.download(ctx, i) { p -> state = UpdState.Downloading(i, p) } }.getOrNull()
            if (file == null) { state = UpdState.Error(UpdError.NETWORK); return@launch }
            state = UpdState.Verifying(i)
            // 1) البصمة إن نشرها المُصدر  2) شهادة التوقيع نفسها دائماً
            val expected = runCatching { Updater.expectedSha256(i) }.getOrNull()
            if (expected != null && Updater.sha256(file) != expected) { state = UpdState.Error(UpdError.BAD_HASH); return@launch }
            if (!Updater.signatureMatches(ctx, file)) { state = UpdState.Error(UpdError.BAD_SIGNATURE); return@launch }
            state = UpdState.Ready(i, file)
        }
    }
    fun install(f: File) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            needInstallPermission = true
            runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.upd_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.SystemUpdate, null, tint = Primary, modifier = Modifier.size(72.dp))
            Text(stringResource(R.string.upd_current, BuildConfig.VERSION_NAME.localDigits(ar)), style = MaterialTheme.typography.titleMedium)
            if (lastCheck > 0L) {
                val z = java.time.ZoneId.systemDefault()
                val t = java.time.Instant.ofEpochMilli(lastCheck).atZone(z)
                Text(
                    stringResource(R.string.upd_last_check, com.zapks.saltuk.ui.gregorianString(t.toLocalDate(), ar, "d MMMM yyyy") + " - " + formatTime(t, ar)),
                    style = MaterialTheme.typography.bodySmall, color = Outline, textAlign = TextAlign.Center
                )
            }
            when (val st = state) {
                UpdState.Idle -> PrimaryButton(stringResource(R.string.upd_check), Icons.Filled.Refresh, onClick = { check() })
                UpdState.Checking -> { CircularProgressIndicator(color = Primary); Text(stringResource(R.string.upd_checking)) }
                UpdState.UpToDate -> {
                    Text(stringResource(R.string.upd_uptodate), color = Primary, style = MaterialTheme.typography.titleMedium)
                    SecondaryButton(stringResource(R.string.upd_check), Icons.Filled.Refresh, onClick = { check() })
                }
                is UpdState.Error -> {
                    val msg = when (st.reason) {
                        UpdError.OFFLINE -> R.string.upd_offline
                        UpdError.BAD_HASH -> R.string.upd_bad_hash
                        UpdError.BAD_SIGNATURE -> R.string.upd_bad_signature
                        UpdError.NETWORK -> R.string.upd_error
                    }
                    Text(stringResource(msg), color = ErrorColor, textAlign = TextAlign.Center)
                    PrimaryButton(stringResource(R.string.err_retry), Icons.Filled.Refresh, onClick = { check() })
                }
                is UpdState.Available -> {
                    ReleaseCard(st.info, ar)
                    PrimaryButton(stringResource(R.string.upd_download), Icons.Filled.Download, onClick = { download(st.info) })
                }
                is UpdState.Downloading -> {
                    ReleaseCard(st.info, ar)
                    LinearProgressIndicator(progress = { st.progress }, Modifier.fillMaxWidth(), color = Primary, trackColor = SurfaceHighest)
                    Text(stringResource(R.string.upd_downloading, "${(st.progress * 100).toInt()}%".localDigits(ar)))
                    // إلغاء التنزيل: يعود إلى حالة «يتوفر تحديث»
                    OutlinedButton(onClick = { job?.cancel(); state = UpdState.Available(st.info) }) {
                        Text(stringResource(R.string.upd_cancel), color = ErrorColor)
                    }
                }
                is UpdState.Verifying -> {
                    ReleaseCard(st.info, ar)
                    CircularProgressIndicator(color = Primary)
                    Text(stringResource(R.string.upd_verifying), textAlign = TextAlign.Center)
                }
                is UpdState.Ready -> {
                    ReleaseCard(st.info, ar)
                    if (needInstallPermission) Text(stringResource(R.string.upd_allow_install), color = Tertiary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    PrimaryButton(stringResource(R.string.upd_install), Icons.Filled.InstallMobile, onClick = { install(st.file) })
                }
            }
            Text(stringResource(R.string.upd_note_privacy), style = MaterialTheme.typography.bodySmall, color = Outline, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ReleaseCard(info: ReleaseInfo, ar: Boolean) {
    SoftCard {
        Text(stringResource(R.string.upd_available, info.version.localDigits(ar)), style = MaterialTheme.typography.titleMedium, color = Primary)
        if (info.notes.isNotBlank()) {
            Text(stringResource(R.string.upd_notes), style = MaterialTheme.typography.labelMedium, color = Outline, modifier = Modifier.padding(top = 8.dp))
            Text(plainNotes(info.notes), style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        }
    }
}
