package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/** The colours of the grade-scale design: near-black screen, charcoal cards and inputs, mint accent. */
internal object GradeUi {
    val background = Color(0xFF090909)
    val surface = Color(0xFF151515)
    val elevated = Color(0xFF222222)
    val popup = Color(0xFF302D34)
    val border = Color(0xFF414348)
    val previewBorder = Color(0xFF34373A)
    val text = Color(0xFFF5F5F7)
    val secondary = Color(0xFFB9B9C0)
    val muted = Color(0xFF888890)
    val accent = Color(0xFF55DDB5)
    val onAccent = Color(0xFF071C17)
    val disabledButton = Color(0xFF2A2D2F)
}

/** Which explanation dialog is open. */
private enum class Info { Intro, Help, Angle, Hysteresis }

/**
 * Edits the grade scales: a row of saved scales on top (tap selects, long press opens a menu with Delete), then the
 * "grade nothing to" angle, a card with one row per grade (label and upper bound, the sharpest grade has none), the
 * hysteresis and a collapsible preview of the resulting bar. The form works on a draft of the selected scale (the one
 * equal to [appliedConfig] when the screen opens, else the first); nothing reaches the running app until Save, and Save
 * is enabled only for a valid draft. Save writes the draft into the selected scale and reports the new library with the
 * config through [onSave]. A delete is saved at once through [onLibraryChange] and Cancel does not undo it. The back
 * arrow does the same as Cancel. "Reset to defaults" works only on a scale that came from a preset and asks first when
 * the form has unsaved changes. A grade added from the row menu gets the keyboard on its label.
 */
