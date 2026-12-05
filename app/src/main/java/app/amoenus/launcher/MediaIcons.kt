// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** Eigene Menü-Symbole der Mediatheken: weißer runder Umriss, ein oranger Akzent (Raster 48 × 48). */
enum class MediaGlyph { Home, Search, Watchlist, History, Movies, Shows }

private sealed interface GlyphOp
private class StrokeOp(val d: String, val accent: Boolean, val width: Float) : GlyphOp
private class FillOp(val d: String) : GlyphOp

private fun ops(g: MediaGlyph): List<GlyphOp> = when (g) {
    MediaGlyph.Home -> listOf(
        StrokeOp("M9 21 C9 19 10 18 11.5 16.8 L22 8.8 A3.2 3.2 0 0 1 26 8.8 L36.5 16.8 C38 18 39 19 39 21 V36 A5 5 0 0 1 34 41 H14 A5 5 0 0 1 9 36 Z", false, 3f),
        FillOp("M21 22.5 L31 28.5 L21 34.5 Z"),
    )
    MediaGlyph.Search -> listOf(
        StrokeOp("M33 21 A12 12 0 1 1 9 21 A12 12 0 1 1 33 21 Z", false, 3f),
        StrokeOp("M30 30 L39 39", true, 4f),
        StrokeOp("M15.5 19 A6.5 6.5 0 0 1 20.5 14", true, 2.4f),
    )
    MediaGlyph.Watchlist -> listOf(
        StrokeOp("M14 8 H34 A4 4 0 0 1 38 12 V40 A1.5 1.5 0 0 1 35.6 41.2 L24 33 L12.4 41.2 A1.5 1.5 0 0 1 10 40 V12 A4 4 0 0 1 14 8 Z", false, 3f),
        StrokeOp("M24 15 V25 M19 20 H29", true, 3f),
    )
    MediaGlyph.History -> listOf(
        StrokeOp("M10.5 18 A15 15 0 1 1 9 26", false, 3f),
        StrokeOp("M6 13 L10.5 18 L16 15", false, 3f),
        StrokeOp("M24 16 V25 L30 29", true, 3f),
    )
    MediaGlyph.Movies -> listOf(
        StrokeOp("M12 14 H36 A5 5 0 0 1 41 19 V35 A5 5 0 0 1 36 40 H12 A5 5 0 0 1 7 35 V19 A5 5 0 0 1 12 14 Z", false, 3f),
        StrokeOp("M8.5 15 L37 8.5", false, 3f),
        StrokeOp("M17 12.6 L20 18 M27 10.3 L30 15.8", true, 2.6f),
        FillOp("M21 22 L29.5 27 L21 32 Z"),
    )
    MediaGlyph.Shows -> listOf(
        StrokeOp("M11 12 H37 A5 5 0 0 1 42 17 V31 A5 5 0 0 1 37 36 H11 A5 5 0 0 1 6 31 V17 A5 5 0 0 1 11 12 Z", false, 3f),
        StrokeOp("M18 42 H30", false, 3f),
        StrokeOp("M18 5.5 L24 11 L30 5.5", false, 2.6f),
        StrokeOp("M14 20.5 H27 M14 27.5 H22", true, 3f),
        FillOp("M35.4 27.5 A2.4 2.4 0 1 1 30.6 27.5 A2.4 2.4 0 1 1 35.4 27.5 Z"),
    )
}

/** Zeichnet ein Menü-Symbol: [base] für den Umriss (weiß bzw. dunkel im Fokus), Orange für den Akzent. */
@Composable
fun MediaIcon(glyph: MediaGlyph, base: Color, modifier: Modifier, accent: Color = MediaUi.Orange) {
    val paths = remember(glyph) {
        ops(glyph).map { op ->
            val d = when (op) { is StrokeOp -> op.d; is FillOp -> op.d }
            op to PathParser().parsePathString(d).toPath()
        }
    }
    Canvas(modifier) {
        val s = size.minDimension / 48f
        val dx = (size.width - 48f * s) / 2; val dy = (size.height - 48f * s) / 2
        withTransform({ translate(dx, dy); scale(s, s, Offset.Zero) }) {
            for ((op, p) in paths) when (op) {
                is StrokeOp -> drawPath(p, if (op.accent) accent else base,
                    style = Stroke(width = op.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                is FillOp -> {
                    drawPath(p, accent, style = Fill)
                    drawPath(p, accent, style = Stroke(width = 2f, join = StrokeJoin.Round))
                }
            }
        }
    }
}
