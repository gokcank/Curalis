package com.gokcank.curalis.presentation.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.ThemeMode
import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import com.gokcank.curalis.core.timeline.TimelinePreferences

/**
 * Ayarlar (ADR-016): bölümler beyaz kartlarda; açılan her ayarın satırının tamamı dokunulabilir ve
 * sağda ok taşır ("Yönet" düğmeleri kalktı). Ayar ekranları vurgu olarak colorScheme.primary kullanır.
 */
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
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        val themeMode by viewModel.themeMode.collectAsState()
        val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
        val timelineSlotBounds by viewModel.timelineSlotBounds.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle(stringResource(R.string.appearance))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    RowHeader(Icons.Default.Palette, stringResource(R.string.theme_mode), stringResource(R.string.theme_mode_desc))
                    Spacer(modifier = Modifier.heightIn(min = 12.dp))
                    val themes = listOf(
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                        ThemeMode.AMOLED to R.string.theme_amoled
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themes.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = themes.size)
                            ) { Text(stringResource(label)) }
                        }
                    }
                }
                RowDivider()
                LanguageRow()
            }

            SectionTitle(stringResource(R.string.notifications_section_title))
            SettingsCard {
                NavigationRow(
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.notification_settings_row_title),
                    description = stringResource(R.string.notification_settings_row_desc),
                    onClick = onNavigateToNotificationSettings
                )
            }

            SectionTitle(stringResource(R.string.timeline_slots_title))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RowHeader(Icons.Default.Schedule, null, stringResource(R.string.timeline_slots_desc))
                    TimelineSlotDropdown(
                        label = stringResource(R.string.morning_start_label),
                        selectedHour = timelineSlotBounds.morningStartHour,
                        options = TimelinePreferences.MORNING_START_OPTIONS,
                        onSelect = viewModel::setMorningStartHour
                    )
                    TimelineSlotDropdown(
                        label = stringResource(R.string.afternoon_start_label),
                        selectedHour = timelineSlotBounds.afternoonStartHour,
                        options = TimelinePreferences.AFTERNOON_START_OPTIONS,
                        onSelect = viewModel::setAfternoonStartHour
                    )
                    TimelineSlotDropdown(
                        label = stringResource(R.string.evening_start_label),
                        selectedHour = timelineSlotBounds.eveningStartHour,
                        options = TimelinePreferences.EVENING_START_OPTIONS,
                        onSelect = viewModel::setEveningStartHour
                    )
                }
            }

            SectionTitle(stringResource(R.string.security))
            SettingsCard {
                NavigationRow(
                    icon = Icons.Default.Lock,
                    title = stringResource(R.string.app_lock),
                    description = stringResource(if (isAppLockEnabled) R.string.app_lock_status_on else R.string.app_lock_status_off),
                    onClick = onNavigateToAppLockSettings
                )
            }

            SectionTitle(stringResource(R.string.data_management_title))
            SettingsCard {
                NavigationRow(
                    icon = Icons.Default.CloudUpload,
                    title = stringResource(R.string.backup_restore_row_title),
                    description = stringResource(R.string.backup_restore_row_desc),
                    onClick = onNavigateToBackup
                )
                Text(
                    text = stringResource(R.string.google_drive_backup_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 16.dp)
                )
            }

            SectionTitle(stringResource(R.string.support_section_title))
            SettingsCard {
                NavigationRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    title = stringResource(R.string.help_center_row_title),
                    description = stringResource(R.string.help_center_row_desc),
                    onClick = onNavigateToHelpCenter
                )
                RowDivider()
                // Hakkında, ADR-016 ile kaldırılan ana ekranın üst çubuğundan buraya taşındı.
                NavigationRow(
                    icon = Icons.Default.Info,
                    title = stringResource(R.string.about),
                    description = stringResource(R.string.about_row_desc),
                    onClick = onNavigateToAbout
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp).semantics { heading() }
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(),
        border = contentCardBorder()
    ) { content() }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/** Simge, başlık (bölüm başlığıyla aynıysa yok) ve açıklama; satır içi ayarların (tema, zaman dilimleri) başlığı. */
@Composable
private fun RowHeader(icon: ImageVector, title: String?, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            title?.let { Text(it, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold) }
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Başka bir ekrana açılan ayar satırı: satırın tamamı dokunulabilir, sağda ok. Ekran okuyucu
 * başlığı ve açıklamayı tek seferde okur.
 */
@Composable
private fun NavigationRow(
    icon: ImageVector,
    title: String,
    description: String,
    value: String? = null,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                value?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Dil seçimi: satıra dokununca seçenekler açılır; seçili dil açıklamanın altında yazar. */
@Composable
private fun LanguageRow() {
    var expanded by remember { mutableStateOf(false) }
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    // Kullanıcı elle bir dil seçmediyse (uygulama sistem diline göre açılıyorsa) liste boş döner;
    // bu durumda "Türkçe seçili" gibi yanıltıcı bir ad yerine sistem dilini izlediğimiz yazar.
    val currentLangName = when {
        currentLocales.isEmpty -> stringResource(R.string.language_system_default)
        currentLocales.toLanguageTags().contains("en") -> "English"
        else -> "Türkçe"
    }
    Box {
        NavigationRow(
            icon = Icons.Default.Language,
            title = stringResource(R.string.language),
            description = stringResource(R.string.language_desc),
            value = currentLangName,
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
