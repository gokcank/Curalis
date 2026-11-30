package com.gokcank.curalis.presentation.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sick
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.presentation.vital.displayNameRes
import com.gokcank.curalis.presentation.vital.valueText
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.SectionAccentAppointments
import com.gokcank.curalis.core.theme.SectionAccentDoctors
import com.gokcank.curalis.core.theme.SectionAccentNotes
import com.gokcank.curalis.core.theme.SectionAccentSymptoms
import com.gokcank.curalis.core.theme.SectionAccentVitals
import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors

/**
 * Sağlık sekmesi (ADR-016): ölçümler, semptomlar, notlar, randevular ve doktorlar tek listede.
 * Bölüm renkleri yalnızca simgelerde vurgu olarak kullanılır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthHubScreen(
    onNavigateToVitals: () -> Unit,
    onNavigateToSymptoms: () -> Unit,
    onNavigateToDailyNotes: () -> Unit,
    onNavigateToAppointments: () -> Unit,
    onNavigateToDoctors: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HealthHubViewModel = hiltViewModel()
) {
    val nextAppointment by viewModel.nextAppointment.collectAsState()
    val latestVital by viewModel.latestVital.collectAsState()
    val sections = listOf(
        HealthSection(R.string.dashboard_title_vitals, R.string.health_vitals_desc, Icons.Default.Favorite, SectionAccentVitals, onNavigateToVitals),
        HealthSection(R.string.dashboard_title_symptoms, R.string.health_symptoms_desc, Icons.Default.Sick, SectionAccentSymptoms, onNavigateToSymptoms),
        HealthSection(R.string.dashboard_title_daily_notes, R.string.health_notes_desc, Icons.AutoMirrored.Filled.MenuBook, SectionAccentNotes, onNavigateToDailyNotes),
        HealthSection(R.string.dashboard_title_appointments, R.string.health_appointments_desc, Icons.Default.DateRange, SectionAccentAppointments, onNavigateToAppointments),
        HealthSection(R.string.dashboard_title_doctors, R.string.health_doctors_desc, Icons.Default.Person, SectionAccentDoctors, onNavigateToDoctors)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_health), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Özet: yalnızca kayıt varsa görünür; dokununca ilgili liste açılır.
            nextAppointment?.let { appointment ->
                SummaryCard(
                    label = stringResource(R.string.health_next_appointment),
                    title = appointment.title,
                    detail = dateTimeText(appointment.timeInMillis),
                    icon = Icons.Default.DateRange,
                    accent = SectionAccentAppointments,
                    onClick = onNavigateToAppointments
                )
            }
            latestVital?.let { vital ->
                SummaryCard(
                    label = stringResource(R.string.health_last_measurement),
                    title = "${stringResource(vital.type.displayNameRes())}: ${vital.valueText()}",
                    detail = dateTimeText(vital.timeInMillis),
                    icon = Icons.Default.Favorite,
                    accent = SectionAccentVitals,
                    onClick = onNavigateToVitals
                )
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = contentCardColors(),
                border = contentCardBorder()
            ) {
                sections.forEachIndexed { index, section ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 72.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    HealthSectionRow(section)
                }
            }
        }
    }
}

private data class HealthSection(
    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun HealthSectionRow(section: HealthSection) {
    Surface(
        onClick = section.onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Bölüm adı yanında yazdığı için simge ekran okuyucuya ayrıca okunmaz.
            Surface(shape = CircleShape, color = section.accent.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(section.icon, contentDescription = null, tint = section.accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(section.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(section.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun dateTimeText(millis: Long): String {
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    return format.format(Date(millis))
}

/** Özet kartı: küçük başlık, kaydın kendisi ve tarihi; satırın tamamı dokunulabilir. */
@Composable
private fun SummaryCard(
    label: String,
    title: String,
    detail: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
