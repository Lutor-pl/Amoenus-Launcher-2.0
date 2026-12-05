// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Eingebauter Plex-Player im Stil der Plex-App: spielt Filme und Folgen direkt vom eigenen Server.
 * Zu Hause Direct Play (Originaldatei), unterwegs auf Wunsch ein vom Server umgewandelter Stream.
 * Meldet den Fortschritt an Plex, damit Weiterschauen überall stimmt.
 */
class PlayerActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_KEY = "rating_key"
        fun start(context: Context, ratingKey: String) {
            context.startActivity(Intent(context, PlayerActivity::class.java).putExtra(EXTRA_KEY, ratingKey)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private lateinit var plex: PlexEngine
    private val session = mutableStateOf<PlaybackSession?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Profiles.init(this)
        I18n.init(this)
        plex = PlexEngine(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val key = intent.getStringExtra(EXTRA_KEY) ?: return finish()
        setContent { PlayerScreen(key) }
        // Erst nach setContent: vorher gibt es noch kein Fenster-Layout
        runCatching { hideSystemBars() }
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
        else window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    /** Verlassen (Home, anderes Programm, Bildschirm aus): Fortschritt melden und Player schließen. */
    override fun onStop() {
        super.onStop()
        session.value?.finish(this)
        if (!isFinishing) finish()
    }

    override fun onDestroy() {
        session.value?.finish(this)
        super.onDestroy()
    }

    // ------------------------------------------------------------------------------------------

    /** Hält Engine, Stream-Art und Fortschritt zusammen. */
    inner class PlaybackSession(val info: PlexPlayback, var engine: VideoEngine, engineName: String) {
        var engineName by mutableStateOf(engineName)
        /** 0 = Direct Play, sonst kbit/s des umgewandelten Streams. */
        var kbps by mutableIntStateOf(if (plex.serverIsLocal) 0 else PlayerSettings.remoteKbps(this@PlayerActivity))
        var transcodeSession: String? = null
        /** Beim umgewandelten Stream beginnt die Zeit des Players bei diesem Versatz. */
        var baseMs = 0L
        var finished = false
        var lastReported = -1L

        val local get() = plex.serverIsLocal

        fun position(): Long = baseMs + engine.positionMs
        fun duration(): Long = info.duration.takeIf { it > 0 } ?: (baseMs + engine.durationMs)

        fun startAt(ms: Long) {
            val old = transcodeSession
            if (old != null) CoroutineScope(Dispatchers.IO).launch { plex.stopTranscode(old) }
            if (kbps == 0) {
                transcodeSession = null; baseMs = 0
                engine.load(plex.directUrl(info), ms)
            } else {
                val s = UUID.randomUUID().toString()
                transcodeSession = s; baseMs = ms
                engine.load(plex.hlsUrl(info, ms, kbps, s), 0)
            }
        }

        /** Springen: im Direct Play sofort, beim umgewandelten Stream neu ab der Stelle anfordern. */
        fun seek(ms: Long) {
            val t = ms.coerceIn(0, (duration() - 2000).coerceAtLeast(0))
            if (transcodeSession == null) engine.seekTo(t) else startAt(t)
        }

        fun report(state: String) {
            val t = position()
            if (state == "playing" && t == lastReported) return
            lastReported = t
            CoroutineScope(Dispatchers.IO).launch { plex.reportTimeline(info, state, t) }
        }

        fun finish(context: Context) {
            if (finished) return
            finished = true
            val t = position(); val d = duration()
            val ts = transcodeSession
            engine.release()
            CoroutineScope(Dispatchers.IO).launch {
                plex.reportTimeline(info, "stopped", t)
                if (d > 0 && t >= d * 0.9) plex.scrobble(info)
                ts?.let { plex.stopTranscode(it) }
            }
            PlayerSettings.markPlexDirty(context)
        }
    }

    private fun createEngine(name: String): Pair<VideoEngine, String> {
        if (name == PlayerSettings.ENGINE_MPV && PlayerSettings.mpvSupported) {
            runCatching { return MpvEngine(this, PlayerSettings.passthrough(this)) to PlayerSettings.ENGINE_MPV }
        }
        return Media3Engine(this) to PlayerSettings.ENGINE_MEDIA3
    }

    // ------------------------------------------------------------------------------------------ Oberfläche

    @Composable
    private fun PlayerScreen(ratingKey: String) {
        var loadError by remember { mutableStateOf<String?>(null) }
        var s by session
        var viewKey by remember { mutableIntStateOf(0) }

        LaunchedEffect(ratingKey) {
            val info = plex.playback(ratingKey)
            if (info == null) { loadError = tr("Der Plex-Server antwortet nicht."); return@LaunchedEffect }
            val (engine, name) = createEngine(PlayerSettings.engine(this@PlayerActivity))
            val ps = PlaybackSession(info, engine, name)
            s = ps
            ps.startAt(info.viewOffset.takeIf { info.duration == 0L || it < info.duration - 30_000 } ?: 0L)
        }

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val cur = s
            if (cur != null) {
                key(viewKey) {
                    AndroidView(factory = { cur.engine.createView(it) }, modifier = Modifier.fillMaxSize())
                }
                Controls(cur,
                    switchEngine = { name ->
                        val pos = cur.position()
                        cur.engine.release()
                        val (e, n) = createEngine(name)
                        cur.engine = e; cur.engineName = n
                        PlayerSettings.setEngine(this@PlayerActivity, n)
                        viewKey++
                        cur.startAt(pos)
                    },
                    exit = { finish() })
            } else if (loadError == null) {
                Spinner(Modifier.align(Alignment.Center))
            }
            loadError?.let { ErrorBox(it) { finish() } }
        }
    }

    private enum class Menu { None, Audio, Subtitles, Quality, Engine }

    @Composable
    private fun Controls(s: PlaybackSession, switchEngine: (String) -> Unit, exit: () -> Unit) {
        var position by remember { mutableLongStateOf(0L) }
        var duration by remember { mutableLongStateOf(s.duration()) }
        var playing by remember { mutableStateOf(true) }
        var buffering by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var osd by remember { mutableStateOf(true) }
        var menu by remember { mutableStateOf(Menu.None) }
        var touched by remember { mutableLongStateOf(System.currentTimeMillis()) }
        /** Ziel beim schnellen Spulen: wird erst nach kurzer Pause angesprungen. */
        var seekTarget by remember { mutableStateOf<Long?>(null) }
        var seekStamp by remember { mutableLongStateOf(0L) }
        var autoSwitched by remember { mutableStateOf(false) }
        val rootFocus = remember { FocusRequester() }
        val playFocus = remember { FocusRequester() }

        fun touch() { touched = System.currentTimeMillis() }
        fun seekBy(delta: Long) {
            val base = seekTarget ?: position
            seekTarget = (base + delta).coerceIn(0, (duration - 2000).coerceAtLeast(0))
            seekStamp = System.currentTimeMillis(); osd = true; touch()
        }
        fun togglePlay() { if (s.engine.isPlaying || playing) { s.engine.pause(); playing = false; s.report("paused") } else { s.engine.play(); playing = true; s.report("playing") }; touch() }

        // Zustand des Players abfragen
        LaunchedEffect(s) {
            var tick = 0
            while (true) {
                val e = s.engine
                position = s.position(); duration = s.duration()
                buffering = e.isBuffering
                playing = e.isPlaying || (buffering && playing)
                error = e.error
                if (e.isEnded) { s.finish(this@PlayerActivity); exit(); return@LaunchedEffect }
                // Android-Player scheitert am Format → mpv übernimmt automatisch
                if (error != null && s.engineName == PlayerSettings.ENGINE_MEDIA3 && PlayerSettings.mpvSupported && !autoSwitched) {
                    autoSwitched = true; error = null; switchEngine(PlayerSettings.ENGINE_MPV)
                }
                if (++tick % 40 == 0 && e.isPlaying) s.report("playing") // alle 10 s
                delay(250)
            }
        }
        // Gesammeltes Spulen ausführen
        LaunchedEffect(seekStamp) {
            if (seekTarget == null) return@LaunchedEffect
            delay(700)
            seekTarget?.let { s.seek(it) }
            seekTarget = null
        }
        // Bedienleiste ausblenden
        LaunchedEffect(touched, osd, menu, playing) {
            if (!osd || menu != Menu.None || !playing) return@LaunchedEffect
            delay(5000)
            osd = false
        }
        LaunchedEffect(osd) {
            runCatching { if (osd) playFocus.requestFocus() else rootFocus.requestFocus() }
        }

        Box(
            Modifier.fillMaxSize()
                .focusRequester(rootFocus).focusable()
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    touch()
                    when (ev.key) {
                        Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> { togglePlay(); osd = true; true }
                        Key.MediaFastForward -> { seekBy(30_000); true }
                        Key.MediaRewind -> { seekBy(-10_000); true }
                        Key.MediaStop -> { exit(); true }
                        Key.Back -> {
                            when { menu != Menu.None -> menu = Menu.None; osd -> osd = false; else -> exit() }
                            true
                        }
                        else -> if (!osd && menu == Menu.None) when (ev.key) {
                            Key.DirectionLeft -> { seekBy(-10_000); true }
                            Key.DirectionRight -> { seekBy(30_000); true }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { togglePlay(); osd = true; true }
                            Key.DirectionUp, Key.DirectionDown -> { osd = true; true }
                            else -> false
                        } else false
                    }
                }
        ) {
            if (buffering && seekTarget == null) Spinner(Modifier.align(Alignment.Center))

            AnimatedVisibility(osd || seekTarget != null, enter = fadeIn(), exit = fadeOut()) {
                Box(Modifier.fillMaxSize()) {
                    TopBar(s, position, duration, Modifier.align(Alignment.TopCenter))
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                            .padding(start = 56.dp, end = 56.dp, top = 80.dp, bottom = 32.dp)
                    ) {
                        ProgressLine(seekTarget ?: position, duration, seekTarget != null,
                            onSeek = { seekBy(it) })
                        Spacer(Modifier.height(18.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OsdButton(Icons.Outlined.RestartAlt, tr("Von vorne")) { s.seek(0); touch() }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                OsdButton(Icons.Outlined.Replay10, null) { seekBy(-10_000) }
                                OsdButton(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, big = true,
                                    modifier = Modifier.focusRequester(playFocus)) { togglePlay() }
                                OsdButton(Icons.Outlined.Forward30, null) { seekBy(30_000) }
                            }
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                                OsdButton(Icons.Outlined.Audiotrack, tr("Ton")) { menu = Menu.Audio }
                                OsdButton(Icons.Outlined.ClosedCaption, tr("Untertitel")) { menu = Menu.Subtitles }
                                if (!s.local) OsdButton(Icons.Outlined.HighQuality, tr("Qualität")) { menu = Menu.Quality }
                                OsdButton(Icons.Outlined.Tune, tr("Player")) { menu = Menu.Engine }
                            }
                        }
                    }
                }
            }

            error?.let { if (!(s.engineName == PlayerSettings.ENGINE_MEDIA3 && PlayerSettings.mpvSupported)) ErrorBox(tr("Wiedergabe fehlgeschlagen") + " ($it)", exit) }

            AnimatedVisibility(menu != Menu.None, Modifier.align(Alignment.CenterEnd),
                enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut()) {
                when (menu) {
                    Menu.Audio, Menu.Subtitles -> {
                        val kind = if (menu == Menu.Audio) TrackKind.Audio else TrackKind.Subtitle
                        val tracks = remember(menu) { s.engine.tracks(kind) }
                        val entries = buildList {
                            if (kind == TrackKind.Subtitle) add(Triple<String?, String, Boolean>(null, tr("Aus"), tracks.none { it.selected }))
                            tracks.forEach { add(Triple(it.id, it.label, it.selected)) }
                        }
                        SideMenu(if (kind == TrackKind.Audio) tr("Ton") else tr("Untertitel"), entries.map { it.second to it.third }) { i ->
                            s.engine.select(kind, entries[i].first); menu = Menu.None
                        }
                    }
                    Menu.Quality -> {
                        val qs = PlayerSettings.REMOTE_QUALITIES
                        SideMenu(tr("Qualität unterwegs"), qs.map { q -> qualityName(q) to (q == s.kbps) }) { i ->
                            val pos = s.position()
                            s.kbps = qs[i]; PlayerSettings.setRemoteKbps(this@PlayerActivity, qs[i])
                            s.startAt(pos); menu = Menu.None
                        }
                    }
                    Menu.Engine -> {
                        val names = buildList {
                            if (PlayerSettings.mpvSupported) add(PlayerSettings.ENGINE_MPV to tr("mpv – alle Formate"))
                            add(PlayerSettings.ENGINE_MEDIA3 to tr("Android-Player (Media3)"))
                        }
                        SideMenu(tr("Player"), names.map { it.second to (it.first == s.engineName) }) { i ->
                            menu = Menu.None
                            if (names[i].first != s.engineName) switchEngine(names[i].first)
                        }
                    }
                    Menu.None -> Unit
                }
            }
        }
    }

    private fun qualityName(kbps: Int) = when (kbps) {
        0 -> tr("Original (Direct Play)")
        else -> "%d Mbit/s · %s".format(kbps / 1000, when { kbps >= 12000 -> "1080p"; kbps >= 4000 -> "720p"; else -> "480p" })
    }

    @Composable
    private fun TopBar(s: PlaybackSession, position: Long, duration: Long, modifier: Modifier) {
        val item = s.info.item
        val now = remember(position / 30_000) { Date() }
        val fmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT, I18n.locale) }
        Row(
            modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
                .padding(start = 56.dp, end = 56.dp, top = 32.dp, bottom = 60.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.displayTitle, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                item.episodeLine?.let { Text(it, color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.height(6.dp))
                Text(techLine(s), color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(fmt.format(now), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                if (duration > 0) Text(tr("Endet um %s").format(fmt.format(Date(now.time + (duration - position).coerceAtLeast(0)))),
                    color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            }
        }
    }

    private fun techLine(s: PlaybackSession): String {
        val i = s.info
        val res = i.resolution?.let { if (it.all(Char::isDigit)) "${it}p" else it.uppercase() }
        return listOfNotNull(
            if (s.kbps == 0) "Direct Play" else tr("Umgewandelt") + " · ${s.kbps / 1000} Mbit/s",
            listOfNotNull(i.videoCodec?.uppercase(), res).joinToString(" ").ifBlank { null },
            i.audioCodec?.uppercase(),
            if (s.engineName == PlayerSettings.ENGINE_MPV) "mpv" else "Media3",
        ).joinToString("  ·  ")
    }

    @Composable
    private fun ProgressLine(position: Long, duration: Long, seeking: Boolean, onSeek: (Long) -> Unit) {
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        val frac = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
        Column(
            Modifier.fillMaxWidth().focusable(interactionSource = interaction)
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (ev.key) {
                        Key.DirectionLeft -> { onSeek(-10_000); true }
                        Key.DirectionRight -> { onSeek(30_000); true }
                        else -> false
                    }
                }
        ) {
            Canvas(Modifier.fillMaxWidth().height(if (focused || seeking) 18.dp else 12.dp)) {
                val h = if (focused || seeking) 6.dp.toPx() else 4.dp.toPx()
                val y = size.height / 2
                drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(0f, y - h / 2), Size(size.width, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
                drawRoundRect(Glass.PlexOrange, Offset(0f, y - h / 2), Size(size.width * frac, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
                if (focused || seeking) drawCircle(Color.White, radius = 8.dp.toPx(), center = Offset(size.width * frac, y))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(time(position), color = Color.White, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("-" + time((duration - position).coerceAtLeast(0)), color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
            }
        }
    }

    private fun time(ms: Long): String {
        val t = ms / 1000; val h = t / 3600; val m = (t % 3600) / 60; val sec = t % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }

    @Composable
    private fun OsdButton(icon: ImageVector, label: String?, big: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
        val interaction = remember { MutableInteractionSource() }
        val focused by interaction.collectIsFocusedAsState()
        val size = if (big) 72.dp else 52.dp
        Row(
            modifier.clip(RoundedCornerShape(size / 2))
                .background(if (focused) Color.White else Color.White.copy(alpha = 0.12f))
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .height(size).padding(horizontal = if (label != null && focused) 18.dp else 0.dp)
                .then(if (label != null && focused) Modifier else Modifier.width(size)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            val c = if (focused) Color(0xFF111111) else Color.White
            Icon(icon, label, tint = c, modifier = Modifier.size(if (big) 40.dp else 28.dp))
            if (label != null && focused) {
                Spacer(Modifier.width(8.dp))
                Text(label, color = c, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    /** Auswahl am rechten Rand wie in der Plex-App. */
    @Composable
    private fun SideMenu(title: String, entries: List<Pair<String, Boolean>>, onPick: (Int) -> Unit) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Column(
            Modifier.fillMaxHeight().width(440.dp).background(Color(0xF0141518)).padding(vertical = 36.dp, horizontal = 20.dp)
        ) {
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, bottom = 16.dp))
            if (entries.isEmpty()) Text(tr("Keine Spuren vorhanden"), color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp, modifier = Modifier.padding(12.dp))
            val start = entries.indexOfFirst { it.second }.coerceAtLeast(0)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(entries) { i, (label, selected) ->
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (focused) Color.White else Color.Transparent)
                            .then(if (i == start) Modifier.focusRequester(first) else Modifier)
                            .clickable(interactionSource = interaction, indication = null) { onPick(i) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(30.dp)) {
                            if (selected) Icon(Icons.Outlined.Check, null, tint = if (focused) Color(0xFF111111) else Glass.PlexOrange, modifier = Modifier.size(22.dp))
                        }
                        Text(label, color = if (focused) Color(0xFF111111) else Color.White, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    @Composable
    private fun ErrorBox(text: String, onClose: () -> Unit) {
        val f = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { f.requestFocus() } }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Column(Modifier.width(560.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF1C1D21)).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, color = Color.White, fontSize = 19.sp)
                Spacer(Modifier.height(20.dp))
                val interaction = remember { MutableInteractionSource() }
                val focused by interaction.collectIsFocusedAsState()
                Box(Modifier.focusRequester(f).clip(RoundedCornerShape(24.dp)).background(if (focused) Glass.PlexOrange else Color.White.copy(alpha = 0.12f))
                    .clickable(interactionSource = interaction, indication = null, onClick = onClose).padding(horizontal = 28.dp, vertical = 12.dp)) {
                    Text(tr("Zurück"), color = if (focused) Color(0xFF111111) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    @Composable
    private fun Spinner(modifier: Modifier) {
        val t = rememberInfiniteTransition(label = "spin")
        val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "a")
        Canvas(modifier.size(56.dp)) {
            drawArc(Glass.PlexOrange, angle, 270f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
