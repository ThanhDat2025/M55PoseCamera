package com.m55posecamera.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.m55posecamera.ai.PoseSilhouetteType
import com.m55posecamera.sensor.MotionState
import com.m55posecamera.ui.theme.AccentEmerald
import com.m55posecamera.ui.theme.AccentGold

/**
 * Full viewfinder overlay rendering:
 * 1. Optional Rule-of-Thirds 3x3 composition grid.
 * 2. Optional Hardware Horizon Leveler driven by Galaxy M55 5G gravity sensor.
 * 3. Active artistic vector Pose Guide silhouette (with mirror & opacity control).
 */
@Composable
fun ViewfinderGuideOverlay(
    silhouetteType: PoseSilhouetteType?,
    showPoseOverlay: Boolean,
    mirrored: Boolean,
    opacity: Float,
    showGrid: Boolean,
    showLeveler: Boolean,
    motionState: MotionState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (showGrid) {
            drawRuleOfThirdsGrid()
        }
        if (showLeveler) {
            drawHorizonLeveler(motionState)
        }
        if (showPoseOverlay && silhouetteType != null) {
            drawPoseSilhouette(
                type = silhouetteType,
                mirrored = mirrored,
                color = AccentGold.copy(alpha = opacity.coerceIn(0.15f, 1f)),
                secondaryColor = Color.White.copy(alpha = (opacity * 0.72f).coerceIn(0.1f, 0.85f)),
                strokeWidth = size.minDimension * 0.0085f
            )
        }
    }
}

/**
 * Reusable miniature preview of any PoseSilhouetteType used inside carousel cards and pose library.
 */
@Composable
fun PoseThumbnailCanvas(
    silhouetteType: PoseSilhouetteType,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawPoseSilhouette(
            type = silhouetteType,
            mirrored = false,
            color = if (isSelected) AccentGold else Color.White.copy(alpha = 0.86f),
            secondaryColor = if (isSelected) AccentGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.35f),
            strokeWidth = (size.minDimension * 0.045f).coerceIn(2f, 5f)
        )
    }
}

private fun DrawScope.drawRuleOfThirdsGrid() {
    val gridColor = Color.White.copy(alpha = 0.24f)
    val stroke = 1.5f
    val thirdW = size.width / 3f
    val thirdH = size.height / 3f

    for (i in 1..2) {
        drawLine(gridColor, Offset(thirdW * i, 0f), Offset(thirdW * i, size.height), stroke)
        drawLine(gridColor, Offset(0f, thirdH * i), Offset(size.width, thirdH * i), stroke)
    }
}

private fun DrawScope.drawHorizonLeveler(motion: MotionState) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val barHalfWidth = size.width * 0.16f
    val gap = size.width * 0.04f
    val color = if (motion.isLevel) AccentEmerald else Color.White.copy(alpha = 0.78f)

    // Fixed reference ticks
    drawLine(
        color = Color.White.copy(alpha = 0.38f),
        start = Offset(center.x - barHalfWidth - 18f, center.y),
        end = Offset(center.x - barHalfWidth - 6f, center.y),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.38f),
        start = Offset(center.x + barHalfWidth + 6f, center.y),
        end = Offset(center.x + barHalfWidth + 18f, center.y),
        strokeWidth = 3f,
        cap = StrokeCap.Round
    )

    // Rotating live horizon bar
    rotate(degrees = -motion.rollDegrees, pivot = center) {
        drawLine(
            color = color,
            start = Offset(center.x - barHalfWidth, center.y),
            end = Offset(center.x - gap, center.y),
            strokeWidth = if (motion.isLevel) 5f else 3.5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(center.x + gap, center.y),
            end = Offset(center.x + barHalfWidth, center.y),
            strokeWidth = if (motion.isLevel) 5f else 3.5f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = if (motion.isLevel) 5f else 3.5f,
            center = center
        )
    }
}

