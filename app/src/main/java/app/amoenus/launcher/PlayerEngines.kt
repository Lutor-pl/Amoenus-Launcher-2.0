// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import android.os.Build
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.SubtitleView
import dev.jdtech.mpv.MPVLib
import java.io.File
import java.util.Locale

/** Ton- oder Untertitelspur, wie sie im Menü erscheint. */
data class MediaTrack(val id: String, val label: String, val selected: Boolean)

enum class TrackKind { Audio, Subtitle }

/** Gemeinsame Schnittstelle für mpv und Media3 – die Oberfläche fragt den Zustand regelmäßig ab. */
interface VideoEngine {
    val label: String
    fun createView(context: Context): View
    fun load(url: String, startMs: Long)
    fun play()
    fun pause()
    fun seekTo(ms: Long)
    val isPlaying: Boolean
    val isBuffering: Boolean
    val isEnded: Boolean
    val positionMs: Long
    val durationMs: Long
    val error: String?
    fun tracks(kind: TrackKind): List<MediaTrack>
    /** null = Untertitel aus. */
    fun select(kind: TrackKind, id: String?)
    fun release()
}

/** Einstellungen des Players – für alle Profile gleich. */
object PlayerSettings {
    const val ENGINE_MPV = "mpv"
    const val ENGINE_MEDIA3 = "media3"
    const val ENGINE_PLEX = "plex"

    /** Bitraten für unterwegs in kbit/s; 0 = Original (Direct Play). */
    val REMOTE_QUALITIES = listOf(0, 20000, 12000, 8000, 4000, 2000)

    private fun sp(c: Context) = c.getSharedPreferences("player", Context.MODE_PRIVATE)
    val mpvSupported get() = Build.VERSION.SDK_INT >= 26

    fun engine(c: Context): String = sp(c).getString("engine", null)
        ?.let { if (it == ENGINE_MPV && !mpvSupported) ENGINE_MEDIA3 else it }
        ?: if (mpvSupported) ENGINE_MPV else ENGINE_MEDIA3
    fun setEngine(c: Context, v: String) = sp(c).edit().putString("engine", v).apply()

    fun remoteKbps(c: Context) = sp(c).getInt("remote_kbps", 8000)
    fun setRemoteKbps(c: Context, v: Int) = sp(c).edit().putInt("remote_kbps", v).apply()

    /** Dolby/DTS unverändert an AV-Receiver oder Soundbar weitergeben (nur mpv; Media3 entscheidet selbst). */
    fun passthrough(c: Context) = sp(c).getBoolean("passthrough", false)
    fun setPassthrough(c: Context, v: Boolean) = sp(c).edit().putBoolean("passthrough", v).apply()

    /** Nach dem Abspielen: Startseite soll Weiterschauen neu laden. */
    fun markPlexDirty(c: Context) = sp(c).edit().putBoolean("plex_dirty", true).apply()
    fun takePlexDirty(c: Context): Boolean = sp(c).getBoolean("plex_dirty", false).also { if (it) sp(c).edit().remove("plex_dirty").apply() }
}

private fun languageName(code: String?): String? {
    if (code.isNullOrBlank() || code == "und") return null
    val name = Locale(code).getDisplayLanguage(I18n.locale)
    return name.takeIf { it.isNotBlank() && it != code }?.replaceFirstChar { it.titlecase(I18n.locale) } ?: code.uppercase()
}

private fun channelsName(n: Int?) = when (n) { null, 0 -> null; 1 -> "Mono"; 2 -> "Stereo"; 6 -> "5.1"; 8 -> "7.1"; else -> "$n ch" }

