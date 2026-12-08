package com.sandolpin.xivpin.ui.feature.login

import android.annotation.SuppressLint
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sandolpin.xivpin.core.network.PixivConstants

/**
 * PixivのログインページをWebViewで開く。
 * ログインに成功すると pixiv://account/login?code=... へのリダイレクトが起きるので、
 * shouldOverrideUrlLoading でそのURLを横取りして code だけ取り出す(WebViewには開かせない)。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PixivLoginWebView(
    url: String,
    onCode: (String) -> Unit,
    onCancel: () -> Unit,
    onError: () -> Unit,
) {
    val currentOnCode by rememberUpdatedState(onCode)
    val currentOnError by rememberUpdatedState(onError)

    BackHandler(onBack = onCancel)

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean {
                            val uri = request.url
                            if (uri.scheme == PixivConstants.CALLBACK_SCHEME) {
                                val code = uri.getQueryParameter("code")
                                if (code != null) currentOnCode(code) else currentOnError()
                                return true
                            }
                            return false
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            if (request.isForMainFrame) currentOnError()
                        }
                    }
                    loadUrl(url)
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            },
        )
        IconButton(
            onClick = onCancel,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) {
            Icon(Icons.Filled.Close, contentDescription = "閉じる")
        }
    }
}