@Composable
fun SettingsScreen(
    appliedConfig: GradeConfig,
    library: ScaleLibrary,
    onSave: (ScaleLibrary, GradeConfig) -> Unit,
    onLibraryChange: (ScaleLibrary) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lib by remember { mutableStateOf(library) }
    var selectedIndex by remember { mutableIntStateOf(library.indexOfConfig(appliedConfig) ?: 0) }
    val saved = remember(lib, selectedIndex) { GradeScaleDraft.from(lib.items[selectedIndex].config) }
    var draft by remember { mutableStateOf(saved) }
    var info by remember { mutableStateOf<Info?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Int?>(null) }
    var pendingDelete by remember { mutableStateOf<Int?>(null) }
    var nameDialog by remember { mutableStateOf<NameDialog?>(null) }
    var previewOpen by remember { mutableStateOf(true) }
    var focusRow by remember { mutableStateOf<Int?>(null) }
    val validation = draft.validate()
    val canReset = lib.canResetToDefault(selectedIndex)
    val localizedPresetTitles = GradeScalePreset.entries.map { it.displayTitle() }.toSet()
    val fonts = LocalRallyFonts.current

    /** Puts the original numbers of the selected scale's preset in the form; nothing is saved until Save. */
    fun resetToPreset() {
        lib.items[selectedIndex].presetKey?.let { draft = GradeScaleDraft.from(it.config()) }
    }

    /** Applies an edit that may add a grade; when it did, the new row at [newRow] gets the focus. */
    fun edit(changed: GradeScaleDraft, newRow: Int) {
        if (changed.rows.size != draft.rows.size) focusRow = newRow
        draft = changed
    }

    Column(modifier.fillMaxSize().background(GradeUi.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val backDescription = stringResource(Res.string.settings_back)
        val helpDescription = stringResource(Res.string.settings_help)
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel, modifier = Modifier.semantics { contentDescription = backDescription }) { ArrowLeftIcon(GradeUi.text) }
            IconButton(onClick = { info = Info.Help }, modifier = Modifier.semantics { contentDescription = helpDescription }) { HelpIcon(GradeUi.text) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.settings_title),
                    color = GradeUi.text,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontFamily = fonts.number,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                InfoButton { info = Info.Intro }
            }
            Spacer(Modifier.height(16.dp))
            val chipsState = rememberLazyListState()
            // Keeps the selected chip in view: on open, and when the selection moves (tap, delete).
            LaunchedEffect(selectedIndex, lib.items.size) {
                snapshotFlow { chipsState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
                val layout = chipsState.layoutInfo
                val chip = layout.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
                val fullyVisible = chip != null && chip.offset >= layout.viewportStartOffset && chip.offset + chip.size <= layout.viewportEndOffset
                if (!fullyVisible) chipsState.animateScrollToItem(selectedIndex)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.weight(1f), state = chipsState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(lib.items) { i, item ->
                        Box {
                            PresetChip(
                                title = item.presetKey?.displayTitle() ?: item.name,
                                selected = i == selectedIndex,
                                onClick = { selectedIndex = i; draft = GradeScaleDraft.from(item.config) },
                                onLongClick = { menuFor = i },
                            )
                            DropdownMenu(
                                expanded = menuFor == i,
                                onDismissRequest = { menuFor = null },
                                shape = RoundedCornerShape(10.dp),
                                containerColor = GradeUi.popup,
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(Res.string.settings_delete_menu),
                                            color = if (lib.canDelete) GradeUi.text else GradeUi.border,
                                            fontSize = 16.sp,
                                            fontFamily = fonts.number,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    onClick = { menuFor = null; pendingDelete = i },
                                    enabled = lib.canDelete,
                                    modifier = Modifier.height(56.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                PlusButton(enabled = lib.canAdd, description = stringResource(Res.string.settings_new_scale)) { nameDialog = NameDialog(newScale = true, name = "") }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(Res.string.settings_thresholds),
                color = GradeUi.text,
                fontSize = 18.sp,
                fontFamily = fonts.number,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))

            SettingCard(RoundedCornerShape(16.dp), padding = PaddingValues(12.dp)) {
                val headingSize = fixedSp(11)   // column headings keep their size, so they never wrap inside a word
                Row(Modifier.fillMaxWidth().padding(start = 52.dp, end = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.settings_col_label),
                        color = GradeUi.muted,
                        fontSize = headingSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.9f),
                    )
                    Spacer(Modifier.width(4.dp))
                    Row(Modifier.weight(1.1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.settings_col_angle),
                            color = GradeUi.muted,
                            fontSize = headingSize,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        InfoButton { info = Info.Angle }
                    }
                }
                Spacer(Modifier.height(4.dp))
                NothingToRow(
                    description = stringResource(Res.string.settings_nothing_to),
                    value = draft.deadZone,
                    error = validation.deadZoneError?.text(),
                    onChange = { draft = draft.withDeadZone(it) },
                )
                draft.rows.forEachIndexed { index, row ->
                    Spacer(Modifier.height(4.dp))
                    GradeRow(
                        row = row,
                        isSharpest = index == draft.rows.lastIndex,
                        canAdd = draft.canAdd,
                        canDelete = draft.canDelete,
                        labelError = validation.labelErrors[index]?.text(),
                        boundError = validation.boundErrors[index]?.text(),
                        angleDescription = stringResource(Res.string.settings_grade_up_to, draft.gradeName(index)),
                        requestFocus = focusRow == index,
                        onFocusDone = { focusRow = null },
                        onAddAbove = { edit(draft.insertGradeBefore(index), index) },
                        onAddBelow = { edit(draft.insertGradeAfter(index), index + 1) },
                        onLabel = { draft = draft.withLabel(index, it) },
                        onBound = { draft = draft.withBound(index, it) },
                        onDelete = { draft = draft.deleteGrade(index) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            AngleCard(
                icon = { ActivityIcon(GradeUi.text) },
                title = stringResource(Res.string.settings_hysteresis),
                onInfo = { info = Info.Hysteresis },
                value = draft.hysteresis,
                error = validation.hysteresisError?.text(),
            ) { draft = draft.withHysteresis(it) }

            Spacer(Modifier.height(16.dp))
            PreviewCard(
                segments = draft.previewSegments(),
                open = previewOpen,
                onToggle = { previewOpen = !previewOpen },
            )

            validation.formError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it.text(), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val resetColor = if (canReset) GradeUi.text else GradeUi.border
                Row(
                    Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                        .clickable(enabled = canReset) { if (draft != saved) confirmReset = true else resetToPreset() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RotateCcwIcon(resetColor)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.settings_reset), color = resetColor, fontSize = 14.sp, fontFamily = fonts.caption, fontWeight = FontWeight.Medium)
                }
                TextButton(
                    onClick = { pendingDelete = selectedIndex },
                    enabled = lib.canDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = GradeUi.text, disabledContentColor = GradeUi.border),
                ) {
                    Text(stringResource(Res.string.settings_delete_scale), fontSize = 14.sp, fontFamily = fonts.caption, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(GradeUi.border))
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
            val canSaveAs = validation.isValid && lib.canAdd
            OutlinedButton(
                onClick = { nameDialog = NameDialog(newScale = false, name = "") },
                enabled = canSaveAs,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, if (canSaveAs) GradeUi.border else GradeUi.disabledButton),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GradeUi.text, disabledContentColor = GradeUi.muted),
            ) { Text(stringResource(Res.string.settings_save_as), fontSize = cappedSp(16, 1.3f), fontFamily = fonts.number, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(1.dp, GradeUi.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GradeUi.text),
                ) { Text(stringResource(Res.string.settings_cancel), fontSize = cappedSp(16, 1.3f), fontFamily = fonts.number, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                Button(
                    onClick = { draft.validate().config?.let { onSave(lib.save(selectedIndex, it), it) } },
                    enabled = validation.isValid,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GradeUi.accent,
                        contentColor = GradeUi.onAccent,
                        disabledContainerColor = GradeUi.disabledButton,
                        disabledContentColor = GradeUi.muted,
                    ),
                ) { Text(stringResource(Res.string.settings_save), fontSize = cappedSp(16, 1.3f), fontFamily = fonts.number, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
        }
    }

    info?.let { InfoDialog(it) { info = null } }
    if (confirmReset) {
        ConfirmResetDialog(onConfirm = { confirmReset = false; resetToPreset() }, onDismiss = { confirmReset = false })
    }
    nameDialog?.let { dialog ->
        NameScaleDialog(
            dialog = dialog,
            nameError = lib.nameError(dialog.name, localizedPresetTitles),
            onNameChange = { nameDialog = dialog.copy(name = it) },
            onDismiss = { nameDialog = null },
            onConfirm = {
                nameDialog = null
                if (dialog.newScale) {
                    // Saved at once through the library; the app keeps its numbers until Save.
                    val config = GradeScalePreset.ONE_TO_SIX.config()
                    val newLib = lib.saveAs(dialog.name, config)
                    lib = newLib
                    onLibraryChange(newLib)
                    selectedIndex = newLib.items.lastIndex
                    draft = GradeScaleDraft.from(config)
                } else {
                    val config = draft.validate().config!!
                    onSave(lib.saveAs(dialog.name, config), config)
                }
            },
        )
    }
    pendingDelete?.let { index ->
        val item = lib.items[index]
        DeleteScaleDialog(
            shownName = item.presetKey?.displayTitle() ?: item.name,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                val (newLib, newSelected) = lib.deleteKeepingSelection(index, selectedIndex)
                lib = newLib
                onLibraryChange(newLib)
                // The draft is reloaded only when the selected scale itself was deleted; otherwise it stays as typed.
                if (index == selectedIndex) draft = GradeScaleDraft.from(newLib.items[newSelected].config)
                selectedIndex = newSelected
                pendingDelete = null
            },
        )
    }
}

@Composable
private fun InfoDialog(topic: Info, onDismiss: () -> Unit) {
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
private fun ConfirmResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_reset_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
        title = { Text(stringResource(Res.string.settings_reset_confirm_title)) },
        text = { Text(stringResource(Res.string.settings_reset_confirm_body)) },
    )
}

@Composable
private fun NameScaleDialog(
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
private fun DeleteScaleDialog(shownName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_delete_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.settings_cancel)) } },
        title = { Text(stringResource(Res.string.settings_delete_title, shownName)) },
        text = { Text(stringResource(Res.string.settings_delete_body)) },
    )
}

