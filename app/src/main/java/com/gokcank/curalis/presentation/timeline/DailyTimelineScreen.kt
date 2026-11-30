package com.gokcank.curalis.presentation.timeline

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.SectionAccentAppointments
import com.gokcank.curalis.core.theme.SectionAccentMedications
import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import com.gokcank.curalis.domain.model.Appointment
import com.gokcank.curalis.domain.model.MedicationForm
import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import com.gokcank.curalis.presentation.components.DoseTakenTimeDialog
import com.gokcank.curalis.presentation.components.EmptyState
import com.gokcank.curalis.presentation.components.ReminderStateBadge
import com.gokcank.curalis.presentation.components.RescheduleDoseDialog
import com.gokcank.curalis.presentation.components.SkipReasonDialog
import com.gokcank.curalis.presentation.components.shapeIcon
import com.gokcank.curalis.presentation.today.RefreshTodayStatusOnResume
import com.gokcank.curalis.presentation.today.ReminderHealthBanner
import com.gokcank.curalis.presentation.today.TimeZoneChangeDialog
import com.gokcank.curalis.presentation.today.TodayStatusViewModel
import com.gokcank.curalis.presentation.today.TodayStreakAndAdherence
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * Bugün sekmesi (ADR-016): günün özeti, sıradaki doz, sabah/öğle/akşam altında tek satırlık
 * dozlar. Doza dokununca işlemleri bir alt pencerede açılır; kuralları önceki zaman çizelgesiyle
 * aynıdır (alınma saati sorulur, atlama nedeni sorulur, geri alma yalnızca alınmış dozda).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTimelineScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToTroubleshooting: () -> Unit,
    onNavigateToAppointments: () -> Unit,
    viewModel: DailyTimelineViewModel = hiltViewModel(),
    statusViewModel: TodayStatusViewModel = hiltViewModel()
) {
    val reminderHealth by statusViewModel.reminderHealth.collectAsState()
    val timeZoneChangeDialog by statusViewModel.timeZoneChangeDialog.collectAsState()
    val streakDays by statusViewModel.streakDays.collectAsState()
    val monthlyAdherence by statusViewModel.monthlyAdherencePercentage.collectAsState()
    val todayAppointments by statusViewModel.todayAppointments.collectAsState()
    val groupedTimelineItems by viewModel.groupedTimelineItems.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }
    var sheetItem by remember { mutableStateOf<TimelineItem?>(null) }
    var pendingSkipReminder by remember { mutableStateOf<Reminder?>(null) }
    var pendingTakeReminder by remember { mutableStateOf<Reminder?>(null) }
    var pendingRescheduleReminder by remember { mutableStateOf<Reminder?>(null) }
    var showBulkSkipDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    RefreshTodayStatusOnResume(onResume = statusViewModel::refresh)

    // Bugün sekmesi uygulamanın ilk ekranıdır (ADR-016): geri tuşu çıkışı sorar.
    BackHandler { showExitDialog = true }

    val allItems = remember(groupedTimelineItems) {
        groupedTimelineItems.values.flatten().sortedBy { it.reminder.effectiveTimeMillis }
    }
    val hasPendingDoses = allItems.any { it.reminder.state.isPending }
    val isToday = selectedDate == LocalDate.now()
    val summary = daySummary(allItems)
    val next = if (isToday) nextDose(allItems) else null

    val displayLocale = LocalConfiguration.current.locales[0]
    val dateLine = remember(selectedDate, displayLocale) {
        selectedDate.format(DateTimeFormatter.ofPattern("d MMMM EEEE", displayLocale))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isToday) stringResource(R.string.tab_today) else dateLine,
                            fontWeight = FontWeight.Bold
                        )
                        if (isToday) {
                            Text(
                                text = dateLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (hasPendingDoses) {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_actions_desc))
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.take_all_button)) },
                                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                    onClick = { showMenu = false; viewModel.takeAllPending() }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.skip_all_button)) },
                                    leadingIcon = { Icon(Icons.Outlined.RemoveCircle, contentDescription = null) },
                                    onClick = { showMenu = false; showBulkSkipDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.snooze_all_button)) },
                                    leadingIcon = { Icon(Icons.Default.Snooze, contentDescription = null) },
                                    onClick = { showMenu = false; viewModel.snoozeAllPending() }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (reminderHealth.hasIssues) {
                item(key = "health") {
                    ReminderHealthBanner(report = reminderHealth, onClick = onNavigateToTroubleshooting)
                }
            }

            item(key = "summary") {
                DaySummaryCard(
                    summary = summary,
                    isToday = isToday,
                    streakDays = streakDays,
                    monthlyAdherence = monthlyAdherence
                )
            }

            item(key = "week") {
                val weekStart = remember(selectedDate) {
                    selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
                }
                val weekDates = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
                WeeklyStrip(
                    weekDates = weekDates,
                    selectedDate = selectedDate,
                    onDateSelected = { viewModel.selectDate(it) },
                    onPreviousWeek = { viewModel.selectDate(selectedDate.minusWeeks(1)) },
                    onNextWeek = { viewModel.selectDate(selectedDate.plusWeeks(1)) }
                )
            }

            next?.let { nextItem ->
                item(key = "next") {
                    NextDoseCard(
                        item = nextItem,
                        onTake = { pendingTakeReminder = nextItem.reminder },
                        onSnooze = { viewModel.snoozeDose(nextItem.reminder) },
                        onOpen = { sheetItem = nextItem }
                    )
                }
            }

            if (isToday) {
                items(todayAppointments, key = { "appt-" + it.id }) { appointment ->
                    TodayAppointmentRow(appointment = appointment, onClick = onNavigateToAppointments)
                }
            }

            if (allItems.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Default.EventAvailable,
                        title = stringResource(R.string.no_doses_today_title),
                        description = stringResource(R.string.no_doses_today_desc)
                    )
                }
            } else {
                TimeSlot.entries.forEach { slot ->
                    val itemsInSlot = groupedTimelineItems[slot].orEmpty()
                        .sortedBy { it.reminder.effectiveTimeMillis }
                    if (itemsInSlot.isNotEmpty()) {
                        item(key = "slot-" + slot.name) {
                            TimeSlotHeader(slot = slot, bounds = viewModel.slotBounds.getValue(slot))
                        }
                        items(itemsInSlot, key = { it.reminder.id }) { timelineItem ->
                            DoseRow(
                                item = timelineItem,
                                onClick = { sheetItem = timelineItem },
                                onTakeClick = { pendingTakeReminder = timelineItem.reminder }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.exit_confirmation_title)) },
            text = { Text(stringResource(R.string.exit_confirmation_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    (context as? Activity)?.finish()
                }) {
                    Text(stringResource(R.string.exit), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    timeZoneChangeDialog?.let { state ->
        TimeZoneChangeDialog(state = state, onDismiss = statusViewModel::dismissTimeZoneChange)
    }

    sheetItem?.let { item ->
        // Pencere açıkken doz değişirse (örneğin bildirimden alındıysa) güncel hali gösterilir.
        val current = allItems.firstOrNull { it.reminder.id == item.reminder.id } ?: item
        DoseActionsSheet(
            item = current,
            snoozeMinutes = viewModel.snoozeMinutes,
            onDismiss = { sheetItem = null },
            onTake = { sheetItem = null; pendingTakeReminder = current.reminder },
            onSnooze = { sheetItem = null; viewModel.snoozeDose(current.reminder) },
            onReschedule = { sheetItem = null; pendingRescheduleReminder = current.reminder },
            onSkip = { sheetItem = null; pendingSkipReminder = current.reminder },
            // Alınma saatini düzeltmek de aynı "ne zaman aldınız?" penceresiyle yapılır.
            onEditTakenTime = { sheetItem = null; pendingTakeReminder = current.reminder },
            onUndo = {
                sheetItem = null
                viewModel.acknowledgeDose(current.reminder, ReminderState.SCHEDULED, takenAtMillis = null)
            }
        )
    }

    pendingSkipReminder?.let { reminder ->
        SkipReasonDialog(
            onDismiss = { pendingSkipReminder = null },
            onConfirm = { reason ->
                viewModel.acknowledgeDose(reminder, ReminderState.SKIPPED, reason)
                pendingSkipReminder = null
            }
        )
    }

    pendingRescheduleReminder?.let { reminder ->
        RescheduleDoseDialog(
            initialMillis = reminder.rescheduledToMillis ?: defaultRescheduleMillis(reminder.timeInMillis),
            onDismiss = { pendingRescheduleReminder = null },
            onConfirm = { rescheduledToMillis ->
                viewModel.rescheduleDose(reminder, rescheduledToMillis)
                pendingRescheduleReminder = null
            }
        )
    }

    pendingTakeReminder?.let { reminder ->
        DoseTakenTimeDialog(
            scheduledTimeMillis = reminder.effectiveTimeMillis,
            onDismiss = { pendingTakeReminder = null },
            onConfirm = { takenAtMillis ->
                viewModel.acknowledgeDose(reminder, ReminderState.TAKEN, takenAtMillis = takenAtMillis)
                pendingTakeReminder = null
            }
        )
    }

    if (showBulkSkipDialog) {
        SkipReasonDialog(
            onDismiss = { showBulkSkipDialog = false },
            onConfirm = { reason ->
                viewModel.skipAllPending(reason)
                showBulkSkipDialog = false
            }
        )
    }
}

/** "Bugün 2/5 doz alındı", ince ilerleme çubuğu, seri ve son 30 günün uyumu. */
@Composable
private fun DaySummaryCard(
    summary: DaySummary,
    isToday: Boolean,
    streakDays: Int,
    monthlyAdherence: Int?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (summary.total > 0) {
                Text(
                    // Çoğul biçim toplam doz sayısına göre seçilir ("1 of 1 dose" / "2 of 5 doses").
                    text = if (isToday) pluralStringResource(R.plurals.today_summary_today, summary.total, summary.taken, summary.total)
                    else pluralStringResource(R.plurals.today_summary_day, summary.total, summary.taken, summary.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { summary.taken.toFloat() / summary.total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = SectionAccentMedications,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {}
                )
            }
            TodayStreakAndAdherence(streakDays = streakDays, monthlyAdherencePercentage = monthlyAdherence)
        }
    }
}

/** Sıradaki doz: tek dokunuşla "Aldım" (alınma saati sorulur) ve "Ertele". */
@Composable
private fun NextDoseCard(
    item: TimelineItem,
    onTake: () -> Unit,
    onSnooze: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = BorderStroke(1.dp, SectionAccentMedications.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MedicationBadge(item = item, size = 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.today_next_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SectionAccentMedications
                )
                Text(
                    text = item.medication?.name ?: stringResource(R.string.generic_medication_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = doseTimeLine(item),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Button(onClick = onTake) {
                    Text(stringResource(R.string.took_it_button))
                }
                TextButton(onClick = onSnooze) {
                    Text(stringResource(R.string.snooze_dose_button))
                }
            }
        }
    }
}

/** Bugünkü randevu: tek satır, dokununca randevular açılır. */
@Composable
private fun TodayAppointmentRow(appointment: Appointment, onClick: () -> Unit) {
    val time = remember(appointment.timeInMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(appointment.timeInMillis))
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = SectionAccentAppointments.copy(alpha = 0.14f), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = SectionAccentAppointments, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.today_appointment_row, time, appointment.title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** İlacın kendi rengi ve şekli; rengi okunamayan eski kayıtlar temanın rengini alır. */
@Composable
private fun MedicationBadge(item: TimelineItem, size: Int) {
    val med = item.medication
    val medColor = med?.colorHex?.let { hex -> runCatching { Color(hex.toColorInt()) }.getOrNull() }
    Surface(
        shape = CircleShape,
        color = medColor ?: MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = med?.shapeIcon() ?: MedicationForm.PILL.shapeIcon(),
                contentDescription = null,
                tint = if (medColor != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size((size / 2).dp)
            )
        }
    }
}

/** "Saat 08:00 • 500 mg", alındıysa alınma saati, yeniden planlandıysa yeni zamanı. */
@Composable
private fun doseTimeLine(item: TimelineItem): String {
    val med = item.medication
    val reminder = item.reminder
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayTimeFormat = remember { SimpleDateFormat("d MMM HH:mm", Locale.getDefault()) }
    val formattedTime = timeFormat.format(Date(reminder.timeInMillis))
    val dosageSuffix = med?.dosage?.let { " • $it ${med.unit ?: ""}".trimEnd() } ?: ""
    val takenAtMillis = reminder.takenAtMillis
    val rescheduledTo = reminder.rescheduledToMillis
    return if (reminder.state == ReminderState.TAKEN && takenAtMillis != null) {
        stringResource(R.string.time_at_taken_label, formattedTime, dosageSuffix, timeFormat.format(Date(takenAtMillis)))
    } else if (reminder.state.canReschedule && rescheduledTo != null) {
        // Doz planlanan saatinde kalır, yanında yeni zamanı yazar.
        val newTime = if (isSameDay(rescheduledTo, reminder.timeInMillis)) timeFormat.format(Date(rescheduledTo))
        else dayTimeFormat.format(Date(rescheduledTo))
        stringResource(R.string.time_at_rescheduled_label, formattedTime, dosageSuffix, newTime)
    } else {
        stringResource(R.string.time_at_label, formattedTime, dosageSuffix)
    }
}

/**
 * Tek satırlık doz: renk ve şekil, ad, saat, sağda durum ya da "aldım" düğmesi. Ekran okuyucu
 * ad, saat ve durumu tek seferde okur; "aldım" düğmesi ayrıca odaklanır.
 */
@Composable
private fun DoseRow(item: TimelineItem, onClick: () -> Unit, onTakeClick: () -> Unit) {
    val name = item.medication?.name ?: stringResource(R.string.generic_medication_label)
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(14.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MedicationBadge(item = item, size = 40)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.reminder.isPlacebo) {
                        Spacer(modifier = Modifier.width(6.dp))
                        PlaceboBadge()
                    }
                }
                Text(
                    text = doseTimeLine(item),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (item.reminder.state.canReschedule) {
                OutlinedIconButton(
                    onClick = onTakeClick,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = stringResource(R.string.dose_mark_taken_desc, name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                ReminderStateBadge(state = item.reminder.state, isLate = item.isLate)
            }
        }
    }
}

@Composable
private fun PlaceboBadge() {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
            text = stringResource(R.string.placebo_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Doza dokununca açılan pencere. İşlemler dozun durumuna göre önceki zaman çizelgesi
 * kartındakilerle aynıdır; "Ertele" bildirimdeki ertelemeyle aynı şekilde çalışır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DoseActionsSheet(
    item: TimelineItem,
    snoozeMinutes: Int,
    onDismiss: () -> Unit,
    onTake: () -> Unit,
    onSnooze: () -> Unit,
    onReschedule: () -> Unit,
    onSkip: () -> Unit,
    onEditTakenTime: () -> Unit,
    onUndo: () -> Unit
) {
    val state = item.reminder.state
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedicationBadge(item = item, size = 48)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.medication?.name ?: stringResource(R.string.generic_medication_label),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = doseTimeLine(item),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ReminderStateBadge(state = state, isLate = item.isLate)
            }
            Spacer(modifier = Modifier.height(20.dp))

            if (state.isPending || state.isCorrectable) {
                Button(
                    onClick = onTake,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (state.isCorrectable) stringResource(R.string.actually_took_it_button)
                        else stringResource(R.string.took_it_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (state.canReschedule) {
                SheetActionRow(
                    icon = Icons.Default.Snooze,
                    label = stringResource(R.string.snooze_dose_button),
                    trailing = stringResource(R.string.minutes_short_format, snoozeMinutes),
                    onClick = onSnooze
                )
                SheetActionRow(icon = Icons.Default.Schedule, label = stringResource(R.string.reschedule_dose_button), onClick = onReschedule)
            }
            if (state.isPending) {
                SheetActionRow(icon = Icons.Outlined.RemoveCircle, label = stringResource(R.string.skip_button), onClick = onSkip)
            }
            if (state == ReminderState.TAKEN) {
                SheetActionRow(icon = Icons.Default.Edit, label = stringResource(R.string.edit_taken_time_action), onClick = onEditTakenTime)
                SheetActionRow(icon = Icons.Outlined.Undo, label = stringResource(R.string.undo_button), onClick = onUndo)
            }
        }
    }
}

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, onClick: () -> Unit, trailing: String? = null) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun WeeklyStrip(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPreviousWeek) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_week_desc))
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDates.forEach { date ->
                DayChip(
                    date = date,
                    isSelected = date == selectedDate,
                    isToday = date == LocalDate.now(),
                    onClick = { onDateSelected(date) }
                )
            }
        }
        IconButton(onClick = onNextWeek) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_week_desc))
        }
    }
}

