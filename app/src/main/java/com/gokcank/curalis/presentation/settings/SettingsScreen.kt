package com.gokcank.curalis.presentation.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.gokcank.curalis.core.timeline.TimelinePreferences
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToNotificationSettings: () -> Unit = {},
    onNavigateToAppLockSettings: () -> Unit = {},
    onNavigateToHelpCenter: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), color = MaterialTheme.colorScheme.primary) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        val themeMode by viewModel.themeMode.collectAsState()
        val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
        val timelineSlotBounds by viewModel.timelineSlotBounds.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.appearance),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.theme_mode), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.theme_mode_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.padding(vertical = 4.dp))

                val themeChipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                        label = { Text(stringResource(R.string.theme_light)) },
                        colors = themeChipColors,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                        label = { Text(stringResource(R.string.theme_dark)) },
                        colors = themeChipColors,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.AMOLED,
                        onClick = { viewModel.setThemeMode(ThemeMode.AMOLED) },
                        label = { Text(stringResource(R.string.theme_amoled)) },
                        colors = themeChipColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            // Language Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.language), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.language_desc), 
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                var expanded by remember { mutableStateOf(false) }
                val currentLocales = AppCompatDelegate.getApplicationLocales()
                // Kullanıcı elle bir dil seçmediyse (uygulama sistem diline göre
                // otomatik açılıyorsa) bu liste boş döner — bu durumda butonda
                // sanki "Türkçe seçili" gibi yanıltıcı bir isim göstermek yerine
                // sistem dilini takip ettiğimizi belirten nötr bir etiket gösterilir.
                val currentLangName = when {
                    currentLocales.isEmpty -> stringResource(R.string.language_system_default)
                    currentLocales.toLanguageTags().contains("en") -> "English"
                    else -> "Türkçe"
                }

                Box {
                    Button(
                        onClick = { expanded = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(currentLangName)
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.language_system_default)) },
                            onClick = {
                                expanded = false
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Türkçe") },
                            onClick = {
                                expanded = false
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("tr"))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("English") },
                            onClick = {
                                expanded = false
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = stringResource(R.string.notifications_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.notification_settings_row_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.notification_settings_row_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val onNavigateToNotificationSettingsDesc = stringResource(R.string.manage_target_desc, stringResource(R.string.notification_settings_row_title))
                Button(
                    onClick = onNavigateToNotificationSettings,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(
                        stringResource(R.string.manage_button),
                        // Ekran okuyucu yalnızca "Yönet" demesin; neyin yönetildiğini de söylesin.
                        modifier = Modifier.clearAndSetSemantics { contentDescription = onNavigateToNotificationSettingsDesc }
                    )
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = stringResource(R.string.timeline_slots_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                stringResource(R.string.timeline_slots_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.padding(vertical = 8.dp))
            TimelineSlotDropdown(
                label = stringResource(R.string.morning_start_label),
                selectedHour = timelineSlotBounds.morningStartHour,
                options = TimelinePreferences.MORNING_START_OPTIONS,
                onSelect = viewModel::setMorningStartHour
            )
            Spacer(modifier = Modifier.padding(vertical = 6.dp))
            TimelineSlotDropdown(
                label = stringResource(R.string.afternoon_start_label),
                selectedHour = timelineSlotBounds.afternoonStartHour,
                options = TimelinePreferences.AFTERNOON_START_OPTIONS,
                onSelect = viewModel::setAfternoonStartHour
            )
            Spacer(modifier = Modifier.padding(vertical = 6.dp))
            TimelineSlotDropdown(
                label = stringResource(R.string.evening_start_label),
                selectedHour = timelineSlotBounds.eveningStartHour,
                options = TimelinePreferences.EVENING_START_OPTIONS,
                onSelect = viewModel::setEveningStartHour
            )

            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = stringResource(R.string.security),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_lock), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(
                            if (isAppLockEnabled) R.string.app_lock_status_on
                            else R.string.app_lock_status_off
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val onNavigateToAppLockSettingsDesc = stringResource(R.string.manage_target_desc, stringResource(R.string.app_lock))
                Button(
                    onClick = onNavigateToAppLockSettings,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(
                        stringResource(R.string.app_lock_manage),
                        // Ekran okuyucu yalnızca "Yönet" demesin; neyin yönetildiğini de söylesin.
                        modifier = Modifier.clearAndSetSemantics { contentDescription = onNavigateToAppLockSettingsDesc }
                    )
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = stringResource(R.string.data_management_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.backup_restore_row_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.backup_restore_row_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val onNavigateToBackupDesc = stringResource(R.string.manage_target_desc, stringResource(R.string.backup_restore_row_title))
                Button(
                    onClick = onNavigateToBackup,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(
                        stringResource(R.string.manage_button),
                        // Ekran okuyucu yalnızca "Yönet" demesin; neyin yönetildiğini de söylesin.
                        modifier = Modifier.clearAndSetSemantics { contentDescription = onNavigateToBackupDesc }
                    )
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.google_drive_backup_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                text = stringResource(R.string.support_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.help_center_row_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.help_center_row_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val onNavigateToHelpCenterDesc = stringResource(R.string.view_target_desc, stringResource(R.string.help_center_row_title))
                Button(
                    onClick = onNavigateToHelpCenter,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.view_button),
                        // Ekran okuyucu yalnızca "Yönet" demesin; neyin yönetildiğini de söylesin.
                        modifier = Modifier.clearAndSetSemantics { contentDescription = onNavigateToHelpCenterDesc }
                    )
                }
            }

            // Hakkında, ADR-016 ile kaldırılan ana ekranın üst çubuğundan buraya taşındı.
            Spacer(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.about), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.about_row_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val onNavigateToAboutDesc = stringResource(R.string.view_target_desc, stringResource(R.string.about))
                Button(
                    onClick = onNavigateToAbout,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.view_button),
                        modifier = Modifier.clearAndSetSemantics { contentDescription = onNavigateToAboutDesc }
                    )
                }
            }
        }
    }
}

/**
 * Zaman çizelgesi diliminin başlangıç saatini seçen açılır menü. Önceden her saat ayrı
 * bir düğmeydi; altı seçenekli akşam satırında düğmeler daralıp saatler ikiye bölünüyordu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimelineSlotDropdown(
    label: String,
    selectedHour: Int,
    options: List<Int>,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    fun format(hour: Int) = String.format(java.util.Locale.US, "%02d:00", hour)

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = format(selectedHour),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { hour ->
                DropdownMenuItem(
                    text = { Text(format(hour)) },
                    onClick = {
                        onSelect(hour)
                        expanded = false
                    }
                )
            }
        }
    }
}