/** [value] dp as a text size that ignores the system font scale. */
@Composable
internal fun fixedSp(value: Int): TextUnit = with(LocalDensity.current) { value.dp.toSp() }

/** [value] as a text size that follows the system font scale only up to [maxScale] times, for text in a space that cannot grow. */
@Composable
private fun cappedSp(value: Int, maxScale: Float): TextUnit = fixedSp(value) * minOf(LocalDensity.current.fontScale, maxScale)

/** A rounded dark card that groups related controls. */
@Composable
private fun SettingCard(
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color = GradeUi.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape).background(GradeUi.surface, shape).border(1.dp, borderColor, shape).padding(padding),
        content = content,
    )
}

/** A card with an icon, a title with an info button and one angle field ("Grade nothing to", hysteresis). */
@Composable
private fun AngleCard(
    icon: @Composable () -> Unit,
    title: String,
    onInfo: () -> Unit,
    value: String,
    error: String?,
    onChange: (String) -> Unit,
) {
    SettingCard(RoundedCornerShape(14.dp), padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // The title shares the row with a 112 dp field, so its growth with the system font size stops at 1.15 times
                // (a longer word such as "Гистерезис" would otherwise break in the middle at 1.5 times).
                Text(
                    title,
                    color = GradeUi.text,
                    fontSize = cappedSp(16, 1.15f),
                    fontFamily = LocalRallyFonts.current.number,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                InfoButton(onInfo)
            }
            InputField(value, onChange, title, Modifier.width(112.dp), GradeUi.elevated, isError = error != null, suffix = "°")
        }
        error?.let { ErrorText(it) }
    }
}

