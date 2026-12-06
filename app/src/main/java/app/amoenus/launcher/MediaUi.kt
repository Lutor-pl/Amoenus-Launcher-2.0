// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text

/**
 * Fenster/Menü hält den Fokus: Mit den Pfeiltasten kommt man nicht aus Versehen hinaus (nur mit Zurück).
 * Reihenfolge wichtig: focusProperties vor focusGroup sperrt nur das Verlassen der ganzen Gruppe.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Modifier.trapFocus(): Modifier = this
    .focusProperties {
        @Suppress("DEPRECATION")
        exit = { androidx.compose.ui.focus.FocusRequester.Cancel }
    }
    .focusGroup()

/** Farben und Formen der Mediatheken-Oberfläche (Amoenus-Glas). */
object MediaUi {
    val Focus = Color(0xFFF2F3F5)
    val FocusText = Color(0xFF16181C)
    val Soft = Color(0xFFD9DCE0)
    val Dim = Color(0xFF969CA4)
    val Orange = Glass.PlexOrange
    val Bg = Color(0xFF12161C)
    val Chip = RoundedCornerShape(12.dp)
    val Card = RoundedCornerShape(10.dp)
    val Panel = RoundedCornerShape(18.dp)
}

/**
 * Glasfläche über dem weichen Hintergrund: heller Schleier, Glanz von oben, helle Kante.
 * (Die Mediatheken haben ihren eigenen, bereits unscharfen Hintergrund – keine Bildschirmaufnahme nötig.)
 */
fun Modifier.mediaGlass(shape: Shape = MediaUi.Panel, strength: Float = 1f): Modifier = this
    .clip(shape)
    .drawBehind {
        drawRect(Color.White.copy(alpha = 0.11f * strength))
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f * strength), 0.4f to Color.Transparent))
    }
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.12f))), shape)

/** Rauchglas für die Bedienleiste im Player: dunkel getönt, der Film schimmert nur noch ruhig durch. */
fun Modifier.smokeGlass(shape: Shape = MediaUi.Panel, density: Float = 0.56f): Modifier = this
    .clip(shape)
    .drawBehind {
        drawRect(Color(0xFF0A0D11).copy(alpha = density))
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f), 0.4f to Color.White.copy(alpha = 0.03f)))
    }
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))), shape)

/**
 * Mattglas wie die Fenster des Launchers: weichgezeichnetes Bild dahinter, heller Schleier, Glanz von oben, helle
 * Glaskante. Ohne Aufnahme (z. B. über laufendem Video) durchscheinendes Graphit mit demselben Schleier und Rand.
 */
fun Modifier.frosted(shape: Shape): Modifier = composed {
    if (Backdrop.image != null) glass(shape)
    else this.clip(shape)
        .drawBehind {
            drawRect(Glass.Graphite.copy(alpha = 0.62f))
            drawRect(Color.White.copy(alpha = 0.12f))
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.40f to Color.Transparent))
        }
        .border(1.5.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.14f))), shape)
}

/**
 * Rauchglas über laufendem Film: dunkel getönt und durchsichtig (Android 11 kann Video dahinter nicht weichzeichnen),
 * oben etwas heller, feine Kante. Für Datenfluss-Fenster und Bedienleiste im Player.
 */
fun Modifier.smokyGlass(shape: Shape): Modifier = this
    .background(Brush.verticalGradient(listOf(Color(0xFF15181D).copy(alpha = 0.62f), Color(0xFF0B0D10).copy(alpha = 0.70f))), shape)
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))), shape)

/** Ausgewählt wie die Zeilen im Launcher: fast weiß, leicht größer. */
fun Modifier.glassFocus(focused: Boolean, shape: Shape): Modifier = composed {
    // Ohne Rahmen und ohne Lichthof – wie die ausgewählte Zeile in den Fenstern des Launchers
    val t by androidx.compose.animation.core.animateFloatAsState(if (focused) 1f else 0f, androidx.compose.animation.core.tween(150), label = "gf")
    this.graphicsLayer { val sc = 1f + 0.02f * t; scaleX = sc; scaleY = sc }
        .background(Color(0xFFF2F3F5).copy(alpha = 0.95f * t), shape)
        .clip(shape)
}

/**
 * OK kurz drücken = [onClick], OK gedrückt halten ([holdMs]) = [onLong] (z. B. Fenster mit Ansehen, Watchlist, Dateiinfo).
 * Fängt OK selbst ab, damit nach dem langen Druck nicht zusätzlich der normale Klick ausgelöst wird.
 */
fun Modifier.holdOk(onClick: () -> Unit, onLong: (() -> Unit)?, holdMs: Long = 1000): Modifier = if (onLong == null) this else composed {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val job = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val fired = remember { booleanArrayOf(false) }
    this.onPreviewKeyEvent { e ->
        if (e.key != Key.DirectionCenter && e.key != Key.Enter && e.key != Key.NumPadEnter) return@onPreviewKeyEvent false
        val ne = e.nativeKeyEvent
        val held = ne.eventTime - ne.downTime >= holdMs
        when (e.type) {
            KeyEventType.KeyDown -> when {
                // Gehaltene Taste: das System schickt wiederholte KeyDown – nach [holdMs] das Fenster öffnen
                held && !fired[0] -> { job[0]?.cancel(); job[0] = null; fired[0] = true; onLong() }
                job[0] == null && !fired[0] -> job[0] = scope.launch { kotlinx.coroutines.delay(holdMs); if (!fired[0]) { fired[0] = true; onLong() } }
            }
            KeyEventType.KeyUp -> {
                job[0]?.cancel(); job[0] = null
                if (!fired[0]) { if (held) onLong() else onClick() }
                fired[0] = false
            }
        }
        true
    }
}

