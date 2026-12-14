package com.focusos.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

enum class DockApp { Phone, Messaging, Camera, Alarm }

/**
 * Real custom dock icons, drawn in Compose Canvas. Not emoji, not flat tiles.
 *
 * Recipe for each icon, in paint order:
 * 1. Soft shadow under the squircle, so the icon sits above the glass dock.
 * 2. Darker rich gradient body, light from the top, deep at the bottom.
 * 3. Diagonal glass sheen across the upper half.
 * 4. Specular highlight near the top edge.
 * 5. Inner glow and a hairline edge, brighter on top.
 * 6. Crisp white glyph on top, with a faint dark offset for depth.
 *
 * The dock container is frosted. The icons are solid and sharp.
 * Glass belongs to the dock. Sharpness belongs to the icons.
 */
@Composable
fun GlossyDockIcon(
    app: DockApp,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 62.dp
) {
    val interaction = remember { MutableInteractionSource() }
    Canvas(
        modifier = modifier
            .size(iconSize)
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(interactionSource = interaction, indication = null) { onClick() }
    ) {
        drawGlossyIcon(app)
    }
}

private data class IconPalette(val top: Color, val mid: Color, val bottom: Color)

private fun palette(app: DockApp): IconPalette = when (app) {
    DockApp.Phone -> IconPalette(Color(0xFF3ED97E), Color(0xFF12A94B), Color(0xFF067A34))
    DockApp.Messaging -> IconPalette(Color(0xFF4FC3FF), Color(0xFF1479E6), Color(0xFF0A4FA8))
    DockApp.Camera -> IconPalette(Color(0xFF8E9BB5), Color(0xFF46536E), Color(0xFF232B3D))
    DockApp.Alarm -> IconPalette(Color(0xFF8B7CFF), Color(0xFF5142D6), Color(0xFF2E2496))
}

private fun DrawScope.drawGlossyIcon(app: DockApp) {
    val s = min(size.width, size.height)
    val left = (size.width - s) / 2f
    val top = (size.height - s) / 2f
    val radius = s * 0.285f
    val colors = palette(app)

    // 1. Soft shadow.
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(left, top + s * 0.045f),
        size = Size(s, s * 0.985f),
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(left - s * 0.012f, top + s * 0.075f),
        size = Size(s * 1.024f, s * 0.97f),
        cornerRadius = CornerRadius(radius * 1.04f, radius * 1.04f)
    )

    // 2. Gradient body.
    val body = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = left, top = top, right = left + s, bottom = top + s,
                cornerRadius = CornerRadius(radius, radius)
            )
        )
    }
    drawPath(
        path = body,
        brush = Brush.linearGradient(
            colors = listOf(colors.top, colors.mid, colors.bottom),
            start = Offset(left, top),
            end = Offset(left + s * 0.25f, top + s)
        )
    )

    // Clip the light layers to the squircle.
    withTransformClip(body) {
        // 3. Diagonal glass sheen.
        val sheen = Path().apply {
            moveTo(left - s * 0.1f, top + s * 0.52f)
            lineTo(left + s * 0.58f, top - s * 0.1f)
            lineTo(left + s * 1.1f, top - s * 0.1f)
            lineTo(left + s * 0.42f, top + s * 0.52f)
            close()
        }
        drawPath(
            path = sheen,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.02f)),
                start = Offset(left, top),
                end = Offset(left, top + s * 0.55f)
            )
        )
        // 4. Specular highlight.
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(left + s * 0.5f, top + s * 0.10f),
                radius = s * 0.52f
            ),
            topLeft = Offset(left - s * 0.02f, top - s * 0.16f),
            size = Size(s * 1.04f, s * 0.52f)
        )
        // Bottom depth, so the icon feels thick like glass.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
                startY = top + s * 0.62f,
                endY = top + s
            ),
            topLeft = Offset(left, top + s * 0.62f),
            size = Size(s, s * 0.38f)
        )
    }

    // 5. Hairline edge, brighter on top, plus inner glow line.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.75f),
                Color.White.copy(alpha = 0.18f),
                Color.Black.copy(alpha = 0.22f)
            ),
            startY = top,
            endY = top + s
        ),
        topLeft = Offset(left + 0.75f, top + 0.75f),
        size = Size(s - 1.5f, s - 1.5f),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = 1.5f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.16f),
        topLeft = Offset(left + s * 0.035f, top + s * 0.035f),
        size = Size(s * 0.93f, s * 0.93f),
        cornerRadius = CornerRadius(radius * 0.9f, radius * 0.9f),
        style = Stroke(width = s * 0.012f)
    )

    // 6. Crisp glyph, drawn in a 100 unit space, shadow first then white.
    drawGlyph(app, left, top + s * 0.014f, s, Color.Black.copy(alpha = 0.22f))
    drawGlyph(app, left, top, s, Color.White)
}

private inline fun DrawScope.withTransformClip(path: Path, block: DrawScope.() -> Unit) {
    val canvas = drawContext.canvas
    canvas.save()
    canvas.clipPath(path)
    block()
    canvas.restore()
}

/** Maps 0..100 coordinates into the icon box. */
private class GlyphSpace(val left: Float, val top: Float, val s: Float) {
    fun x(v: Float) = left + s * v / 100f
    fun y(v: Float) = top + s * v / 100f
    fun u(v: Float) = s * v / 100f
    fun p(x: Float, y: Float) = Offset(x(x), y(y))
}

