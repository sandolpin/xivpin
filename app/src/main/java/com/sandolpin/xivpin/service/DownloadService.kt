package com.sandolpin.xivpin.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sandolpin.xivpin.MainActivity
import com.sandolpin.xivpin.data.repository.DownloadRepository
import com.sandolpin.xivpin.data.repository.DownloadStatus
import com.sandolpin.xivpin.data.repository.DownloadTask
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ダウンロード中の通知を出し続けるためのフォアグラウンドサービス。
 * 実際の保存は [DownloadRepository] が行い、このサービスはその進み具合を通知に映すだけ。
 * 待機中・実行中のダウンロードが無くなったら、完了(失敗)の通知を出して自分で止まる。
 */
@AndroidEntryPoint
class DownloadService : Service() {

    @Inject
    lateinit var repository: DownloadRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var collecting = false
    private val notified = HashSet<Long>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
        // 開始から数秒以内に通知を出す決まり
        ServiceCompat.startForeground(
            this,
            PROGRESS_ID,
            progressNotification(title = "ダウンロードの準備中", done = 0, total = 0),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!collecting) {
            collecting = true
            scope.launch {
                repository.tasks.collect { tasks ->
                    val active = tasks.filter { it.isActive }
                    if (active.isNotEmpty()) {
                        val running = active.firstOrNull { it.status == DownloadStatus.RUNNING } ?: active.first()
                        val remaining = active.size - 1
                        val title = buildString {
                            append("ダウンロード中: ").append(running.title)
                            if (remaining > 0) append("(ほか${remaining}件待ち)")
                        }
                        NotificationManagerCompat.from(this@DownloadService).apply {
                            if (canNotify()) {
                                notify(PROGRESS_ID, progressNotification(title, running.donePages, running.totalPages))
                            }
                        }
                    } else {
                        notifyFinished(tasks)
                        ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** 完了・失敗した分の通知を、1件ずつ出す(同じものを2回出さない)。完了には、保存した画像を添える。 */
    private fun notifyFinished(tasks: List<DownloadTask>) {
        if (!canNotify()) return
        val targets = tasks.filter {
            (it.status == DownloadStatus.DONE || it.status == DownloadStatus.FAILED) && notified.add(it.id)
        }
        if (targets.isEmpty()) return
        // 画像の読み込みは重いので、裏で行ってから通知する
        scope.launch {
            val manager = NotificationManagerCompat.from(this@DownloadService)
            targets.forEach { task ->
                val done = task.status == DownloadStatus.DONE
                val firstUri = if (done) task.savedUris.firstOrNull()?.let(Uri::parse) else null
                val bitmap = firstUri?.let { withContext(Dispatchers.IO) { loadThumbnail(it) } }
                val builder = NotificationCompat.Builder(this@DownloadService, CHANNEL_DONE)
                    .setSmallIcon(if (done) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error)
                    .setContentTitle(if (done) "ダウンロード完了" else "ダウンロードに失敗しました")
                    .setContentText(if (done) "${task.title}(${task.totalPages}枚)" else task.title)
                    .setContentIntent(if (firstUri != null) viewImageIntent(firstUri, task.id) else openAppIntent())
                    .setAutoCancel(true)
                if (bitmap != null) {
                    // 折りたたみ時は右側のサムネイル、展開すると大きな画像になる
                    builder.setLargeIcon(bitmap)
                    builder.setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(bitmap)
                            .bigLargeIcon(null as Bitmap?),
                    )
                }
                manager.notify(DONE_ID_BASE + (task.id % 1000).toInt(), builder.build())
            }
        }
    }

    /** 通知に出す画像。大きな画像をそのまま読むと重いので、幅1024px程度に縮めて読む。 */
    private fun loadThumbnail(uri: Uri): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= THUMB_WIDTH) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    } catch (e: Exception) {
        null
    }

    /** 通知を押したとき、保存した画像をギャラリーなどで開く。 */
    private fun viewImageIntent(uri: Uri, taskId: Long): PendingIntent = PendingIntent.getActivity(
        this,
        taskId.toInt(),
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/*")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun progressNotification(title: String, done: Int, total: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(if (total > 0) "$done / $total 枚" else null)
            .setProgress(total, done, total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent())
            .build()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Android 13以降は、通知の許可がないと通知を出せない(出そうとしても何も起きない)。 */
    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, "ダウンロードの進行", NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, "ダウンロードの完了", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    private companion object {
        const val CHANNEL_PROGRESS = "download_progress"
        const val CHANNEL_DONE = "download_done"
        const val PROGRESS_ID = 1001
        const val DONE_ID_BASE = 2000
        const val THUMB_WIDTH = 1024
    }
}