/**
 * Ziel für ▲ ▼ ◀ ▶, das weiß, ob es gerade auf dem Bildschirm hängt. Ein FocusRequester ohne Element (z. B. eine Reihe,
 * die gerade neu lädt) bringt Compose beim Tastendruck zum Absturz – dann gilt die normale Richtung.
 */
class SafeFocus {
    val req = FocusRequester()
    var attached by androidx.compose.runtime.mutableStateOf(false)
    val target: FocusRequester get() = if (attached) req else FocusRequester.Default
}

fun Modifier.safeFocus(f: SafeFocus): Modifier = composed {
    androidx.compose.runtime.DisposableEffect(f) { f.attached = true; onDispose { f.attached = false } }
    this.focusRequester(f.req)
}

/** Fenstertitel wie im Launcher: fett, mit Schatten, darunter eine Trennlinie. */
@Composable
fun FrostTitle(title: String, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Text(title, fontSize = Glass.TitleSize, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp),
                style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(0f, 2f), 10f)))
        }
        GlassDivider(Modifier.padding(top = 4.dp, bottom = 4.dp))
    }
}

/** Glasknopf: ausgewählt fast weiß mit dunkler Schrift (wie „Aktualisieren“ und die Fenster-Zeilen). */
@Composable
fun GlassChip(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    height: Dp = 34.dp,
    fontSize: Float = 13f,
    /** Kreis statt Pille (z. B. Staffelnummer) */
    round: Boolean = false,
    /** Beschreibung für Knöpfe ohne Text (Bedienungshilfen, Tests) */
    description: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg = when { focused -> MediaUi.Focus; selected -> Color.White.copy(alpha = 0.26f); else -> Color.White.copy(alpha = 0.12f) }
    val fg = if (focused) MediaUi.FocusText else Color.White
    Row(
        modifier
            .height(height)
            // Füllung direkt als Form malen statt zuschneiden – der Zuschnitt fällt auf manchen Fernsehern aus,
            // dann wäre die Füllung eckig
            .background(bg, RoundedCornerShape(height / 2))
            .border(1.dp, if (focused) MediaUi.Focus else Color.White.copy(alpha = 0.28f), RoundedCornerShape(height / 2))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(horizontal = if (text == null || round) 0.dp else 14.dp)
            .then(if (text == null || round) Modifier.width(height) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size((height.value * 0.5f).dp))
        if (text != null) {
            if (icon != null) Spacer(Modifier.width(7.dp))
            Text(text, color = fg, fontSize = fontSize.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/** Ladekreis in Plex-Orange. */
@Composable
fun MediaSpinner(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val t = rememberInfiniteTransition(label = "spin")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "a")
    Canvas(modifier.size(size)) {
        drawArc(MediaUi.Orange, angle, 270f, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Dünner Fortschrittsbalken (orange auf dunklem Grund). */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = MediaUi.Orange) {
    Box(modifier.height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(color))
    }
}

/** Bild vom Plex-Server mit sanftem Einblenden. */
@Composable
fun PlexImage(
    images: ImageSource,
    path: String?,
    w: Int,
    h: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Color = Color.White.copy(alpha = 0.07f),
) {
    val bmp by produceState<Bitmap?>(images.cached(path, w, h), path, w, h) {
        if (value != null || path == null) return@produceState
        // Bis zu drei Versuche mit kurzer Pause, falls der Server gerade nicht liefert
        for (attempt in 0 until 3) {
            images.load(path, w, h)?.let { value = it; return@produceState }
            kotlinx.coroutines.delay(1500L * (attempt + 1))
        }
    }
    Box(modifier.background(placeholder)) {
        Crossfade(bmp, animationSpec = tween(250), label = "img") { b ->
            if (b != null) Image(b.asImageBitmap(), null, contentScale = contentScale, filterQuality = FilterQuality.Low, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Kleines Technik-Abzeichen („4K“, „HDR10“, „Dolby Digital+ 5.1“ …). */
@Composable
fun TechBadge(text: String) {
    Text(text, color = MediaUi.Soft, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1,
        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
}

/** Kleiner Schriftzug über Titeln („SERIE · 3 STAFFELN“). */
@Composable
fun Kicker(text: String, color: Color = MediaUi.Orange) {
    Text(text.uppercase(I18n.locale), style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
}


/** Weicher Bildschirm-Hintergrund aus einem (klein geladenen, dadurch unscharfen) Bild. */
@Composable
fun SoftBackdrop(images: ImageSource, path: String?, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(MediaUi.Bg)) {
        if (path != null) PlexImage(images, path, 96, 54, Modifier.fillMaxSize(), placeholder = Color.Transparent)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), center = Offset(size.width * 0.7f, size.height * 0.2f), radius = size.width * 0.9f))
        })
    }
}

/** Wie [trapFocus], aber ▶ darf hinaus (Seitenfenster: rechts geht es zurück zum Inhalt). */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Modifier.trapFocusExceptRight(): Modifier = this
    .focusProperties {
        @Suppress("DEPRECATION")
        exit = { if (it == androidx.compose.ui.focus.FocusDirection.Right) androidx.compose.ui.focus.FocusRequester.Default else androidx.compose.ui.focus.FocusRequester.Cancel }
    }
    .focusGroup()
