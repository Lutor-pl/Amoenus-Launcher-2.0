// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ================================================================================== Bausteine

/** Rundes Profilbild (Anfangsbuchstabe auf Plex-Orange; das Konto-Bild, wenn vorhanden). */
@Composable
fun Avatar(name: String?, size: androidx.compose.ui.unit.Dp, focused: Boolean = false, thumb: String? = null) {
    Box(Modifier.size(size).clip(CircleShape).background(if (focused) MediaUi.FocusText else MediaUi.Orange), contentAlignment = Alignment.Center) {
        Text((name?.firstOrNull() ?: '?').uppercase(), color = if (focused) MediaUi.Focus else MediaUi.FocusText,
            fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.Bold)
        // Bild des Plex-Benutzers über den Anfangsbuchstaben legen, sobald es geladen ist
        if (thumb != null) PlexImage(LocalMedia.current.images, thumb, 96, 96, Modifier.matchParentSize(), placeholder = androidx.compose.ui.graphics.Color.Transparent)
    }
}

/** Zeile in den Einstellungen: Titel, Untertitel, Wert/Schalter/Auswahlpunkt, Pfeil. */
@Composable
private fun SetRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    toggle: Boolean? = null,
    radio: Boolean? = null,
    chevron: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val fg = if (focused) MediaUi.FocusText else Color.White
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (focused) MediaUi.Focus else Color.White.copy(alpha = 0.07f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        radio?.let {
            Box(Modifier.size(16.dp).clip(CircleShape).background(Color.Transparent)
                .then(Modifier), contentAlignment = Alignment.Center) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(fg.copy(alpha = 0.9f)))
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (focused) MediaUi.Focus else Color(0xFF2A2F36)))
                if (it) Box(Modifier.size(7.dp).clip(CircleShape).background(if (focused) MediaUi.FocusText else MediaUi.Orange))
            }
            Spacer(Modifier.width(12.dp))
        }
        icon?.let { Icon(it, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, color = fg.copy(alpha = 0.65f), fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        value?.let { Text(it, color = fg.copy(alpha = 0.75f), fontSize = 12.5.sp, modifier = Modifier.padding(start = 10.dp)) }
        toggle?.let { on ->
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(34.dp).height(18.dp).clip(RoundedCornerShape(9.dp))
                .background(if (on) MediaUi.Orange else fg.copy(alpha = 0.3f)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(12.dp).clip(CircleShape).background(Color.White))
            }
        }
        if (chevron) Icon(Icons.Outlined.ChevronRight, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.padding(start = 6.dp).size(18.dp))
    }
}

@Composable
private fun SetSection(text: String) {
    Text(text.uppercase(I18n.locale), color = MediaUi.Dim, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp))
}

/** Rahmen einer Einstellungsseite: Glasfenster links, Titel, Liste. Der erste Eintrag bekommt den Fokus. */
@Composable
private fun SetPage(title: String, subtitle: String? = null, focusKey: Any? = null, content: androidx.compose.foundation.lazy.LazyListScope.(first: FocusRequester) -> Unit) {
    val first = remember { FocusRequester() }
    // Auch nach dem Laden (Lade-Kreis → Liste) den Fokus neu setzen, sonst geht er verloren
    LaunchedEffect(focusKey) { delay(120); runCatching { first.requestFocus() } }
    if (LocalEmbeddedPage.current) {
        // Im Seitenfenster: ohne eigenes Glas, mit Pfeil für „Zurück“
        // ▲ ▼ bleiben im Fenster; nur ▶ führt hinaus
        Column(Modifier.fillMaxSize().trapFocusExceptRight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ChevronLeft, null, tint = MediaUi.Dim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            subtitle?.let { Text(it, color = MediaUi.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 24.dp, top = 2.dp)) }
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { content(first) }
        }
        return
    }
    Box(Modifier.fillMaxSize().padding(start = 30.dp, top = 24.dp, bottom = 24.dp)) {
        Column(Modifier.width(500.dp).fillMaxHeight().clip(RoundedCornerShape(20.dp))
            .smokeGlass(RoundedCornerShape(20.dp), density = 0.72f).trapFocus().padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
            subtitle?.let { Text(it, color = MediaUi.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 2.dp)) }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { content(first) }
        }
    }
}

