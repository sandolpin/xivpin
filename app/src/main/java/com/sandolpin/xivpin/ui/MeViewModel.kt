package com.sandolpin.xivpin.ui

import androidx.lifecycle.ViewModel
import com.sandolpin.xivpin.data.remote.dto.UserDto
import com.sandolpin.xivpin.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** ログイン中の自分の情報(ホームのアバター、マイ画面)。アプリ最上位で1つだけ作る。 */
@HiltViewModel
class MeViewModel @Inject constructor(
    private val users: UserRepository,
) : ViewModel() {

    val me: StateFlow<UserDto?> = users.me

    suspend fun load(userId: String) {
        users.loadMe(userId)
    }

    fun reset() = users.reset()
}
