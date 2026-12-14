package com.kazimirau.rallyadvisor.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun ModeSelectionScreen(
    current: AppMode?,
    launchInLastMode: Boolean,
    onSelectMode: (AppMode) -> Unit,
    onToggleLaunch: (Boolean) -> Unit,
    onCloseApp: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val fonts = LocalRallyFonts.current
    Column(
        modifier.fillMaxSize().background(RallyColors.background).windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChequeredMark()
            Text("RALLY ADVISOR", color = RallyColors.text, fontSize = 28.sp, fontFamily = fonts.number, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(Res.string.mode_title), color = RallyColors.text, fontSize = 32.sp, fontFamily = fonts.number, fontWeight = FontWeight.Bold)
        Text(
            stringResource(Res.string.mode_hint),
            color = RallyColors.caption,
            fontSize = 16.sp,
            fontFamily = fonts.caption,
            textAlign = TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ModeCard(AppMode.Recce, stringResource(Res.string.mode_recce_desc), current == AppMode.Recce) { onSelectMode(AppMode.Recce) }
            ModeCard(AppMode.Liaison, stringResource(Res.string.mode_liaison_desc), current == AppMode.Liaison) { onSelectMode(AppMode.Liaison) }
        }
        Row(
            Modifier.fillMaxWidth().toggleable(value = launchInLastMode, role = Role.Switch, onValueChange = onToggleLaunch),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.mode_launch_last),
                Modifier.weight(1f).padding(end = 12.dp),
                color = RallyColors.caption,
                fontSize = 15.sp,
                fontFamily = fonts.caption,
            )
            Switch(checked = launchInLastMode, onCheckedChange = null)
        }
        if (onCloseApp != null) {
            OutlinedButton(
                onClick = onCloseApp,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                border = BorderStroke(1.dp, RallyColors.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RallyColors.text),
            ) {
                Text(stringResource(Res.string.mode_close_app).uppercase(), fontSize = 16.sp, fontFamily = fonts.button)
            }
        }
    }
}

@Composable
private fun ModeCard(mode: AppMode, description: String, current: Boolean, onClick: () -> Unit) {
    val fonts = LocalRallyFonts.current
    val border = if (current) RallyColors.accentSoft else RallyColors.cardBorder
    Row(
        Modifier.fillMaxWidth()
            .background(RallyColors.card, RoundedCornerShape(18.dp))
            .border(if (current) 2.dp else 1.dp, border, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeIcon(mode)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(mode.title, color = RallyColors.text, fontSize = 28.sp, fontFamily = fonts.number, fontWeight = FontWeight.Bold)
            Text(description, color = RallyColors.caption, fontSize = 16.sp, fontFamily = fonts.caption)
        }
    }
}

/** Simple drawn icons: a winding road with a pin for Recce, a straight road under a peak for Liaison. */
@Composable
private fun ModeIcon(mode: AppMode) {
    Canvas(Modifier.size(72.dp).background(RallyColors.background, RoundedCornerShape(14.dp))) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 5f)
        if (mode == AppMode.Recce) {
            val road = Path().apply {
                moveTo(w * 0.25f, h * 0.85f)
                cubicTo(w * 0.7f, h * 0.7f, w * 0.2f, h * 0.5f, w * 0.65f, h * 0.35f)
            }
            drawPath(road, Color(0xFFCFD8DC), style = stroke)
            drawCircle(RallyColors.accentSoft, radius = 7f, center = Offset(w * 0.7f, h * 0.25f))
        } else {
            val peak = Path().apply {
                moveTo(w * 0.2f, h * 0.5f); lineTo(w * 0.45f, h * 0.22f); lineTo(w * 0.6f, h * 0.38f); lineTo(w * 0.8f, h * 0.5f); close()
            }
            drawPath(peak, RallyColors.accentSoft)
            drawLine(Color(0xFFCFD8DC), Offset(w * 0.42f, h * 0.55f), Offset(w * 0.22f, h * 0.9f), strokeWidth = 5f)
            drawLine(Color(0xFFCFD8DC), Offset(w * 0.58f, h * 0.55f), Offset(w * 0.78f, h * 0.9f), strokeWidth = 5f)
        }
    }
}

@Composable
private fun ChequeredMark() {
    Canvas(Modifier.size(width = 44.dp, height = 30.dp)) {
        val cell = Size(size.width / 3.2f, size.height / 2.2f)
        val pattern = listOf(0 to 0, 1 to 1, 2 to 0)
        for ((x, y) in pattern) {
            drawRect(RallyColors.accentSoft, Offset(x * cell.width * 1.1f, y * cell.height * 1.1f), cell)
        }
    }
}