private fun codecName(c: String?): String? = when (c?.lowercase()) {
    null, "" -> null
    "eac3", "e-ac-3", "ec-3" -> "Dolby Digital+"
    "ac3", "ac-3" -> "Dolby Digital"
    "truehd" -> "Dolby TrueHD"
    "dts" -> "DTS"
    "aac", "mp4a" -> "AAC"
    "subrip", "srt" -> "SRT"
    "ass", "ssa" -> "ASS"
    "hdmv_pgs_subtitle", "pgs", "pgssub" -> "PGS"
    "dvd_subtitle", "vobsub" -> "VobSub"
    "mov_text", "tx3g" -> "Text"
    "webvtt", "text/vtt" -> "WebVTT"
    else -> c.substringAfterLast('/').uppercase()
}

// ------------------------------------------------------------------------------------------- mpv

/**
 * mpv mit FFmpeg: spielt praktisch jedes Format, Untertitel (auch ASS/PGS) über libass.
 * Bild per MediaCodec direkt in die Grafik (hwdec mediacodec, ab Android 8 ohne Kopieren).
 */
class MpvEngine(private val context: Context, passthrough: Boolean) : VideoEngine {
    override val label = "mpv"
    private val mpv: MPVLib = MPVLib.create(context.applicationContext) ?: error("mpv nicht verfügbar")
    private var surfaceReady = false
    private var pending: Pair<String, Long>? = null
    private var loaded = false
    private var loadedAt = 0L
    @Volatile private var released = false
    /** Datei ließ sich nicht öffnen: mpv ist nach dem Laden wieder untätig. */
    override val error: String? get() =
        if (!released && loaded && System.currentTimeMillis() - loadedAt > 5000 && mpv.getPropertyBoolean("idle-active") == true) "mpv" else null

    init {
        with(mpv) {
            setOptionString("config", "no")
            setOptionString("vo", "gpu")
            setOptionString("gpu-context", "android")
            setOptionString("opengl-es", "yes")
            setOptionString("hwdec", "mediacodec,mediacodec-copy")
            setOptionString("hwdec-codecs", "h264,hevc,mpeg4,mpeg2video,vp8,vp9,av1,vc1")
            setOptionString("ao", "audiotrack,opensles")
            setOptionString("audio-set-media-role", "yes")
            setOptionString("tls-verify", "no")
            setOptionString("cache", "yes")
            setOptionString("cache-pause-initial", "yes")
            setOptionString("cache-pause-wait", "3")
            // Puffer: groß genug für 4K-Remux, aber nicht zu viel für Boxen mit 2 GB RAM
            setOptionString("demuxer-max-bytes", "${96 * 1024 * 1024}")
            setOptionString("demuxer-max-back-bytes", "${24 * 1024 * 1024}")
            setOptionString("demuxer-readahead-secs", "30")
            setOptionString("network-timeout", "30")
            setOptionString("framedrop", "vo")
            setOptionString("video-sync", "audio")
            setOptionString("keep-open", "yes")
            setOptionString("force-seekable", "yes")
            setOptionString("input-default-bindings", "no")
            setOptionString("save-position-on-quit", "no")
            setOptionString("sub-auto", "no")
            setOptionString("sub-scale-with-window", "yes")
            setOptionString("sub-use-margins", "yes")
            setOptionString("user-agent", "Amoenus Launcher")
            if (passthrough) setOptionString("audio-spdif", "ac3,eac3,dts,dts-hd,truehd")
            subtitleFontDir()?.let { setOptionString("sub-fonts-dir", it); setOptionString("osd-fonts-dir", it) }
            init()
            setOptionString("force-window", "no")
            setOptionString("idle", "once")
        }
    }

    /** libass braucht eine Schrift: eine Systemschrift in den App-Ordner kopieren (alle laden wäre zu langsam). */
    private fun subtitleFontDir(): String? = runCatching {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val target = File(dir, "subfont.ttf")
        if (!target.exists()) {
            val src = listOf("Roboto-Regular.ttf", "RobotoStatic-Regular.ttf", "DroidSans.ttf", "NotoSans-Regular.ttf")
                .map { File("/system/fonts", it) }.firstOrNull { it.exists() } ?: return null
            src.copyTo(target)
        }
        dir.path
    }.getOrNull()

