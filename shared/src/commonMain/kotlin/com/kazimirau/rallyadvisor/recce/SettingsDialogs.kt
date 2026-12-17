package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InfoDialog(topic: Info, onDismiss: () -> Unit) {
    val (title, body) = when (topic) {
        Info.Intro -> stringResource(Res.string.settings_title) to stringResource(Res.string.settings_intro)
        Info.Help -> stringResource(Res.string.settings_help_title) to stringResource(Res.string.settings_help_body)
        Info.Angle -> stringResource(Res.string.settings_col_angle) to stringResource(Res.string.settings_info_angle)
        Info.Hysteresis -> stringResource(Res.string.settings_hysteresis) to stringResource(Res.string.settings_info_hysteresis)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_ok)) } },
        title = { Text(title) },
        text = {
            if (topic == Info.Help) {
                Column {
                    Text(stringResource(Res.string.settings_intro))
                    Spacer(Modifier.height(12.dp))
                    Text(body)
                }
            } else {
                Text(body)
            }
        },
    )
}

@Composable
internal fun ConfirmResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_reset_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
        title = { Text(stringResource(Res.string.settings_reset_confirm_title)) },
        text = { Text(stringResource(Res.string.settings_reset_confirm_body)) },
    )
}

@Composable
internal fun NameScaleDialog(
    dialog: NameDialog,
    nameError: FieldMessage?,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val fonts = LocalRallyFonts.current
    val name = dialog.name
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(enabled = nameError == null, onClick = onConfirm) { Text(stringResource(Res.string.settings_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
        title = { Text(stringResource(if (dialog.newScale) Res.string.settings_new_scale else Res.string.settings_save_as_title)) },
        text = {
            // The focus request lives here, in the dialog's own content, because the field is composed in the dialog's window.
            val nameFocus = remember { FocusRequester() }
            val windowInfo = LocalWindowInfo.current
            val keyboard = LocalSoftwareKeyboardController.current
            LaunchedEffect(Unit) {
                // The dialog's window gets the input focus a moment after it is composed; asking earlier shows no keyboard.
                withTimeoutOrNull(1000) { snapshotFlow { windowInfo.isWindowFocused }.first { it } }
                runCatching { nameFocus.requestFocus() }
                keyboard?.show()
            }
            Column {
                if (dialog.newScale) {
                    Text(stringResource(Res.string.settings_new_scale_hint), color = GradeUi.text, fontSize = 14.sp, fontFamily = fonts.caption, modifier = Modifier.padding(bottom = 12.dp))
                }
                val nameLabel = stringResource(Res.string.settings_save_as_name)
                Text(nameLabel, color = GradeUi.secondary, fontSize = 13.sp, fontFamily = fonts.caption, modifier = Modifier.padding(bottom = 4.dp))
                InputField(
                    name, onNameChange, nameLabel, Modifier.fillMaxWidth(), GradeUi.elevated,
                    isError = name.isNotEmpty() && nameError != null, numeric = false, focusRequester = nameFocus,
                )
                if (name.isNotEmpty()) nameError?.let { ErrorText(it.text()) }
            }
        },
    )
}

@Composable
internal fun DeleteScaleDialog(shownName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_delete_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
        title = { Text(stringResource(Res.string.settings_delete_title, shownName)) },
        text = { Text(stringResource(Res.string.settings_delete_body)) },
    )
}
