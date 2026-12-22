package fr.offtrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

private val Ink = Color(0xFF17191D)
private val Paper = Color(0xFFF4F2ED)
private val Muted = Color(0xFF777A80)
private val Accent = Color(0xFFE56B43)
private val Night = Color(0xFF111419)
private val Panel = Color(0xFF20252C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OffTrackApp() }
    }
}

@Composable
private fun OffTrackApp() {
    var dark by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("Accueil") }
    var playing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("offtrack_settings", android.content.Context.MODE_PRIVATE) }
    var audioMode by remember { mutableStateOf(preferences.getString("audio_mode", "Libre") ?: "Libre") }
    var showSpotifyInfo by remember { mutableStateOf(false) }
    val bg = if (dark) Night else Paper
    val fg = if (dark) Color(0xFFF4F1EA) else Ink
    val panel = if (dark) Panel else Color.White
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Accent, background = bg, surface = panel, onBackground = fg, onSurface = fg) else lightColorScheme(primary = Accent, background = bg, surface = panel, onBackground = fg, onSurface = fg)) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                Column {
                    MiniPlayer(playing, panel, fg, dark, onPlay = { playing = !playing })
                    NavigationBar(containerColor = bg, tonalElevation = 0.dp) {
                        listOf("Accueil" to Icons.Filled.Home, "Explorer" to Icons.Filled.Explore, "Studio" to Icons.Filled.Tune, "Bibliothèque" to Icons.Filled.Bookmarks).forEach { (name, icon) ->
                            NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name, fontSize = 10.sp, maxLines = 1) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = fg, indicatorColor = if (dark) Color(0xFF34302D) else Color(0xFFF0DED5), unselectedIconColor = Muted, unselectedTextColor = Muted))
                        }
                    }
                }
            }
        ) { padding ->
            when (tab) {
                "Accueil" -> HomeScreen(Modifier.padding(padding), dark, fg, panel, playing, audioMode, { playing = !playing }, { dark = !dark }, { mode -> audioMode = mode; preferences.edit().putString("audio_mode", mode).apply() }, { showSpotifyInfo = true })
                "Explorer" -> SimpleListScreen(Modifier.padding(padding), "Explorer", "Trouve les voix qui rythment ton trajet.", listOf("RTL", "FUN RADIO", "CHÉRIE FM", "BFM", "SPOTIFY"), fg, panel)
                "Studio" -> SimpleListScreen(Modifier.padding(padding), "Studio", "Compose ton trajet, à ta façon.", listOf("Mes favoris", "Actualité du matin", "Météo", "Chroniques", "Ma musique"), fg, panel)
                else -> SimpleListScreen(Modifier.padding(padding), "Bibliothèque", "Tes programmes et tes sélections.", listOf("Mes trajets", "Mes favoris", "Écoutés récemment"), fg, panel)
            }
        }
        if (showSpotifyInfo) {
            AlertDialog(
                onDismissRequest = { showSpotifyInfo = false },
                title = { Text("Connexion Spotify") },
                text = { Text("Le mode Spotify est prévu séparément. Pour activer la connexion réelle, il faudra enregistrer OffTrack dans le portail développeur Spotify et renseigner son identifiant client et son URI de redirection. La lecture restera pilotée par l'application Spotify, sans mélange avec les flux radio.") },
                confirmButton = { TextButton(onClick = { showSpotifyInfo = false }) { Text("Compris") } }
            )
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier, dark: Boolean, fg: Color, panel: Color, playing: Boolean, audioMode: String, onPlay: () -> Unit, onTheme: () -> Unit, onModeChange: (String) -> Unit, onSpotifyConnect: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("OFF", fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp, color = fg, lineHeight = 29.sp)
                    Text("TRACK  /  L'ÉCOUTE HORS PISTE", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = Muted)
                }
                IconButton(onClick = onTheme) { Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Changer de thème", tint = fg) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("BONSOIR", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Ton trajet.\nTa bande-son.", color = fg, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.2).sp)
                Text("L'actualité, les voix et la musique que tu as choisies.", color = Muted, fontSize = 13.sp)
            }
        }
        item {
            AudioModePanel(audioMode, fg, panel, onModeChange, onSpotifyConnect)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("À L'ÉCOUTE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Spacer(Modifier.weight(1f))
                    Text("APERÇU DU PLAYER", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                PlayerArtwork(dark)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Le journal de 18h", color = fg, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-.5).sp)
                        Text("RTL  ·  Information", color = Muted, fontSize = 12.sp)
                    }
                    IconButton(onClick = {}) { Icon(Icons.Filled.FavoriteBorder, "Ajouter aux favoris", tint = fg) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = {}) { Icon(Icons.Filled.SkipPrevious, null, tint = fg, modifier = Modifier.size(27.dp)) }
                    Surface(shape = CircleShape, color = Accent, modifier = Modifier.size(58.dp).clickable { onPlay() }) {
                        Box(contentAlignment = Alignment.Center) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                    }
                    IconButton(onClick = {}) { Icon(Icons.Filled.SkipNext, null, tint = fg, modifier = Modifier.size(27.dp)) }
                    Spacer(Modifier.weight(1f))
                    Text("03:42  /  12:00", color = Muted, fontSize = 11.sp)
                }
                LinearProgressIndicator(progress = { 0.31f }, modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), color = Accent, trackColor = if (dark) Color(0xFF41464D) else Color(0xFFE1DED8))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("TON PROGRAMME", color = fg, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("MODIFIER", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                TimelineRow("18:00", "Le journal", "RTL · 12 min", "01", fg, panel)
                TimelineRow("18:12", "La météo", "Chronique · 4 min", "02", fg, panel)
                TimelineRow("18:16", "Ta sélection musicale", "Spotify · 28 min", "03", fg, panel, last = true)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("REPRENDRE L'EXPLORATION", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("Tes sources", color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                Text("TOUT VOIR  →", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf("RTL", "FUN", "CHÉRIE", "BFM").forEach { SourcePill(it, fg, panel) }
            }
        }
    }
}

@Composable
private fun AudioModePanel(mode: String, fg: Color, panel: Color, onModeChange: (String) -> Unit, onSpotifyConnect: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(panel, RoundedCornerShape(15.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TON MODE D'ÉCOUTE", color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text("Choisis comment OffTrack utilise ta musique.", color = Muted, fontSize = 11.sp)
            }
            Text("BÊTA", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Libre", "Spotify").forEach { option ->
                val selected = mode == option
                Surface(
                    modifier = Modifier.weight(1f).clickable { onModeChange(option) },
                    color = if (selected) Accent.copy(alpha = .14f) else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) Accent else fg.copy(alpha = .13f))
                ) {
                    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (option == "Libre") Icons.Filled.Radio else Icons.Filled.MusicNote, null, tint = if (selected) Accent else Muted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(option, color = if (selected) Accent else fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Text(
            if (mode == "Libre") "Lecteur OffTrack autonome · radios et fichiers autorisés" else "Compte Spotify · lecture déléguée à l'application Spotify",
            color = Muted, fontSize = 11.sp
        )
        if (mode == "Spotify") {
            TextButton(onClick = onSpotifyConnect, contentPadding = PaddingValues(0.dp)) {
                Text("Préparer la connexion Spotify", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.ArrowForward, null, tint = Accent, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun PlayerArtwork(dark: Boolean) {
    Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(if (dark) listOf(Color(0xFF30343D), Color(0xFF171B21), Color(0xFF8A452F)) else listOf(Color(0xFFE9B49B), Color(0xFFB65D42), Color(0xFF292D35))))) {
        Box(Modifier.align(Alignment.TopEnd).padding(18.dp).size(95.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f)))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text("OFFTRACK  /  ÉDITION DU SOIR", color = Color.White.copy(alpha = .7f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
            Spacer(Modifier.height(5.dp))
            Text("L'INFO\nEN MOUVEMENT", color = Color.White, fontSize = 28.sp, lineHeight = 29.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
        }
        Text("RTL", Modifier.align(Alignment.TopStart).padding(18.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Icon(Icons.Filled.GraphicEq, null, Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).size(36.dp), tint = Color.White.copy(alpha = .7f))
    }
}

@Composable
private fun TimelineRow(time: String, title: String, detail: String, number: String, fg: Color, panel: Color, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(number, color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = Muted, fontSize = 11.sp)
        }
        Text(time, color = Muted, fontSize = 10.sp)
        if (!last) Spacer(Modifier.width(10.dp)) else Icon(Icons.Filled.MoreHoriz, null, tint = Muted)
    }
    if (!last) HorizontalDivider(color = fg.copy(alpha = .08f))
}

@Composable
private fun SourcePill(name: String, fg: Color, panel: Color) {
    Surface(color = panel, shape = RoundedCornerShape(9.dp), modifier = Modifier.height(38.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 13.dp)) {
            Text(name, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
        }
    }
}

@Composable
private fun MiniPlayer(playing: Boolean, panel: Color, fg: Color, dark: Boolean, onPlay: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(panel)) {
        LinearProgressIndicator(progress = { .31f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Accent, trackColor = Color.Transparent)
        Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Color(0xFFE3A78D), Color(0xFF353943)))), contentAlignment = Alignment.Center) {
                Text("O/", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
            Column(Modifier.weight(1f).padding(start = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Le journal de 18h", color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("RTL  ·  Ton programme", color = Muted, fontSize = 10.sp)
            }
            IconButton(onClick = onPlay) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Lecture", tint = fg, modifier = Modifier.size(25.dp)) }
            IconButton(onClick = {}) { Icon(Icons.Filled.SkipNext, "Suivant", tint = fg, modifier = Modifier.size(23.dp)) }
        }
    }
}

@Composable
private fun SimpleListScreen(modifier: Modifier, title: String, subtitle: String, entries: List<String>, fg: Color, panel: Color) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Text("OFF", color = fg, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
            Text(title, color = fg, fontSize = 31.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
            Text(subtitle, color = Muted, fontSize = 13.sp)
        }
        items(entries) { entry ->
            val index = entries.indexOf(entry)
            Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(12.dp)).clickable {}.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("%02d".format(index + 1), color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                Text(entry, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ChevronRight, null, tint = Muted)
            }
        }
    }
}
