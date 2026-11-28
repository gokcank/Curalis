package com.gokcank.curalis.presentation.medication.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gokcank.curalis.R
import com.gokcank.curalis.domain.model.TreatmentGroup
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date

/** Tek bir seçenek satırı: satırın tamamı seçilebilir (ekran okuyucu kuralı, bkz. accessibility.md). */
@Composable
private fun ChoiceRow(text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** "Takvime göre / kaldığı yerden" seçimi (ADR-015). */
@Composable
private fun ShiftChoice(continueWhereStopped: Boolean, onChange: (Boolean) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        ChoiceRow(stringResource(R.string.pause_continue_by_calendar), !continueWhereStopped) { onChange(false) }
        ChoiceRow(stringResource(R.string.pause_continue_where_stopped), continueWhereStopped) { onChange(true) }
    }
}

/** Seçilen günün yerel gece yarısı. */
private fun utcMidnightToLocalDayStart(utcMidnight: Long): Long =
    Instant.ofEpochMilli(utcMidnight).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

/**
 * Duraklatma: süresiz ya da seçilen günün başında kendiliğinden devam (ADR-015). Otomatik dönüşte
 * etkilenen ilaçlar varsa "takvime göre / kaldığı yerden" burada sorulur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseDialog(
    title: String,
    askShift: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (plannedResumeMillis: Long?, shiftOnAutoResume: Boolean) -> Unit
) {
    var plannedResume by rememberSaveable { mutableStateOf<Long?>(null) }
    var untilDate by rememberSaveable { mutableStateOf(false) }
    var continueWhereStopped by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.LONG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(modifier = Modifier.selectableGroup()) {
                    ChoiceRow(stringResource(R.string.pause_until_resumed), !untilDate) { untilDate = false }
                    ChoiceRow(stringResource(R.string.pause_until_date), untilDate) {
                        untilDate = true
                        if (plannedResume == null) showDatePicker = true
                    }
                }
                if (untilDate) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            plannedResume?.let { stringResource(R.string.pause_resume_on, dateFormat.format(Date(it))) }
                                ?: stringResource(R.string.pause_pick_date)
                        )
                    }
                    if (askShift) {
                        Text(stringResource(R.string.pause_shift_question), style = MaterialTheme.typography.bodySmall)
                        ShiftChoice(continueWhereStopped) { continueWhereStopped = it }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !untilDate || plannedResume != null,
                onClick = { onConfirm(if (untilDate) plannedResume else null, untilDate && askShift && continueWhereStopped) }
            ) { Text(stringResource(R.string.pause_action)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )

    if (showDatePicker) {
        val tomorrowUtc = remember {
            LocalDate.now().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = tomorrowUtc,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= tomorrowUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { plannedResume = utcMidnightToLocalDayStart(it) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) {
            DatePicker(state = state)
        }
    }
}

/** Devam ederken, etkilenen ilaçlar için "takvime göre / kaldığı yerden" sorusu. */
@Composable
fun ResumeChoiceDialog(onDismiss: () -> Unit, onConfirm: (continueWhereStopped: Boolean) -> Unit) {
    var continueWhereStopped by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.resume_choice_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.resume_choice_text), style = MaterialTheme.typography.bodySmall)
                ShiftChoice(continueWhereStopped) { continueWhereStopped = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(continueWhereStopped) }) { Text(stringResource(R.string.resume_content_desc)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun GroupNameDialog(title: String, initialName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.treatment_group_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name.trim()) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Seçilen ilaçları eklemek için grup seçimi; listenin sonunda "Yeni grup". */
@Composable
fun GroupPickerDialog(groups: List<TreatmentGroup>, onDismiss: () -> Unit, onPick: (String) -> Unit, onNewGroup: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.treatment_group_add_to)) },
        text = {
            LazyColumn {
                items(groups, key = { it.id }) { group ->
                    TextButton(onClick = { onPick(group.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(group.name, modifier = Modifier.fillMaxWidth())
                    }
                }
                item {
                    TextButton(onClick = onNewGroup, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.treatment_group_new), modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun DeleteGroupDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.treatment_group_delete_title, name)) },
        text = { Text(stringResource(R.string.treatment_group_delete_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** İlaç listesinde bir grubun başlığı ve menüsü. */
@Composable
fun TreatmentGroupHeader(
    group: TreatmentGroup,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                group.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            if (group.isPaused) {
                Text(
                    group.plannedResumeMillis?.let { stringResource(R.string.treatment_group_paused_until, dateFormat.format(Date(it))) }
                        ?: stringResource(R.string.treatment_group_paused),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.treatment_group_menu, group.name))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (group.isPaused) {
                DropdownMenuItem(text = { Text(stringResource(R.string.resume_content_desc)) }, onClick = { menuOpen = false; onResume() })
            } else {
                DropdownMenuItem(text = { Text(stringResource(R.string.pause_action)) }, onClick = { menuOpen = false; onPause() })
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.treatment_group_rename)) }, onClick = { menuOpen = false; onRename() })
            DropdownMenuItem(text = { Text(stringResource(R.string.treatment_group_delete)) }, onClick = { menuOpen = false; onDelete() })
        }
    }
}

/** İlaç listesinde açılabilen tedavi grubu pencereleri (ADR-015). */
sealed interface GroupDialog {
    data class PauseMeds(val ids: Set<String>) : GroupDialog
    data class ResumeMeds(val ids: Set<String>) : GroupDialog
    data class PauseGroup(val groupId: String) : GroupDialog
    data class ResumeGroup(val groupId: String) : GroupDialog
    data class NewGroup(val ids: Set<String>) : GroupDialog
    data class RenameGroup(val groupId: String) : GroupDialog
    data class DeleteGroup(val groupId: String) : GroupDialog
    data class PickGroup(val ids: Set<String>) : GroupDialog
}