/**
 * The first row of the thresholds card: the "grade nothing to" angle, shown as the row "None". It is not a grade, so it
 * has no menu button and no delete button (their places stay empty, so the angle field lines up with the grades below)
 * and its label is a fixed box in the form of the label fields, not an input. [description] is what a screen reader says.
 */
@Composable
private fun NothingToRow(description: String, value: String, error: String?, onChange: (String) -> Unit) {
    val fonts = LocalRallyFonts.current
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(48.dp))   // where the menu button of a grade sits
            Box(
                Modifier.weight(0.9f).height(48.dp).clip(shape).border(1.dp, GradeUi.border, shape).padding(horizontal = 12.dp)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    stringResource(Res.string.settings_none),
                    color = GradeUi.secondary,
                    fontSize = cappedSp(16, 1.3f),
                    fontFamily = fonts.caption,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            InputField(value, onChange, description, Modifier.weight(1.1f), GradeUi.surface, isError = error != null, suffix = "°")
            Spacer(Modifier.width(48.dp))   // where the delete button of a grade sits
        }
        error?.let { Column(Modifier.padding(start = 52.dp)) { ErrorText(it) } }
    }
}

/** One grade: the add menu, the label, the upper bound (or "and above" for the sharpest) and the delete button. */
@Composable
private fun GradeRow(
    row: GradeRowDraft,
    isSharpest: Boolean,
    canAdd: Boolean,
    canDelete: Boolean,
    labelError: String?,
    boundError: String?,
    angleDescription: String,
    requestFocus: Boolean,
    onFocusDone: () -> Unit,
    onAddAbove: () -> Unit,
    onAddBelow: () -> Unit,
    onLabel: (String) -> Unit,
    onBound: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val deleteDescription = stringResource(Res.string.settings_delete)
    val labelFocus = remember { FocusRequester() }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            labelFocus.requestFocus()
            onFocusDone()
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            AddRowMenuButton(enabled = canAdd, onAddAbove = onAddAbove, onAddBelow = onAddBelow)
            InputField(
                row.label, onLabel, stringResource(Res.string.settings_label), Modifier.weight(0.9f), GradeUi.elevated,
                isError = labelError != null, numeric = false, focusRequester = labelFocus,
            )
            if (isSharpest) {
                Box(
                    Modifier.weight(1.1f).height(48.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, GradeUi.border, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        stringResource(Res.string.settings_and_above),
                        color = GradeUi.secondary,
                        fontSize = cappedSp(16, 1.3f),
                        fontFamily = LocalRallyFonts.current.caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                InputField(row.bound, onBound, angleDescription, Modifier.weight(1.1f), GradeUi.surface, isError = boundError != null, suffix = "°")
            }
            IconButton(
                onClick = onDelete,
                enabled = canDelete,
                modifier = Modifier.size(48.dp).semantics { contentDescription = deleteDescription },
            ) { TrashIcon(if (canDelete) GradeUi.text else GradeUi.border) }
        }
        Column(Modifier.padding(start = 52.dp)) {
            labelError?.let { ErrorText(it) }
            boundError?.let { ErrorText(it) }
        }
    }
}

