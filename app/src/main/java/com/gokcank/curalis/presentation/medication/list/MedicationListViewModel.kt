package com.gokcank.curalis.presentation.medication.list

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gokcank.curalis.R
import com.gokcank.curalis.core.notification.AlarmScheduler
import com.gokcank.curalis.core.notification.NotificationHelper
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import com.gokcank.curalis.domain.usecase.ArchiveMedicationUseCase
import com.gokcank.curalis.domain.usecase.DeleteMedicationUseCase
import com.gokcank.curalis.domain.usecase.GenerateUpcomingRemindersUseCase
import com.gokcank.curalis.domain.usecase.GetMedicationsUseCase
import com.gokcank.curalis.domain.usecase.GetRemindersForMedicationUseCase
import com.gokcank.curalis.domain.usecase.ScheduleReminderUseCase
import com.gokcank.curalis.domain.usecase.SearchMedicationsUseCase
import com.gokcank.curalis.domain.usecase.UnarchiveMedicationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import com.gokcank.curalis.domain.usecase.TreatmentPauseCoordinator
import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.TreatmentGroup
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MedicationListViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val getMedicationsUseCase: GetMedicationsUseCase,
    private val searchMedicationsUseCase: SearchMedicationsUseCase,
    private val deleteMedicationUseCase: DeleteMedicationUseCase,
    private val archiveMedicationUseCase: ArchiveMedicationUseCase,
    private val unarchiveMedicationUseCase: UnarchiveMedicationUseCase,
    private val pauseCoordinator: com.gokcank.curalis.domain.usecase.TreatmentPauseCoordinator,
    private val autoResume: com.gokcank.curalis.core.notification.AutoResume,
    groupRepository: com.gokcank.curalis.domain.repository.TreatmentGroupRepository,
    pauseRepository: com.gokcank.curalis.domain.repository.MedicationPauseRepository,
    private val generateUpcomingRemindersUseCase: GenerateUpcomingRemindersUseCase,
    private val scheduleReminderUseCase: ScheduleReminderUseCase,
    private val getRemindersForMedicationUseCase: GetRemindersForMedicationUseCase,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val adjustStockUseCase: com.gokcank.curalis.domain.usecase.AdjustStockUseCase
) : ViewModel() {

    // Aktif ve arşivlenmiş ilaçlar aynı akıştan türetilir; Arşiv sekmesi olmadan
    // önce arşivlenen bir ilaç görünmez ve geri alınamazdı — yalnızca kayboluyordu.
    private val _activeMedications = MutableStateFlow<List<Medication>>(emptyList())
    val activeMedications: StateFlow<List<Medication>> = _activeMedications.asStateFlow()

    private val _archivedMedications = MutableStateFlow<List<Medication>>(emptyList())
    val archivedMedications: StateFlow<List<Medication>> = _archivedMedications.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _errorFlow = MutableSharedFlow<String>()
    val errorFlow = _errorFlow.asSharedFlow()

    private var getMedicationsJob: Job? = null

    // --- Tedavi grupları ve aralar (ADR-015) ---

    val groups: StateFlow<List<TreatmentGroup>> = groupRepository.getGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** İlaç kimliği → içinde olduğu grupların kimlikleri. */
    val membership: StateFlow<Map<String, List<String>>> = groupRepository.getMembers()
        .map { members -> members.groupBy({ it.medicationId }, { it.groupId }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** İlaç kimliği → ara dönemleri, en yenisi başta. */
    val pausesByMedication: StateFlow<Map<String, List<MedicationPause>>> = pauseRepository.getAllPauses()
        .map { all -> all.sortedByDescending { it.startMillis }.groupBy { it.medicationId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _selection = MutableStateFlow<Set<String>>(emptySet())

    /** Uzun basınca açılan seçim modunda seçilen ilaçlar; boşsa seçim modu kapalı. */
    val selection: StateFlow<Set<String>> = _selection.asStateFlow()

    fun toggleSelection(medicationId: String) {
        _selection.value = _selection.value.let { if (medicationId in it) it - medicationId else it + medicationId }
    }

    fun clearSelection() {
        _selection.value = emptySet()
    }

    /** Devam ederken "takvime göre / kaldığı yerden" sorusu gerekiyor mu (ADR-015). */
    fun needsShiftQuestion(medicationIds: Collection<String>): Boolean {
        val all = _activeMedications.value.associateBy { it.id }
        return medicationIds.any { id -> all[id]?.let(TreatmentPauseCoordinator::isAffectedByShift) == true }
    }

    fun groupMemberIds(groupId: String): List<String> =
        membership.value.filterValues { groupId in it }.keys.toList()

    private fun pauseAction(errorRes: Int = R.string.medication_suspend_error, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                autoResume.reschedule()
            } catch (e: Exception) {
                _errorFlow.emit(appContext.getString(errorRes, e.localizedMessage ?: appContext.getString(R.string.unknown_error)))
            }
        }
    }

    private fun shiftChoice(continueWhereStopped: Boolean) =
        TreatmentPauseCoordinator.ShiftChoice { continueWhereStopped }

    fun pauseMedications(ids: Collection<String>, plannedResumeMillis: Long?, shiftOnAutoResume: Boolean) = pauseAction {
        pauseCoordinator.pauseMedications(ids, System.currentTimeMillis(), plannedResumeMillis, shiftOnAutoResume)
        clearSelection()
    }

    fun resumeMedications(ids: Collection<String>, continueWhereStopped: Boolean) = pauseAction(R.string.medication_resume_error) {
        pauseCoordinator.resumeMedications(ids, System.currentTimeMillis(), shiftChoice(continueWhereStopped))
        clearSelection()
    }

    fun createGroup(name: String, ids: Collection<String>) = pauseAction {
        pauseCoordinator.createGroup(name, ids, System.currentTimeMillis())
        clearSelection()
    }

    fun addToGroup(groupId: String, ids: Collection<String>) = pauseAction {
        pauseCoordinator.addToGroup(groupId, ids, System.currentTimeMillis())
        clearSelection()
    }

    fun removeFromGroup(groupId: String, medicationId: String, continueWhereStopped: Boolean) = pauseAction {
        pauseCoordinator.removeFromGroup(groupId, medicationId, System.currentTimeMillis(), shiftChoice(continueWhereStopped))
    }

    fun renameGroup(groupId: String, name: String) = pauseAction { pauseCoordinator.renameGroup(groupId, name) }

    fun deleteGroup(groupId: String) = pauseAction { pauseCoordinator.deleteGroup(groupId, System.currentTimeMillis()) }

    fun pauseGroup(groupId: String, plannedResumeMillis: Long?, shiftOnAutoResume: Boolean) = pauseAction {
        pauseCoordinator.pauseGroup(groupId, System.currentTimeMillis(), plannedResumeMillis, shiftOnAutoResume)
    }

    fun resumeGroup(groupId: String, continueWhereStopped: Boolean) = pauseAction(R.string.medication_resume_error) {
        pauseCoordinator.resumeGroup(groupId, System.currentTimeMillis(), shiftChoice(continueWhereStopped))
    }

    init {
        getMedications()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            getMedications()
        } else {
            searchMedications(query)
        }
    }

    /** Paylaşılacak ilaçlar; aramadan bağımsız olarak bütün etkin ilaçlar okunur. */
    suspend fun medicationsForSharing(): List<Medication> =
        MedicationShareText.shareable(getMedicationsUseCase().first())

    /** Stok etiketinden "Bir kutu ekle": başlangıç stoğu kadar ekler, geçmişe yenileme olarak yazar. */
    fun addStockBox(medication: Medication) {
        viewModelScope.launch { adjustStockUseCase.addBox(medication.id) }
    }

    /** Stok etiketinden "Stok gir": stoğu girilen sayıya ayarlar. */
    fun setStock(medication: Medication, stock: Int) {
        viewModelScope.launch { adjustStockUseCase.setStock(medication.id, stock) }
    }

    /** Geçmiş doz kayıtları dahil ilacı tamamen siler. */
    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            try {
                cancelAlarmsFor(medication)
                deleteMedicationUseCase(medication)
            } catch (e: Exception) {
                _errorFlow.emit(appContext.getString(R.string.medication_delete_error, e.localizedMessage ?: appContext.getString(R.string.unknown_error)))
            }
        }
    }

    /** İlacı aktif listelerden gizler ama geçmiş doz kayıtlarını korur. */
    fun archiveMedication(medication: Medication) {
        viewModelScope.launch {
            try {
                cancelAlarmsFor(medication)
                archiveMedicationUseCase(medication)
            } catch (e: Exception) {
                _errorFlow.emit(appContext.getString(R.string.medication_delete_error, e.localizedMessage ?: appContext.getString(R.string.unknown_error)))
            }
        }
    }

    /** Arşivdeki bir ilacı Aktif sekmesine geri getirir; hatırlatıcıları ve alarmı yeniden kurar. */
    fun unarchiveMedication(medication: Medication) {
        viewModelScope.launch {
            try {
                unarchiveMedicationUseCase(medication)
                // Grupları hâlâ duraklatılmışsa ilaç arşivden çıkınca da durur (ADR-015).
                pauseCoordinator.refresh(listOf(medication.id), System.currentTimeMillis())
                val restored = getMedicationsUseCase().first().find { it.id == medication.id } ?: medication.copy(isArchived = false)
                if (!restored.isSuspended) {
                    generateUpcomingRemindersUseCase(restored)
                    alarmScheduler.scheduleMedicationAlarms(restored)
                }
            } catch (e: Exception) {
                _errorFlow.emit(appContext.getString(R.string.medication_archive_error, e.localizedMessage ?: appContext.getString(R.string.unknown_error)))
            }
        }
    }

    /** Bir ilaca ait hem gerçek (UUID kimlikli) hem deterministik kimlikli alarmları iptal eder
     *  — silme, arşivleme ve askıya alma akışlarının hepsinde aynı temizlik gerekiyor. O an bildirim
     *  çubuğunda duran hatırlatmaları da kapatılır; yoksa bırakılan ilaç için "Aldım" denebiliyordu. */
    private suspend fun cancelAlarmsFor(medication: Medication) {
        getRemindersForMedicationUseCase(medication.id).firstOrNull()?.forEach { reminder ->
            alarmScheduler.cancel(reminder.id)
            alarmScheduler.cancelRescheduledDose(reminder.id)
            if (reminder.state == ReminderState.SCHEDULED || reminder.state == ReminderState.DELIVERED ||
                reminder.state == ReminderState.SNOOZED
            ) {
                notificationHelper.dismissNotification(reminder.id)
                alarmScheduler.cancelMissedDoseCheck(reminder.id)
            }
        }
        alarmScheduler.cancelMedicationAlarms(medication)
    }

    fun takeDose(medicationId: String) {
        viewModelScope.launch {
            try {
                val reminder = Reminder(
                    medicationId = medicationId,
                    timeInMillis = System.currentTimeMillis(),
                    state = ReminderState.TAKEN
                )
                scheduleReminderUseCase(reminder)
                val medicationName = _activeMedications.value.firstOrNull { it.id == medicationId }?.name
                _errorFlow.emit(
                    if (medicationName != null) appContext.getString(R.string.dose_saved_for_medication, medicationName) else appContext.getString(R.string.dose_saved)
                )
            } catch (e: Exception) {
                _errorFlow.emit(appContext.getString(R.string.dose_save_error, e.localizedMessage ?: appContext.getString(R.string.unknown_error)))
            }
        }
    }

    private fun getMedications() {
        observe(getMedicationsUseCase())
    }

    private fun searchMedications(query: String) {
        observe(searchMedicationsUseCase(query))
    }

    /** Aktif/Arşiv akışlarını verilen kaynaktan besler; liste ve arama sorgusu aynı
     *  filtreleme mantığını paylaşır. */
    private fun observe(source: Flow<List<Medication>>) {
        getMedicationsJob?.cancel()
        getMedicationsJob = source.onEach { meds ->
            _activeMedications.value = meds.filter { !it.isArchived }
            _archivedMedications.value = meds.filter { it.isArchived }
        }.launchIn(viewModelScope)
    }
}
