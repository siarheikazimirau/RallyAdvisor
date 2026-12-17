package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.flow.first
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
internal enum class Info { Intro, Help, Angle, Hysteresis }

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
                        .clickable(enabled = canReset, role = Role.Button) { if (draft != saved) confirmReset = true else resetToPreset() }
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

/** The name dialog: Save As ([newScale] false) or New scale; [name] is what is typed so far. */
internal data class NameDialog(val newScale: Boolean, val name: String)
