package com.wdsdgjx1.ds.feature.music

import android.net.Uri
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * 音乐后台播放服务（Media3 MediaSessionService）：
 * - 通知栏上一首/播放暂停/下一首由 Media3 MediaSession 自动提供；
 * - ACTION_STOP 或 stopService 后 onDestroy 释放 ExoPlayer/MediaSession（5 秒内）。
 */
@OptIn(UnstableApi::class)
class MusicService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val p = ExoPlayer.Builder(this).build()
        player = p
        session = MediaSession.Builder(this, p).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            player?.stop()
            player?.clearMediaItems()
            stopSelf()
            return START_NOT_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = player
        if (p == null || !p.isPlaying) stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        session?.release()
        session = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "音乐播放", NotificationManager.IMPORTANCE_LOW)
            ch.description = "本地音乐播放控制"
            nm.createNotificationChannel(ch)
        }
    }

    companion object {
        const val ACTION_STOP = "com.wdsdgjx1.ds.action.MUSIC_STOP"
        const val CHANNEL_ID = "ds_music"
        const val NOTIFICATION_ID = 1001
    }
}

/** 本地音乐扫描与手动选择（不申请音频/存储权限：仅扫描应用专属目录 + 用户主动选择的音频）。 */
object LocalMusic {
    private val AUDIO_EXT = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus")

    fun appMusicDirs(context: android.content.Context): List<java.io.File> = listOfNotNull(
        java.io.File(context.filesDir, "music"),
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC),
    )

    fun scan(context: android.content.Context): List<LocalMusicTrack> {
        val out = ArrayList<LocalMusicTrack>()
        for (dir in appMusicDirs(context)) {
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (!f.isFile) continue
                val ext = f.extension.lowercase()
                if (ext !in AUDIO_EXT) continue
                out.add(
                    LocalMusicTrack(
                        title = f.nameWithoutExtension,
                        uri = Uri.fromFile(f).toString(),
                        source = "应用音乐目录",
                    ),
                )
            }
        }
        return out.sortedBy { it.title }
    }
}

data class LocalMusicTrack(val title: String, val uri: String, val source: String)