    override fun createView(context: Context): View = SurfaceView(context).apply {
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(h: SurfaceHolder) {
                if (released) return
                mpv.attachSurface(h.surface)
                mpv.setOptionString("force-window", "yes")
                surfaceReady = true
                val p = pending
                if (p != null) { pending = null; startFile(p.first, p.second) } else if (loaded) mpv.setPropertyString("vo", "gpu")
            }
            override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hgt: Int) {
                if (released) return
                mpv.setPropertyString("android-surface-size", "${w}x$hgt")
            }
            override fun surfaceDestroyed(h: SurfaceHolder) {
                surfaceReady = false
                if (released) return
                runCatching {
                    mpv.setPropertyString("vo", "null")
                    mpv.setOptionString("force-window", "no")
                    mpv.detachSurface()
                }
            }
        })
    }

    override fun load(url: String, startMs: Long) {
        if (surfaceReady) startFile(url, startMs) else pending = url to startMs
    }

    private fun startFile(url: String, startMs: Long) {
        mpv.setPropertyString("start", if (startMs > 0) "%.3f".format(Locale.US, startMs / 1000.0) else "none")
        mpv.command(arrayOf("loadfile", url))
        mpv.setPropertyBoolean("pause", false)
        loaded = true; loadedAt = System.currentTimeMillis()
    }

    override fun play() = mpv.setPropertyBoolean("pause", false)
    override fun pause() = mpv.setPropertyBoolean("pause", true)
    override fun seekTo(ms: Long) = mpv.command(arrayOf("seek", "%.3f".format(Locale.US, ms / 1000.0), "absolute"))

    override val isPlaying get() = !released && mpv.getPropertyBoolean("pause") == false && !isBuffering
    override val isBuffering get() = !released && (mpv.getPropertyBoolean("paused-for-cache") == true || mpv.getPropertyBoolean("seeking") == true ||
        (loaded && mpv.getPropertyDouble("time-pos") == null && error == null))
    override val isEnded get() = !released && mpv.getPropertyBoolean("eof-reached") == true
    private var lastPos = 0L
    override val positionMs get() = if (released) lastPos else ((mpv.getPropertyDouble("time-pos") ?: 0.0) * 1000).toLong().also { if (it > 0) lastPos = it }
    override val durationMs get() = if (released) 0L else ((mpv.getPropertyDouble("duration") ?: 0.0) * 1000).toLong()

    override fun tracks(kind: TrackKind): List<MediaTrack> {
        if (released) return emptyList()
        val want = if (kind == TrackKind.Audio) "audio" else "sub"
        val n = mpv.getPropertyInt("track-list/count") ?: 0
        return (0 until n).mapNotNull { i ->
            if (mpv.getPropertyString("track-list/$i/type") != want) return@mapNotNull null
            val id = mpv.getPropertyInt("track-list/$i/id") ?: return@mapNotNull null
            val title = mpv.getPropertyString("track-list/$i/title")
            val lang = languageName(mpv.getPropertyString("track-list/$i/lang"))
            val codec = codecName(mpv.getPropertyString("track-list/$i/codec"))
            val ch = if (kind == TrackKind.Audio) channelsName(mpv.getPropertyInt("track-list/$i/demux-channel-count")) else null
            val forced = mpv.getPropertyBoolean("track-list/$i/forced") == true
            val parts = listOfNotNull(lang ?: if (title == null) tr("Unbekannt") else null, title?.takeIf { it != lang },
                codec, ch, if (forced) tr("Erzwungen") else null)
            MediaTrack(id.toString(), parts.joinToString(" · "), mpv.getPropertyBoolean("track-list/$i/selected") == true)
        }
    }

    override fun select(kind: TrackKind, id: String?) {
        mpv.setPropertyString(if (kind == TrackKind.Audio) "aid" else "sid", id ?: "no")
    }

    override fun release() {
        if (released) return
        released = true
        runCatching { mpv.command(arrayOf("stop")) }
        runCatching { mpv.setPropertyString("vo", "null"); mpv.detachSurface() }
        runCatching { mpv.destroy() }
    }
}

