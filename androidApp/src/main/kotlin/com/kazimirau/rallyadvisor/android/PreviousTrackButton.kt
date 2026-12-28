package com.kazimirau.rallyadvisor.android

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.annotation.RequiresApi

/**
 * Takes "previous track" from a headset or a handlebar remote, also with another app in front, the screen off or music
 * playing, and calls [onPress]. The other media buttons go on to the music app; volume and call buttons never come here.
 *
 * It is a media session, so no permission is needed. Android sends media buttons to the app that last started sound and
 * still plays. So digital silence is played, without audio focus: 0.2 s once when [hold] starts, and while music plays
 * without a break, started anew after each start of the music (Android 8+; before that a music app gets the buttons).
 *
 * Call it on the main thread; the owner must end with `hold(false)`.
 */
class PreviousTrackButton(
    private val context: Context,
    private val passOn: (AudioManager, Int) -> Unit = ::sendMediaKey,
    private val onPress: () -> Unit,
) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val takeButtons = Runnable { take() }
    private val takeIfStillPlaying = Runnable {
        if (Build.VERSION.SDK_INT >= 26 && music?.isPlaying == true) take()
    }
    private val music: MusicWatcher? = if (Build.VERSION.SDK_INT >= 26) MusicWatcher() else null
    private var held = false
    private var session: MediaSession? = null
    private var silence: AudioTrack? = null

    /** Null while the button is not held. */
    val sessionToken: MediaSession.Token? get() = session?.sessionToken

    fun hold(on: Boolean) {
        if (on == held) return
        held = on
        if (on) {
            if (Build.VERSION.SDK_INT >= 26) music?.start()
            take()
        } else {
            if (Build.VERSION.SDK_INT >= 26) music?.stop()
            handler.removeCallbacks(takeButtons)
            handler.removeCallbacks(takeIfStillPlaying)
            release()
        }
    }

    private fun take() {
        if (session == null) session = newSession()
        playSilence(untilStopped = Build.VERSION.SDK_INT >= 26 && music?.isPlaying == true)
    }

    private fun takeSoon() {
        handler.removeCallbacks(takeButtons)
        handler.postDelayed(takeButtons, TAKE_DELAY_MS)
    }

    private fun release() {
        stopSilence()
        session?.release()
        session = null
    }

    /**
     * Steps aside, so that Android gives the key to the music app. After a key that pauses the music the buttons stay
     * with that app until it plays again: Android would forget a paused app, and "play" could not start it any more.
     */
    private fun passToMusicApp(keyCode: Int) {
        val pauses = keyCode in PAUSE_KEYS && Build.VERSION.SDK_INT >= 26 && music?.isPlaying == true
        release()
        handler.postDelayed({
            passOn(audio, keyCode)
            handler.removeCallbacks(takeButtons)
            handler.removeCallbacks(takeIfStillPlaying)
            when {
                !held -> Unit
                pauses -> handler.postDelayed(takeIfStillPlaying, PAUSE_CHECK_MS)
                else -> handler.postDelayed(takeButtons, TAKE_DELAY_MS)
            }
        }, PASS_DELAY_MS)
    }

    /** Sees other apps start media sound. Android hides which app it is, and that is not needed. */
    @RequiresApi(26)
    private inner class MusicWatcher : AudioManager.AudioPlaybackCallback() {
        private var playing = emptySet<AudioPlaybackConfiguration>()
        val isPlaying get() = playing.isNotEmpty()

        fun start() {
            playing = audio.activePlaybackConfigurations.othersMedia()
            audio.registerAudioPlaybackCallback(this, handler)
        }

        fun stop() = audio.unregisterAudioPlaybackCallback(this)

        override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
            val now = configs.othersMedia()
            val started = (now - playing).isNotEmpty()
            playing = now
            if (!held) return
            // With nothing else playing the buttons stay here without the silence.
            if (started) takeSoon() else if (now.isEmpty()) stopSilence()
        }

        // The silence is marked as SONIFICATION, so it does not set itself off again.
        private fun List<AudioPlaybackConfiguration>.othersMedia() = filter {
            it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA &&
                it.audioAttributes.contentType != AudioAttributes.CONTENT_TYPE_SONIFICATION
        }.toSet()
    }

    private fun newSession() = MediaSession(context, "RallyAdvisor previous track").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val key = mediaButtonIntent.keyEvent() ?: return false
                // One press, not a held button.
                if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) {
                    if (key.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) onPress() else passToMusicApp(key.keyCode)
                }
                return true
            }
        })
        // "Playing", because a headset may send track buttons only then.
        setPlaybackState(
            PlaybackState.Builder()
                .setState(PlaybackState.STATE_PLAYING, 0L, 0f)
                .setActions(PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .build(),
        )
        isActive = true
    }

    private fun stopSilence() {
        silence?.release()
        silence = null
    }

    private fun playSilence(untilStopped: Boolean) {
        stopSilence()
        val rate = 8_000
        val samples = ShortArray(rate / 5)
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            try {
                track.write(samples, 0, samples.size)
                if (untilStopped) {
                    track.setLoopPoints(0, samples.size, -1)
                } else {
                    track.setNotificationMarkerPosition(samples.size)
                    track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                        override fun onMarkerReached(t: AudioTrack) {
                            if (t === silence) stopSilence()
                        }
                        override fun onPeriodicNotification(t: AudioTrack) {}
                    })
                }
                track.play()
                silence = track
            } catch (e: IllegalStateException) {
                track.release()
            }
        } catch (e: UnsupportedOperationException) {
            // No audio output right now: the button works once no other app holds the media buttons.
        }
    }

    private fun Intent.keyEvent(): KeyEvent? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        else @Suppress("DEPRECATION") getParcelableExtra(Intent.EXTRA_KEY_EVENT)

    private companion object {
        /** Long enough for a music app to get its key, or to finish starting its sound, before the buttons are taken. */
        const val TAKE_DELAY_MS = 500L

        /** Until Android has made the music app the receiver of the buttons again; a key sent at once can be lost. */
        const val PASS_DELAY_MS = 100L

        /** A music app fades out and closes its sound within this time. */
        const val PAUSE_CHECK_MS = 2_000L

        val PAUSE_KEYS = setOf(
            KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP, KeyEvent.KEYCODE_HEADSETHOOK,
        )
    }
}

private fun sendMediaKey(audio: AudioManager, keyCode: Int) {
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
}
