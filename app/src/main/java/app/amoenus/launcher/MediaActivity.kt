// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf

/**
 * „Mediatheken“: eigene Oberfläche für den Plex-Server im Amoenus-Glasdesign – Startseite mit Reihen,
 * ausklappbares Menü, Seiten je Mediathek (Empfehlungen, Mediathek, Kategorien), Detailseiten und Suche.
 * Erreichbar über die erste Kachel der Favoritenleiste; der Launcher selbst bleibt unverändert.
 */
class MediaActivity : ComponentActivity() {
    private lateinit var plex: PlexEngine
    private lateinit var library: PlexLibrary
    private lateinit var images: PlexImages
    /** Zählt hoch, wenn man aus dem Player zurückkommt → Fortschritt neu laden. */
    private val refresh = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Profiles.init(this)
        I18n.init(this)
        plex = PlexEngine(this)
        library = PlexLibrary(plex)
        images = PlexImages(this, library)
        setContent {
            MediaApp(
                source = library,
                images = images,
                refreshTick = refresh.intValue,
                actions = MediaActions(
                    play = { key, start -> play(key, start) },
                    openInPlex = { item -> openInPlexApp(item) },
                    close = { finish() },
                ),
            )
        }
    }

    override fun onRestart() {
        super.onRestart()
        if (PlayerSettings.takePlexDirty(this)) {
            refresh.intValue++
            // Startseite des Launchers soll beim nächsten Mal auch neu laden
            PlayerSettings.markPlexDirty(this)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) images.clear()
    }

    private fun play(ratingKey: String, startMs: Long) {
        if (PlayerSettings.engine(this) == PlayerSettings.ENGINE_PLEX) {
            plex.deepLink(PlexMediaItem(key = "/library/metadata/$ratingKey", ratingKey = ratingKey, type = "episode", title = "", summary = null,
                year = null, contentRating = null, rating = null, genres = emptyList(), duration = null, viewOffset = null, addedAt = null,
                thumb = null, art = null, grandparentTitle = null, grandparentArt = null, grandparentThumb = null, index = null,
                parentIndex = null, slug = null, grandparentSlug = null))?.let { link ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(PLEX_APP)) }.onSuccess { return }
            }
        }
        PlayerActivity.start(this, ratingKey, startMs)
    }

    private fun openInPlexApp(item: PlexMediaItem) {
        val link = plex.deepLink(item)
        val ok = link != null && runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).apply { if (link.startsWith("plex://")) setPackage(PLEX_APP) })
        }.isSuccess
        if (!ok) runCatching {
            (packageManager.getLeanbackLaunchIntentForPackage(PLEX_APP) ?: packageManager.getLaunchIntentForPackage(PLEX_APP))
                ?.let { startActivity(it) }
        }
    }
}

private const val PLEX_APP = "com.plexapp.android"

/** Was die Oberfläche nach außen auslösen kann. */
class MediaActions(
    val play: (ratingKey: String, startMs: Long) -> Unit,
    val openInPlex: (PlexMediaItem) -> Unit,
    val close: () -> Unit,
)
