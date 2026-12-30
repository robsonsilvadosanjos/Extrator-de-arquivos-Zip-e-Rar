package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CubeOperationIconType {
    UNPACK_DOWNLOADS,
    UNPACK_OTHER,
    ARCHIVE_FILES,
    ARCHIVE_FOLDERS
}

/**
 * Filled 3D isometric green logo emblem matching the header brand mark.
 */
@Composable
fun ExtractorBrandEmblem(
    color: Color,
    cutoutColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Left face
        val leftFace = Path().apply {
            moveTo(w * 0.14f, h * 0.34f)
            lineTo(w * 0.48f, h * 0.50f)
            lineTo(w * 0.48f, h * 0.92f)
            lineTo(w * 0.14f, h * 0.74f)
            close()
        }
        drawPath(leftFace, color = color)

        // Right face
        val rightFace = Path().apply {
            moveTo(w * 0.52f, h * 0.50f)
            lineTo(w * 0.86f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.74f)
            lineTo(w * 0.52f, h * 0.92f)
            close()
        }
        drawPath(rightFace, color = color)

        // Top left & right shoulder flaps
        val leftShoulder = Path().apply {
            moveTo(w * 0.16f, h * 0.31f)
            lineTo(w * 0.35f, h * 0.21f)
            lineTo(w * 0.48f, h * 0.44f)
            close()
        }
        drawPath(leftShoulder, color = color)

        val rightShoulder = Path().apply {
            moveTo(w * 0.84f, h * 0.31f)
            lineTo(w * 0.65f, h * 0.21f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(rightShoulder, color = color)

        // Center rising arrow/tag
        val centerTag = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.68f, h * 0.20f)
            lineTo(w * 0.58f, h * 0.20f)
            lineTo(w * 0.58f, h * 0.44f)
            lineTo(w * 0.42f, h * 0.44f)
            lineTo(w * 0.42f, h * 0.20f)
            lineTo(w * 0.32f, h * 0.20f)
            close()
        }
        drawPath(centerTag, color = color)

        // Small white label slot on right face
        val slot = Path().apply {
            moveTo(w * 0.60f, h * 0.58f)
            lineTo(w * 0.79f, h * 0.49f)
            lineTo(w * 0.79f, h * 0.60f)
            lineTo(w * 0.60f, h * 0.69f)
            close()
        }
        drawPath(slot, color = cutoutColor)
    }
}

/**
 * Crisp outlined isometric cube operation icon matching the 4 reference cards.
 */
