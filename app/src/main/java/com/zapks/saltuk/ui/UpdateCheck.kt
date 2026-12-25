package com.zapks.saltuk.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.zapks.saltuk.BuildConfig
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.theme.*
import com.zapks.saltuk.update.ReleaseInfo
import com.zapks.saltuk.update.Updater
import kotlinx.coroutines.launch
import java.io.File

/** نتيجة آخر فحص للتحديث، تظهر كسطر صغير في صف التحديث بالإعدادات. */
object UpdateStatus {
    enum class Result { UNKNOWN, UP_TO_DATE, AVAILABLE, FAILED }
    var last by mutableStateOf(Result.UNKNOWN)
}

/** حالات نافذة التحديث عند فتح التطبيق. */
private sealed interface DlgState {
    data class Available(val info: ReleaseInfo) : DlgState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : DlgState
    data class Ready(val info: ReleaseInfo, val file: File) : DlgState
    data object Error : DlgState
}

/**
 * يفحص آخر إصدار مرة واحدة عند دخول التطبيق، ويعرض نافذة بنمط التطبيق
 * فقط عند وجود إصدار أحدث. التنزيل والتثبيت يتمان داخل النافذة نفسها.
 * الفشل الصامت (بلا إنترنت مثلاً) لا يزعج المستخدم.
 */
@Composable
fun StartupUpdateCheck() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ar = isArabic()
    var state by remember { mutableStateOf<DlgState?>(null) }
    var needInstallPermission by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val result = runCatching { Updater.fetchLatest() }
        val info = result.getOrNull()
        UpdateStatus.last = when {
            result.isFailure -> UpdateStatus.Result.FAILED
            info == null -> UpdateStatus.Result.FAILED
            Updater.isNewer(info.version) -> { state = DlgState.Available(info); UpdateStatus.Result.AVAILABLE }
            else -> UpdateStatus.Result.UP_TO_DATE
        }
    }

    fun download(info: ReleaseInfo) {
        state = DlgState.Downloading(info, 0f)
        scope.launch {
            state = runCatching { Updater.download(ctx, info) { p -> state = DlgState.Downloading(info, p) } }
                .fold(onSuccess = { DlgState.Ready(info, it) }, onFailure = { DlgState.Error })
        }
    }
    fun install(f: File) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            needInstallPermission = true
            runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    val st = state ?: return
    Dialog(onDismissRequest = { state = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCard)
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconCircle(Icons.Filled.SystemUpdate, tint = GoldDark, bg = MaterialTheme.colorScheme.surfaceContainerHigh, size = 56.dp)
                Spacer(Modifier.height(12.dp))
                when (st) {
                    is DlgState.Available -> {
                        Text(stringResource(R.string.upd_available, st.info.version.localDigits(ar)),
                            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                        if (st.info.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Column(Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState())) {
                                Text(st.info.notes.trim(), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(stringResource(R.string.upd_download), Icons.Filled.Download, onClick = { download(st.info) })
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { state = null }) { Text(stringResource(R.string.dlg_later), color = OnDarkMuted) }
                    }
                    is DlgState.Downloading -> {
                        Text(stringResource(R.string.upd_downloading, "${(st.progress * 100).toInt()}%".localDigits(ar)),
                            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { st.progress }, Modifier.fillMaxWidth(), color = Gold, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                    }
                    is DlgState.Ready -> {
                        Text(stringResource(R.string.upd_install), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (needInstallPermission) {
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(R.string.upd_allow_install), style = MaterialTheme.typography.bodySmall, color = GoldLight, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(stringResource(R.string.upd_install), Icons.Filled.InstallMobile, onClick = { install(st.file) })
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { state = null }) { Text(stringResource(R.string.dlg_later), color = OnDarkMuted) }
                    }
                    DlgState.Error -> {
                        Text(stringResource(R.string.upd_error), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(stringResource(R.string.err_retry), Icons.Filled.Refresh, onClick = {
                            state = null
                            scope.launch {
                                val info = runCatching { Updater.fetchLatest() }.getOrNull()
                                state = if (info != null && Updater.isNewer(info.version)) DlgState.Available(info) else null
                            }
                        })
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { state = null }) { Text(stringResource(R.string.dlg_later), color = OnDarkMuted) }
                    }
                }
            }
        }
    }
}
