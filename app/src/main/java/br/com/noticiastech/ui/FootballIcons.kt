package br.com.noticiastech.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Ícones da seção Futebol, desenhados à mão (traço fino) porque o pacote core do Material
 * não tem troféu, jornal, calendário etc. A cor do traço é substituída pelo `tint` do Icon.
 */
private fun outline(
    name: String,
    width: Float = 1.8f,
    block: PathBuilder.() -> Unit
): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
        .path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
        .build()

object FootballIcons {

    val Trophy: ImageVector by lazy {
        outline("FbTrophy") {
            // taça
            moveTo(8f, 4f)
            horizontalLineTo(16f)
            verticalLineTo(10f)
            curveTo(16f, 12.2f, 14.2f, 14f, 12f, 14f)
            curveTo(9.8f, 14f, 8f, 12.2f, 8f, 10f)
            close()
            // alças
            moveTo(8f, 6f)
            horizontalLineTo(5f)
            verticalLineTo(8f)
            curveTo(5f, 9.7f, 6.3f, 11f, 8f, 11f)
            moveTo(16f, 6f)
            horizontalLineTo(19f)
            verticalLineTo(8f)
            curveTo(19f, 9.7f, 17.7f, 11f, 16f, 11f)
            // haste e base
            moveTo(12f, 14f)
            verticalLineTo(18f)
            moveTo(9f, 18f)
            horizontalLineTo(15f)
            verticalLineTo(20.5f)
            horizontalLineTo(9f)
            close()
        }
    }

    val News: ImageVector by lazy {
        outline("FbNews") {
            moveTo(4f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(8f, 8f)
            horizontalLineTo(13f)
            verticalLineTo(11f)
            horizontalLineTo(8f)
            close()
            moveTo(15.5f, 8f)
            horizontalLineTo(16.5f)
            moveTo(15.5f, 11f)
            horizontalLineTo(16.5f)
            moveTo(8f, 14.5f)
            horizontalLineTo(16.5f)
            moveTo(8f, 17.5f)
            horizontalLineTo(16.5f)
        }
    }

    val Live: ImageVector by lazy {
        outline("FbLive") {
            moveTo(4f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(7f, 14f)
            lineTo(10f, 10f)
            lineTo(13f, 14f)
            lineTo(17f, 9f)
        }
    }

    val Table: ImageVector by lazy {
        outline("FbTable") {
            moveTo(10f, 6f)
            horizontalLineTo(20f)
            moveTo(10f, 12f)
            horizontalLineTo(20f)
            moveTo(10f, 18f)
            horizontalLineTo(20f)
            // marcadores de posição à esquerda
            moveTo(4f, 6f)
            horizontalLineTo(6.5f)
            moveTo(4f, 12f)
            horizontalLineTo(6.5f)
            moveTo(4f, 18f)
            horizontalLineTo(6.5f)
        }
    }

    val Calendar: ImageVector by lazy {
        outline("FbCalendar") {
            moveTo(4f, 6f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
            moveTo(4f, 10f)
            horizontalLineTo(20f)
            moveTo(8f, 3.5f)
            verticalLineTo(7.5f)
            moveTo(16f, 3.5f)
            verticalLineTo(7.5f)
            // pontinhos dos dias
            moveTo(8f, 13.5f)
            horizontalLineTo(8.4f)
            moveTo(12f, 13.5f)
            horizontalLineTo(12.4f)
            moveTo(16f, 13.5f)
            horizontalLineTo(16.4f)
            moveTo(8f, 17f)
            horizontalLineTo(8.4f)
            moveTo(12f, 17f)
            horizontalLineTo(12.4f)
        }
    }

    val Chevron: ImageVector by lazy {
        outline("FbChevron", width = 2.2f) {
            moveTo(9f, 5f)
            lineTo(16f, 12f)
            lineTo(9f, 19f)
        }
    }
}
