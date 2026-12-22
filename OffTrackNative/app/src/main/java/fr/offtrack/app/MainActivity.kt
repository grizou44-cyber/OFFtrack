package fr.offtrack.app

import android.content.Context
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import org.json.JSONArray
import org.json.JSONObject

private val Accent = Color(0xFFE46F4B)
private val Ink = Color(0xFF202126)
private val Muted = Color(0xFF888991)
private val Paper = Color(0xFFF4F1EB)
private val Night = Color(0xFF111318)
private val CardLight = Color(0xFFFFFEFC)
private val CardDark = Color(0xFF20242B)

data class Track(val uri: String, val title: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OffTrackApp() }
    }
}

@Composable
private fun OffTrackApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("offtrack_v1", Context.MODE_PRIVATE) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var tab by remember { mutableStateOf("Accueil") }
    var tracks by remember { mutableStateOf(loadTracks(prefs)) }
    var programs by remember { mutableStateOf(loadPrograms(prefs)) }
    var programName by remember { mutableStateOf("Mon trajet") }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("Aucun contenu en lecture") }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var playerReady by remember { mutableStateOf(false) }
    val bg = if (dark) Night else Paper
    val fg = if (dark) Color(0xFFF5F2EC) else Ink
    val panel = if (dark) CardDark else CardLight

    DisposableEffect(context) {
        val token = SessionToken(context, android.content.ComponentName(context, OffTrackPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                controller = future.get()
                playerReady = true
                controller?.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                    override fun onMediaMetadataChanged(metadata: MediaMetadata) {
                        currentTitle = metadata.title?.toString() ?: "Lecture en cours"
                    }
                    override fun onPlaybackStateChanged(state: Int) {
                        duration = controller?.duration?.coerceAtLeast(0L) ?: 0L
                    }
                })
            } catch (_: Exception) { playerReady = false }
        }, MoreExecutors.directExecutor())
        onDispose { MediaController.releaseFuture(future) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment ?: "Audio"
            if (tracks.none { it.uri == uri.toString() }) tracks = tracks + Track(uri.toString(), name)
        }
        saveTracks(prefs, tracks)
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Accent, background = bg, surface = panel, onBackground = fg, onSurface = fg) else lightColorScheme(primary = Accent, background = bg, surface = panel, onBackground = fg, onSurface = fg)) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                Column {
                    MiniPlayer(currentTitle, isPlaying, panel, fg, { controller?.let { if (it.isPlaying) it.pause() else if (it.mediaItemCount > 0) it.play() } })
                    NavigationBar(containerColor = bg, tonalElevation = 0.dp) {
                        listOf("Accueil" to Icons.Filled.Home, "Explorer" to Icons.Filled.Explore, "Studio" to Icons.Filled.Tune, "Bibliothèque" to Icons.Filled.Bookmarks).forEach { (name, icon) ->
                            NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = fg, indicatorColor = Accent.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                        }
                    }
                }
            }
        ) { padding ->
            when (tab) {
                "Accueil" -> HomeScreen(Modifier.padding(padding), dark, fg, panel, currentTitle, isPlaying, tracks.size, programs.size,
                    { picker.launch(arrayOf("audio/*")) },
                    { dark = !dark; prefs.edit().putBoolean("dark", dark).apply() },
                    { controller?.let { c -> if (c.mediaItemCount > 0) { if (c.isPlaying) c.pause() else c.play() } } },
                    { tab = "Studio" })
                "Explorer" -> ExplorerScreen(Modifier.padding(padding), fg, panel, context) { streamName, streamUrl ->
                    val item = MediaItem.Builder().setUri(Uri.parse(streamUrl)).setMediaMetadata(MediaMetadata.Builder().setTitle(streamName).setArtist("Flux audio externe").build()).build()
                    controller?.setMediaItem(item); controller?.prepare(); controller?.play()
                }
                "Studio" -> StudioScreen(Modifier.padding(padding), fg, panel, tracks, programName, { programName = it },
                    { picker.launch(arrayOf("audio/*")) },
                    { track -> tracks = tracks + track; saveTracks(prefs, tracks) },
                    { name, selection ->
                        if (selection.isNotEmpty()) {
                            programs = programs.filterNot { it.first == name } + (name to selection)
                            savePrograms(prefs, programs)
                        }
                    },
                    { selection ->
                        if (selection.isNotEmpty()) {
                            val items = selection.map { t -> MediaItem.Builder().setUri(Uri.parse(t.uri)).setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setArtist("Fichier local").build()).build() }
                            controller?.setMediaItems(items); controller?.prepare(); controller?.play()
                            tab = "Accueil"
                        }
                    })
                else -> LibraryScreen(Modifier.padding(padding), fg, panel, tracks, programs,
                    { track -> playTracks(controller, listOf(track)); tab = "Accueil" },
                    { name, list -> playTracks(controller, list); tab = "Accueil" },
                    { track -> tracks = tracks.filterNot { it.uri == track.uri }; saveTracks(prefs, tracks) },
                    { picker.launch(arrayOf("audio/*")) })
            }
        }
    }
}

