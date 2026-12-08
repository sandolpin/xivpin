package com.sandolpin.xivpin.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class HomePlaceholderUiState(
    val userName: String? = null,
    val userError: String? = null,
    val probeRunning: Boolean = false,
    val probeResult: String = "",
)

/**
 * 段階1の仮ホーム用。ログイン後にAPIが呼べることの確認と、段階0で調べたAPIの動作確認に使う。
 * 段階3で本物のホームに置き換えるときに削除する。
 */
@HiltViewModel
class HomePlaceholderViewModel @Inject constructor(
    private val api: PixivApiService,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomePlaceholderUiState())
    val state: StateFlow<HomePlaceholderUiState> = _state.asStateFlow()

    fun loadUser(userId: String) {
        val id = userId.toLongOrNull() ?: return
        viewModelScope.launch {
            runCatching { api.userDetail(id) }
                .onSuccess { res -> _state.update { it.copy(userName = res.user.name, userError = null) } }
                .onFailure { e -> _state.update { it.copy(userError = e.toString()) } }
        }
    }

    /** path 例: v1/user/follower   query 例: user_id=123&offset=0 */
    fun probe(path: String, query: String) {
        val params = query.split("&")
            .filter { it.contains("=") }
            .associate { pair ->
                val (key, value) = pair.split("=", limit = 2)
                key.trim() to value.trim()
            }
        _state.update { it.copy(probeRunning = true, probeResult = "") }
        viewModelScope.launch {
            val text = try {
                api.raw(path.trim(), params).string()
            } catch (e: HttpException) {
                "HTTP ${e.code()}\n" + (e.response()?.errorBody()?.string().orEmpty())
            } catch (e: Exception) {
                e.toString()
            }
            _state.update { it.copy(probeRunning = false, probeResult = text.take(MAX_RESULT_LENGTH)) }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    private companion object {
        const val MAX_RESULT_LENGTH = 8000
    }
}
