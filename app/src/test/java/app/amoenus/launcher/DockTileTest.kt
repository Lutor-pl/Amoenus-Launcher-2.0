// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Startseite des Launchers: die Kachel „Mediatheken“ steht links in der Favoritenleiste, sonst bleibt alles gleich. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class DockTileTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun mediathekTileOpensMedia() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        Profiles.init(ctx); I18n.init(ctx); I18n.choose("de")
        // Plex als verbunden markieren (Klartext-Ablage wie unter Android 5)
        ctx.getSharedPreferences("plex_engine" + Profiles.suffix, 0).edit()
            .putString("token", "p:" + Base64.encodeToString("test".toByteArray(), Base64.NO_WRAP)).commit()
        val state = LauncherState(LauncherPrefs(ctx)).apply {
            apps = listOf("Musik", "Nachrichten", "Sport", "Videos", "Wetter").mapIndexed { i, n -> AppEntry("demo.app$i", "demo.app$i.Main", n, isTvApp = true) }
            (0 until 4).forEach { toggleFavorite("demo.app$it") }
        }
        var opened = 0
        rule.setContent {
            CompositionLocalProvider(LocalLook provides state.look(), LocalArtworkSource provides ArtworkSource(AppRepository(ctx), ArtworkCache(4 * 1024 * 1024))) {
                HomeScreen(state, PlexEngine(ctx), WeatherController(ctx), Wallpapers(ctx), homeButtonReady = true, focusTick = 0,
                    onLaunch = {}, onMenu = {}, onOpenAllApps = {}, onOpenSettings = {}, onOpenPlexItem = {}, onPlayPlexItem = {},
                    onRefreshPlex = {}, onOpenMedia = { opened++ })
            }
        }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(Canvas(bmp)) }
        File("build/media-shots").mkdirs()
        File("build/media-shots/00-launcher-favoritenleiste.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        rule.onNodeWithText("Mediatheken").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.waitForIdle()
        assertTrue(opened == 1)
    }
}
