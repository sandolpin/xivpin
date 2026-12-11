package com.sandolpin.xivpin.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.core.auth.SavedAccount
import com.sandolpin.xivpin.data.repository.AuthRepository
import com.sandolpin.xivpin.data.repository.AuthState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsDataStore,
    private val auth: AuthRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = store.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** 設定を1項目変える。例: `viewModel.update { it.copy(showR18 = true) }` */
    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { store.update(transform) }
    }

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }

    /** 切り替えられるアカウントの一覧と、いま使っているアカウント */
    val accounts: StateFlow<List<SavedAccount>> = auth.accounts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentUserId: StateFlow<String?> = auth.authState
        .map { (it as? AuthState.LoggedIn)?.userId }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 切り替える。終わったら onDone(失敗の理由。成功は null)。成功すると画面全体が新しいアカウントで作り直される。 */
    fun switchTo(userId: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            onDone(auth.switchTo(userId).exceptionOrNull()?.let { it.message ?: "切り替えに失敗しました" })
        }
    }

    /** 別のアカウントを追加する(ログイン画面に戻る。いまのアカウントは残る)。 */
    fun addAccount() {
        viewModelScope.launch { auth.beginAddAccount() }
    }
}
