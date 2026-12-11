package com.sandolpin.xivpin.ui.feature.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 初回起動時のログイン画面。ボタンでPixivのログインページ(WebView)を開く。 */
@Composable
fun LoginScreen(viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    val webLogin = state.webLogin
    if (webLogin != null) {
        PixivLoginWebView(
            url = webLogin.url,
            onCode = viewModel::onCodeReceived,
            onCancel = viewModel::onWebCancelled,
            onError = viewModel::onWebError,
        )
    } else {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // TODO: アプリアイコンに差し替える(drawableを用意して Image に置き換え)
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(Xivpin.colors.divider),
                )
                Spacer(Modifier.height(32.dp))
                Text(
                    text = "ようこそ!",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "当アプリをご利用の際は\nPixivアカウントへのログインが必要です。",
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = viewModel::onLoginClick,
                    enabled = !state.isLoading,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = Xivpin.colors.onAccent,
                        )
                    } else {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "ログイン",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                // 保存してあるアカウントがあれば、そこへ戻れる
                if (accounts.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text("保存したアカウントで続ける", fontSize = 14.sp, color = Xivpin.colors.subText)
                    Spacer(Modifier.height(8.dp))
                    accounts.forEach { account ->
                        androidx.compose.material3.OutlinedButton(
                            onClick = { viewModel.onSwitchAccount(account.userId) },
                            enabled = !state.isLoading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(56.dp).padding(vertical = 3.dp),
                        ) {
                            com.sandolpin.xivpin.ui.components.AvatarImage(url = account.avatarUrl, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(account.name.ifEmpty { account.userId }, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
