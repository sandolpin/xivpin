package com.sandolpin.xivpin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.data.repository.AuthRepository
import com.sandolpin.xivpin.data.repository.DeepLinkRepository
import com.sandolpin.xivpin.data.repository.AuthState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
    settingsDataStore: SettingsDataStore,
    val deepLinks: DeepLinkRepository,
) : ViewModel() {

    /** 設定。最初の読み込みが終わるまでは初期値(ダークモードが一瞬ずれないよう、スプラッシュ中に読み終わる)。 */
    val settings: StateFlow<AppSettings> = settingsDataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())


    /** 最初のトークン確認が終わるまでは Loading。 */
    val authState: StateFlow<AuthState> = authRepository.authState
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)
}