/** The three-dot button on the left of a grade row: opens a menu to add a grade above or below the row. */
@Composable
private fun AddRowMenuButton(enabled: Boolean, onAddAbove: () -> Unit, onAddBelow: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.settings_add_grade)
    val fonts = LocalRallyFonts.current
    Box {
        IconButton(
            onClick = { open = true },
            enabled = enabled,
            modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        ) { MoreVerticalIcon(if (enabled) GradeUi.secondary else GradeUi.border) }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(232.dp),
            shape = RoundedCornerShape(10.dp),
            containerColor = GradeUi.popup,
        ) {
            for ((label, action) in listOf(Res.string.settings_add_above to onAddAbove, Res.string.settings_add_below to onAddBelow)) {
                DropdownMenuItem(
                    text = { Text(stringResource(label), color = GradeUi.text, fontSize = 16.sp, fontFamily = fonts.number, fontWeight = FontWeight.SemiBold) },
                    onClick = { open = false; action() },
                    modifier = Modifier.height(56.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
            }
        }
    }
}

/** The collapsible bar that shows the grades over the angle axis, drawn from the form as typed. */
@Composable
private fun PreviewCard(segments: List<PreviewSegment>?, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    SettingCard(RoundedCornerShape(16.dp), modifier, borderColor = GradeUi.previewBorder) {
        Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
            ChartSplineIcon(GradeUi.text)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(Res.string.settings_preview_title),
                color = GradeUi.text,
                fontSize = 16.sp,
                fontFamily = LocalRallyFonts.current.caption,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            ChevronDownIcon(GradeUi.secondary)
        }
        if (open) {
            Spacer(Modifier.height(16.dp))
            if (segments == null) {
                Text(stringResource(Res.string.settings_preview_empty), color = GradeUi.muted, fontSize = 13.sp)
            } else {
                PreviewBar(segments)
            }
        }
    }
}

@Composable
private fun PreviewBar(segments: List<PreviewSegment>) {
    val deadZone = segments.first().fromDeg
    val total = segments.last().toDeg
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().height(40.dp).clip(shape)) {
        if (deadZone > 0) Box(Modifier.weight(deadZone.toFloat()).fillMaxHeight().background(GradeUi.elevated))
        segments.forEachIndexed { i, s ->
            Box(
                Modifier.weight((s.toDeg - s.fromDeg).toFloat()).fillMaxHeight().background(previewGradeColor(i, segments.size)),
                contentAlignment = Alignment.Center,
            ) { Text(s.label, color = GradeUi.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
        }
    }
    val fontScale = LocalDensity.current.fontScale
    val labelWidth = 32.dp * fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().height(32.dp * fontScale)) {
        var lastLabelX = -100f
        for (deg in listOf(0) + segments.map { it.fromDeg }) {
            val x = maxWidth * (deg.toFloat() / total)
            Box(Modifier.offset(x = x).width(1.dp).height(8.dp).background(GradeUi.muted))
            if (x.value - lastLabelX >= 18f * fontScale) {   // skip a label that would sit on top of the previous one
                lastLabelX = x.value
                Text(
                    "$deg°",
                    color = GradeUi.secondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = x - labelWidth / 2, y = 10.dp).width(labelWidth),
                )
            }
        }
    }
}

