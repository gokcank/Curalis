package com.gokcank.curalis.presentation.calendar

import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.LocalCuralisColors
import com.gokcank.curalis.presentation.components.EmptyState
import com.gokcank.curalis.presentation.components.MedicationBadge
import com.gokcank.curalis.presentation.components.ReminderStateBadge
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

/**
 * Geçmiş sekmesinin "Takvim" bölümü (ADR-016): ay takvimi ve seçilen günün dozları. Takvim ve
 * gün listesi birlikte kayar; büyük yazıda da günün dozlarına ulaşılabilir.
 */
@Composable
fun CalendarTab(viewModel: AdherenceCalendarViewModel = hiltViewModel()) {
    val currentYearMonth by viewModel.currentYearMonth.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dayStatusMap by viewModel.dayStatusMap.collectAsState()
    val selectedDayReminders by viewModel.selectedDayReminders.collectAsState()
    val displayLocale = LocalConfiguration.current.locales[0]

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = contentCardColors(),
                border = contentCardBorder()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    MonthNavigationHeader(
                        currentYearMonth = currentYearMonth,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DaysOfWeekHeader()
                    Spacer(modifier = Modifier.height(6.dp))
                    CalendarGrid(
                        currentYearMonth = currentYearMonth,
                        selectedDate = selectedDate,
                        dayStatusMap = dayStatusMap,
                        onDateSelected = viewModel::onDateSelected
                    )
                }
            }
        }
        item {
            Text(
                text = stringResource(
                    R.string.selected_day_dose_records_header,
                    selectedDate.dayOfMonth,
                    selectedDate.month.getDisplayName(TextStyle.FULL, displayLocale),
                    selectedDate.year
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
        }
        if (selectedDayReminders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.EventBusy,
                    title = stringResource(R.string.no_dose_records_title),
                    description = stringResource(R.string.no_dose_records_desc)
                )
            }
        } else {
            items(selectedDayReminders, key = { it.reminder.id }) { item ->
                DailyReminderCard(item = item)
            }
        }
    }
}

@Composable
fun MonthNavigationHeader(
    currentYearMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPreviousMonth) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_month_desc))
        }

        val displayLocale = LocalConfiguration.current.locales[0]
        val monthName = currentYearMonth.month.getDisplayName(TextStyle.FULL, displayLocale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(displayLocale) else it.toString() }
        Text(
            text = stringResource(R.string.calendar_month_year_header, monthName, currentYearMonth.year),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        IconButton(onClick = onNextMonth) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_month_desc))
        }
    }
}

@Composable
fun DaysOfWeekHeader() {
    val daysOfWeek = androidx.compose.ui.res.stringArrayResource(R.array.weekday_short_names).toList()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        daysOfWeek.forEach { day ->
            Text(
                text = day,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CalendarGrid(
    currentYearMonth: YearMonth,
    selectedDate: LocalDate,
    dayStatusMap: Map<LocalDate, DayAdherenceStatus>,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstDayOfMonth = LocalDate.of(currentYearMonth.year, currentYearMonth.monthValue, 1)
    val paddingDays = firstDayOfMonth.dayOfWeek.value - 1 // 1=Pzt, 7=Paz
    val gridItems = mutableListOf<LocalDate?>()
    repeat(paddingDays) { gridItems.add(null) }
    for (day in 1..currentYearMonth.lengthOfMonth()) {
        gridItems.add(LocalDate.of(currentYearMonth.year, currentYearMonth.monthValue, day))
    }
    while (gridItems.size % 7 != 0) gridItems.add(null)

    // Haftalar satır satır çizilir (tembel ızgara değil): takvim, günün dozlarıyla aynı kayan
    // listenin içinde durabilsin.
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        gridItems.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (date == null) {
                            Spacer(modifier = Modifier.aspectRatio(1f))
                        } else {
                            CalendarDay(
                                date = date,
                                status = dayStatusMap[date] ?: DayAdherenceStatus.FUTURE,
                                isSelected = date == selectedDate,
                                onClick = { onDateSelected(date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(date: LocalDate, status: DayAdherenceStatus, isSelected: Boolean, onClick: () -> Unit) {
    val semantic = LocalCuralisColors.current
    // Renk tek başına bilgi taşımaz (design-system.md "Color Independence"):
    // her durum ayrıca bir işaret ve içerik açıklamasıyla birlikte gelir.
    val (bgColor, textColor) = when (status) {
        DayAdherenceStatus.PERFECT -> semantic.successContainer to semantic.onSuccessContainer
        DayAdherenceStatus.PARTIAL -> semantic.warningContainer to semantic.onWarningContainer
        DayAdherenceStatus.MISSED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        DayAdherenceStatus.NO_DOSES -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        DayAdherenceStatus.NOT_DUE_YET, DayAdherenceStatus.FUTURE -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusDescription = when (status) {
        DayAdherenceStatus.PERFECT -> stringResource(R.string.day_status_all_taken)
        DayAdherenceStatus.PARTIAL -> stringResource(R.string.day_status_partial)
        DayAdherenceStatus.MISSED -> stringResource(R.string.day_status_missed)
        DayAdherenceStatus.NO_DOSES -> stringResource(R.string.day_status_no_doses)
        DayAdherenceStatus.NOT_DUE_YET -> stringResource(R.string.day_status_not_due_yet)
        DayAdherenceStatus.FUTURE -> stringResource(R.string.day_status_future)
    }
    val dayContentDescription = stringResource(R.string.calendar_day_content_desc, date.dayOfMonth, statusDescription)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else bgColor,
                shape = CircleShape
            )
            .then(
                // Henüz değerlendirilmemiş gün (gelecek ya da saati gelmemiş bugün) yalnızca çerçeveyle.
                if ((status == DayAdherenceStatus.FUTURE || status == DayAdherenceStatus.NOT_DUE_YET) && !isSelected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                } else Modifier
            )
            .clickable(onClick = onClick)
            // Gün sayısı açıklamada zaten var; içteki sayı ayrıca okunmasın.
            // Seçili gün "seçili" olarak duyulur.
            .clearAndSetSemantics {
                contentDescription = dayContentDescription
                selected = isSelected
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal),
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else textColor
        )
    }
}

/**
 * Seçilen günün bir dozu, Bugün ekranındaki satırlarla aynı düzende: ilacın rengi ve şekli, adı,
 * saati ve durumu. Ekran okuyucu satırı tek seferde okur.
 */
@Composable
fun DailyReminderCard(item: DailyReminderItem) {
    Card(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(), border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MedicationBadge(medication = item.medication, size = 40)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.medicationName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                val formattedTime = timeFormat.format(Date(item.reminder.timeInMillis))
                val dosageSuffix = item.dosageInfo.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                Text(
                    text = stringResource(R.string.time_at_label, formattedTime, dosageSuffix),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            ReminderStateBadge(state = item.reminder.state, isLate = item.isLate)
        }
    }
}
