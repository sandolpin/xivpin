package com.sandolpin.xivpin.ui.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.core.auth.SavedAccount
import com.sandolpin.xivpin.data.repository.AuthRepository
import com.sandolpin.xivpin.data.repository.LoginRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    /** null以外ならWebViewを表示する。 */
    val webLogin: LoginRequest? = null,
    val isLoading: Boolean = false,
    /** Snackbarに出すメッセージ。表示したらnullに戻す。 */
    val message: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    /** 保存してあるアカウント(ログアウト後や、追加のログインをやめたときに、ここから戻れる) */
    val accounts: StateFlow<List<SavedAccount>> = authRepository.accounts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun onSwitchAccount(userId: String) {
        _state.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            authRepository.switchTo(userId)
                .onFailure { e -> _state.update { it.copy(isLoading = false, message = e.message ?: "切り替えに失敗しました") } }
            // 成功時は、AuthState が LoggedIn に変わり、この画面は閉じる
        }
    }

    fun onLoginClick() {
        _state.update { it.copy(webLogin = authRepository.createLoginRequest(), message = null) }
    }

    /** WebViewが pixiv://account/login?code=... を受け取ったとき。 */
    fun onCodeReceived(code: String) {
        val request = _state.value.webLogin ?: return
        _state.update { it.copy(webLogin = null, isLoading = true) }
        viewModelScope.launch {
            authRepository.completeLogin(code, request.verifier)
                .onFailure { e ->
                    _state.update { it.copy(isLoading = false, message = messageFor(e)) }
                }
            // 成功時は、保存されたトークンで AuthState が LoggedIn に変わり、この画面は閉じる
        }
    }

    fun onWebCancelled() {
        _state.update { it.copy(webLogin = null, message = "ログインがキャンセルされました") }
    }

    fun onWebError() {
        _state.update {
            it.copy(webLogin = null, message = "ネットワークに接続できません。通信状況を確認してください")
        }
    }

    fun onMessageShown() {
        _state.update { it.copy(message = null) }
    }

    private fun messageFor(e: Throwable): String =
        if (e is IOException) {
            "ネットワークに接続できません。通信状況を確認してください"
        } else {
            "ログインに失敗しました。もう一度お試しください"
        }
}
