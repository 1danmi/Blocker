package com.personal.blocker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Small stroke icons drawn on a 24×24 grid, like the inline SVGs in the mockup. */
@Composable
private fun Ico(size: Dp, color: Color, width: Float = 2f, draw: DrawScope.(Stroke, (Float) -> Float) -> Unit) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        draw(Stroke(width * k, cap = StrokeCap.Round, join = StrokeJoin.Round)) { it * k }
    }
}

private fun path(vararg pts: Pair<Float, Float>, s: (Float) -> Float) = Path().apply {
    pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(s(x), s(y)) else lineTo(s(x), s(y)) }
}

@Composable fun IcClose(c: Color, size: Dp = 18.dp) = Ico(size, c) { st, s ->
    drawPath(path(6f to 6f, 18f to 18f, s = s), c, style = st); drawPath(path(18f to 6f, 6f to 18f, s = s), c, style = st)
}
@Composable fun IcPlus(c: Color, size: Dp = 18.dp) = Ico(size, c, 2.6f) { st, s ->
    drawPath(path(12f to 5f, 12f to 19f, s = s), c, style = st); drawPath(path(5f to 12f, 19f to 12f, s = s), c, style = st)
}
@Composable fun IcBack(c: Color, size: Dp = 22.dp) = Ico(size, c) { st, s ->
    drawPath(path(19f to 12f, 5f to 12f, s = s), c, style = st); drawPath(path(11f to 6f, 5f to 12f, 11f to 18f, s = s), c, style = st)
}
@Composable fun IcCheck(c: Color, size: Dp = 16.dp) = Ico(size, c, 3f) { st, s ->
    drawPath(path(5f to 12.5f, 9.5f to 17f, 19f to 7.5f, s = s), c, style = st)
}
@Composable fun IcOut(c: Color, size: Dp = 16.dp) = Ico(size, c, 2.4f) { st, s ->
    drawPath(path(7f to 17f, 17f to 7f, s = s), c, style = st); drawPath(path(8.5f to 7f, 17f to 7f, 17f to 15.5f, s = s), c, style = st)
}
@Composable fun IcGlobe(c: Color, size: Dp = 18.dp) = Ico(size, c, 1.7f) { st, s ->
    drawCircle(c, s(8.5f), Offset(s(12f), s(12f)), style = st)
    drawPath(path(3.5f to 12f, 20.5f to 12f, s = s), c, style = st)
    drawOval(c, Offset(s(8.3f), s(3.5f)), androidx.compose.ui.geometry.Size(s(7.4f), s(17f)), style = st)
}
@Composable fun IcWarn(c: Color, size: Dp = 20.dp) = Ico(size, c) { st, s ->
    drawPath(path(12f to 3.5f, 21.5f to 20f, 2.5f to 20f, 12f to 3.5f, s = s), c, style = st)
    drawPath(path(12f to 10f, 12f to 14.5f, s = s), c, style = st)
    drawCircle(c, s(1.1f), Offset(s(12f), s(17.3f)))
}
@Composable fun IcLock(c: Color, size: Dp = 14.dp) = Ico(size, c, 2f) { st, s ->
    drawRoundRect(c, Offset(s(5f), s(11f)), androidx.compose.ui.geometry.Size(s(14f), s(10f)), androidx.compose.ui.geometry.CornerRadius(s(2f)), style = st)
    val p = Path().apply { moveTo(s(8f), s(11f)); lineTo(s(8f), s(8f)); cubicTo(s(8f), s(2.7f), s(16f), s(2.7f), s(16f), s(8f)); lineTo(s(16f), s(11f)) }
    drawPath(p, c, style = st)
}
@Composable fun IcMinusCircle(c: Color, size: Dp = 18.dp) = Ico(size, c) { st, s ->
    drawCircle(c, s(8.5f), Offset(s(12f), s(12f)), style = st); drawPath(path(8.5f to 12f, 15.5f to 12f, s = s), c, style = st)
}