private fun playTracks(controller: MediaController?, tracks: List<Track>) {
    if (tracks.isEmpty()) return
    val items = tracks.map { t -> MediaItem.Builder().setUri(Uri.parse(t.uri)).setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setArtist("Fichier local").build()).build() }
    controller?.setMediaItems(items); controller?.prepare(); controller?.play()
}

@Composable
private fun HomeScreen(modifier: Modifier, dark: Boolean, fg: Color, panel: Color, title: String, playing: Boolean, trackCount: Int, programCount: Int, onAdd: () -> Unit, onTheme: () -> Unit, onPlay: () -> Unit, onStudio: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(21.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("OFF", fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-2.5).sp, color = fg, lineHeight = 31.sp)
                    Text("Track  /  L'ÉCOUTE HORS PISTE", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = Muted)
                }
                IconButton(onClick = onTheme) { Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Thème", tint = fg) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("PRENDS LA ROUTE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Ton trajet.\nTa bande-son.", color = fg, fontSize = 36.sp, lineHeight = 39.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp)
                Text("Les contenus que tu choisis, dans l'ordre qui te plaît.", color = Muted, fontSize = 13.sp)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("BIBLIOTHÈQUE", "$trackCount fichier(s)", panel, fg, Modifier.weight(1f))
                MetricCard("PROGRAMMES", "$programCount créé(s)", panel, fg, Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(if (dark) listOf(Color(0xFF323943), Color(0xFF191D24), Color(0xFF8A4936)) else listOf(Color(0xFFE6B29A), Color(0xFFB75E43), Color(0xFF30343D)))).padding(20.dp)) {
                Text("OFFTRACK  /  PLAYER", color = Color.White.copy(alpha = .72f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(27.dp))
                Text(if (title == "Aucun contenu en lecture") "Le prochain trajet\ncommence ici." else title, color = Color.White, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (playing) "LECTURE EN COURS" else "PRÊT À ÉCOUTER", color = Color.White.copy(alpha = .72f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color.White, shape = CircleShape, modifier = Modifier.size(54.dp).clickable(onClick = onPlay)) {
                        Box(contentAlignment = Alignment.Center) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = Accent, modifier = Modifier.size(31.dp)) }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("CONSTRUIS TON ÉCOUTE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text("Ajoute tes propres contenus", color = fg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onStudio) { Text("STUDIO", color = Accent, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panel).clickable(onClick = onAdd).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LibraryMusic, null, tint = Accent, modifier = Modifier.size(25.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Importer des fichiers audio", color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("MP3, M4A, AAC et formats lus par Android", color = Muted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.Add, null, tint = Accent)
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, panel: Color, fg: Color, modifier: Modifier) {
    Column(modifier.background(panel, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

private data class Station(val name: String, val description: String, val url: String, val group: String)
@Composable
private fun ExplorerScreen(modifier: Modifier, fg: Color, panel: Color, context: Context, onPlayStream: (String, String) -> Unit) {
    val stations = listOf(
        Station("RTL", "Direct, émissions et podcasts", "https://www.rtl.fr/", "Groupe M6"),
        Station("Fun Radio", "Direct, replays et podcasts", "https://www.funradio.fr/", "Groupe M6"),
        Station("Chérie FM", "Direct, radios digitales et podcasts", "https://www.cheriefm.fr/", "NRJ Group"),
        Station("BFM Radio", "Information en continu", "https://www.bfmtv.com/en-direct/bfm-radio/", "RMC BFM"),
        Station("BFM Business", "Économie et actualité en continu", "https://www.bfmtv.com/economie/", "RMC BFM"),
        Station("Spotify", "Ouvrir tes playlists dans l’application Spotify", "https://open.spotify.com/", "Application externe")
    )
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("EXPLORER", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Les voix à suivre.", color = fg, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
            Text("Retrouve les antennes et leurs contenus sur leurs plateformes officielles.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
        items(stations) { s ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(15.dp)).clickable {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.url))) } catch (_: Exception) {}
            }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).background(Accent.copy(alpha = .13f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Text(s.name.take(3).uppercase(), color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(s.name, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(s.description, color = Muted, fontSize = 11.sp)
                    Text(s.group + " · Ouvrir le site officiel", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
                Icon(Icons.Filled.OpenInNew, null, tint = Muted)
            }
        }
        item {
            Text("RADIOS · ACCÈS ÉDITEUR", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text("Les stations s'ouvrent sur leurs plateformes officielles. La lecture interne sera activée dès que les éditeurs fourniront un flux et les droits d'intégration nécessaires.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        item {
            BfmPodcastPanel(fg = fg, panel = panel, onPlay = onPlayStream)
        }
        item {
            AuthorizedStreamPanel(fg = fg, panel = panel, onPlay = onPlayStream)
        }
        item {
            SpotifyConnectPanel(context = context, fg = fg, panel = panel)
        }
    }
}

@Composable
private fun BfmPodcastPanel(fg: Color, panel: Color, onPlay: (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var episodes by remember { mutableStateOf(emptyList<PodcastEpisode>()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Flux RSS officiel de Good Morning Business.") }
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("BFM BUSINESS · GOOD MORNING BUSINESS", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("Épisodes et chroniques publiés dans le flux RSS officiel de l'émission.", color = Muted, fontSize = 11.sp)
        Button(onClick = {
            loading = true
            scope.launch {
                try {
                    episodes = PodcastFeedRepository.load("https://feeds.simplecast.com/GwKPZCN1")
                    message = if (episodes.isEmpty()) "Aucun épisode audio trouvé dans le flux." else "${episodes.size} épisode(s) disponibles."
                } catch (e: Exception) {
                    message = "Chargement impossible : ${e.localizedMessage ?: "erreur réseau"}"
                } finally { loading = false }
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
            if (loading) CircularProgressIndicator(modifier = Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(Icons.Filled.Refresh, null)
            Spacer(Modifier.width(7.dp)); Text(if (loading) "Chargement…" else "Charger les épisodes")
        }
        Text(message, color = Muted, fontSize = 10.sp)
        episodes.take(12).forEach { episode ->
            Row(Modifier.fillMaxWidth().clickable { onPlay(episode.title, episode.audioUrl) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PlayCircle, null, tint = Accent, modifier = Modifier.size(27.dp))
                Column(Modifier.weight(1f).padding(start = 9.dp)) {
                    Text(episode.title, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (episode.published.isNotBlank()) Text(episode.published, color = Muted, fontSize = 10.sp)
                }
                Icon(Icons.Filled.PlayArrow, null, tint = Muted)
            }
            Divider(color = Muted.copy(alpha = .15f))
        }
    }
}

@Composable
private fun AuthorizedStreamPanel(fg: Color, panel: Color, onPlay: (String, String) -> Unit) {
    var stationName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Colle ici l'adresse d'un flux dont tu disposes et dont l'éditeur autorise la lecture dans une application tierce.") }
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("FLUX RADIO AUTORISÉ", color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        OutlinedTextField(value = stationName, onValueChange = { stationName = it }, label = { Text("Nom de la station") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("URL du flux audio") }, placeholder = { Text("https://…") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val parsed = Uri.parse(streamUrl.trim())
            if ((parsed.scheme == "https" || parsed.scheme == "http") && !parsed.host.isNullOrBlank()) {
                onPlay(stationName.trim().ifBlank { "Radio en direct" }, streamUrl.trim())
                message = "Lecture demandée au lecteur OffTrack."
            } else message = "Adresse invalide : utilise une URL HTTP ou HTTPS."
        }, enabled = streamUrl.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
            Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Lire le flux")
        }
        Text(message, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun SpotifyConnectPanel(context: Context, fg: Color, panel: Color) {
    val prefs = remember { context.getSharedPreferences("offtrack_v1", Context.MODE_PRIVATE) }
    var clientId by remember { mutableStateOf(prefs.getString("spotify_client_id", "") ?: "") }
    var spotifyUri by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Non connecté") }
    var connected by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SPOTIFY", color = fg, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.weight(1f))
            Text(if (connected) "CONNECTÉ" else "À CONFIGURER", color = if (connected) Color(0xFF299B70) else Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Text("Connecte ton compte Spotify pour piloter sa lecture depuis OffTrack. L'application Spotify doit être installée.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
        OutlinedTextField(value = clientId, onValueChange = { clientId = it.trim(); prefs.edit().putString("spotify_client_id", clientId).apply() }, label = { Text("Spotify Client ID") }, placeholder = { Text("Identifiant de ton application développeur") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val activity = context as? Activity
            if (activity == null) status = "Impossible d'ouvrir l'autorisation depuis cet écran."
            else SpotifyRemoteManager.connect(activity, clientId, "offtrack://callback") { ok, message -> connected = ok; status = message }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
            Icon(Icons.Filled.Link, null); Spacer(Modifier.width(7.dp)); Text(if (connected) "Reconnecter Spotify" else "Connecter Spotify")
        }
        OutlinedTextField(value = spotifyUri, onValueChange = { spotifyUri = it }, label = { Text("Lien ou URI Spotify") }, placeholder = { Text("https://open.spotify.com/playlist/...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { SpotifyRemoteManager.play(spotifyUri) { _, message -> status = message } }, enabled = connected && spotifyUri.isNotBlank(), modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Icon(Icons.Filled.PlayArrow, null); Text("Lire")
            }
            OutlinedButton(onClick = { SpotifyRemoteManager.pause { _, message -> status = message } }, enabled = connected, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Pause, null); Text("Pause")
            }
        }
        Text(status, color = Muted, fontSize = 11.sp)
        Text("Spotify reste un lecteur séparé : ses contenus ne peuvent pas être mixés avec les flux radio dans un même programme.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun StudioScreen(modifier: Modifier, fg: Color, panel: Color, tracks: List<Track>, name: String, onName: (String) -> Unit, onPick: () -> Unit, onSave: (String, List<Track>) -> Unit, onPlay: (List<Track>) -> Unit) {
    var selection by remember { mutableStateOf(emptyList<Track>()) }
    var saved by remember { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Text("STUDIO", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Compose ton trajet.", color = fg, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
            Text("Assemble tes fichiers audio dans l'ordre souhaité.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = name, onValueChange = { onName(it); saved = false }, label = { Text("Nom du programme") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CONTENUS DISPONIBLES", color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onPick) { Icon(Icons.Filled.Add, null); Text("Importer") }
            }
        }
        if (tracks.isEmpty()) item {
            EmptyState("Ta bibliothèque est vide", "Importe des fichiers audio depuis ton téléphone pour commencer.", panel, fg)
        }
        items(tracks, key = { it.uri }) { track ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).clickable {
                selection = if (selection.any { it.uri == track.uri }) selection.filterNot { it.uri == track.uri } else selection + track
                saved = false
            }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (selection.any { it.uri == track.uri }) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = if (selection.any { it.uri == track.uri }) Accent else Muted)
                Text(track.title, color = fg, modifier = Modifier.weight(1f).padding(start = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                Text(if (selection.any { it.uri == track.uri }) "AJOUTÉ" else "AJOUTER", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text("DANS TON PROGRAMME · ${selection.size}", color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        items(selection, key = { "sel_" + it.uri }) { track ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DragHandle, null, tint = Muted)
                Text(track.title, color = fg, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                IconButton(onClick = { selection = selection.filterNot { it.uri == track.uri }; saved = false }) { Icon(Icons.Filled.Close, "Retirer", tint = Muted) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onSave(name.trim().ifBlank { "Mon trajet" }, selection); saved = true }, modifier = Modifier.weight(1f), enabled = selection.isNotEmpty() && name.isNotBlank()) { Icon(Icons.Filled.BookmarkAdd, null); Text("Enregistrer") }
                Button(onClick = { onPlay(selection) }, modifier = Modifier.weight(1f), enabled = selection.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Icon(Icons.Filled.PlayArrow, null); Text("Écouter") }
            }
            if (saved) Text("Programme enregistré dans ta bibliothèque.", color = Accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LibraryScreen(modifier: Modifier, fg: Color, panel: Color, tracks: List<Track>, programs: List<Pair<String, List<Track>>>, onPlay: (Track) -> Unit, onPlayProgram: (String, List<Track>) -> Unit, onDelete: (Track) -> Unit, onImport: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("BIBLIOTHÈQUE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Tes sélections.", color = fg, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
        }
        item { Text("MES PROGRAMMES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp) }
        if (programs.isEmpty()) item { EmptyState("Aucun programme enregistré", "Crée ton premier trajet dans Studio.", panel, fg) }
        items(programs, key = { it.first }) { p ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(13.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.first, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("${p.second.size} contenu(s)", color = Muted, fontSize = 11.sp)
                }
                IconButton(onClick = { onPlayProgram(p.first, p.second) }) { Icon(Icons.Filled.PlayCircle, "Écouter", tint = Accent, modifier = Modifier.size(29.dp)) }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("FICHIERS AUDIO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onImport) { Text("IMPORTER", color = Accent) }
            }
        }
        if (tracks.isEmpty()) item { EmptyState("Aucun fichier audio", "Ajoute des fichiers depuis ton téléphone.", panel, fg) }
        items(tracks, key = { it.uri }) { t ->
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).padding(start = 13.dp, end = 4.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AudioFile, null, tint = Accent)
                Text(t.title, color = fg, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                IconButton(onClick = { onPlay(t) }) { Icon(Icons.Filled.PlayArrow, "Lire", tint = Accent) }
                IconButton(onClick = { onDelete(t) }) { Icon(Icons.Filled.DeleteOutline, "Supprimer", tint = Muted) }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String, panel: Color, fg: Color) {
    Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(14.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun MiniPlayer(title: String, playing: Boolean, panel: Color, fg: Color, onPlay: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(panel).height(66.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Accent, Color(0xFF343944)))), contentAlignment = Alignment.Center) {
            Text("OFF", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text(title, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (playing) "Lecture en cours" else "Lecteur OffTrack", color = Muted, fontSize = 10.sp)
        }
        IconButton(onClick = onPlay) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Lecture / pause", tint = fg, modifier = Modifier.size(26.dp)) }
    }
}

private fun loadTracks(prefs: android.content.SharedPreferences): List<Track> = try {
    val a = JSONArray(prefs.getString("tracks", "[]"))
    (0 until a.length()).map { val o = a.getJSONObject(it); Track(o.getString("uri"), o.getString("title")) }
} catch (_: Exception) { emptyList() }
private fun saveTracks(prefs: android.content.SharedPreferences, tracks: List<Track>) {
    val a = JSONArray()
    tracks.forEach { a.put(JSONObject().put("uri", it.uri).put("title", it.title)) }
    prefs.edit().putString("tracks", a.toString()).apply()
}
private fun loadPrograms(prefs: android.content.SharedPreferences): List<Pair<String, List<Track>>> = try {
    val a = JSONArray(prefs.getString("programs", "[]"))
    (0 until a.length()).map { i ->
        val p = a.getJSONObject(i); val t = p.getJSONArray("tracks")
        p.getString("name") to (0 until t.length()).map { j -> val o=t.getJSONObject(j); Track(o.getString("uri"), o.getString("title")) }
    }
} catch (_: Exception) { emptyList() }
private fun savePrograms(prefs: android.content.SharedPreferences, programs: List<Pair<String, List<Track>>>) {
    val a = JSONArray()
    programs.forEach { (name, tracks) ->
        val t = JSONArray()
        tracks.forEach { t.put(JSONObject().put("uri", it.uri).put("title", it.title)) }
        a.put(JSONObject().put("name", name).put("tracks", t))
    }
    prefs.edit().putString("programs", a.toString()).apply()
}
