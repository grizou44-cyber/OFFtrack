package fr.offtrack.app

import android.app.Activity
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote

object SpotifyRemoteManager {
    @Volatile private var remote: SpotifyAppRemote? = null

    fun connect(activity: Activity, clientId: String, redirectUri: String, callback: (Boolean, String) -> Unit) {
        if (clientId.isBlank()) {
            callback(false, "Renseigne d'abord le Client ID Spotify.")
            return
        }
        val params = ConnectionParams.Builder(clientId)
            .setRedirectUri(redirectUri)
            .showAuthView(true)
            .build()
        SpotifyAppRemote.connect(activity, params, object : Connector.ConnectionListener {
            override fun onConnected(appRemote: SpotifyAppRemote) {
                remote = appRemote
                callback(true, "Spotify connecté.")
            }
            override fun onFailure(error: Throwable) {
                remote = null
                callback(false, "Connexion Spotify impossible : ${error.localizedMessage ?: "erreur inconnue"}")
            }
        })
    }

    fun play(uri: String, callback: (Boolean, String) -> Unit) {
        val app = remote
        if (app == null) {
            callback(false, "Connecte Spotify avant de lancer un contenu.")
            return
        }
        if (!uri.startsWith("spotify:") && !uri.startsWith("https://open.spotify.com/")) {
            callback(false, "Utilise un URI Spotify ou un lien open.spotify.com.")
            return
        }
        val spotifyUri = if (uri.startsWith("https://open.spotify.com/")) {
            val parts = uri.substringAfter("open.spotify.com/").substringBefore("?").split("/")
            if (parts.size >= 2) "spotify:${parts[0]}:${parts[1]}" else uri
        } else uri
        app.playerApi.play(spotifyUri).setResultCallback {
            callback(true, "Lecture demandée à Spotify.")
        }.setErrorCallback { error ->
            callback(false, "Spotify n'a pas démarré la lecture : ${error.localizedMessage ?: "erreur"}")
        }
    }

    fun pause(callback: (Boolean, String) -> Unit) {
        val app = remote ?: run { callback(false, "Spotify n'est pas connecté."); return }
        app.playerApi.pause().setResultCallback { callback(true, "Lecture en pause.") }
            .setErrorCallback { callback(false, "Pause impossible : ${it.localizedMessage}") }
    }

    fun resume(callback: (Boolean, String) -> Unit) {
        val app = remote ?: run { callback(false, "Spotify n'est pas connecté."); return }
        app.playerApi.resume().setResultCallback { callback(true, "Lecture reprise.") }
            .setErrorCallback { callback(false, "Reprise impossible : ${it.localizedMessage}") }
    }

    fun disconnect() {
        remote?.let { SpotifyAppRemote.disconnect(it) }
        remote = null
    }
}
