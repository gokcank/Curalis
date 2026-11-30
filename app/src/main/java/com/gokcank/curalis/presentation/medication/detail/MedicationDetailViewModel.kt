package com.gokcank.curalis.presentation.medication.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gokcank.curalis.core.notification.NotificationPreferences
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.usecase.DoseAdherence
import com.gokcank.curalis.domain.usecase.GetRemindersBetweenDatesUseCase
import com.gokcank.curalis.presentation.timeline.effectiveTimeMillis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** İlaç sayfasında gösterilen geçmiş bir doz; alındıysa geç alınıp alınmadığı da. */
data class RecentDose(val reminder: Reminder, val isLate: Boolean)

/**
 * İlaç sayfasının "Son dozlar" listesi: saati gelmiş dozlar, en yenisi başta. Ertelenen asıl doz
 * (yerine kurulan yeni doz gösterilir) ve iptal edilen dozlar listelenmez; saati gelmemiş ya da
 * ileri bir saate planlanmış dozlar henüz geçmiş değildir.
 */
fun recentDoses(reminders: List<Reminder>, medicationId: String, nowMillis: Long, limit: Int = RECENT_DOSE_LIMIT): List<Reminder> =
    reminders
        .filter {
            it.medicationId == medicationId &&
                it.state != ReminderState.SNOOZED &&
                it.state != ReminderState.CANCELLED &&
                it.effectiveTimeMillis <= nowMillis
        }
        .sortedByDescending { it.effectiveTimeMillis }
        .take(limit)

const val RECENT_DOSE_LIMIT = 5
private const val RECENT_DOSE_DAYS = 30L

/**
 * İlaç sayfasının verisi: ilacın kendisi ve son dozları. İşlemler (askıya alma, arşiv, silme,
 * gruplar, stok) İlaçlar listesiyle aynı mantığı kullanır (bkz. MedicationListViewModel).
 */
@HiltViewModel
class MedicationDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    medicationRepository: MedicationRepository,
    getRemindersBetweenDatesUseCase: GetRemindersBetweenDatesUseCase,
    notificationPreferences: NotificationPreferences
) : ViewModel() {

    val medicationId: String = checkNotNull(savedStateHandle["medicationId"])

    /** Yüklenene kadar ve ilaç silindiyse null. */
    val medication: StateFlow<Medication?> = medicationRepository.getMedicationById(medicationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Son 30 günün dozları; takvim ve Bugün ile aynı kaynaktan okunur, böylece askı ve arşiv
     * dönemlerine düşen dozlar burada da görünmez.
     */
    val recentDoses: StateFlow<List<RecentDose>> = run {
        // Aralık bugünün sonuna kadar uzanır: sayfa açıkken alınan doz da hemen listeye düşer;
        // saati gelmemiş dozlar her güncellemede o anki saate göre ayıklanır.
        val day = 24 * 60 * 60 * 1000L
        val now = System.currentTimeMillis()
        getRemindersBetweenDatesUseCase(now - RECENT_DOSE_DAYS * day, now + day)
            .map { recentDoses(it, medicationId, System.currentTimeMillis()) }
            .combine(notificationPreferences.lateDoseThresholdMinutesFlow) { doses, threshold ->
                doses.map { RecentDose(it, DoseAdherence.isLate(it, threshold)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }
}