/** A single-line, rounded input with an optional unit at its end; [description] is what a screen reader says. */
@Composable
private fun InputField(
    value: String,
    onChange: (String) -> Unit,
    description: String,
    modifier: Modifier,
    background: Color,
    isError: Boolean = false,
    suffix: String? = null,
    numeric: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    val fonts = LocalRallyFonts.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = GradeUi.text, fontSize = 16.sp, fontFamily = fonts.caption, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(GradeUi.accent),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        modifier = modifier.height(48.dp).let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().background(background, shape).border(1.dp, if (isError) MaterialTheme.colorScheme.error else GradeUi.border, shape).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { inner() }
                if (suffix != null) Text(suffix, color = GradeUi.secondary, fontSize = 16.sp, fontFamily = fonts.caption)
            }
        },
    )
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
}

/** The small "i" icon; tapping it opens the explanation of the field next to it. */
@Composable
private fun InfoButton(onClick: () -> Unit) {
    val description = stringResource(Res.string.settings_info)
    Box(Modifier.size(36.dp).clickable(onClick = onClick).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        InfoIcon(GradeUi.secondary)
    }
}

/** The "+" at the right end of the scale row: a round outlined button (46 dp drawn inside a 48 dp touch area); dimmed and inert when off. */
@Composable
private fun PlusButton(enabled: Boolean, description: String, onClick: () -> Unit) {
    val color = if (enabled) GradeUi.text else GradeUi.border
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(1.dp)
            .border(1.dp, GradeUi.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) { PlusIcon(color) }
}

/** The name dialog: Save As ([newScale] false) or New scale; [name] is what is typed so far. */
private data class NameDialog(val newScale: Boolean, val name: String)

/** A chip of the scale row: tap selects, long press asks for the menu. Filled when [selected], outlined otherwise. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetChip(title: String, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val fonts = LocalRallyFonts.current
    val longClickLabel = stringResource(Res.string.settings_delete_menu)
    // The touch target is at least 48 dp; the 1 dp padding keeps the drawn chip 46 dp high.
    Box(
        Modifier.heightIn(min = 48.dp).clip(shape)
            .combinedClickable(role = Role.Button, onLongClickLabel = longClickLabel, onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
            .padding(vertical = 1.dp)
            .clip(shape)
            .let { if (selected) it.background(GradeUi.accent, shape) else it.border(1.dp, GradeUi.border, shape) }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            color = if (selected) GradeUi.onAccent else GradeUi.text,
            fontSize = 14.sp,
            fontFamily = fonts.number,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun FieldMessage.text(): String = when (this) {
    FieldMessage.EnterWholeNumber -> stringResource(Res.string.msg_enter_whole_number)
    FieldMessage.DigitsOnly -> stringResource(Res.string.msg_digits_only)
    is FieldMessage.AtMostDigits -> stringResource(Res.string.msg_at_most_digits, max)
    is FieldMessage.AtMostAngle -> stringResource(Res.string.msg_at_most_angle, max)
    is FieldMessage.EnterLabel -> stringResource(Res.string.msg_enter_label, max)
    is FieldMessage.EnterName -> stringResource(Res.string.msg_enter_name, max)
    is FieldMessage.AtMostChars -> stringResource(Res.string.msg_at_most_chars, max)
    FieldMessage.AlreadyUsed -> stringResource(Res.string.msg_already_used)
    is FieldMessage.MustExceedNothing -> stringResource(Res.string.msg_must_exceed_nothing, value)
    is FieldMessage.MustExceedGrade -> stringResource(Res.string.msg_must_exceed_grade, gradeName, value)
    is FieldMessage.HysteresisBelowNothing -> stringResource(Res.string.msg_hysteresis_below_nothing, nothingEnd)
    is FieldMessage.HysteresisTooLarge -> stringResource(Res.string.msg_hysteresis_too_large, smallestGap, max)
    FieldMessage.InvalidCombination -> stringResource(Res.string.msg_invalid_combination)
}

@Composable
private fun GradeScalePreset.displayTitle(): String = when (this) {
    GradeScalePreset.ONE_TO_SIX -> stringResource(Res.string.settings_preset_one_to_six)
    GradeScalePreset.SIX_TO_ONE -> stringResource(Res.string.settings_preset_six_to_one)
    GradeScalePreset.ONE_TO_NINE -> stringResource(Res.string.settings_preset_one_to_nine)
    GradeScalePreset.NINE_TO_ONE -> stringResource(Res.string.settings_preset_nine_to_one)
}
