package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CubeOperationIconType {
    UNPACK_DOWNLOADS,
    UNPACK_OTHER,
    ARCHIVE_FILES,
    ARCHIVE_FOLDERS,
    ARCHIVE_MEDIA,
    SUPPORTED_FORMATS,
    COMPRESSION_STUDIO,
    SETTINGS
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
    val canvasModifier = if (type == CubeOperationIconType.ARCHIVE_MEDIA) {
        modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    } else {
        modifier.size(size)
    }

    Canvas(modifier = canvasModifier) {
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

        when (type) {
            CubeOperationIconType.ARCHIVE_MEDIA -> {
                drawCustomMediaOperationIcon(color = color, stroke = stroke, thinStroke = thinStroke)
                return@Canvas
            }
            CubeOperationIconType.SUPPORTED_FORMATS -> {
                drawCustomFormatsOperationIcon(color = color, stroke = stroke, thinStroke = thinStroke)
                return@Canvas
            }
            CubeOperationIconType.COMPRESSION_STUDIO -> {
                drawCustomCompressionStudioIcon(color = color, stroke = stroke, thinStroke = thinStroke)
                return@Canvas
            }
            CubeOperationIconType.SETTINGS -> {
                drawCustomSettingsOperationIcon(color = color, stroke = stroke, thinStroke = thinStroke)
                return@Canvas
            }
            else -> Unit
        }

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
            CubeOperationIconType.ARCHIVE_MEDIA,
            CubeOperationIconType.SUPPORTED_FORMATS,
            CubeOperationIconType.COMPRESSION_STUDIO,
            CubeOperationIconType.SETTINGS -> Unit
        }
    }
}

/**
 * Custom overlapping Photo + Video line-art icon for the "Fotos e Vídeos" card.
 * Uses offscreen compositing + BlendMode.Clear for a crisp transparent gap between tiles.
 */
private fun DrawScope.drawCustomMediaOperationIcon(
    color: Color,
    stroke: Stroke,
    thinStroke: Stroke
) {
    val w = size.width
    val h = size.height

    // 1. Back-left Photo Frame (slightly tilted counter-clockwise)
    rotate(degrees = -9f, pivot = Offset(w * 0.37f, h * 0.39f)) {
        val photoTopLeft = Offset(w * 0.09f, h * 0.14f)
        val photoSize = Size(w * 0.56f, h * 0.49f)
        val photoRadius = CornerRadius(w * 0.075f, w * 0.075f)

        drawRoundRect(
            color = color.copy(alpha = 0.06f),
            topLeft = photoTopLeft,
            size = photoSize,
            cornerRadius = photoRadius
        )
        drawRoundRect(
            color = color,
            topLeft = photoTopLeft,
            size = photoSize,
            cornerRadius = photoRadius,
            style = stroke
        )
        // Sun circle
        drawCircle(
            color = color,
            radius = w * 0.052f,
            center = Offset(w * 0.24f, h * 0.285f),
            style = thinStroke
        )
        // Mountain peaks
        val mountains = Path().apply {
            moveTo(w * 0.145f, h * 0.54f)
            lineTo(w * 0.305f, h * 0.365f)
            lineTo(w * 0.415f, h * 0.475f)
            lineTo(w * 0.485f, h * 0.395f)
            lineTo(w * 0.595f, h * 0.54f)
        }
        drawPath(mountains, color = color, style = thinStroke)
    }

    // 2. Front-right Video Card (slightly tilted clockwise) with clean transparent cutout
    val videoTopLeft = Offset(w * 0.34f, h * 0.40f)
    val videoSize = Size(w * 0.57f, h * 0.46f)
    val videoRadius = CornerRadius(w * 0.08f, w * 0.08f)

    rotate(degrees = 5f, pivot = Offset(w * 0.625f, h * 0.63f)) {
        val pad = w * 0.045f
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(videoTopLeft.x - pad, videoTopLeft.y - pad),
            size = Size(videoSize.width + pad * 2f, videoSize.height + pad * 2f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
            blendMode = BlendMode.Clear
        )
        drawRoundRect(
            color = color.copy(alpha = 0.11f),
            topLeft = videoTopLeft,
            size = videoSize,
            cornerRadius = videoRadius
        )
        drawRoundRect(
            color = color,
            topLeft = videoTopLeft,
            size = videoSize,
            cornerRadius = videoRadius,
            style = stroke
        )
        // Clapper / film strip top bar with diagonal notches
        val stripY = h * 0.515f
        drawLine(
            color = color,
            start = Offset(videoTopLeft.x + w * 0.02f, stripY),
            end = Offset(videoTopLeft.x + videoSize.width - w * 0.02f, stripY),
            strokeWidth = thinStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.50f, stripY),
            end = Offset(w * 0.545f, videoTopLeft.y + w * 0.015f),
            strokeWidth = thinStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.675f, stripY),
            end = Offset(w * 0.72f, videoTopLeft.y + w * 0.015f),
            strokeWidth = thinStroke.width,
            cap = StrokeCap.Round
        )
        // Centered Play triangle
        val play = Path().apply {
            moveTo(w * 0.56f, h * 0.59f)
            lineTo(w * 0.73f, h * 0.685f)
            lineTo(w * 0.56f, h * 0.78f)
            close()
        }
        drawPath(play, color = color.copy(alpha = 0.20f))
        drawPath(play, color = color, style = thinStroke)
    }
}

