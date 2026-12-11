package com.example.mp3player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.io.File

class PlayerService : Service() {

    private var player: MediaPlayer? = null
    private var order: List<String> = emptyList()
    private var index = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        // Doit être appelé rapidement après startForegroundService (Android 14).
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification("Lecture aléatoire"),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        when (intent?.action) {
            ACTION_START -> {
                order = Library.tracks.shuffled()
                index = -1
                playNext(0)
            }
            ACTION_NEXT -> {
                if (order.isEmpty()) order = Library.tracks.shuffled()
                playNext(0)
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun playNext(failures: Int) {
        if (order.isEmpty() || failures > 20) {
            stopSelf()
            return
        }
        index++
        if (index >= order.size) {
            order = Library.tracks.shuffled()
            index = 0
        }
        val path = order[index]
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA).build()
                )
                setDataSource(path)
                setOnCompletionListener { playNext(0) }
                setOnErrorListener { _, _, _ -> playNext(failures + 1); true }
                prepare()
                start()
            }
            val title = File(path).nameWithoutExtension
            Library.onTitle?.invoke(title)
            getSystemService(NotificationManager::class.java)
                .notify(NOTIF_ID, buildNotification(title))
        } catch (e: Exception) {
            playNext(failures + 1)
        }
    }

    private fun buildNotification(text: String): Notification {
        val next = PendingIntent.getService(
            this, 1,
            Intent(this, PlayerService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Lecteur MP3")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_next, "Suivant", next)
            .build()
    }

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL, "Lecture", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.mp3player.START"
        const val ACTION_NEXT = "com.example.mp3player.NEXT"
        const val ACTION_STOP = "com.example.mp3player.STOP"
        private const val CHANNEL = "playback"
        private const val NOTIF_ID = 1
    }
}
