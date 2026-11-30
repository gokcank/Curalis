package com.gokcank.curalis.presentation.medication.list

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.SectionAccentMedications
import com.gokcank.curalis.core.theme.contentCardBorder
import com.gokcank.curalis.core.theme.contentCardColors
import com.gokcank.curalis.core.theme.rememberSectionThemeMode
import com.gokcank.curalis.core.theme.sectionBackgroundModifier
import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.MealInstruction
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.presentation.components.EmptyState
import com.gokcank.curalis.presentation.components.MedicationBadge
import com.gokcank.curalis.presentation.components.NoResultsState
import com.gokcank.curalis.presentation.components.PdfReportFlow
import com.gokcank.curalis.presentation.medication.MedicationStatusChips
import com.gokcank.curalis.presentation.medication.rememberFrequencyLabel
import com.gokcank.curalis.presentation.medication.timesLabel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * İlaçlar sekmesi (ADR-016): sade kartlar (renk, ad, saatler ve sıklık, varsa durum). Karta
 * dokununca İlaç sayfası açılır; işlemler oradadır. Uzun basınca çoklu seçim açılır (ADR-015).
 * Seyrek kullanılan liste işlemleri üç nokta menüsünde yazılı durur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationListScreen(
    onNavigateToAddEdit: (String?) -> Unit,
    onOpenMedication: (String) -> Unit,
    onNavigateToStockHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: MedicationListViewModel = hiltViewModel()
) {
    val activeMedications by viewModel.activeMedications.collectAsState()
    val archivedMedications by viewModel.archivedMedications.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    var medicationToDelete by remember { mutableStateOf<Medication?>(null) }
    // Tedavi grupları ve seçim modu (ADR-015).
    val groups by viewModel.groups.collectAsState()
    val membership by viewModel.membership.collectAsState()
    val pausesByMedication by viewModel.pausesByMedication.collectAsState()
    val selection by viewModel.selection.collectAsState()
    var groupDialog by remember { mutableStateOf<GroupDialog?>(null) }
    androidx.activity.compose.BackHandler(enabled = selection.isNotEmpty()) { viewModel.clearSelection() }
    GroupDialogHost(
        dialog = groupDialog,
        groups = groups,
        viewModel = viewModel,
        onShow = { groupDialog = it },
        onClose = { groupDialog = null }
    )

    var selectedTab by remember { mutableStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var showReportOptions by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.errorFlow.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Arşivdeki ilacı tamamen silme (Arşiv sekmesindeki çöp kutusu).
    medicationToDelete?.let { med ->
        DeleteMedicationDialog(
            medication = med,
            onArchive = { viewModel.archiveMedication(med); medicationToDelete = null },
            onDeleteAll = { viewModel.deleteMedication(med); medicationToDelete = null },
            onDismiss = { medicationToDelete = null }
        )
    }

    PdfReportFlow(
        medications = activeMedications + archivedMedications,
        showOptions = showReportOptions,
        onOptionsClosed = { showReportOptions = false }
    )

    val themeMode by rememberSectionThemeMode()

    // İlaç listesini düz metin olarak paylaşma (bkz. MedicationShareText).
    val locale = LocalConfiguration.current.locales[0]
    val isEnglishLocale = locale.language == Locale.ENGLISH.language
    val shareLabels = MedicationShareText.Labels(
        title = stringResource(
            R.string.share_list_title,
            LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        ),
        times = stringResource(R.string.share_list_times),
        frequency = stringResource(R.string.share_list_frequency),
        meal = stringResource(R.string.share_list_meal)
    )
    val frequencyLabel = rememberFrequencyLabel()
    val mealLabel: (MealInstruction) -> String = { if (isEnglishLocale) it.displayNameEn else it.displayNameTr }
    val shareEmptyMessage = stringResource(R.string.share_list_empty)
    val shareChooserTitle = stringResource(R.string.share_list_action)
    val shareList: () -> Unit = {
        scope.launch {
            val meds = viewModel.medicationsForSharing()
            if (meds.isEmpty()) {
                snackbarHostState.showSnackbar(shareEmptyMessage)
            } else {
                val text = MedicationShareText.build(meds, shareLabels, frequencyLabel, mealLabel)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(send, shareChooserTitle))
            }
        }
    }

    @Composable
    fun ActiveMedicationCard(medication: Medication) {
        val medicationGroups = membership[medication.id].orEmpty().mapNotNull { id -> groups.find { it.id == id } }
        MedicationItem(
            medication = medication,
            scheduleText = listOf(timesLabel(medication), frequencyLabel(medication)).filter { it.isNotBlank() }.joinToString(" · "),
            onClick = { onOpenMedication(medication.id) },
            onTakeDose = { viewModel.takeDose(medication.id) },
            selectionMode = selection.isNotEmpty(),
            selected = medication.id in selection,
            onToggleSelection = { viewModel.toggleSelection(medication.id) },
            pausedGroupNames = medicationGroups.filter { it.isPaused }.map { it.name },
            plannedResumeMillis = pausesByMedication[medication.id].orEmpty()
                .firstOrNull { it.reason == PauseReason.SUSPENDED && it.endMillis == null }
                ?.plannedEndMillis
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selection.isNotEmpty()) {
                SelectionTopBar(
                    count = selection.size,
                    onClose = viewModel::clearSelection,
                    onPause = { groupDialog = GroupDialog.PauseMeds(selection) },
                    onResume = { groupDialog = GroupDialog.ResumeMeds(selection) },
                    onAddToGroup = { groupDialog = GroupDialog.PickGroup(selection) }
                )
            } else TopAppBar(
                title = { Text(stringResource(R.string.my_medications), fontWeight = FontWeight.Bold) },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_actions_desc))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            ListMenuItem(Icons.Default.Share, stringResource(R.string.share_list_action)) { menuOpen = false; shareList() }
                            ListMenuItem(Icons.Default.History, stringResource(R.string.refill_history_content_desc)) {
                                menuOpen = false; onNavigateToStockHistory()
                            }
                            ListMenuItem(Icons.Default.CreateNewFolder, stringResource(R.string.treatment_group_create)) {
                                menuOpen = false; groupDialog = GroupDialog.NewGroup(emptySet())
                            }
                            ListMenuItem(Icons.Default.Description, stringResource(R.string.generate_pdf_report_content_desc)) {
                                menuOpen = false; showReportOptions = true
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddEdit(null) },
                containerColor = SectionAccentMedications,
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(R.string.add))
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(sectionBackgroundModifier(themeMode))
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.medication_list_search_hint)) },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))
            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.tab_active)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.tab_archive, archivedMedications.size)) }
                )
            }

            val visibleMedications = if (selectedTab == 0) activeMedications else archivedMedications

            if (visibleMedications.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (searchQuery.isNotBlank()) {
                        // Kayıtlar var, yalnızca arama eşleşmedi: "hiç ilaç eklemediniz"
                        // demek yanlış bilgi olurdu.
                        NoResultsState(
                            icon = Icons.Default.Search,
                            query = searchQuery,
                            onClearSearch = { viewModel.onSearchQueryChange("") }
                        )
                    } else if (selectedTab == 1) {
                        EmptyState(
                            icon = Icons.Default.Inventory2,
                            title = stringResource(R.string.no_archived_medications_title),
                            description = stringResource(R.string.no_archived_medications_description)
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Default.Medication,
                            title = stringResource(R.string.no_medications_found),
                            description = stringResource(R.string.no_medications_description),
                            actionLabel = stringResource(R.string.add_medication),
                            onAction = { onNavigateToAddEdit(null) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 12.dp),
                    // Son kart "Ekle" düğmesinin altında kalmasın.
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Aktif sekmede gruplar başlık olarak görünür; bir ilaç birden çok grubun altında
                    // yer alabilir. Arama yapılırken düz liste gösterilir.
                    if (selectedTab == 0 && searchQuery.isBlank() && groups.isNotEmpty()) {
                        val groupedIds = membership.keys
                        groups.forEach { group ->
                            item(key = "group_${group.id}") {
                                TreatmentGroupHeader(
                                    group = group,
                                    onPause = { groupDialog = GroupDialog.PauseGroup(group.id) },
                                    onResume = { groupDialog = GroupDialog.ResumeGroup(group.id) },
                                    onRename = { groupDialog = GroupDialog.RenameGroup(group.id) },
                                    onDelete = { groupDialog = GroupDialog.DeleteGroup(group.id) }
                                )
                            }
                            val members = visibleMedications.filter { group.id in membership[it.id].orEmpty() }
                            if (members.isEmpty()) {
                                item(key = "group_empty_${group.id}") {
                                    Text(
                                        stringResource(R.string.treatment_group_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(members, key = { "${group.id}_${it.id}" }) { medication ->
                                ActiveMedicationCard(medication)
                            }
                        }
                        val ungrouped = visibleMedications.filter { it.id !in groupedIds }
                        if (ungrouped.isNotEmpty()) {
                            item(key = "ungrouped_header") {
                                Text(
                                    stringResource(R.string.treatment_group_ungrouped),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp).semantics { heading() }
                                )
                            }
                            items(ungrouped, key = { "none_${it.id}" }) { medication -> ActiveMedicationCard(medication) }
                        }
                    } else items(visibleMedications, key = { it.id }) { medication ->
                        if (selectedTab == 1) {
                            ArchivedMedicationItem(
                                medication = medication,
                                onRestore = { viewModel.unarchiveMedication(medication) },
                                onDeleteForever = { medicationToDelete = medication }
                            )
                        } else {
                            ActiveMedicationCard(medication)
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun ListMenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick
    )
}

/**
 * Sade ilaç kartı: renk ve şekil, ad, "saatler · sıklık" ve varsa durum etiketleri. Dokununca
 * İlaç sayfası açılır (seçim modunda seçer); uzun basınca seçim modu açılır. Gerektiğinde alınan
 * ilaçta sağda "Şimdi al" düğmesi durur.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MedicationItem(
    medication: Medication,
    scheduleText: String,
    onClick: () -> Unit,
    onTakeDose: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelection: () -> Unit = {},
    pausedGroupNames: List<String> = emptyList(),
    plannedResumeMillis: Long? = null
) {
    val openLabel = stringResource(R.string.medication_open_detail)
    val selectLabel = stringResource(if (selected) R.string.selection_unselect else R.string.selection_select)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
            .semantics { this.selected = selected }
            .combinedClickable(
                onClickLabel = if (selectionMode) selectLabel else openLabel,
                onClick = { if (selectionMode) onToggleSelection() else onClick() },
                onLongClickLabel = selectLabel,
                onLongClick = onToggleSelection
            ),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(), border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MedicationBadge(medication = medication, size = 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (scheduleText.isNotBlank()) {
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MedicationStatusChips(
                    medication = medication,
                    pausedGroupNames = pausedGroupNames,
                    plannedResumeMillis = plannedResumeMillis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (medication.frequencyType == FrequencyType.AS_NEEDED) {
                IconButton(onClick = onTakeDose) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.take_now_content_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ArchivedMedicationItem(
    medication: Medication,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = contentCardColors(), border = contentCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val dosageStr = listOfNotNull(medication.dosage, medication.unit).joinToString(" ")
                if (dosageStr.isNotBlank()) {
                    Text(
                        text = dosageStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onRestore) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = stringResource(R.string.unarchive_content_desc),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDeleteForever) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