/** true, wenn eine Einstellungsseite im Seitenfenster der Mediatheken steht. */
internal val LocalEmbeddedPage = androidx.compose.runtime.staticCompositionLocalOf { false }

// ================================================================================== Profil (Benutzerkachel)

@Composable
fun AccountPage(env: MediaEnv) {
    var account by remember { mutableStateOf(env.cache["account"] as PlexUser?) }
    LaunchedEffect(env.refreshTick) { if (account == null) env.source.account()?.let { account = it; env.cache["account"] = it } }
    val (server, local) = env.source.serverLabel()
    val profile = Profiles.active?.fullName
    SetPage(account?.title ?: tr("Profil"), if (profile != null) tr("Plex-Konto · Amoenus-Profil „%s“").format(profile) else tr("Plex-Konto")) { first ->
        item {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(account?.title, 44.dp, thumb = account?.thumb)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(account?.title ?: "…", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(server, if (local) tr("im Heimnetz") else tr("über das Internet")).joinToString(" · "), color = MediaUi.Dim, fontSize = 12.sp)
                }
            }
        }
        item { SetRow(tr("Profil wechseln"), { env.open(MediaRoute.Settings("users")) }, Modifier.focusRequester(first), tr("Plex-Home-Benutzer, mit PIN"), Icons.Outlined.People, chevron = true) }
        item { SetRow(tr("Server"), { env.open(MediaRoute.Settings("servers")) }, subtitle = listOfNotNull(server, if (local) tr("im Heimnetz") else tr("über das Internet")).joinToString(" · "), icon = Icons.Outlined.Dns, chevron = true) }
        item { SetRow(tr("Video und Audio"), { env.open(MediaRoute.Settings("video")) }, subtitle = tr("Fernzugriff, Ton"), icon = Icons.Outlined.Tune, chevron = true) }
        item { SetRow(tr("Wiedergabe"), { env.open(MediaRoute.Settings("playback")) }, subtitle = tr("Player, Vorspann, andere Apps"), icon = Icons.Outlined.PlayCircleOutline, chevron = true) }
    }
}

// ================================================================================== Einstellungsseiten

@Composable
fun SettingsPage(env: MediaEnv, page: String) {
    when (page) {
        "users" -> UsersPage(env)
        "servers" -> ServersPage(env)
        "video" -> VideoAudioPage(env)
        "remote" -> RemotePage(env)
        "output" -> AudioOutputPage()
        "playback" -> PlaybackPage(env)
        "players" -> PlayersPage()
        "intro" -> IntroPage()
        else -> if (page.startsWith("server:")) ServerDashboardPage(env, page.removePrefix("server:"))
    }
}

