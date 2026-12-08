package com.sandolpin.xivpin.ui

import androidx.lifecycle.ViewModel
import com.sandolpin.xivpin.data.repository.DeepLink
import com.sandolpin.xivpin.data.repository.DeepLinkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** 外部のリンクの預かり所([DeepLinkRepository])を、ナビゲーションから使うための窓口。 */
@HiltViewModel
class DeepLinkViewModel @Inject constructor(
    private val repository: DeepLinkRepository,
) : ViewModel() {
    val pending: StateFlow<DeepLink?> = repository.pending

    fun consume() = repository.consume()
}