@Composable
fun GroupDialogHost(
    dialog: GroupDialog?,
    groups: List<TreatmentGroup>,
    viewModel: MedicationListViewModel,
    onShow: (GroupDialog) -> Unit,
    onClose: () -> Unit
) {
    when (dialog) {
        null -> Unit
        is GroupDialog.PauseMeds -> PauseDialog(
            title = androidx.compose.ui.res.pluralStringResource(R.plurals.pause_medications_title, dialog.ids.size, dialog.ids.size),
            askShift = viewModel.needsShiftQuestion(dialog.ids),
            onDismiss = onClose,
            onConfirm = { planned, shift -> viewModel.pauseMedications(dialog.ids, planned, shift); onClose() }
        )
        is GroupDialog.ResumeMeds -> ResumeWithChoice(
            ask = viewModel.needsShiftQuestion(dialog.ids),
            onResume = { choice -> viewModel.resumeMedications(dialog.ids, choice) },
            onClose = onClose
        )
        is GroupDialog.PauseGroup -> {
            val group = groups.find { it.id == dialog.groupId } ?: return onClose()
            PauseDialog(
                title = stringResource(R.string.treatment_group_pause_title, group.name),
                askShift = viewModel.needsShiftQuestion(viewModel.groupMemberIds(group.id)),
                onDismiss = onClose,
                onConfirm = { planned, shift -> viewModel.pauseGroup(group.id, planned, shift); onClose() }
            )
        }
        is GroupDialog.ResumeGroup -> ResumeWithChoice(
            ask = viewModel.needsShiftQuestion(viewModel.groupMemberIds(dialog.groupId)),
            onResume = { choice -> viewModel.resumeGroup(dialog.groupId, choice) },
            onClose = onClose
        )
        is GroupDialog.NewGroup -> GroupNameDialog(
            title = stringResource(R.string.treatment_group_new_title),
            initialName = "",
            onDismiss = onClose,
            onConfirm = { name -> viewModel.createGroup(name, dialog.ids); onClose() }
        )
        is GroupDialog.RenameGroup -> {
            val group = groups.find { it.id == dialog.groupId } ?: return onClose()
            GroupNameDialog(
                title = stringResource(R.string.treatment_group_rename),
                initialName = group.name,
                onDismiss = onClose,
                onConfirm = { name -> viewModel.renameGroup(group.id, name); onClose() }
            )
        }
        is GroupDialog.DeleteGroup -> {
            val group = groups.find { it.id == dialog.groupId } ?: return onClose()
            DeleteGroupDialog(group.name, onDismiss = onClose, onConfirm = { viewModel.deleteGroup(group.id); onClose() })
        }
        is GroupDialog.PickGroup -> if (groups.isEmpty()) {
            androidx.compose.runtime.LaunchedEffect(dialog) { onShow(GroupDialog.NewGroup(dialog.ids)) }
        } else {
            GroupPickerDialog(
                groups = groups,
                onDismiss = onClose,
                onPick = { groupId -> viewModel.addToGroup(groupId, dialog.ids); onClose() },
                onNewGroup = { onShow(GroupDialog.NewGroup(dialog.ids)) }
            )
        }
    }
}

/** Etkilenen ilaç varsa "takvime göre / kaldığı yerden" sorulur; yoksa hemen devam edilir. */
@Composable
private fun ResumeWithChoice(ask: Boolean, onResume: (Boolean) -> Unit, onClose: () -> Unit) {
    if (ask) {
        ResumeChoiceDialog(onDismiss = onClose, onConfirm = { choice -> onResume(choice); onClose() })
    } else {
        androidx.compose.runtime.LaunchedEffect(Unit) { onResume(false); onClose() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(count: Int, onClose: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, onAddToGroup: () -> Unit) {
    androidx.compose.material3.TopAppBar(
        title = { Text(androidx.compose.ui.res.pluralStringResource(R.plurals.selection_count, count, count)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.selection_close))
            }
        },
        actions = {
            IconButton(onClick = onPause) {
                Icon(Icons.Default.PauseCircle, contentDescription = stringResource(R.string.pause_action))
            }
            IconButton(onClick = onResume) {
                Icon(Icons.Default.PlayCircle, contentDescription = stringResource(R.string.resume_content_desc))
            }
            IconButton(onClick = onAddToGroup) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.treatment_group_add_to))
            }
        }
    )
}

/** Kartın ayrıntısında ilacın ara dönemleri (askı, grup, arşiv), en yenisi başta. */
@Composable
fun PauseHistory(pauses: List<com.gokcank.curalis.domain.model.MedicationPause>) {
    if (pauses.isEmpty()) return
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            stringResource(R.string.pause_history_title),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { heading() }
        )
        pauses.take(MAX_PAUSE_HISTORY).forEach { pause ->
            val reason = stringResource(
                when (pause.reason) {
                    com.gokcank.curalis.domain.model.PauseReason.SUSPENDED -> R.string.pause_reason_suspended
                    com.gokcank.curalis.domain.model.PauseReason.GROUP -> R.string.pause_reason_group
                    com.gokcank.curalis.domain.model.PauseReason.ARCHIVED -> R.string.pause_reason_archived
                }
            )
            val start = dateFormat.format(Date(pause.startMillis))
            Text(
                pause.endMillis?.let { stringResource(R.string.pause_history_item, start, dateFormat.format(Date(it)), reason) }
                    ?: stringResource(R.string.pause_history_open, start, reason),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private const val MAX_PAUSE_HISTORY = 5