@Composable
private fun UsersPage(env: MediaEnv) {
    var users by remember { mutableStateOf<List<PlexUser>?>(null) }
    var pinFor by remember { mutableStateOf<PlexUser?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { users = env.source.homeUsers().orEmpty() }
    fun switch(u: PlexUser, pin: String?) {
        busy = true; error = null
        scope.launch {
            val e = env.source.switchUser(u.uuid, pin)
            busy = false
            if (e == null) { pinFor = null; env.reset() } else error = e
        }
    }
    SetPage(tr("Profil wechseln"), tr("Benutzer von Plex Home"), focusKey = users != null) { first ->
        val list = users
        when {
            list == null -> item { MediaSpinner(Modifier.padding(16.dp).focusRequester(first).focusable(), 30.dp) }
            list.isEmpty() -> item {
                Text(tr("Dieses Plex-Konto hat kein Plex Home – es gibt nur einen Benutzer."), color = MediaUi.Soft, fontSize = 13.sp,
                    modifier = Modifier.padding(8.dp).focusRequester(first).clickable { })
            }
            else -> list.forEachIndexed { i, u ->
                item {
                    SetRow(u.title, { if (!u.current) { if (u.protected) pinFor = u else switch(u, null) } },
                        if (i == 0) Modifier.focusRequester(first) else Modifier,
                        subtitle = listOfNotNull(if (u.admin) tr("Verwalter") else null, if (u.protected) tr("mit PIN") else null, if (u.current) tr("angemeldet") else null).joinToString(" · ").ifBlank { null },
                        icon = if (u.protected) Icons.Outlined.Lock else null, radio = u.current)
                }
            }
        }
        if (busy) item { MediaSpinner(Modifier.padding(12.dp), 26.dp) }
        error?.let { e -> item { Text(e, color = Color(0xFFFF8A80), fontSize = 13.sp, modifier = Modifier.padding(8.dp)) } }
        pinFor?.let { u ->
            item {
                var pin by remember(u) { mutableStateOf("") }
                val f = remember { FocusRequester() }
                LaunchedEffect(u) { delay(80); runCatching { f.requestFocus() } }
                Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).padding(12.dp)) {
                    Text(tr("PIN für %s").format(u.title), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().mediaGlass(RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        GlassTextField(pin, { v -> pin = v.filter(Char::isDigit).take(4); if (pin.length == 4) switch(u, pin) }, "••••",
                            onSearch = { if (pin.isNotEmpty()) switch(u, pin) }, modifier = Modifier.fillMaxWidth().focusRequester(f), password = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun ServersPage(env: MediaEnv) {
    var servers by remember { mutableStateOf<List<PlexServerInfo>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { servers = env.source.servers().orEmpty().also { env.cache["servers"] = it } }
    SetPage(tr("Server"), tr("Server deines Plex-Kontos"), focusKey = servers != null) { first ->
        val list = servers
        when {
            list == null -> item { MediaSpinner(Modifier.padding(16.dp).focusRequester(first).focusable(), 30.dp) }
            list.isEmpty() -> item { Text(tr("Keine Server gefunden."), color = MediaUi.Soft, fontSize = 13.sp, modifier = Modifier.padding(8.dp).focusRequester(first).clickable { }) }
            else -> list.forEachIndexed { i, sv ->
                item {
                    SetRow(sv.name, { env.open(MediaRoute.Settings("server:${sv.id}")) }, if (i == 0) Modifier.focusRequester(first) else Modifier,
                        subtitle = listOfNotNull(if (sv.owned) tr("eigener Server") else tr("geteilt"), if (sv.hasLocal) tr("im Heimnetz erreichbar") else null).joinToString(" · "),
                        icon = Icons.Outlined.Dns, value = if (sv.active) tr("aktiv") else null, chevron = true)
                }
            }
        }
        if (busy) item { MediaSpinner(Modifier.padding(12.dp), 26.dp) }
    }
}

@Composable
private fun VideoAudioPage(env: MediaEnv) {
    // Qualität und Direct Play gibt es nicht mehr als Schalter: immer zuerst Original, Direct Stream fest an.
    val ctx = LocalContext.current
    var pass by remember { mutableStateOf(PlayerSettings.passthrough(ctx)) }
    val output = remember(env.refreshTick) { PlayerSettings.audioOutput(ctx) }
    val down = remember(env.refreshTick) { PlayerSettings.netDown(ctx) }
    val up = remember(env.refreshTick) { PlayerSettings.netUp(ctx) }
    SetPage(tr("Video und Audio")) { first ->
        item { SetSection(tr("Verbindung")) }
        item {
            SetRow(tr("Fernzugriff"), { env.open(MediaRoute.Settings("remote")) }, Modifier.focusRequester(first),
                subtitle = tr("Für Fern-Streaming: Download und Upload"), icon = Icons.Outlined.Public,
                value = if (down == 0 && up == 0) tr("Nicht eingetragen") else "${if (down > 0) down else "–"} / ${if (up > 0) up else "–"}", chevron = true)
        }
        item { SetSection(tr("Ton")) }
        item { SetRow(tr("Ton durchreichen"), { pass = !pass; PlayerSettings.setPassthrough(ctx, pass) },
            subtitle = tr("Dolby und DTS unverändert an AV-Receiver oder Soundbar"), toggle = pass) }
        item {
            SetRow(tr("Ausgang"), { env.open(MediaRoute.Settings("output")) }, subtitle = tr("HDMI (eARC) oder optisch (S/PDIF)"),
                value = outputName(output), chevron = true)
        }
    }
}

/** Fernzugriff: Messen (zählt), Download von Hand, Upload vom Plex-Server – beides von Hand korrigierbar. */
@Composable
private fun RemotePage(env: MediaEnv) {
    val ctx = LocalContext.current
    var down by remember { mutableIntStateOf(PlayerSettings.netDown(ctx)) }
    var up by remember { mutableIntStateOf(PlayerSettings.netUp(ctx)) }
    var upSrc by remember { mutableStateOf(PlayerSettings.netUpSource(ctx)) }
    var remoteMeasured by remember { mutableFloatStateOf(PlayerSettings.netRemoteMeasured(ctx)) }
    var lastHome by remember { mutableFloatStateOf(0f) }
    var measuring by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Upload vom Plex-Server vorbelegen, solange er nicht von Hand gesetzt wurde
    LaunchedEffect(Unit) {
        if (upSrc == "hand") return@LaunchedEffect
        env.source.serverUploadMbit()?.let { v -> up = v; upSrc = "server"; PlayerSettings.setNetUp(ctx, v); PlayerSettings.setNetUpSource(ctx, "server") }
    }
    val steps = PlayerSettings.NET_STEPS
    fun stepOf(v: Int, dir: Int): Int {
        val i = steps.indexOfFirst { it >= v }.let { if (it < 0) steps.lastIndex else it }
        return steps[(i + dir).coerceIn(0, steps.lastIndex)]
    }
    fun mbit(v: Int) = if (v == 0) tr("Nicht eingetragen") else "$v Mbit/s"
    fun adjust(get: () -> Int, set: (Int) -> Unit) = Modifier.onPreviewKeyEvent { ev ->
        if (ev.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (ev.key) {
            androidx.compose.ui.input.key.Key.DirectionLeft -> { set(stepOf(get(), -1)); true }
            androidx.compose.ui.input.key.Key.DirectionRight -> { set(stepOf(get(), 1)); true }
            else -> false
        }
    }
    SetPage(tr("Fernzugriff"), tr("Für Filme, wenn der Fernseher nicht im Heimnetz des Servers ist")) { first ->
        item {
            SetRow(tr("Jetzt messen"), {
                if (measuring) return@SetRow
                measuring = true; failed = false
                scope.launch {
                    val r = env.source.measureSpeed()
                    measuring = false
                    when {
                        r == null -> failed = true
                        // Im Heimnetz misst das nur das lokale Netz – zählt nicht für unterwegs
                        env.source.serverLabel().second -> lastHome = r
                        else -> {
                            remoteMeasured = r; PlayerSettings.setNetRemoteMeasured(ctx, r)
                            PlayerSettings.setNetRemoteMeasuredAt(ctx, System.currentTimeMillis())
                        }
                    }
                }
            }, Modifier.focusRequester(first), subtitle = when {
                measuring -> tr("Messe die Verbindung zum Server …")
                failed -> tr("Messen hat nicht geklappt")
                lastHome > 0f -> tr("Gemessen: %d Mbit/s im Heimnetz – zählt nicht, bitte unterwegs messen").format(lastHome.toInt())
                remoteMeasured > 0f -> tr("Unterwegs gemessen: %d Mbit/s · zählt für den Player").format(remoteMeasured.toInt())
                else -> tr("Misst unterwegs, wie schnell der Server bei diesem Fernseher ankommt")
            }, icon = Icons.Outlined.Speed)
        }
        item { SetSection(tr("Hier am Fernseher")) }
        item {
            SetRow(tr("Download"), {}, adjust({ down }) { down = it; PlayerSettings.setNetDown(ctx, it) },
                subtitle = tr("Von Hand: die Leitung am Fernseher · ◀ ▶"), icon = Icons.Outlined.Download, value = "◀  " + mbit(down) + "  ▶")
        }
        item { SetSection(tr("Am Server (zu Hause)")) }
        item {
            SetRow(tr("Upload"), {}, adjust({ up }) { up = it; upSrc = "hand"; PlayerSettings.setNetUp(ctx, it); PlayerSettings.setNetUpSource(ctx, "hand") },
                subtitle = when (upSrc) {
                    "server" -> tr("Vom Plex-Server übernommen · ◀ ▶ ändert")
                    "hand" -> tr("Von Hand eingetragen · ◀ ▶")
                    else -> tr("Im Plex-Server nicht eingetragen · ◀ ▶ von Hand")
                }, icon = Icons.Outlined.Upload, value = "◀  " + mbit(up) + "  ▶")
        }
        item {
            val vals = listOf(down.toFloat(), up.toFloat(), remoteMeasured).filter { it > 0f }
            val usable = vals.minOrNull()?.let { (it * 0.8f).toInt() } ?: 0
            val basis = when {
                remoteMeasured > 0f && vals.minOrNull() == remoteMeasured -> tr("Grundlage: Messung unterwegs (%d Mbit/s).").format(remoteMeasured.toInt())
                remoteMeasured > 0f -> tr("Grundlage: eingetragener Wert, kleiner als die Messung unterwegs.")
                else -> tr("Grundlage: eingetragene Werte – noch keine Messung unterwegs.")
            }
            Text(
                if (usable == 0) tr("Noch keine Werte: Unterwegs startet jeder Film im Original, bei Stocken kommt ein Vorschlag.")
                else tr("Unterwegs nutzbar: ca. %d Mbit/s. Filme bis dahin laufen im Original. Ist ein Film größer, schlägt der Player vor dem Start eine passende Qualität vor.").format(usable) + "\n" + basis,
                color = Color.White, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(MediaUi.Orange.copy(alpha = 0.14f)).border(1.dp, MediaUi.Orange.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp))
        }
    }
}

private fun outputName(o: String) = when (o) { "hdmi" -> "HDMI"; "optical" -> tr("Optisch"); else -> tr("Automatisch") }

@Composable
private fun AudioOutputPage() {
    val ctx = LocalContext.current
    var sel by remember { mutableStateOf(PlayerSettings.audioOutput(ctx)) }
    val found = remember { PlayerSettings.availableOutputs(ctx) }
    SetPage(tr("Ausgang"), tr("Gilt für den Android-Player; mpv nutzt den Ausgang des Fernsehers")) { first ->
        listOf("auto" to tr("Automatisch (wie der Fernseher)"), "hdmi" to "HDMI (ARC/eARC)", "optical" to tr("Optisch (S/PDIF)")).forEach { (k, label) ->
            val available = k == "auto" || k in found
            item {
                SetRow(label, { if (available) { sel = k; PlayerSettings.setAudioOutput(ctx, k) } },
                    if (k == sel) Modifier.focusRequester(first) else Modifier,
                    subtitle = if (!available) tr("Meldet dieser Fernseher nicht") else null, radio = k == sel)
            }
        }
    }
}

@Composable
private fun PlaybackPage(env: MediaEnv) {
    val ctx = LocalContext.current
    var engine by remember { mutableStateOf(PlayerSettings.engine(ctx)) }
    val ext = remember(env.refreshTick) { PlayerApps.label(ctx, PlayerSettings.externalApp(ctx)) }
    val intro = remember(env.refreshTick) { PlayerSettings.introMode(ctx) }
    SetPage(tr("Wiedergabe")) { first ->
        item { SetSection(tr("Abspielen mit")) }
        val engines = buildList {
            add(PlayerSettings.ENGINE_AUTO to (tr("Automatisch") to tr("Android-Player, wenn der Fernseher alles kann – sonst mpv")))
            if (PlayerSettings.mpvSupported) add(PlayerSettings.ENGINE_MPV to (tr("Amoenus-Player (mpv)") to tr("Alle Formate: HEVC, AV1, DTS, TrueHD, PGS- und ASS-Untertitel")))
            add(PlayerSettings.ENGINE_MEDIA3 to (tr("Amoenus-Player (Android)") to tr("Immer die Decoder des Fernsehers · bei Problemen übernimmt mpv")))
        }
        engines.forEach { (k, t) ->
            item { SetRow(t.first, { engine = k; PlayerSettings.setEngine(ctx, k) }, if (k == engine) Modifier.focusRequester(first) else Modifier, t.second, radio = k == engine) }
        }
        item { SetSection(tr("Weiteres")) }
        // Player-Auswahl ist hier ausgeblendet (gibt es im Launcher unter Player → Plex Player)
        if (false) item { SetRow(tr("Player-Auswahl"), { env.open(MediaRoute.Settings("players")) }, subtitle = tr("Andere installierte Apps"), value = ext ?: tr("Aus"), chevron = true) }
        item { SetRow(tr("Vorspann überspringen"), { env.open(MediaRoute.Settings("intro")) }, subtitle = tr("Wenn der Plex-Server den Vorspann erkannt hat"),
            value = when (intro) { "off" -> tr("Aus"); "auto" -> tr("Automatisch"); else -> tr("Knopf anzeigen") }, chevron = true) }
    }
}

@Composable
private fun PlayersPage() {
    val ctx = LocalContext.current
    val apps = remember { PlayerApps.find(ctx) }
    var chosen by remember { mutableStateOf(PlayerSettings.externalApp(ctx)) }
    SetPage(tr("Player-Auswahl"), if (apps.size == 1) tr("Auf diesem Fernseher gefunden · 1 App") else tr("Auf diesem Fernseher gefunden · %d Apps").format(apps.size)) { first ->
        item { SetRow(tr("Aus"), { chosen = null; PlayerSettings.setExternalApp(ctx, null) }, if (chosen == null) Modifier.focusRequester(first) else Modifier, tr("Nur Amoenus-Player (empfohlen)"), radio = chosen == null) }
        apps.forEach { a ->
            item {
                SetRow(a.label, { chosen = a.pkg; PlayerSettings.setExternalApp(ctx, a.pkg) }, if (chosen == a.pkg) Modifier.focusRequester(first) else Modifier,
                    if (a.isPlex) tr("Öffnet den Titel in der Plex-App") else tr("Spielt die Originaldatei vom Server"), radio = chosen == a.pkg)
            }
        }
        item { Text(tr("Fremde Apps melden keinen Fortschritt an Plex – Weiterschauen bleibt dann stehen."), color = MediaUi.Dim, fontSize = 11.5.sp, modifier = Modifier.padding(8.dp)) }
    }
}

@Composable
private fun IntroPage() {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(PlayerSettings.introMode(ctx)) }
    SetPage(tr("Vorspann überspringen")) { first ->
        listOf("off" to (tr("Aus") to tr("Vorspann immer ansehen")), "button" to (tr("Knopf anzeigen") to tr("Knopf „Vorspann überspringen“ einblenden")),
            "auto" to (tr("Automatisch") to tr("Vorspann ohne Nachfrage überspringen"))).forEach { (k, t) ->
            item { SetRow(t.first, { mode = k; PlayerSettings.setIntroMode(ctx, k) }, if (k == mode) Modifier.focusRequester(first) else Modifier, t.second, radio = k == mode) }
        }
        item { Text(tr("Funktioniert bei Serien, deren Vorspann der Plex-Server erkannt hat (Plex Pass, „Intro-Erkennung“)."), color = MediaUi.Dim, fontSize = 11.5.sp, modifier = Modifier.padding(8.dp)) }
    }
}

// ================================================================================== Server-Dashboard

/**
 * Ein Server im Detail – wie das Dashboard der Plex-App: Auslastung (CPU, Arbeitsspeicher, Bandbreite) und wer
 * gerade was schaut. Zahlen gibt Plex nur dem Besitzer und nur für den Server heraus, mit dem man verbunden ist.
 */
@Composable
private fun ServerDashboardPage(env: MediaEnv, id: String) {
    @Suppress("UNCHECKED_CAST")
    val info = (env.cache["servers"] as List<PlexServerInfo>?)?.firstOrNull { it.id == id }
    var stats by remember { mutableStateOf<ServerStats?>(null) }
    var sessions by remember { mutableStateOf<List<ServerSession>?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val active = info?.active != false
    if (active) LaunchedEffect(Unit) {
        while (true) {
            coroutineScope {
                launch { stats = env.source.serverStats() }
                launch { sessions = env.source.serverSessions() }
            }
            loaded = true
            delay(5000)
        }
    }
    val first = remember { FocusRequester() }
    // Fokus nach jedem Laden neu setzen (Lade-Kreis → Liste), damit er nicht verloren geht
    LaunchedEffect(loaded, sessions.isNullOrEmpty()) { delay(150); runCatching { first.requestFocus() } }
    Box(Modifier.fillMaxSize().padding(start = 30.dp, end = 30.dp, top = 24.dp, bottom = 24.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
            .smokeGlass(RoundedCornerShape(20.dp), density = 0.72f).trapFocus().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(info?.name ?: env.source.serverLabel().first ?: tr("Server"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                val n = sessions?.size
                Text(listOfNotNull(
                    if (info?.owned == false) tr("geteilt") else tr("eigener Server"),
                    if (active) tr("online") else null,
                    n?.let { if (it == 1) tr("1 Wiedergabe") else tr("%d Wiedergaben").format(it) },
                ).joinToString(" · ", prefix = "  ·  "), color = MediaUi.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (active) Text(tr("aktualisiert alle 5 s"), color = MediaUi.Dim, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (!active) {
                Text(tr("Auslastung und Wiedergaben gibt es nur für den Server, mit dem du gerade verbunden bist."), color = MediaUi.Soft, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row {
                    GlassChip(tr("Diesen Server verwenden"), {
                        busy = true; scope.launch { val ok = env.source.chooseServer(id); busy = false; if (ok) env.reset() }
                    }, Modifier.focusRequester(first), icon = Icons.Outlined.Dns)
                    if (busy) MediaSpinner(Modifier.padding(start = 12.dp), 26.dp)
                }
                return@Column
            }
            val st = stats
            if (st != null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(tr("CPU"), st.cpu.lastOrNull()?.let { "%d %%".format(it.toInt()) }, st.cpuPlex.lastOrNull()?.let { tr("davon Plex %d %%").format(it.toInt()) },
                    st.cpu, st.cpuPlex, 100f, Modifier.weight(1f))
                StatCard(tr("Arbeitsspeicher"), st.ram.lastOrNull()?.let { "%d %%".format(it.toInt()) }, st.ramPlex.lastOrNull()?.let { tr("davon Plex %d %%").format(it.toInt()) },
                    st.ram, st.ramPlex, 100f, Modifier.weight(1f))
                val total = st.bwLocal.zip(st.bwRemote) { a, b -> a + b }
                StatCard(tr("Bandbreite"), total.lastOrNull()?.let { "%.1f Mbit/s".format(I18n.locale, it) },
                    tr("Lokal %1\$.1f · Fern %2\$.1f").format(I18n.locale, st.bwLocal.lastOrNull() ?: 0f, st.bwRemote.lastOrNull() ?: 0f),
                    st.bwLocal, st.bwRemote, null, Modifier.weight(1f))
            } else if (loaded) Text(tr("Auslastung gibt Plex nur dem Besitzer des Servers heraus."), color = MediaUi.Soft, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Text(tr("Läuft gerade").uppercase(I18n.locale), color = MediaUi.Dim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(6.dp))
            val list = sessions
            when {
                list == null && !loaded -> MediaSpinner(Modifier.padding(12.dp).focusRequester(first).focusable(), 28.dp)
                list.isNullOrEmpty() -> Text(tr("Gerade schaut niemand."), color = MediaUi.Soft, fontSize = 14.sp,
                    modifier = Modifier.padding(6.dp).focusRequester(first).focusable())
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(list, key = { i, it -> "${it.user}/${it.item.ratingKey}/$i" }) { i, se ->
                        SessionRow(env, se, if (i == 0) Modifier.focusRequester(first) else Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String?, sub: String?, a: List<Float>, b: List<Float>, max: Float?, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.07f))
        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(title.uppercase(I18n.locale), color = MediaUi.Dim, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value ?: "–", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        sub?.let { Text(it, color = MediaUi.Soft, fontSize = 11.sp, maxLines = 1) }
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(40.dp)) {
            val top = max ?: ((a + b).maxOrNull() ?: 0f).coerceAtLeast(1f) * 1.15f
            fun line(v: List<Float>, c: Color, w: Float) {
                if (v.size < 2) return
                val dx = size.width / (v.size - 1)
                val p = androidx.compose.ui.graphics.Path()
                v.forEachIndexed { i, x -> val y = size.height - size.height * (x / top).coerceIn(0f, 1f); if (i == 0) p.moveTo(0f, y) else p.lineTo(i * dx, y) }
                drawPath(p, c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w))
            }
            line(b, Color(0xFF7FB6D6), 1.dp.toPx())
            line(a, MediaUi.Orange, 1.8.dp.toPx())
        }
    }
}

@Composable
private fun SessionRow(env: MediaEnv, se: ServerSession, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var open by remember { mutableStateOf(false) }
    val fg = if (focused) MediaUi.FocusText else Color.White
    val dim = if (focused) MediaUi.FocusText.copy(alpha = 0.7f) else MediaUi.Soft
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (focused) MediaUi.Focus else Color.White.copy(alpha = 0.05f))
        .clickable(interactionSource = interaction, indication = null) { open = !open }.padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(se.user, 32.dp, focused, se.userThumb)
            Spacer(Modifier.width(10.dp))
            PlexImage(env.images, se.item.thumb ?: se.item.grandparentThumb, 80, 120, Modifier.width(30.dp).height(44.dp).clip(RoundedCornerShape(4.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(listOfNotNull(se.item.displayTitle, se.item.episodeLine).joinToString(" – "), color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text("  ·  " + se.user + if (se.state == "paused") "  ·  " + tr("pausiert") else "", color = dim, fontSize = 12.sp, maxLines = 1)
                }
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    se.tags.forEachIndexed { i, t ->
                        val warn = i == 0 && se.transcoding
                        Text(t, color = if (warn && !focused) MediaUi.Orange else fg, fontSize = 10.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.border(1.dp, if (warn && !focused) MediaUi.Orange else fg.copy(alpha = 0.45f), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                    Text(listOfNotNull(se.player, if (se.local) tr("Lokal") else tr("Fernzugriff"), se.kbps?.let { "%.1f Mbit/s".format(I18n.locale, it / 1000f) }).joinToString(" · "),
                        color = dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(5.dp))
                ProgressBar(if (se.duration > 0) se.viewOffset.toFloat() / se.duration else 0f, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(10.dp))
            Text(fmtTime(se.viewOffset) + "\n" + tr("von %s").format(fmtTime(se.duration)), color = dim, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        if (open) Text(listOfNotNull(
            se.reason?.takeIf { it.isNotBlank() },
            se.player?.let { tr("Gerät: %s").format(it) },
            se.kbps?.let { tr("Datenrate: %s").format("%.1f Mbit/s".format(I18n.locale, it / 1000f)) },
        ).joinToString("   ·   "), color = dim, fontSize = 12.sp, modifier = Modifier.padding(start = 82.dp, top = 6.dp))
    }
}

private fun fmtTime(ms: Long): String {
    val t = ms / 1000; val h = t / 3600; val m = (t % 3600) / 60; val sec = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
