package com.subha.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, true, true, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, true, -2 * r, 0f)
    close()
}

/** Prayer beads: a ring of beads with a tassel (used for the counter tab). */
val BeadsIcon: ImageVector by lazy {
    ImageVector.Builder("Beads", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            val cx = 12f
            val cy = 10f
            val ring = 7f
            for (i in 0 until 13) {
                if (i == 0) continue // the gap at the bottom is where the tassel hangs
                val a = Math.toRadians(90.0 + i * 360.0 / 13)
                circle(cx + (ring * cos(a)).toFloat(), cy + (ring * sin(a)).toFloat(), 1.35f)
            }
            circle(cx, 18.3f, 1.2f)
            moveTo(10.7f, 23f)
            lineTo(13.3f, 23f)
            lineTo(12.6f, 19.6f)
            lineTo(11.4f, 19.6f)
            close()
        }
    }.build()
}