private fun DrawScope.drawGlyph(app: DockApp, left: Float, top: Float, s: Float, color: Color) {
    val g = GlyphSpace(left, top, s)
    val stroke = Stroke(width = g.u(6.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thin = Stroke(width = g.u(5.2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (app) {
        DockApp.Phone -> {
            // Handset: a bold curved body with two earpiece ends.
            val handset = Path().apply {
                moveTo(g.x(30f), g.y(24f))
                cubicTo(g.x(26f), g.y(24f), g.x(23f), g.y(27f), g.x(23f), g.y(31f))
                cubicTo(g.x(23f), g.y(55f), g.x(45f), g.y(77f), g.x(69f), g.y(77f))
                cubicTo(g.x(73f), g.y(77f), g.x(76f), g.y(74f), g.x(76f), g.y(70f))
                lineTo(g.x(76f), g.y(62f))
                cubicTo(g.x(76f), g.y(58f), g.x(73f), g.y(55f), g.x(69f), g.y(54f))
                lineTo(g.x(59f), g.y(51f))
                cubicTo(g.x(55f), g.y(50f), g.x(51f), g.y(52f), g.x(49f), g.y(55f))
                cubicTo(g.x(41f), g.y(49f), g.x(35f), g.y(43f), g.x(31f), g.y(36f))
                cubicTo(g.x(34f), g.y(34f), g.x(36f), g.y(30f), g.x(35f), g.y(26f))
                close()
            }
            drawPath(handset, color)
        }
        DockApp.Messaging -> {
            val bubble = Path().apply {
                moveTo(g.x(24f), g.y(26f))
                lineTo(g.x(76f), g.y(26f))
                quadraticTo(g.x(82f), g.y(26f), g.x(82f), g.y(32f))
                lineTo(g.x(82f), g.y(58f))
                quadraticTo(g.x(82f), g.y(64f), g.x(76f), g.y(64f))
                lineTo(g.x(44f), g.y(64f))
                lineTo(g.x(28f), g.y(78f))
                lineTo(g.x(28f), g.y(64f))
                lineTo(g.x(24f), g.y(64f))
                quadraticTo(g.x(18f), g.y(64f), g.x(18f), g.y(58f))
                lineTo(g.x(18f), g.y(32f))
                quadraticTo(g.x(18f), g.y(26f), g.x(24f), g.y(26f))
                close()
            }
            drawPath(bubble, color)
            // Message lines cut in the icon color family: use translucent dark dots.
            val dot = if (color == Color.White) Color(0xFF0A4FA8) else color
            listOf(36f, 50f, 64f).forEach { cx ->
                drawCircle(dot.copy(alpha = if (color == Color.White) 0.9f else 0.35f), g.u(4.2f), g.p(cx, 45f))
            }
        }
        DockApp.Camera -> {
            // Body.
            drawRoundRect(
                color = color,
                topLeft = g.p(18f, 34f),
                size = Size(g.u(64f), g.u(42f)),
                cornerRadius = CornerRadius(g.u(9f), g.u(9f))
            )
            // Top bump.
            val bump = Path().apply {
                moveTo(g.x(36f), g.y(34f))
                lineTo(g.x(42f), g.y(25f))
                lineTo(g.x(58f), g.y(25f))
                lineTo(g.x(64f), g.y(34f))
                close()
            }
            drawPath(bump, color)
            // Lens rings.
            val lensDark = if (color == Color.White) Color(0xFF232B3D) else color
            drawCircle(lensDark.copy(alpha = if (color == Color.White) 0.92f else 0.35f), g.u(13.5f), g.p(50f, 55f))
            drawCircle(color, g.u(9f), g.p(50f, 55f), style = thin)
            drawCircle(lensDark.copy(alpha = if (color == Color.White) 0.92f else 0.35f), g.u(4.6f), g.p(50f, 55f))
            drawCircle(Color.White.copy(alpha = 0.9f), g.u(2.2f), g.p(46.5f, 51.5f))
            // Flash dot.
            drawCircle(
                if (color == Color.White) Color(0xFF232B3D).copy(alpha = 0.75f) else color,
                g.u(3f), g.p(73f, 42f)
            )
        }
        DockApp.Alarm -> {
            // Bells.
            drawLine(color, g.p(30f, 28f), g.p(22f, 19f), strokeWidth = g.u(6.4f), cap = StrokeCap.Round)
            drawLine(color, g.p(70f, 28f), g.p(78f, 19f), strokeWidth = g.u(6.4f), cap = StrokeCap.Round)
            drawCircle(color, g.u(5f), g.p(21f, 18f))
            drawCircle(color, g.u(5f), g.p(79f, 18f))
            // Clock face ring.
            drawCircle(color, g.u(25f), g.p(50f, 53f), style = Stroke(width = g.u(6.8f)))
            // Hands.
            drawLine(color, g.p(50f, 53f), g.p(50f, 39f), strokeWidth = g.u(5.6f), cap = StrokeCap.Round)
            drawLine(color, g.p(50f, 53f), g.p(61f, 58f), strokeWidth = g.u(5.6f), cap = StrokeCap.Round)
            drawCircle(color, g.u(3.6f), g.p(50f, 53f))
            // Legs.
            drawLine(color, g.p(34f, 74f), g.p(28f, 83f), strokeWidth = g.u(6f), cap = StrokeCap.Round)
            drawLine(color, g.p(66f, 74f), g.p(72f, 83f), strokeWidth = g.u(6f), cap = StrokeCap.Round)
        }
    }
}
