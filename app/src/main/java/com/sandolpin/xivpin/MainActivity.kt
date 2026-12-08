package com.sandolpin.xivpin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.core.datastore.DarkMode
import com.sandolpin.xivpin.data.repository.AuthState
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.MainViewModel
import com.sandolpin.xivpin.ui.XivpinRoot
import com.sandolpin.xivpin.ui.theme.XivpinTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        // トークンの確認が終わるまでスプラッシュを出し、ログイン画面が一瞬見えるのを防ぐ
        splash.setKeepOnScreenCondition { viewModel.authState.value is AuthState.Loading }

        handleLink(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.darkMode) {
                DarkMode.SYSTEM -> isSystemInDarkTheme()
                DarkMode.LIGHT -> false
                DarkMode.DARK -> true
            }

            // ステータスバー・ナビゲーションバーの文字色を、アプリ内のダークモード設定に合わせる
            // (端末の設定とアプリの設定が違うと、バーのアイコンが背景に埋もれるため)
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose {}
            }

            CompositionLocalProvider(LocalAppSettings provides settings) {
                XivpinTheme(darkTheme = darkTheme, useWallpaperColor = settings.useWallpaperColor) {
                    val authState by viewModel.authState.collectAsStateWithLifecycle()
                    XivpinRoot(authState)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLink(intent)
    }

    /** pixiv.net のリンクから開かれたとき、行き先を預ける(ログイン後の画面が受け取って開く)。 */
    private fun handleLink(intent: Intent?) {
        val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return
        viewModel.deepLinks.post(uri)
    }
}
