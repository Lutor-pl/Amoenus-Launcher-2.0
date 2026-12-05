// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ================================================================================== Bausteine

/** Rundes Profilbild (Anfangsbuchstabe auf Plex-Orange; das Konto-Bild, wenn vorhanden). */
@Composable
fun Avatar(name: String?, size: androidx.compose.ui.unit.Dp, focused: Boolean = false) {
    Box(Modifier.size(size).clip(CircleShape).background(if (focused) MediaUi.FocusText else MediaUi.Orange), contentAlignment = Alignment.Center) {
        Text((name?.firstOrNull() ?: '?').uppercase(), color = if (focused) MediaUi.Focus else MediaUi.FocusText,
            fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.Bold)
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
private fun SetPage(title: String, subtitle: String? = null, content: androidx.compose.foundation.lazy.LazyListScope.(first: FocusRequester) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); runCatching { first.requestFocus() } }
    Box(Modifier.fillMaxSize().padding(start = 30.dp, top = 24.dp, bottom = 24.dp)) {
        Column(Modifier.width(500.dp).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(MediaUi.Bg.copy(alpha = 0.55f))
            .mediaGlass(RoundedCornerShape(20.dp)).trapFocus().padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
            subtitle?.let { Text(it, color = MediaUi.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 2.dp)) }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { content(first) }
        }
    }
}

// ================================================================================== Profil (Benutzerkachel)

