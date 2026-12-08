package com.sandolpin.xivpin.ui.feature.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.data.repository.DownloadStatus
import com.sandolpin.xivpin.data.repository.DownloadTask
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * ダウンロード管理(仮)。設計画像がまだ無いので、一覧と操作(中止・再試行・一覧から消す)だけの簡素な作り。
 * 一覧は、アプリを起動してからの分だけ。保存済みの画像はギャラリー(Pictures/Xivpin)に残る。
 */
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    viewModel: DownloadViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            Text(
                text = "ダウンロード管理",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (tasks.any { !it.isActive }) {
                TextButton(onClick = viewModel::clearFinished) { Text("終わったものを消す") }
            }
        }
        if (tasks.isEmpty()) {
            Text(
                text = "ダウンロードの履歴はありません\n(アプリを起動してからの分が表示されます)",
                style = MaterialTheme.typography.bodyMedium,
                color = Xivpin.colors.subText,
                modifier = Modifier.padding(24.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(task, onCancel = { viewModel.cancel(task.id) }, onRetry = { viewModel.retry(task.id) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TaskRow(task: DownloadTask, onCancel: () -> Unit, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${task.authorName} ・ " + when (task.status) {
                    DownloadStatus.QUEUED -> "待機中(${task.totalPages}枚)"
                    DownloadStatus.RUNNING -> "ダウンロード中 ${task.donePages} / ${task.totalPages}"
                    DownloadStatus.DONE -> "完了(${task.totalPages}枚)"
                    DownloadStatus.FAILED -> "失敗: ${task.error ?: "不明なエラー"}"
                    DownloadStatus.CANCELED -> "中止しました"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Xivpin.colors.subText,
            )
            if (task.status == DownloadStatus.RUNNING) {
                LinearProgressIndicator(
                    progress = { task.donePages / task.totalPages.coerceAtLeast(1).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        when (task.status) {
            DownloadStatus.QUEUED, DownloadStatus.RUNNING -> TextButton(onClick = onCancel) { Text("中止") }
            DownloadStatus.FAILED, DownloadStatus.CANCELED -> TextButton(onClick = onRetry) { Text("再試行") }
            DownloadStatus.DONE -> Unit
        }
    }
}
