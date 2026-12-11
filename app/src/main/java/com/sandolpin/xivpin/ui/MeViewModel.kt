package com.sandolpin.xivpin.ui

import androidx.lifecycle.ViewModel
import com.sandolpin.xivpin.data.remote.dto.UserDto
import com.sandolpin.xivpin.data.repository.AuthRepository
import com.sandolpin.xivpin.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** ログイン中の自分の情報(ホームのアバター、マイ画面)。アプリ最上位で1つだけ作る。 */
@HiltViewModel
class MeViewModel @Inject constructor(
    private val users: UserRepository,
    private val auth: AuthRepository,
) : ViewModel() {

    val me: StateFlow<UserDto?> = users.me

    suspend fun load(userId: String) {
        users.loadMe(userId)
        // 切り替えの一覧に出す名前とアイコンを、自分の情報から更新する
        users.me.value?.let { auth.syncCurrentAccount(it.name, it.profileImageUrls?.medium) }
    }

    fun reset() = users.reset()
}
