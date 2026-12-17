package com.kazimirau.rallyadvisor.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.resources.Res
import com.kazimirau.rallyadvisor.resources.top_bar_settings
import org.jetbrains.compose.resources.stringResource

/** Content padding of the top-bar buttons (the Material default is 24 dp each side). */
internal val TopBarPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

/** Size of the icons in the top-bar buttons. */
private val TopBarIcon = 20.dp

/**
 * The Mode button and the settings gear, as shown in the top bar of both Liaison and Recce so the two look the same.
 * With [compactSwitch] the Mode button shows only the arrows icon and keeps [modeLabel] as its content description.
 * With [onOpenGrades] (Recce only) a "sliders" button sits between them; [gradesDescription] is its content description.
 * Every button is a Material `OutlinedButton`, whose touch target is at least 48 dp even where it is drawn 40 dp high.
 */
@Composable
internal fun ModeSettingsButtons(
    modeLabel: String,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
    compactSwitch: Boolean = false,
    onOpenGrades: (() -> Unit)? = null,
    gradesDescription: String = "",
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (compactSwitch) {
            OutlinedButton(
                onClick = onSwitchMode,
                modifier = Modifier.semantics { contentDescription = modeLabel },
                contentPadding = TopBarPadding,
            ) { Icon(ArrowLeftRightVector, contentDescription = null, Modifier.size(TopBarIcon)) }
        } else {
            // Tight padding and a smaller text keep all three Liaison top-bar controls on one line at 360 dp in Russian.
            OutlinedButton(onClick = onSwitchMode, contentPadding = TopBarPadding) {
                Icon(ArrowLeftRightVector, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    modeLabel.uppercase(),
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (onOpenGrades != null) {
            Spacer(Modifier.width(6.dp))
            OutlinedButton(
                onClick = onOpenGrades,
                modifier = Modifier.semantics { contentDescription = gradesDescription },
                contentPadding = TopBarPadding,
            ) { SlidersIcon() }
        }
        Spacer(Modifier.width(6.dp))
        OutlinedButton(onClick = onOpenSettings, contentPadding = TopBarPadding) {
            Icon(SettingsVector, contentDescription = stringResource(Res.string.top_bar_settings), Modifier.size(TopBarIcon))
        }
    }
}

/** Lucide "sliders-horizontal": three horizontal lines, each with a knob; drawn in the button's content colour. */
@Composable
private fun SlidersIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(20.dp)) {
        val unit = size.width / 24f   // the icon is designed on a 24 x 24 grid
        fun seg(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * unit, y1 * unit), Offset(x2 * unit, y2 * unit), 2f * unit, StrokeCap.Round)
        // Lucide paths: M10 5H3, M21 5h-4, M14 3v4 | M8 12H3, M21 12h-9, M8 10v4 | M12 19H3, M21 19h-5, M16 17v4
        seg(10f, 5f, 3f, 5f); seg(21f, 5f, 17f, 5f); seg(14f, 3f, 14f, 7f)
        seg(8f, 12f, 3f, 12f); seg(21f, 12f, 12f, 12f); seg(8f, 10f, 8f, 14f)
        seg(12f, 19f, 3f, 19f); seg(21f, 19f, 16f, 19f); seg(16f, 17f, 16f, 21f)
    }
}
