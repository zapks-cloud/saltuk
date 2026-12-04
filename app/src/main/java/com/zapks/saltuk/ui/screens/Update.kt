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

private sealed interface UpdState {
    data object Idle : UpdState
    data object Checking : UpdState
    data object UpToDate : UpdState
    data object Error : UpdState
    data class Available(val info: ReleaseInfo) : UpdState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdState
    data class Ready(val info: ReleaseInfo, val file: File) : UpdState
}

/** صفحة التحديث داخل التطبيق: فحص آخر إصدار على GitHub، الملاحظات، التنزيل والتثبيت. */
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ar = isArabic()
    var state by remember { mutableStateOf<UpdState>(UpdState.Idle) }
    var needInstallPermission by remember { mutableStateOf(false) }

    fun check() {
        state = UpdState.Checking
        scope.launch {
            state = runCatching { Updater.fetchLatest() }.fold(
                onSuccess = { i -> if (i != null && Updater.isNewer(i.version)) UpdState.Available(i) else UpdState.UpToDate },
                onFailure = { UpdState.Error }
            )
        }
    }
    fun download(i: ReleaseInfo) {
        state = UpdState.Downloading(i, 0f)
        scope.launch {
            state = runCatching { Updater.download(ctx, i) { p -> state = UpdState.Downloading(i, p) } }
                .fold(onSuccess = { UpdState.Ready(i, it) }, onFailure = { UpdState.Error })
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

    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.upd_title), onBack) }, containerColor = Surface) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.SystemUpdate, null, tint = Primary, modifier = Modifier.size(72.dp))
            Text(stringResource(R.string.upd_current, BuildConfig.VERSION_NAME.localDigits(ar)), style = MaterialTheme.typography.titleMedium)
            when (val st = state) {
                UpdState.Idle -> PrimaryButton(stringResource(R.string.upd_check), Icons.Filled.Refresh, onClick = { check() })
                UpdState.Checking -> { CircularProgressIndicator(color = Primary); Text(stringResource(R.string.upd_checking)) }
                UpdState.UpToDate -> {
                    Text(stringResource(R.string.upd_uptodate), color = Primary, style = MaterialTheme.typography.titleMedium)
                    SecondaryButton(stringResource(R.string.upd_check), Icons.Filled.Refresh, onClick = { check() })
                }
                UpdState.Error -> {
                    Text(stringResource(R.string.upd_error), color = ErrorColor, textAlign = TextAlign.Center)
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
            Text(info.notes.trim(), style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        }
    }
}
