package com.sandolpin.xivpin.ui.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 開発用のAPI動作確認画面。設定の「APIテスト」から開く。製品版では削除する。 */
@Composable
fun HomePlaceholderScreen(
    userId: String,
    onBack: () -> Unit,
    viewModel: HomePlaceholderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var path by rememberSaveable { mutableStateOf("v1/user/follower") }
    var query by rememberSaveable { mutableStateOf("user_id=$userId") }

    LaunchedEffect(userId) { viewModel.loadUser(userId) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("戻る") }
            Text(
                text = state.userName?.let { "ログイン成功: $it" } ?: "ユーザー情報を取得中…",
                style = MaterialTheme.typography.titleMedium,
            )
            state.userError?.let {
                Text(text = it, color = Xivpin.colors.error, fontSize = 12.sp)
            }

            Text("API動作確認(開発用)", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = path,
                onValueChange = { path = it },
                label = { Text("パス(例: v1/user/follower)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("クエリ(例: user_id=123&offset=0)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.probe(path, query) },
                    enabled = !state.probeRunning,
                ) { Text(if (state.probeRunning) "実行中…" else "実行") }
            }
            SelectionContainer {
                Text(
                    text = state.probeResult,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
            // 浮いた下部バーに隠れないよう、末尾に余白を取る
            Spacer(Modifier.height(96.dp))
        }
    }
}