// ------------------------------------------------------------------------------------------- Media3

/** Googles Player (ExoPlayer/Media3) mit den Decodern des Geräts; Ton-Durchreichen entscheidet Android selbst. */
@OptIn(UnstableApi::class)
class Media3Engine(context: Context) : VideoEngine {
    override val label = "Android"
    private val player: ExoPlayer = ExoPlayer.Builder(
        context,
        DefaultRenderersFactory(context).setEnableDecoderFallback(true),
    ).build().apply {
        setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        setHandleAudioBecomingNoisy(true)
    }
    override var error: String? = null; private set
    private var ended = false

    init {
        player.addListener(object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { error = e.errorCodeName }
            override fun onPlaybackStateChanged(state: Int) { ended = state == Player.STATE_ENDED }
        })
    }

    override fun createView(context: Context): View {
        val frame = FrameLayout(context)
        val surface = SurfaceView(context)
        val subs = SubtitleView(context).apply { setUserDefaultStyle(); setUserDefaultTextSize() }
        frame.addView(surface, FrameLayout.LayoutParams(-1, -1))
        frame.addView(subs, FrameLayout.LayoutParams(-1, -1))
        player.setVideoSurfaceView(surface)
        player.addListener(object : Player.Listener { override fun onCues(cueGroup: CueGroup) { subs.setCues(cueGroup.cues) } })
        return frame
    }

    override fun load(url: String, startMs: Long) {
        error = null; ended = false
        val item = MediaItem.Builder().setUri(url).apply { if (url.contains(".m3u8")) setMimeType(MimeTypes.APPLICATION_M3U8) }.build()
        player.setMediaItem(item, startMs.coerceAtLeast(0))
        player.prepare()
        player.playWhenReady = true
    }

    override fun play() { player.playWhenReady = true }
    override fun pause() { player.playWhenReady = false }
    override fun seekTo(ms: Long) = player.seekTo(ms.coerceAtLeast(0))
    override val isPlaying get() = player.isPlaying
    override val isBuffering get() = player.playbackState == Player.STATE_BUFFERING
    override val isEnded get() = ended
    override val positionMs get() = if (released) lastPos else player.currentPosition
    override val durationMs get() = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L

    override fun tracks(kind: TrackKind): List<MediaTrack> {
        val type = if (kind == TrackKind.Audio) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
        val textOff = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        return player.currentTracks.groups.withIndex().filter { it.value.type == type }.flatMap { (gi, g) ->
            (0 until g.length).map { ti ->
                val f = g.getTrackFormat(ti)
                val parts = listOfNotNull(languageName(f.language) ?: if (f.label == null) tr("Unbekannt") else null, f.label,
                    codecName(f.sampleMimeType ?: f.codecs), if (kind == TrackKind.Audio) channelsName(f.channelCount.takeIf { it > 0 }) else null,
                    if (f.selectionFlags and C.SELECTION_FLAG_FORCED != 0) tr("Erzwungen") else null)
                MediaTrack("$gi:$ti", parts.joinToString(" · "), g.isTrackSelected(ti) && !(kind == TrackKind.Subtitle && textOff))
            }
        }
    }

    override fun select(kind: TrackKind, id: String?) {
        val type = if (kind == TrackKind.Audio) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
        val b = player.trackSelectionParameters.buildUpon()
        if (id == null) { player.trackSelectionParameters = b.setTrackTypeDisabled(type, true).build(); return }
        val (gi, ti) = id.split(':').map { it.toInt() }
        val group = player.currentTracks.groups.getOrNull(gi) ?: return
        player.trackSelectionParameters = b.setTrackTypeDisabled(type, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, ti)).build()
    }

    private var released = false
    private var lastPos = 0L
    override fun release() { if (!released) { lastPos = player.currentPosition; released = true; player.release() } }
}