/**
 * Custom 4-tile format suite icon for the "formatos suportados" card:
 * ZIP zipper tile, folded document tile, stacked archive layers tile, and tilted "+" badge tile.
 */
private fun DrawScope.drawCustomFormatsOperationIcon(
    color: Color,
    stroke: Stroke,
    thinStroke: Stroke
) {
    val w = size.width
    val h = size.height
    val tileSize = Size(w * 0.35f, h * 0.35f)
    val tileRadius = CornerRadius(w * 0.08f, w * 0.08f)

    // 1. Top-Left: ZIP zipper tile
    val tl = Offset(w * 0.11f, h * 0.11f)
    drawRoundRect(color = color.copy(alpha = 0.08f), topLeft = tl, size = tileSize, cornerRadius = tileRadius)
    drawRoundRect(color = color, topLeft = tl, size = tileSize, cornerRadius = tileRadius, style = stroke)
    val zipX = tl.x + tileSize.width * 0.5f
    // Alternating zipper teeth
    val teethTop = tl.y + tileSize.height * 0.18f
    val teethStep = tileSize.height * 0.135f
    for (i in 0..3) {
        val y = teethTop + i * teethStep
        val dx = if (i % 2 == 0) -w * 0.042f else w * 0.042f
        drawLine(
            color = color,
            start = Offset(zipX, y),
            end = Offset(zipX + dx, y),
            strokeWidth = thinStroke.width,
            cap = StrokeCap.Round
        )
    }
    // Zipper spine & pull tab
    drawLine(
        color = color,
        start = Offset(zipX, teethTop - h * 0.02f),
        end = Offset(zipX, tl.y + tileSize.height * 0.66f),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(zipX - w * 0.042f, tl.y + tileSize.height * 0.66f),
        size = Size(w * 0.084f, h * 0.072f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        style = thinStroke
    )

    // 2. Top-Right: Folded document tile (TAR / ISO / DOC)
    val tr = Offset(w * 0.54f, h * 0.11f)
    drawRoundRect(color = color.copy(alpha = 0.05f), topLeft = tr, size = tileSize, cornerRadius = tileRadius)
    drawRoundRect(color = color, topLeft = tr, size = tileSize, cornerRadius = tileRadius, style = stroke)
    val doc = Path().apply {
        moveTo(tr.x + w * 0.095f, tr.y + h * 0.07f)
        lineTo(tr.x + w * 0.195f, tr.y + h * 0.07f)
        lineTo(tr.x + w * 0.255f, tr.y + h * 0.13f)
        lineTo(tr.x + w * 0.255f, tr.y + h * 0.28f)
        lineTo(tr.x + w * 0.095f, tr.y + h * 0.28f)
        close()
        moveTo(tr.x + w * 0.195f, tr.y + h * 0.07f)
        lineTo(tr.x + w * 0.195f, tr.y + h * 0.13f)
        lineTo(tr.x + w * 0.255f, tr.y + h * 0.13f)
    }
    drawPath(doc, color = color, style = thinStroke)
    drawLine(
        color = color,
        start = Offset(tr.x + w * 0.135f, tr.y + h * 0.19f),
        end = Offset(tr.x + w * 0.215f, tr.y + h * 0.19f),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(tr.x + w * 0.135f, tr.y + h * 0.235f),
        end = Offset(tr.x + w * 0.20f, tr.y + h * 0.235f),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )

    // 3. Bottom-Left: Multi-layer compressed bars (RAR / 7Z / GZ)
    val bl = Offset(w * 0.11f, h * 0.54f)
    drawRoundRect(color = color.copy(alpha = 0.05f), topLeft = bl, size = tileSize, cornerRadius = tileRadius)
    drawRoundRect(color = color, topLeft = bl, size = tileSize, cornerRadius = tileRadius, style = stroke)
    val barTop = bl.y + h * 0.095f
    val barStep = h * 0.078f
    listOf(0.18f, 0.14f, 0.18f).forEachIndexed { idx, widthFrac ->
        val y = barTop + idx * barStep
        val xStart = bl.x + (tileSize.width - w * widthFrac) / 2f
        drawLine(
            color = color,
            start = Offset(xStart, y),
            end = Offset(xStart + w * widthFrac, y),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }

    // 4. Bottom-Right: Tilted rounded-diamond badge with "+" (many supported formats)
    val brCenter = Offset(w * 0.715f, h * 0.715f)
    val diamondSide = w * 0.285f
    val diamondTopLeft = Offset(brCenter.x - diamondSide / 2f, brCenter.y - diamondSide / 2f)
    val diamondRadius = CornerRadius(w * 0.068f, w * 0.068f)

    rotate(degrees = 45f, pivot = brCenter) {
        drawRoundRect(
            color = color.copy(alpha = 0.15f),
            topLeft = diamondTopLeft,
            size = Size(diamondSide, diamondSide),
            cornerRadius = diamondRadius
        )
        drawRoundRect(
            color = color,
            topLeft = diamondTopLeft,
            size = Size(diamondSide, diamondSide),
            cornerRadius = diamondRadius,
            style = stroke
        )
    }
    // Upright crisp "+" centered inside the diamond
    val plusHalf = w * 0.072f
    drawLine(
        color = color,
        start = Offset(brCenter.x - plusHalf, brCenter.y),
        end = Offset(brCenter.x + plusHalf, brCenter.y),
        strokeWidth = stroke.width,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(brCenter.x, brCenter.y - plusHalf),
        end = Offset(brCenter.x, brCenter.y + plusHalf),
        strokeWidth = stroke.width,
        cap = StrokeCap.Round
    )
}

/**
 * Custom precision 8-tooth gear line-art icon for the "Configurações" card.
 */
private fun DrawScope.drawCustomSettingsOperationIcon(
    color: Color,
    stroke: Stroke,
    thinStroke: Stroke
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f
    val outerR = w * 0.37f
    val innerR = w * 0.275f
    val teeth = 8
    val step = (2.0 * Math.PI) / teeth

    val gearPath = Path()
    for (i in 0 until teeth) {
        val base = i * step - Math.PI / 2.0
        val a0 = base - step * 0.28
        val a1 = base - step * 0.16
        val a2 = base + step * 0.16
        val a3 = base + step * 0.28

        val p0x = cx + (innerR * kotlin.math.cos(a0)).toFloat()
        val p0y = cy + (innerR * kotlin.math.sin(a0)).toFloat()
        val p1x = cx + (outerR * kotlin.math.cos(a1)).toFloat()
        val p1y = cy + (outerR * kotlin.math.sin(a1)).toFloat()
        val p2x = cx + (outerR * kotlin.math.cos(a2)).toFloat()
        val p2y = cy + (outerR * kotlin.math.sin(a2)).toFloat()
        val p3x = cx + (innerR * kotlin.math.cos(a3)).toFloat()
        val p3y = cy + (innerR * kotlin.math.sin(a3)).toFloat()

        if (i == 0) gearPath.moveTo(p0x, p0y) else gearPath.lineTo(p0x, p0y)
        gearPath.lineTo(p1x, p1y)
        gearPath.lineTo(p2x, p2y)
        gearPath.lineTo(p3x, p3y)
    }
    gearPath.close()

    // Soft translucent body + crisp outer stroke
    drawPath(gearPath, color = color.copy(alpha = 0.08f))
    drawPath(gearPath, color = color, style = stroke)

    // Inner bearing ring + center dot
    val ringR = w * 0.135f
    drawCircle(
        color = color.copy(alpha = 0.14f),
        radius = ringR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = color,
        radius = ringR,
        center = Offset(cx, cy),
        style = stroke
    )
    drawCircle(
        color = color,
        radius = w * 0.042f,
        center = Offset(cx, cy),
        style = thinStroke
    )
}

/**
 * Custom compression press icon for the "Estúdio de Compactação" card:
 * inward top & bottom arrows compressing a rounded archive parcel with a zipper track.
 */
private fun DrawScope.drawCustomCompressionStudioIcon(
    color: Color,
    stroke: Stroke,
    thinStroke: Stroke
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    // Central rounded archive parcel
    val boxTopLeft = Offset(w * 0.20f, h * 0.31f)
    val boxSize = Size(w * 0.60f, h * 0.38f)
    val boxRadius = CornerRadius(w * 0.085f, w * 0.085f)

    drawRoundRect(
        color = color.copy(alpha = 0.09f),
        topLeft = boxTopLeft,
        size = boxSize,
        cornerRadius = boxRadius
    )
    drawRoundRect(
        color = color,
        topLeft = boxTopLeft,
        size = boxSize,
        cornerRadius = boxRadius,
        style = stroke
    )

    // Horizontal compression seam & subtle zipper teeth
    val midY = h * 0.50f
    drawLine(
        color = color,
        start = Offset(w * 0.28f, midY),
        end = Offset(w * 0.72f, midY),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )
    listOf(0.35f, 0.43f, 0.51f, 0.59f, 0.67f).forEachIndexed { idx, xFrac ->
        val dy = if (idx % 2 == 0) -h * 0.036f else h * 0.036f
        drawLine(
            color = color,
            start = Offset(w * xFrac, midY),
            end = Offset(w * xFrac, midY + dy),
            strokeWidth = thinStroke.width,
            cap = StrokeCap.Round
        )
    }

    // Top inward compression arrow
    val topArrow = Path().apply {
        moveTo(cx, h * 0.08f)
        lineTo(cx, h * 0.23f)
        moveTo(w * 0.39f, h * 0.16f)
        lineTo(cx, h * 0.24f)
        lineTo(w * 0.61f, h * 0.16f)
    }
    drawPath(topArrow, color = color, style = stroke)

    // Bottom inward compression arrow
    val bottomArrow = Path().apply {
        moveTo(cx, h * 0.92f)
        lineTo(cx, h * 0.77f)
        moveTo(w * 0.39f, h * 0.84f)
        lineTo(cx, h * 0.76f)
        lineTo(w * 0.61f, h * 0.84f)
    }
    drawPath(bottomArrow, color = color, style = stroke)

    // Subtle side grip ticks indicating studio precision
    drawLine(
        color = color.copy(alpha = 0.75f),
        start = Offset(w * 0.11f, h * 0.42f),
        end = Offset(w * 0.11f, h * 0.58f),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.75f),
        start = Offset(w * 0.89f, h * 0.42f),
        end = Offset(w * 0.89f, h * 0.58f),
        strokeWidth = thinStroke.width,
        cap = StrokeCap.Round
    )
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
