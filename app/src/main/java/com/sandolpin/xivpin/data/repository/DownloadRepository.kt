package com.sandolpin.xivpin.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.DownloadNamePart
import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.service.DownloadService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

enum class DownloadStatus { QUEUED, RUNNING, DONE, FAILED, CANCELED }

/** ダウンロード1件(作品1つ分。複数枚の作品は、全ページで1件)。 */
data class DownloadTask(
    val id: Long,
    val workId: Long,
    val title: String,
    val authorId: Long,
    val authorName: String,
    /** ダウンロードするページのオリジナル画質の画像URL(選んだページだけ) */
    val pageUrls: List<String>,
    /** pageUrls それぞれが、作品の何ページ目か(0始まり)。ファイル名の _p0 などに使う */
    val pageIndexes: List<Int> = pageUrls.indices.toList(),
    /** 作品の全ページ数(1枚だけの作品はファイル名に _p を付けない) */
    val workPageCount: Int = pageUrls.size,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val donePages: Int = 0,
    val error: String? = null,
    /** 保存できた画像のUri(完了通知に画像を出すのに使う。Android 9以前は空) */
    val savedUris: List<String> = emptyList(),
) {
    val totalPages: Int get() = pageUrls.size
    val isActive: Boolean get() = status == DownloadStatus.QUEUED || status == DownloadStatus.RUNNING
}

/**
 * 作品の画像を、端末のギャラリー(Pictures/Xivpin)に保存する。
 *
 * - 保存は1件ずつ順番に行う(同時に多くの通信をしない)
 * - 通知(進捗・完了)は [DownloadService] が、この [tasks] を見て出す。
 *   アプリを閉じても、通知が出ている間はダウンロードが続く(フォアグラウンドサービス)
 * - 一覧は、アプリを起動してからの分だけ(再起動すると消える。保存済みの画像はギャラリーに残る)
 * - ファイル名は、設定の「保存するファイル名」に従う。複数枚は末尾に _p0, _p1, … を付ける
 */
