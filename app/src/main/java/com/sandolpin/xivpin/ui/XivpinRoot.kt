package com.sandolpin.xivpin.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sandolpin.xivpin.data.repository.AuthState
import com.sandolpin.xivpin.ui.feature.login.LoginScreen
import com.sandolpin.xivpin.ui.navigation.XivpinNavHost

/**
 * アプリの最上位。ログイン状態で表示する画面を切り替える。
 * LoggedIn の中身は、下部バーとNavHostを持つメイン画面(XivpinNavHost)。
 */
@Composable
fun XivpinRoot(authState: AuthState) {
    when (authState) {
        AuthState.Loading -> Box(Modifier.fillMaxSize())
        AuthState.LoggedOut -> LoginScreen()
        // アカウントを切り替えたときは、画面全体を作り直して、前のアカウントの状態を持ち越さない
        is AuthState.LoggedIn -> androidx.compose.runtime.key(authState.userId) {
            XivpinNavHost(userId = authState.userId)
        }
    }
}
