package fr.offtrack.app

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Lecteur autonome OffTrack.
 *
 * Il ne reçoit que des URI dont l'utilisation et la diffusion dans OffTrack
 * sont autorisées (flux radio documenté, podcast autorisé ou fichier local).
 * Les URL des radios ne sont volontairement pas codées en dur : elles doivent
 * être validées auprès de chaque éditeur avant activation.
 */
class FreeAudioPlayer(context: Context) {
    private val player = ExoPlayer.Builder(context.applicationContext).build()

    val isPlaying: Boolean
        get() = player.isPlaying

    val playbackState: Int
        get() = player.playbackState

    fun play(uri: String) {
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.play()
    }

    fun pause() = player.pause()

    fun resume() = player.play()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun addListener(listener: Player.Listener) = player.addListener(listener)

    fun removeListener(listener: Player.Listener) = player.removeListener(listener)

    fun release() = player.release()
}
