package com.kazimirau.rallyadvisor.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Lucide icons (https://lucide.dev, ISC licence, see third_party/lucide/LICENSE) as Compose vectors: the path data is
// copied unchanged from lucide-static 1.94.0 (24 x 24 grid, 2 wide round strokes). Draw them with material3 `Icon`, which
// tints them with the content colour and carries the content description for screen readers.

private fun circle(cx: Float, cy: Float, r: Float) = "M ${cx - r} $cy a $r $r 0 1 0 ${2 * r} 0 a $r $r 0 1 0 ${-2 * r} 0"

private fun lucide(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Lucide "settings" (the gear). */
internal val SettingsVector: ImageVector by lazy {
    lucide(
        "settings",
        "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 " +
            "3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 " +
            "2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
        circle(12f, 12f, 3f),
    )
}

/** Lucide "arrow-left-right": the Mode (switch mode) button. */
internal val ArrowLeftRightVector: ImageVector by lazy {
    lucide("arrow-left-right", "M8 3 4 7l4 4", "M4 7h16", "m16 21 4-4-4-4", "M20 17H4")
}

/** Lucide "ellipsis-vertical": a slot's menu button. */
internal val EllipsisVerticalVector: ImageVector by lazy {
    lucide("ellipsis-vertical", circle(12f, 12f, 1f), circle(12f, 5f, 1f), circle(12f, 19f, 1f))
}

/** Lucide "chevron-up" and "chevron-down": the digit editor's arrows. */
internal val ChevronUpVector: ImageVector by lazy { lucide("chevron-up", "m18 15-6-6-6 6") }
internal val ChevronDownVector: ImageVector by lazy { lucide("chevron-down", "m6 9 6 6 6-6") }

/** Lucide "check": the ticked entry of a menu. */
internal val CheckVector: ImageVector by lazy { lucide("check", "M20 6 9 17l-5-5") }