private fun DrawScope.drawPoseSilhouette(
    type: PoseSilhouetteType,
    mirrored: Boolean,
    color: Color,
    secondaryColor: Color,
    strokeWidth: Float
) {
    fun pt(nx: Float, ny: Float): Offset {
        val fx = if (mirrored) 1f - nx else nx
        return Offset(fx * size.width, ny * size.height)
    }

    val solidStroke = Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val dashedStroke = Stroke(
        width = strokeWidth * 0.75f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(strokeWidth * 3f, strokeWidth * 2.2f))
    )

    fun head(nx: Float, ny: Float, radiusFraction: Float) {
        drawCircle(
            color = color,
            radius = size.minDimension * radiusFraction,
            center = pt(nx, ny),
            style = solidStroke
        )
    }

    fun segment(x1: Float, y1: Float, x2: Float, y2: Float, dashed: Boolean = false) {
        drawLine(
            color = if (dashed) secondaryColor else color,
            start = pt(x1, y1),
            end = pt(x2, y2),
            strokeWidth = if (dashed) strokeWidth * 0.7f else strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
        )
    }

    fun curve(points: List<Pair<Float, Float>>, dashed: Boolean = false) {
        if (points.size < 2) return
        val path = Path().apply {
            val first = pt(points[0].first, points[0].second)
            moveTo(first.x, first.y)
            for (i in 1 until points.size) {
                val p = pt(points[i].first, points[i].second)
                lineTo(p.x, p.y)
            }
        }
        drawPath(
            path = path,
            color = if (dashed) secondaryColor else color,
            style = if (dashed) dashedStroke else solidStroke
        )
    }

    when (type) {
        PoseSilhouetteType.SOLO_FULL_BODY_WALK -> {
            // Foot line at bottom 92% for tall framing
            segment(0.18f, 0.92f, 0.82f, 0.92f, dashed = true)
            head(0.50f, 0.24f, 0.055f)
            // Torso & shoulders slightly angled
            curve(listOf(0.41f to 0.34f, 0.50f to 0.32f, 0.59f to 0.35f))
            curve(listOf(0.43f to 0.34f, 0.45f to 0.55f, 0.57f to 0.55f, 0.57f to 0.35f))
            // Swinging walking arms
            curve(listOf(0.41f to 0.34f, 0.34f to 0.46f, 0.38f to 0.57f))
            curve(listOf(0.59f to 0.35f, 0.66f to 0.47f, 0.63f to 0.58f))
            // Striding legs
            curve(listOf(0.47f to 0.55f, 0.41f to 0.74f, 0.36f to 0.91f))
            curve(listOf(0.55f to 0.55f, 0.60f to 0.74f, 0.65f to 0.91f))
        }

        PoseSilhouetteType.SOLO_OVER_SHOULDER -> {
            // Eye-line marker at top third
            segment(0.15f, 0.33f, 0.85f, 0.33f, dashed = true)
            head(0.53f, 0.32f, 0.085f)
            // Sloped foreground shoulder & back contour
            curve(listOf(0.28f to 0.56f, 0.46f to 0.47f, 0.64f to 0.43f, 0.76f to 0.55f))
            curve(listOf(0.32f to 0.56f, 0.35f to 0.86f))
            curve(listOf(0.74f to 0.55f, 0.68f to 0.86f))
            // Gentle gaze arrow hint
            segment(0.42f, 0.31f, 0.34f, 0.31f, dashed = true)
        }

        PoseSilhouetteType.SOLO_LEAN_WALL -> {
            // Vertical wall line
            segment(0.34f, 0.14f, 0.34f, 0.92f, dashed = true)
            head(0.45f, 0.25f, 0.055f)
            curve(listOf(0.37f to 0.35f, 0.47f to 0.33f, 0.56f to 0.36f))
            curve(listOf(0.39f to 0.35f, 0.42f to 0.56f, 0.54f to 0.56f, 0.55f to 0.36f))
            // Arms relaxed / hand in pocket
            curve(listOf(0.56f to 0.36f, 0.61f to 0.48f, 0.54f to 0.57f))
            // Straight leg + crossed front leg
            curve(listOf(0.44f to 0.56f, 0.45f to 0.75f, 0.45f to 0.91f))
            curve(listOf(0.52f to 0.56f, 0.58f to 0.72f, 0.41f to 0.90f))
        }

        PoseSilhouetteType.SOLO_HALF_BODY_CHIN -> {
            segment(0.15f, 0.34f, 0.85f, 0.34f, dashed = true)
            head(0.52f, 0.33f, 0.095f)
            // Shoulders angled 3/4
            curve(listOf(0.24f to 0.60f, 0.44f to 0.49f, 0.62f to 0.49f, 0.78f to 0.62f))
            curve(listOf(0.26f to 0.60f, 0.29f to 0.88f))
            curve(listOf(0.76f to 0.62f, 0.72f to 0.88f))
            // Hand softly touching chin
            curve(listOf(0.68f to 0.82f, 0.62f to 0.60f, 0.55f to 0.43f))
        }

        PoseSilhouetteType.SOLO_LOW_ANGLE_HERO -> {
            // Dramatic upward perspective lines
            segment(0.10f, 0.92f, 0.48f, 0.14f, dashed = true)
            segment(0.90f, 0.92f, 0.52f, 0.14f, dashed = true)
            head(0.50f, 0.20f, 0.048f)
            curve(listOf(0.42f to 0.29f, 0.58f to 0.29f))
            curve(listOf(0.43f to 0.29f, 0.45f to 0.47f, 0.55f to 0.47f, 0.57f to 0.29f))
            // Long legs toward bottom foreground
            curve(listOf(0.46f to 0.47f, 0.41f to 0.70f, 0.37f to 0.93f))
            curve(listOf(0.54f to 0.47f, 0.59f to 0.72f, 0.64f to 0.93f))
        }

        PoseSilhouetteType.CAFE_SITTING_CUP -> {
            // Table surface line
            segment(0.12f, 0.74f, 0.88f, 0.74f, dashed = true)
            head(0.45f, 0.30f, 0.075f)
            curve(listOf(0.32f to 0.46f, 0.46f to 0.42f, 0.59f to 0.46f))
            curve(listOf(0.33f to 0.46f, 0.35f to 0.73f))
            curve(listOf(0.58f to 0.46f, 0.56f to 0.73f))
            // Arms holding coffee cup
            curve(listOf(0.59f to 0.46f, 0.66f to 0.61f, 0.57f to 0.63f))
            curve(listOf(0.32f to 0.46f, 0.39f to 0.64f, 0.50f to 0.63f))
            // Cup rectangle outline
            drawRect(
                color = secondaryColor,
                topLeft = pt(0.50f, 0.59f),
                size = Size(size.width * 0.08f, size.height * 0.08f),
                style = solidStroke
            )
        }

        PoseSilhouetteType.CAFE_WINDOW_PROFILE -> {
            // Window frame on right side
            drawRect(
                color = secondaryColor,
                topLeft = pt(0.68f, 0.14f),
                size = Size(size.width * 0.24f, size.height * 0.58f),
                style = dashedStroke
            )
            segment(0.10f, 0.76f, 0.90f, 0.76f, dashed = true)
            head(0.42f, 0.32f, 0.08f)
            curve(listOf(0.28f to 0.52f, 0.44f to 0.45f, 0.56f to 0.52f))
            // Elbow resting on table, hand supporting chin
            curve(listOf(0.56f to 0.52f, 0.58f to 0.74f, 0.48f to 0.44f))
            curve(listOf(0.28f to 0.52f, 0.29f to 0.76f))
        }

        PoseSilhouetteType.SELFIE_45_GLOW -> {
            // Eye-level top-third line
            segment(0.14f, 0.34f, 0.86f, 0.34f, dashed = true)
            // Tilted oval head guide
            head(0.54f, 0.36f, 0.135f)
            // Angled shoulders
            curve(listOf(0.18f to 0.72f, 0.38f to 0.58f, 0.66f to 0.54f, 0.88f to 0.68f))
            curve(listOf(0.22f to 0.72f, 0.24f to 0.92f))
            curve(listOf(0.84f to 0.68f, 0.80f to 0.92f))
        }

        PoseSilhouetteType.SELFIE_HAND_CHEEK -> {
            head(0.50f, 0.37f, 0.135f)
            curve(listOf(0.20f to 0.72f, 0.40f to 0.58f, 0.60f to 0.58f, 0.80f to 0.72f))
            // Hand gently framing cheek
            curve(listOf(0.72f to 0.86f, 0.68f to 0.60f, 0.61f to 0.44f))
            curve(listOf(0.61f to 0.44f, 0.58f to 0.38f))
        }

        PoseSilhouetteType.SELFIE_HALF_FACE_ART -> {
            // Vertical rule-of-thirds line
            segment(0.34f, 0.12f, 0.34f, 0.88f, dashed = true)
            segment(0.12f, 0.34f, 0.88f, 0.34f, dashed = true)
            // Head positioned off-center to the right third
            head(0.66f, 0.37f, 0.14f)
            curve(listOf(0.38f to 0.76f, 0.54f to 0.60f, 0.78f to 0.58f, 0.94f to 0.72f))
        }

        PoseSilhouetteType.COUPLE_HAND_WALK -> {
            segment(0.12f, 0.90f, 0.88f, 0.90f, dashed = true)
            // Left person (slightly taller)
            head(0.36f, 0.26f, 0.052f)
            curve(listOf(0.28f to 0.36f, 0.44f to 0.36f))
            curve(listOf(0.30f to 0.36f, 0.32f to 0.57f, 0.42f to 0.57f, 0.43f to 0.36f))
            curve(listOf(0.33f to 0.57f, 0.29f to 0.89f))
            curve(listOf(0.40f to 0.57f, 0.43f to 0.89f))

            // Right person
            head(0.64f, 0.30f, 0.050f)
            curve(listOf(0.56f to 0.39f, 0.72f to 0.39f))
            curve(listOf(0.58f to 0.39f, 0.59f to 0.59f, 0.69f to 0.59f, 0.70f to 0.39f))
            curve(listOf(0.60f to 0.59f, 0.57f to 0.89f))
            curve(listOf(0.67f to 0.59f, 0.72f to 0.89f))

            // Joined hands in center
            curve(listOf(0.44f to 0.36f, 0.50f to 0.52f, 0.56f to 0.39f))
        }

        PoseSilhouetteType.COUPLE_SHOULDER_LEAN -> {
            // Left person upright
            head(0.41f, 0.30f, 0.082f)
            curve(listOf(0.18f to 0.58f, 0.34f to 0.46f, 0.52f to 0.46f))
            curve(listOf(0.20f to 0.58f, 0.22f to 0.88f))

            // Right person leaning head gently onto left person's shoulder
            head(0.58f, 0.37f, 0.078f)
            curve(listOf(0.48f to 0.50f, 0.66f to 0.49f, 0.82f to 0.62f))
            curve(listOf(0.80f to 0.62f, 0.76f to 0.88f))
            // Warm triangle framing hint
            curve(listOf(0.41f to 0.20f, 0.16f to 0.84f, 0.84f to 0.84f, 0.41f to 0.20f), dashed = true)
        }

        PoseSilhouetteType.COUPLE_FACE_TO_FACE -> {
            segment(0.33f, 0.16f, 0.33f, 0.88f, dashed = true)
            segment(0.67f, 0.16f, 0.67f, 0.88f, dashed = true)
            // Left person facing right
            head(0.35f, 0.30f, 0.068f)
            curve(listOf(0.26f to 0.44f, 0.41f to 0.44f, 0.43f to 0.86f))
            curve(listOf(0.26f to 0.44f, 0.25f to 0.86f))
            // Right person facing left
            head(0.65f, 0.33f, 0.065f)
            curve(listOf(0.59f to 0.46f, 0.74f to 0.46f, 0.75f to 0.86f))
            curve(listOf(0.59f to 0.46f, 0.57f to 0.86f))
            // Hands meeting in middle
            curve(listOf(0.41f to 0.52f, 0.50f to 0.58f, 0.59f to 0.52f))
        }

        PoseSilhouetteType.GROUP_TRIANGLE_3 -> {
            // Pyramid composition guide
            curve(listOf(0.50f to 0.20f, 0.14f to 0.84f, 0.86f to 0.84f, 0.50f to 0.20f), dashed = true)
            // Center tall person
            head(0.50f, 0.30f, 0.060f)
            curve(listOf(0.39f to 0.42f, 0.61f to 0.42f))
            // Left person
            head(0.29f, 0.40f, 0.056f)
            curve(listOf(0.18f to 0.53f, 0.40f to 0.51f, 0.38f to 0.82f))
            curve(listOf(0.18f to 0.53f, 0.20f to 0.82f))
            // Right person
            head(0.71f, 0.40f, 0.056f)
            curve(listOf(0.60f to 0.51f, 0.82f to 0.53f, 0.80f to 0.82f))
            curve(listOf(0.60f to 0.51f, 0.62f to 0.82f))
        }

        PoseSilhouetteType.GROUP_CASUAL_ROW -> {
            segment(0.10f, 0.86f, 0.90f, 0.86f, dashed = true)
            val centers = listOf(0.24f to 0.36f, 0.42f to 0.33f, 0.60f to 0.35f, 0.77f to 0.37f)
            centers.forEach { (cx, cy) ->
                head(cx, cy, 0.048f)
                curve(listOf((cx - 0.07f) to (cy + 0.10f), (cx + 0.07f) to (cy + 0.10f)))
                segment(cx - 0.05f, cy + 0.10f, cx - 0.04f, 0.84f)
                segment(cx + 0.05f, cy + 0.10f, cx + 0.04f, 0.84f)
            }
        }

        PoseSilhouetteType.STREET_LEADING_LINES -> {
            // Converging vanishing point lines
            val vpX = 0.50f
            val vpY = 0.42f
            drawCircle(color = color, radius = size.minDimension * 0.025f, center = pt(vpX, vpY), style = solidStroke)
            segment(0.05f, 0.92f, vpX, vpY)
            segment(0.95f, 0.92f, vpX, vpY)
            segment(0.05f, 0.15f, vpX, vpY, dashed = true)
            segment(0.95f, 0.15f, vpX, vpY, dashed = true)
            // Optional small subject marker near vanishing point
            head(0.50f, 0.56f, 0.032f)
            segment(0.50f, 0.60f, 0.50f, 0.74f)
        }

        PoseSilhouetteType.NATURE_HORIZON_THIRD -> {
            // Horizon line at bottom 1/3
            segment(0.06f, 0.66f, 0.94f, 0.66f)
            // Mountain / wave silhouette hint
            curve(listOf(0.06f to 0.66f, 0.28f to 0.54f, 0.48f to 0.62f, 0.72f to 0.48f, 0.94f to 0.66f), dashed = true)
            // Sun/focal point at top-right 1/3 intersection
            drawCircle(color = color, radius = size.minDimension * 0.045f, center = pt(0.67f, 0.30f), style = solidStroke)
        }

        PoseSilhouetteType.FOOD_FLATLAY_TOP -> {
            // Main plate circle
            drawCircle(color = color, radius = size.minDimension * 0.20f, center = pt(0.46f, 0.52f), style = solidStroke)
            // Drink cup top-right
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.085f, center = pt(0.75f, 0.30f), style = solidStroke)
            // Side dish bottom-right
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.075f, center = pt(0.75f, 0.72f), style = dashedStroke)
            // Triangle balance guide
            curve(listOf(0.46f to 0.52f, 0.75f to 0.30f, 0.75f to 0.72f, 0.46f to 0.52f), dashed = true)
        }

        PoseSilhouetteType.NIGHT_BOKEH_PORTRAIT -> {
            // Background bokeh orbs
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.04f, center = pt(0.22f, 0.24f), style = dashedStroke)
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.055f, center = pt(0.78f, 0.22f), style = dashedStroke)
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.032f, center = pt(0.82f, 0.38f), style = dashedStroke)
            drawCircle(color = secondaryColor, radius = size.minDimension * 0.038f, center = pt(0.18f, 0.42f), style = dashedStroke)
            // Centered glowing portrait figure
            head(0.50f, 0.36f, 0.095f)
            curve(listOf(0.25f to 0.66f, 0.42f to 0.53f, 0.58f to 0.53f, 0.75f to 0.66f))
            curve(listOf(0.27f to 0.66f, 0.29f to 0.88f))
            curve(listOf(0.73f to 0.66f, 0.71f to 0.88f))
        }
    }
}
