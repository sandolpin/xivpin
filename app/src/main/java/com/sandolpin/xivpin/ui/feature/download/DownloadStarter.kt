package com.sandolpin.xivpin.ui.feature.download

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.ui.components.LocalWorkState

/**
 * 「ダウンロードを始める」関数を返す。必要な許可があれば、最初に聞いてから始める。
 *
 * - Android 13以降: 通知の許可。断られても、ダウンロード自体は行う(通知が出ないだけ)
 * - Android 9以前: 保存の許可。断られたら、保存できないので始めない
 */
@Composable
fun rememberDownloadStarter(viewModel: DownloadViewModel): (IllustDetail) -> Unit {
    val context = LocalContext.current
    val holder = LocalWorkState.current
    var pending by remember { mutableStateOf<IllustDetail?>(null) }
    val currentViewModel by rememberUpdatedState(viewModel)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val detail = pending
        pending = null
        if (detail == null) return@rememberLauncherForActivityResult
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !granted) {
            holder.onShowMessage("保存の許可がないため、ダウンロードできません")
        } else {
            currentViewModel.enqueue(detail)
        }
    }

    return { detail ->
        val permission = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> Manifest.permission.WRITE_EXTERNAL_STORAGE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Manifest.permission.POST_NOTIFICATIONS
            else -> null
        }
        val needAsk = permission != null &&
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        if (needAsk) {
            pending = detail
            launcher.launch(permission!!)
        } else {
            currentViewModel.enqueue(detail)
        }
    }
}