@Composable
fun AccountPage(env: MediaEnv) {
    var account by remember { mutableStateOf(env.cache["account"] as PlexUser?) }
    LaunchedEffect(Unit) { if (account == null) env.source.account()?.let { account = it; env.cache["account"] = it } }
    val (server, local) = env.source.serverLabel()
    val profile = Profiles.active?.fullName
    SetPage(account?.title ?: tr("Profil"), if (profile != null) tr("Plex-Konto · Amoenus-Profil „%s“").format(profile) else tr("Plex-Konto")) { first ->
        item {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(account?.title, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(account?.title ?: "…", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(server, if (local) tr("im Heimnetz") else tr("über das Internet")).joinToString(" · "), color = MediaUi.Dim, fontSize = 12.sp)
                }
            }
        }
        item { SetRow(tr("Profil wechseln"), { env.open(MediaRoute.Settings("users")) }, Modifier.focusRequester(first), tr("Plex-Home-Benutzer, mit PIN"), Icons.Outlined.People, chevron = true) }
        item { SetRow(tr("Server"), { env.open(MediaRoute.Settings("servers")) }, subtitle = listOfNotNull(server, if (local) tr("im Heimnetz") else tr("über das Internet")).joinToString(" · "), icon = Icons.Outlined.Dns, chevron = true) }
        item { SetRow(tr("Video und Audio"), { env.open(MediaRoute.Settings("video")) }, subtitle = tr("Qualität, Direct Play, Ton"), icon = Icons.Outlined.Tune, chevron = true) }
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
        "remote" -> RemoteQualityPage()
        "output" -> AudioOutputPage()
        "playback" -> PlaybackPage(env)
        "players" -> PlayersPage()
        "intro" -> IntroPage()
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
    SetPage(tr("Profil wechseln"), tr("Benutzer von Plex Home")) { first ->
        val list = users
        when {
            list == null -> item { MediaSpinner(Modifier.padding(16.dp).focusRequester(first), 30.dp) }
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
    LaunchedEffect(Unit) { servers = env.source.servers().orEmpty() }
    SetPage(tr("Server"), tr("Server deines Plex-Kontos")) { first ->
        val list = servers
        when {
            list == null -> item { MediaSpinner(Modifier.padding(16.dp).focusRequester(first), 30.dp) }
            list.isEmpty() -> item { Text(tr("Keine Server gefunden."), color = MediaUi.Soft, fontSize = 13.sp, modifier = Modifier.padding(8.dp).focusRequester(first).clickable { }) }
            else -> list.forEachIndexed { i, sv ->
                item {
                    SetRow(sv.name, {
                        if (!sv.active) { busy = true; scope.launch { val ok = env.source.chooseServer(sv.id); busy = false; if (ok) env.reset() } }
                    }, if (i == 0) Modifier.focusRequester(first) else Modifier,
                        subtitle = listOfNotNull(if (sv.owned) tr("eigener Server") else tr("geteilt"), if (sv.hasLocal) tr("im Heimnetz erreichbar") else null).joinToString(" · "),
                        icon = Icons.Outlined.Dns, radio = sv.active)
                }
            }
        }
        if (busy) item { MediaSpinner(Modifier.padding(12.dp), 26.dp) }
    }
}

@Composable
private fun VideoAudioPage(env: MediaEnv) {
    val ctx = LocalContext.current
    var remote by remember { mutableIntStateOf(PlayerSettings.remoteMax(ctx)) }
    var direct by remember { mutableStateOf(PlayerSettings.directPlay(ctx)) }
    var stream by remember { mutableStateOf(PlayerSettings.directStream(ctx)) }
    var force by remember { mutableStateOf(PlayerSettings.forceDirectPlay(ctx)) }
    var pass by remember { mutableStateOf(PlayerSettings.passthrough(ctx)) }
    LaunchedEffect(env.refreshTick) { remote = PlayerSettings.remoteMax(ctx) }
    val output = remember(env.refreshTick) { PlayerSettings.audioOutput(ctx) }
    SetPage(tr("Video und Audio")) { first ->
        item { SetSection(tr("Qualität")) }
        item { SetRow(tr("Im Heimnetz"), {}, Modifier.focusRequester(first), tr("Immer Original – volle Qualität"), value = tr("Maximum")) }
        item {
            SetRow(tr("Unterwegs (Fernzugriff)"), { env.open(MediaRoute.Settings("remote")) },
                subtitle = if (remote == 0) tr("Erst Original, bei Stocken ein Vorschlag") else tr("Höchstens %s").format(PlayerSettings.qualityName(remote)),
                value = if (remote == 0) tr("Original") else PlayerSettings.qualityName(remote).substringBefore(" ·"), chevron = true)
        }
        item { SetSection(tr("Wiedergabe")) }
        item { SetRow(tr("Direct Play erlauben"), { direct = !direct; PlayerSettings.setDirectPlay(ctx, direct) }, subtitle = tr("Originaldatei ohne Umwandlung"), toggle = direct) }
        item { SetRow(tr("Direct Stream erlauben"), { stream = !stream; PlayerSettings.setDirectStream(ctx, stream) }, subtitle = tr("Beim Umwandeln bleibt das Bild, nur Ton und Container werden angepasst"), toggle = stream) }
        item { SetRow(tr("Direct Play erzwingen"), { force = !force; PlayerSettings.setForceDirectPlay(ctx, force) }, subtitle = tr("Nie umwandeln – auch kein Vorschlag, wenn es stockt"), toggle = force) }
        item { SetSection(tr("Ton")) }
        item { SetRow(tr("Ton durchreichen"), { pass = !pass; PlayerSettings.setPassthrough(ctx, pass) }, subtitle = tr("Dolby und DTS unverändert an AV-Receiver oder Soundbar"), toggle = pass) }
        item {
            SetRow(tr("Ausgang"), { env.open(MediaRoute.Settings("output")) }, subtitle = tr("HDMI (eARC) oder optisch (S/PDIF)"),
                value = outputName(output), chevron = true)
        }
    }
}

private fun outputName(o: String) = when (o) { "hdmi" -> "HDMI"; "optical" -> tr("Optisch"); else -> tr("Automatisch") }

@Composable
private fun RemoteQualityPage() {
    val ctx = LocalContext.current
    var sel by remember { mutableIntStateOf(PlayerSettings.remoteMax(ctx)) }
    SetPage(tr("Unterwegs (Fernzugriff)"), tr("Höchstwert beim Umwandeln · Verbrauch pro Stunde")) { first ->
        PlayerSettings.QUALITIES.forEach { q ->
            item {
                SetRow(if (q == 0) tr("Original (Direct Play)") else PlayerSettings.qualityName(q), { sel = q; PlayerSettings.setRemoteMax(ctx, q) },
                    if (q == sel) Modifier.focusRequester(first) else Modifier,
                    subtitle = if (q == 0) tr("Erst Original, bei Stocken ein Vorschlag") else null,
                    value = if (q == 0) tr("wie Datei") else PlayerSettings.perHour(q), radio = q == sel)
            }
        }
    }
}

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
        item { SetRow(tr("Player-Auswahl"), { env.open(MediaRoute.Settings("players")) }, subtitle = tr("Andere installierte Apps"), value = ext ?: tr("Aus"), chevron = true) }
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
