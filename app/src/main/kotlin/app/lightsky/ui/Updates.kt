package app.lightsky.ui

import android.app.Application
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.kit.update.LastCheck
import app.kit.update.UpdateCheckRow
import app.kit.update.UpdateController
import app.kit.update.UpdateSheet
import app.kit.update.UpdateSource
import app.kit.update.UpdateState
import app.kit.update.UpdateStrings
import app.lightsky.BuildConfig
import app.lightsky.R
import app.lightsky.data.UserAgent

private val ReleaseAbis = setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

fun ApkName(version: String, abis: List<String>): String = "light-sky-$version-${abis.firstOrNull { it in ReleaseAbis } ?: "universal"}.apk"

class updateViewModel(application: Application) : AndroidViewModel(application) {
    val updates = UpdateController(
        application,
        viewModelScope,
        UpdateSource("kacigaya", "light-sky", UserAgent(BuildConfig.VERSION_NAME)) { ApkName(it, Build.SUPPORTED_ABIS.toList()) },
        BuildConfig.VERSION_NAME,
    )
}

@Composable
private fun Texts(): UpdateStrings {
    val res = LocalResources.current
    return UpdateStrings(
        title = { res.getString(R.string.update_title, it) },
        message = stringResource(R.string.update_message, BuildConfig.VERSION_NAME),
        update = stringResource(R.string.update),
        install = stringResource(R.string.update_install),
        tryAgain = stringResource(R.string.try_again),
        later = stringResource(R.string.update_later),
        cancel = stringResource(R.string.update_cancel),
        downloading = { res.getString(R.string.update_downloading, it) },
        failed = stringResource(R.string.update_failed),
        downloadingUnknown = stringResource(R.string.update_downloading_unknown),
        verifying = stringResource(R.string.update_verifying),
        hide = stringResource(R.string.update_hide),
    )
}

@Composable
private fun Status(state: UpdateState, check: LastCheck): String = when (state) {
    is UpdateState.Available -> stringResource(R.string.update_available, state.update.version)
    is UpdateState.Downloading -> {
        val progress = state.progress
        when {
            state.verifying -> stringResource(R.string.update_verifying)
            progress == null -> stringResource(R.string.update_downloading_unknown)
            else -> stringResource(R.string.update_downloading, (progress * 100).toInt())
        }
    }
    is UpdateState.Ready -> stringResource(R.string.update_ready, state.update.version)
    is UpdateState.Failed -> stringResource(R.string.update_failed)
    UpdateState.None -> when (check) {
        LastCheck.Never -> stringResource(R.string.update_never)
        LastCheck.Checking -> stringResource(R.string.update_checking)
        is LastCheck.Done -> stringResource(R.string.update_checked, DateUtils.getRelativeTimeSpanString(check.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS))
        LastCheck.Failed -> stringResource(R.string.update_check_failed)
    }
}

@Composable
fun UpdateOffer(updates: UpdateController) {
    val state by updates.state.collectAsStateWithLifecycle()
    val visible by updates.visible.collectAsStateWithLifecycle()
    if (visible && state != UpdateState.None) RecedePage()
    UpdateSheet(state, visible, Texts(), painterResource(R.drawable.ic_download), updates::install, updates::cancel, updates::hide)
}

@Composable
fun UpdateRow(state: UpdateState, check: LastCheck, onCheck: () -> Unit, onShow: () -> Unit, count: Int = 1) = UpdateCheckRow(
    title = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
    status = Status(state, check),
    checking = check == LastCheck.Checking,
    checkLabel = stringResource(R.string.update_check),
    checkDescription = stringResource(R.string.update_check_description),
    checkIcon = painterResource(R.drawable.ic_refresh),
    onCheck = onCheck,
    state = state,
    strings = Texts(),
    onShow = onShow,
    icon = painterResource(R.drawable.ic_download),
    index = 0,
    count = count,
)
