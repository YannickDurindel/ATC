package app.atc.player.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.atc.player.MainActivity
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Foreground media service: keeps the stream alive with the screen off and drives the notification. */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val handler = Handler(Looper.getMainLooper())
    private var retries = 0

    private val sleepRunnable = Runnable {
        player.pause()
        sleepEndsAt = 0L
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val http = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
        val dataSource = DefaultDataSource.Factory(
            this, OkHttpDataSource.Factory(http).setUserAgent("ATC-Android/1.0"),
        )
        // Live audio: small buffers so you hear the radio close to real time.
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(4_000, 20_000, 1_500, 2_500)
            .build()
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .setLoadControl(load)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Streams drop now and then; reconnect with a short backoff.
                if (retries < 8) {
                    retries++
                    handler.postDelayed({
                        player.prepare(); player.play()
                    }, (retries * 1500L).coerceAtMost(8000L))
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) retries = 0
            }
        })
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player).setSessionActivity(open).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady) stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        session?.release(); session = null
        player.release()
        instance = null
        super.onDestroy()
    }

    private fun scheduleSleep(minutes: Int) {
        handler.removeCallbacks(sleepRunnable)
        if (minutes > 0) {
            sleepEndsAt = System.currentTimeMillis() + minutes * 60_000L
            handler.postDelayed(sleepRunnable, minutes * 60_000L)
        } else sleepEndsAt = 0L
    }

    companion object {
        private var instance: PlaybackService? = null
        /** Epoch ms when the sleep timer fires, or 0 when off. */
        @Volatile var sleepEndsAt: Long = 0L
            private set

        fun setSleepTimer(minutes: Int) { instance?.scheduleSleep(minutes) }
    }
}
