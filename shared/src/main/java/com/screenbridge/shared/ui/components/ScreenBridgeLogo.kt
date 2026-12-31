package com.screenbridge.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.screenbridge.shared.ui.theme.ScreenBridgeColors

@Composable
fun ScreenBridgeLogo(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                color = ScreenBridgeColors.SurfaceVariant,
                shape = RoundedCornerShape(size * 0.24f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round)

            // TV frame
            drawRoundRect(
                color = ScreenBridgeColors.Primary,
                topLeft = Offset(w * 0.28f, h * 0.14f),
                size = Size(w * 0.64f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                style = stroke
            )

            // TV stand
            drawLine(
                color = ScreenBridgeColors.Primary,
                start = Offset(w * 0.60f, h * 0.64f),
                end = Offset(w * 0.60f, h * 0.74f),
                strokeWidth = w * 0.065f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ScreenBridgeColors.Primary,
                start = Offset(w * 0.48f, h * 0.74f),
                end = Offset(w * 0.72f, h * 0.74f),
                strokeWidth = w * 0.065f,
                cap = StrokeCap.Round
            )

            // Phone frame
            drawRoundRect(
                color = ScreenBridgeColors.Background,
                topLeft = Offset(w * 0.08f, h * 0.34f),
                size = Size(w * 0.34f, h * 0.52f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC),
                topLeft = Offset(w * 0.08f, h * 0.34f),
                size = Size(w * 0.34f, h * 0.52f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = stroke
            )

            // Phone screen highlight
            drawRoundRect(
                color = ScreenBridgeColors.Primary.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.15f, h * 0.44f),
                size = Size(w * 0.20f, h * 0.26f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )

            // Bridge arc
            val arcOuter = Path().apply {
                moveTo(w * 0.52f, h * 0.40f)
                quadraticTo(w * 0.62f, h * 0.26f, w * 0.72f, h * 0.40f)
            }
            drawPath(
                path = arcOuter,
                color = ScreenBridgeColors.Secondary,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
        }
    }
}