@Composable
fun IsometricCubeOperationIcon(
    type: CubeOperationIconType,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = (w * 0.036f).coerceAtLeast(1.8.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val thinStroke = Stroke(
            width = (w * 0.030f).coerceAtLeast(1.4.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Cube front-center vertical edge, left face, right face, bottom
        val cubeBody = Path().apply {
            // Left top corner -> front center -> bottom -> left bottom -> left top
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.86f, h * 0.44f)

            // Vertical edges down
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.50f, h * 0.94f)
            lineTo(w * 0.86f, h * 0.78f)
            lineTo(w * 0.86f, h * 0.44f)

            // Center vertical edge
            moveTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.94f)

            // Back-left and back-right top rim behind the tag
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.34f, h * 0.35f)
            moveTo(w * 0.86f, h * 0.44f)
            lineTo(w * 0.66f, h * 0.35f)
        }
        drawPath(cubeBody, color = color, style = stroke)

        // Angled label rectangle on right face
        val rightLabel = Path().apply {
            moveTo(w * 0.58f, h * 0.65f)
            lineTo(w * 0.79f, h * 0.55f)
            lineTo(w * 0.79f, h * 0.65f)
            lineTo(w * 0.58f, h * 0.75f)
            close()
        }
        drawPath(rightLabel, color = color, style = thinStroke)

        // Pentagon / house-shaped top tag rising from center of cube
        val topTag = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.71f, h * 0.24f)
            lineTo(w * 0.66f, h * 0.27f)
            lineTo(w * 0.66f, h * 0.47f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.34f, h * 0.47f)
            lineTo(w * 0.34f, h * 0.27f)
            lineTo(w * 0.29f, h * 0.24f)
            close()
        }
        drawPath(topTag, color = color, style = stroke)

        // Inner symbol inside top tag
        when (type) {
            CubeOperationIconType.UNPACK_DOWNLOADS -> {
                // Downward arrow
                val arrow = Path().apply {
                    moveTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.50f, h * 0.40f)
                    moveTo(w * 0.42f, h * 0.33f)
                    lineTo(w * 0.50f, h * 0.41f)
                    lineTo(w * 0.58f, h * 0.33f)
                }
                drawPath(arrow, color = color, style = thinStroke)
            }
            CubeOperationIconType.UNPACK_OTHER -> {
                // Three horizontal dots
                val r = w * 0.025f
                drawCircle(color = color, radius = r, center = Offset(w * 0.41f, h * 0.33f))
                drawCircle(color = color, radius = r, center = Offset(w * 0.50f, h * 0.33f))
                drawCircle(color = color, radius = r, center = Offset(w * 0.59f, h * 0.33f))
            }
            CubeOperationIconType.ARCHIVE_FILES -> {
                // Document sheet with folded corner
                val doc = Path().apply {
                    moveTo(w * 0.42f, h * 0.21f)
                    lineTo(w * 0.53f, h * 0.21f)
                    lineTo(w * 0.59f, h * 0.27f)
                    lineTo(w * 0.59f, h * 0.43f)
                    lineTo(w * 0.42f, h * 0.43f)
                    close()
                    moveTo(w * 0.53f, h * 0.21f)
                    lineTo(w * 0.53f, h * 0.27f)
                    lineTo(w * 0.59f, h * 0.27f)
                }
                drawPath(doc, color = color, style = thinStroke)
            }
            CubeOperationIconType.ARCHIVE_FOLDERS -> {
                // Folder silhouette
                val folder = Path().apply {
                    moveTo(w * 0.40f, h * 0.23f)
                    lineTo(w * 0.47f, h * 0.23f)
                    lineTo(w * 0.50f, h * 0.26f)
                    lineTo(w * 0.60f, h * 0.26f)
                    lineTo(w * 0.60f, h * 0.42f)
                    lineTo(w * 0.40f, h * 0.42f)
                    close()
                }
                drawPath(folder, color = color, style = thinStroke)
            }
        }
    }
}

/**
 * Subtle geometric tech watermark softly drawn in the upper-right background,
 * matching the faint icon pattern in the reference screenshot.
 */
fun DrawScope.drawSubtleWatermarkPattern(tint: Color) {
    val w = size.width
    val h = size.height
    val wmColor = tint.copy(alpha = 0.042f)
    val wmStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Faint concentric Wi-Fi / signal arcs top-right
    val arcCenter = Offset(w * 0.72f, h * 0.14f)
    listOf(0.10f, 0.16f, 0.22f).forEach { factor ->
        val r = w * factor
        drawArc(
            color = wmColor,
            startAngle = 210f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(arcCenter.x - r, arcCenter.y - r),
            size = Size(r * 2f, r * 2f),
            style = wmStroke
        )
    }

    // Faint tilted rounded tablet outline
    val tablet = Path().apply {
        moveTo(w * 0.42f, h * 0.08f)
        lineTo(w * 0.56f, h * 0.04f)
        lineTo(w * 0.62f, h * 0.17f)
        lineTo(w * 0.48f, h * 0.21f)
        close()
    }
    drawPath(tablet, color = wmColor, style = wmStroke)

    // Faint circle & arc mid-right
    drawCircle(
        color = wmColor,
        radius = w * 0.085f,
        center = Offset(w * 0.88f, h * 0.18f),
        style = wmStroke
    )
    drawCircle(
        color = wmColor,
        radius = w * 0.065f,
        center = Offset(w * 0.78f, h * 0.36f),
        style = wmStroke
    )

    // Soft subtle diagonal polygon in lower-right
    val cornerPoly = Path().apply {
        moveTo(w * 0.74f, h * 0.62f)
        lineTo(w * 1.05f, h * 0.48f)
        lineTo(w * 1.05f, h * 0.96f)
        lineTo(w * 0.74f, h * 0.84f)
        close()
    }
    drawPath(cornerPoly, color = tint.copy(alpha = 0.022f))
}
