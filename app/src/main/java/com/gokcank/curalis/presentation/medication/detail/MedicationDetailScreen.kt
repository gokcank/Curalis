package com.gokcank.curalis.presentation.medication.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.SectionAccentMedications
import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.MealInstruction
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.usecase.FrequencyCalculator
import com.gokcank.curalis.presentation.components.InfoChip
import com.gokcank.curalis.presentation.components.MedicationBadge
import com.gokcank.curalis.presentation.components.ReminderStateBadge
import com.gokcank.curalis.presentation.components.icon
import com.gokcank.curalis.presentation.medication.MedicationStatusChips
import com.gokcank.curalis.presentation.medication.list.DeleteMedicationDialog
import com.gokcank.curalis.presentation.medication.list.EndTreatmentDialog
import com.gokcank.curalis.presentation.medication.list.GroupDialog
import com.gokcank.curalis.presentation.medication.list.GroupDialogHost
import com.gokcank.curalis.presentation.medication.list.MedicationListViewModel
import com.gokcank.curalis.presentation.medication.list.PauseHistory
import com.gokcank.curalis.presentation.medication.list.StockDialog
import com.gokcank.curalis.presentation.medication.rememberFrequencyLabel
import com.gokcank.curalis.presentation.medication.timesLabel
import com.gokcank.curalis.presentation.timeline.effectiveTimeMillis
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * İlaç sayfası (ADR-016): bilgiler, program, stok, gruplar, son dozlar ve işlemler. İlaçlar
 * listesindeki karta dokununca açılır. İşlemler listeyle aynı mantığı kullanır
 * ([MedicationListViewModel]); bu sayfa yalnızca ilacı ve son dozlarını ayrıca okur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationDetailScreen(
    onNavigateBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: MedicationDetailViewModel = hiltViewModel(),
    actions: MedicationListViewModel = hiltViewModel()
) {
    val medication by viewModel.medication.collectAsState()
    val recentDoses by viewModel.recentDoses.collectAsState()
    val groups by actions.groups.collectAsState()
    val membership by actions.membership.collectAsState()
    val pausesByMedication by actions.pausesByMedication.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var groupDialog by remember { mutableStateOf<GroupDialog?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var showStock by remember { mutableStateOf(false) }
    // Arşivleme ya da silme seçildi: işlem bitip ilaç arşive düşünce (ya da silinince) sayfa kapanır.
    // Hemen kapanmaz; işlem bu sayfanın ömrüne bağlıdır ve yarıda kesilmemeli.
    var closing by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        actions.errorFlow.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(closing, medication) {
        val med = medication
        if (closing && (med == null || med.isArchived)) {
            closing = false // ilaç akışı yeniden yayınlasa da sayfa bir kez kapanır
            onNavigateBack()
        }
    }

    GroupDialogHost(
        dialog = groupDialog,
        groups = groups,
        viewModel = actions,
        onShow = { groupDialog = it },
        onClose = { groupDialog = null }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.medication_detail_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    medication?.takeIf { !it.isArchived }?.let { med ->
                        TextButton(onClick = { onEdit(med.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.edit_short))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        val med = medication ?: run {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding))
            return@Scaffold
        }
        val medicationGroups = membership[med.id].orEmpty().mapNotNull { id -> groups.find { it.id == id } }
        val pauses = pausesByMedication[med.id].orEmpty()

        med.let {
            if (showDelete) DeleteMedicationDialog(
                medication = it,
                onArchive = { showDelete = false; closing = true; actions.archiveMedication(it) },
                onDeleteAll = { showDelete = false; closing = true; actions.deleteMedication(it) },
                onDismiss = { showDelete = false }
            )
            if (showEnd) EndTreatmentDialog(
                medication = it,
                onConfirm = { showEnd = false; closing = true; actions.archiveMedication(it) },
                onDismiss = { showEnd = false }
            )
            if (showStock) StockDialog(
                medication = it,
                onAddBox = { showStock = false; actions.addStockBox(it) },
                onSetStock = { value -> showStock = false; actions.setStock(it, value) },
                onDismiss = { showStock = false }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeaderCard(
                medication = med,
                pausedGroupNames = medicationGroups.filter { it.isPaused }.map { it.name },
                plannedResumeMillis = pauses
                    .firstOrNull { it.reason == PauseReason.SUSPENDED && it.endMillis == null }
                    ?.plannedEndMillis,
                onTakeNow = { actions.takeDose(med.id) }
            )
            ScheduleCard(med, pauses)
            if (med.currentStock != null) {
                StockCard(med, onAddBox = { actions.addStockBox(med) }, onChangeStock = { showStock = true })
            }
            if (!med.isArchived) {
                GroupsCard(
                    groups = medicationGroups,
                    onAddToGroup = { groupDialog = GroupDialog.PickGroup(setOf(med.id)) },
                    onRemove = { group -> actions.removeFromGroup(group.id, med.id, continueWhereStopped = false) }
                )
            }
            RecentDosesCard(recentDoses)
            med.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                SectionCard(title = stringResource(R.string.notes_label), icon = Icons.Default.EditNote) {
                    Text(notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (!med.isArchived) {
                ActionsCard(
                    medication = med,
                    onToggleSuspend = {
                        groupDialog = if (med.manuallySuspended) GroupDialog.ResumeMeds(setOf(med.id))
                        else GroupDialog.PauseMeds(setOf(med.id))
                    },
                    onEndTreatment = { showEnd = true },
                    onDelete = { showDelete = true }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/** Başlıklı beyaz kart; başlık ekran okuyucuda başlık olarak duyurulur. */
@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = SectionAccentMedications, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderCard(
    medication: Medication,
    pausedGroupNames: List<String>,
    plannedResumeMillis: Long?,
    onTakeNow: () -> Unit
) {
    val isEnglish = LocalConfiguration.current.locales[0].language == Locale.ENGLISH.language
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MedicationBadge(medication = medication, size = 64)
            Text(
                medication.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            val dosage = listOfNotNull(medication.dosage, medication.unit).joinToString(" ")
            val subtitle = listOfNotNull(
                medication.activeIngredient?.takeIf { it.isNotBlank() },
                dosage.takeIf { it.isNotBlank() },
                if (isEnglish) medication.formType.displayNameEn else medication.formType.displayNameTr
            ).joinToString(" · ")
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            InfoChip(
                icon = if (medication.isVerifiedSource) Icons.Default.Verified else Icons.Default.Edit,
                text = stringResource(if (medication.isVerifiedSource) R.string.verified_source_desc else R.string.manually_entered_desc),
                containerColor = if (medication.isVerifiedSource) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (medication.isVerifiedSource) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            MedicationStatusChips(medication, pausedGroupNames, plannedResumeMillis)
            if (medication.frequencyType == FrequencyType.AS_NEEDED && !medication.isArchived) {
                Button(onClick = onTakeNow, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.take_now_content_desc))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleCard(medication: Medication, pauses: List<com.gokcank.curalis.domain.model.MedicationPause>) {
    val isEnglish = LocalConfiguration.current.locales[0].language == Locale.ENGLISH.language
    val frequencyLabel = rememberFrequencyLabel()
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    SectionCard(
        title = stringResource(R.string.medication_detail_schedule),
        icon = Icons.Default.Event,
        trailing = {
            InfoChip(
                icon = Icons.Default.Event,
                text = frequencyLabel(medication),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    ) {
        val times = timesLabel(medication)
        if (times.isNotEmpty()) {
            DetailLine(Icons.Default.Schedule, stringResource(R.string.medication_detail_times, times))
        }
        if (medication.mealInstruction != MealInstruction.DOES_NOT_MATTER) {
            DetailLine(
                medication.mealInstruction.icon(),
                if (isEnglish) medication.mealInstruction.displayNameEn else medication.mealInstruction.displayNameTr
            )
        }
        DetailLine(Icons.Default.Event, stringResource(R.string.medication_detail_start, dateFormat.format(Date(medication.startDate))))
        val remainingDays = FrequencyCalculator.remainingTreatmentDays(medication)
        if (remainingDays != null && remainingDays > 0) {
            DetailLine(Icons.Default.Flag, stringResource(R.string.treatment_days_remaining_chip, remainingDays))
        }
        medication.expiryDate?.let {
            DetailLine(Icons.Default.Inventory2, stringResource(R.string.medication_detail_expiry, dateFormat.format(Date(it))))
        }
        PauseHistory(pauses)
    }
}

@Composable
private fun DetailLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StockCard(medication: Medication, onAddBox: () -> Unit, onChangeStock: () -> Unit) {
    SectionCard(title = stringResource(R.string.medication_detail_stock), icon = Icons.Default.Inventory2) {
        Text(
            stringResource(R.string.stock_current, medication.currentStock ?: 0),
            style = MaterialTheme.typography.titleMedium
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            medication.initialStock?.takeIf { it > 0 }?.let { box ->
                FilledTonalButton(onClick = onAddBox) { Text(stringResource(R.string.stock_add_box, box)) }
            }
            OutlinedButton(onClick = onChangeStock) { Text(stringResource(R.string.stock_change_action)) }
        }
    }
}

@Composable
private fun GroupsCard(groups: List<TreatmentGroup>, onAddToGroup: () -> Unit, onRemove: (TreatmentGroup) -> Unit) {
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    SectionCard(
        title = stringResource(R.string.medication_detail_groups),
        icon = Icons.Default.Folder,
        trailing = { TextButton(onClick = onAddToGroup) { Text(stringResource(R.string.treatment_group_add_to)) } }
    ) {
        if (groups.isEmpty()) {
            Text(
                stringResource(R.string.medication_detail_no_groups),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        groups.forEach { group ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.name, style = MaterialTheme.typography.bodyLarge)
                    if (group.isPaused) {
                        Text(
                            group.plannedResumeMillis?.let { stringResource(R.string.treatment_group_paused_until, dateFormat.format(Date(it))) }
                                ?: stringResource(R.string.treatment_group_paused),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = { onRemove(group) }) { Text(stringResource(R.string.treatment_group_remove_member)) }
            }
        }
    }
}

@Composable
private fun RecentDosesCard(doses: List<RecentDose>) {
    val format = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
    SectionCard(title = stringResource(R.string.medication_detail_recent_doses), icon = Icons.Default.History) {
        if (doses.isEmpty()) {
            Text(
                stringResource(R.string.medication_detail_no_doses),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        doses.forEachIndexed { index, dose ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    format.format(Date(dose.reminder.effectiveTimeMillis)),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                ReminderStateBadge(state = dose.reminder.state, isLate = dose.isLate)
            }
        }
    }
}

@Composable
private fun ActionsCard(
    medication: Medication,
    onToggleSuspend: () -> Unit,
    onEndTreatment: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        if (medication.manuallySuspended) {
            ActionRow(Icons.Default.PlayCircle, stringResource(R.string.resume_content_desc), stringResource(R.string.medication_action_resume_desc), onClick = onToggleSuspend)
        } else {
            ActionRow(Icons.Default.PauseCircle, stringResource(R.string.suspend_content_desc), stringResource(R.string.medication_action_pause_desc), onClick = onToggleSuspend)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ActionRow(Icons.Default.Flag, stringResource(R.string.end_treatment_action), stringResource(R.string.medication_action_end_desc), onClick = onEndTreatment)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ActionRow(
            Icons.Default.Delete,
            stringResource(R.string.delete_medication_title),
            stringResource(R.string.medication_action_delete_desc),
            color = MaterialTheme.colorScheme.error,
            onClick = onDelete
        )
    }
}

/** Satırın tamamı dokunulabilir işlem: simge, ad, kısa açıklama, sağda ok. */
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = color)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
