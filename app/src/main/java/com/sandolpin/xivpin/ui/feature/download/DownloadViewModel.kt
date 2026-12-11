package com.sandolpin.xivpin.ui.feature.download

import androidx.lifecycle.ViewModel
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.data.repository.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** ダウンロードの画面側の窓口。実際の処理は [DownloadRepository]。 */
@HiltViewModel
class DownloadViewModel @Inject constructor(
    private val repository: DownloadRepository,
) : ViewModel() {
    val tasks = repository.tasks
    val messages = repository.messages

    fun enqueue(detail: IllustDetail, pages: List<Int>? = null) = repository.enqueue(detail, pages)
    fun retry(id: Long) = repository.retry(id)
    fun cancel(id: Long) = repository.cancel(id)
    fun clearFinished() = repository.clearFinished()
}