@Composable
fun DayChip(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    // Cihazın kendi dil kütüphanesinden (DayOfWeek.getDisplayName) gelen kısaltma bazı
    // cihaz/dil kombinasyonlarında günün tam adına düşüyor ve dar sabit kutuya sığmayıp
    // harf harf bölünüyordu — ilaç ekleme ekranındaki gibi sabit, garantili kısaltma
    // listesi kullanılır.
    val dayAbbrev = stringArrayResource(R.array.weekday_short_names)[date.dayOfWeek.value - 1]
    // Seçilebilir yüzey: ekran okuyucu hangi günün açık olduğunu ("seçili") okur.
    Surface(
        selected = isSelected,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) SectionAccentMedications else MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick,
        modifier = Modifier.size(width = 40.dp, height = 56.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayAbbrev,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TimeSlotHeader(slot: TimeSlot, bounds: TimeSlotBounds) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = when (slot) {
                TimeSlot.MORNING -> Icons.Outlined.WbTwilight
                TimeSlot.AFTERNOON -> Icons.Outlined.LightMode
                TimeSlot.EVENING -> Icons.Outlined.WbTwilight
                TimeSlot.NIGHT -> Icons.Outlined.DarkMode
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        val slotTitle = when (slot) {
            TimeSlot.MORNING -> stringResource(R.string.timeslot_morning)
            TimeSlot.AFTERNOON -> stringResource(R.string.timeslot_afternoon)
            TimeSlot.EVENING -> stringResource(R.string.timeslot_evening)
            TimeSlot.NIGHT -> stringResource(R.string.timeslot_night)
        }
        Text(slotTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            String.format(Locale.getDefault(), "%02d:00 – %02d:00", bounds.startHour, bounds.endHour),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun isSameDay(a: Long, b: Long): Boolean {
    val ca = java.util.Calendar.getInstance().apply { timeInMillis = a }
    val cb = java.util.Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(java.util.Calendar.YEAR) == cb.get(java.util.Calendar.YEAR) &&
        ca.get(java.util.Calendar.DAY_OF_YEAR) == cb.get(java.util.Calendar.DAY_OF_YEAR)
}

/** Yeniden planlama penceresinin başlangıç değeri: dozun saati ya da şimdi (hangisi sonraysa) + 30 dk, 5 dakikaya yuvarlanmış. */
private fun defaultRescheduleMillis(doseMillis: Long): Long {
    val base = maxOf(doseMillis, System.currentTimeMillis()) + 30 * 60 * 1000L
    val step = 5 * 60 * 1000L
    return ((base + step - 1) / step) * step
}
