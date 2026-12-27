package com.kazimirau.rallyadvisor.android

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.view.KeyEvent

/**
 * Takes "previous track" from a headset or a handlebar remote, also with another app in front or the screen off, and
 * calls [onPress]. Every other media button is left alone; volume and call buttons never come here.
 *
 * It is a media session, so no permission is needed. Android sends media buttons to the app that last played sound:
 * [hold] therefore plays 0.2 s of digital silence once, without audio focus, so other sound is neither paused nor
 * lowered. A music app that plays later gets the buttons, and keeps them until [hold] is turned off and on again.
 *
 * Call it on the main thread; the owner must end with `hold(false)`.
 */
class PreviousTrackButton(private val context: Context, private val onPress: () -> Unit) {
    private var session: MediaSession? = null

    /** Null while the button is not held. */
    val sessionToken: MediaSession.Token? get() = session?.sessionToken

    fun hold(on: Boolean) {
        if (on == (session != null)) return
        if (on) {
            session = newSession()
            playSilence()
        } else {
            session?.release()
            session = null
        }
    }

    private fun newSession() = MediaSession(context, "RallyAdvisor previous track").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val key = mediaButtonIntent.keyEvent() ?: return false
                if (key.keyCode != KeyEvent.KEYCODE_MEDIA_PREVIOUS) return false
                // One press, not a held button.
                if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) onPress()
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

    private fun playSilence() {
        val rate = 8_000
        val samples = ShortArray(rate / 5)
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            try {
                track.write(samples, 0, samples.size)
                track.setNotificationMarkerPosition(samples.size)
                track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack) = t.release()
                    override fun onPeriodicNotification(t: AudioTrack) {}
                })
                track.play()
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
}