@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @Named("image") private val client: OkHttpClient,
    private val settings: SettingsDataStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<Long>(Channel.UNLIMITED)

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /** 画面下のスナックバーに出す知らせ(完了・失敗など)。 */
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var nextId = 1L
    private val canceledIds = HashSet<Long>()

    @Volatile
    private var currentCall: Call? = null

    init {
        scope.launch {
            for (id in queue) runTask(id)
        }
    }

    /**
     * ダウンロードを始める(順番待ちに入れる)。同じ作品が実行中・待機中なら、何もしない。
     * @param pages ダウンロードするページ(0始まり)。null なら全ページ
     */
    fun enqueue(detail: IllustDetail, pages: List<Int>? = null) {
        val all = detail.pageOriginalUrls
        val indexes = (pages ?: all.indices.toList()).filter { it in all.indices }.distinct().sorted()
        val urls = indexes.map { all[it] }
        if (urls.isEmpty()) {
            _messages.tryEmit("ダウンロードできる画像がありません")
            return
        }
        val id: Long
        synchronized(this) {
            if (_tasks.value.any { it.workId == detail.item.id && it.isActive }) {
                _messages.tryEmit("すでにダウンロード中です")
                return
            }
            id = nextId++
            val task = DownloadTask(
                id = id,
                workId = detail.item.id,
                title = detail.item.title,
                authorId = detail.item.authorId,
                authorName = detail.item.authorName,
                pageUrls = urls,
                pageIndexes = indexes,
                workPageCount = all.size,
            )
            _tasks.update { listOf(task) + it }
        }
        _messages.tryEmit("ダウンロードを始めます(${urls.size}枚)")
        startService()
        queue.trySend(id)
    }

    fun retry(id: Long) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        if (task.isActive) return
        synchronized(canceledIds) { canceledIds.remove(id) }
        update(id) { it.copy(status = DownloadStatus.QUEUED, donePages = 0, error = null, savedUris = emptyList()) }
        startService()
        queue.trySend(id)
    }

    fun cancel(id: Long) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        when (task.status) {
            DownloadStatus.QUEUED -> update(id) { it.copy(status = DownloadStatus.CANCELED) }
            DownloadStatus.RUNNING -> {
                synchronized(canceledIds) { canceledIds.add(id) }
                currentCall?.cancel()
            }
            else -> Unit
        }
    }

    /** 完了・失敗・中止したものを一覧から消す(ギャラリーの画像は消さない)。 */
    fun clearFinished() {
        _tasks.update { list -> list.filter { it.isActive } }
    }

    private fun startService() {
        try {
            ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
        } catch (e: Exception) {
            // 通知なしでも、ダウンロード自体はこのアプリが動いている間は続く
        }
    }

    private fun update(id: Long, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private fun isCanceled(id: Long) = synchronized(canceledIds) { id in canceledIds }

    private suspend fun runTask(id: Long) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        if (task.status != DownloadStatus.QUEUED) return // 待機中に中止されたもの
        update(id) { it.copy(status = DownloadStatus.RUNNING) }
        try {
            val baseName = buildBaseName(task, settings.settings.first())
            task.pageUrls.forEachIndexed { index, url ->
                if (isCanceled(id)) throw CancellationFromUser()
                val name = if (task.workPageCount == 1) baseName else "${baseName}_p${task.pageIndexes[index]}"
                val uri = downloadOne(url, name)
                update(id) {
                    it.copy(donePages = index + 1, savedUris = if (uri != null) it.savedUris + uri else it.savedUris)
                }
            }
            update(id) { it.copy(status = DownloadStatus.DONE) }
            _messages.tryEmit("ダウンロード完了: ${task.title}")
        } catch (e: CancellationFromUser) {
            update(id) { it.copy(status = DownloadStatus.CANCELED) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isCanceled(id)) {
                update(id) { it.copy(status = DownloadStatus.CANCELED) }
            } else {
                update(id) { it.copy(status = DownloadStatus.FAILED, error = e.toUserMessage()) }
                _messages.tryEmit("ダウンロードに失敗しました: ${task.title}")
            }
        } finally {
            currentCall = null
            synchronized(canceledIds) { canceledIds.remove(id) }
        }
    }

    /** ユーザーが中止したことを表す(失敗とは区別する)。 */
    private class CancellationFromUser : Exception()

    private fun downloadOne(url: String, name: String): String? {
        val call = client.newCall(Request.Builder().url(url).build())
        currentCall = call
        call.execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("空の応答です")
            val extension = extensionOf(url)
            return save(name, extension, body.byteStream())
        }
    }

    /** 保存して、そのUriを返す(Android 9以前は、共有できるUriがないので null)。 */
    private fun save(name: String, extension: String, input: InputStream): String? {
        val mime = mimeOf(extension)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.$extension")
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("保存先を作れませんでした")
            try {
                resolver.openOutputStream(uri)?.use { out -> input.copyTo(out) }
                    ?: throw IOException("保存先を開けませんでした")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return uri.toString()
            } catch (e: Exception) {
                resolver.delete(uri, null, null) // 途中までのファイルを残さない
                throw e
            }
        } else {
            // Android 9以前: 公開フォルダに直接書く(保存の許可が必要)
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER)
            if (!dir.exists() && !dir.mkdirs()) throw IOException("フォルダを作れませんでした")
            var file = File(dir, "$name.$extension")
            var n = 1
            while (file.exists()) file = File(dir, "$name($n++).$extension")
            try {
                file.outputStream().use { out -> input.copyTo(out) }
            } catch (e: Exception) {
                file.delete()
                throw e
            }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
            return null
        }
    }

    private fun extensionOf(url: String): String {
        val ext = url.substringBefore('?').substringAfterLast('.', "").lowercase()
        return if (ext in KNOWN_EXTENSIONS) ext else "jpg"
    }

    private fun mimeOf(extension: String) = when (extension) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    /** 設定の順に要素を「_」でつなぐ。ファイル名に使えない文字は「_」にする。 */
    private fun buildBaseName(task: DownloadTask, s: AppSettings): String {
        val parts = s.downloadName.ifEmpty { listOf(DownloadNamePart.ILLUST_ID) }.map { part ->
            when (part) {
                DownloadNamePart.ILLUST_ID -> task.workId.toString()
                DownloadNamePart.TITLE -> task.title
                DownloadNamePart.USER_ID -> task.authorId.toString()
                DownloadNamePart.USER_NAME -> task.authorName
            }
        }
        val joined = parts.joinToString("_").replace(ILLEGAL_CHARS, "_").trim().trim('.')
        return joined.take(MAX_NAME_LENGTH).ifEmpty { task.workId.toString() }
    }

    private companion object {
        const val FOLDER = "Xivpin"
        const val MAX_NAME_LENGTH = 120
        val KNOWN_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp")
        val ILLEGAL_CHARS = Regex("""[\\/:*?"<>|\r\n\t]""")
    }
}
