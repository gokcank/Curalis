package com.gokcank.curalis.presentation.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gokcank.curalis.core.notification.NotificationPreferences
import com.gokcank.curalis.domain.model.Appointment
import com.gokcank.curalis.domain.repository.AppointmentRepository
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.usecase.DoseAdherence
import com.gokcank.curalis.domain.usecase.GetAdherenceStreakUseCase
import com.gokcank.curalis.domain.usecase.GetRemindersBetweenDatesUseCase
import com.gokcank.curalis.domain.usecase.MedicationReminderTimes
import com.gokcank.curalis.domain.usecase.ObserveReminderHealthUseCase
import com.gokcank.curalis.domain.usecase.ReminderHealthReport
import com.gokcank.curalis.domain.usecase.TimeZoneChange
import com.gokcank.curalis.domain.usecase.TimeZoneChangeSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.Calendar
import javax.inject.Inject

/** Saat dilimi değişince Bugün ekranında gösterilen açıklama penceresinin içeriği. */
data class TimeZoneChangeDialogState(
    val change: TimeZoneChange,
    /** Yeni saat diliminin eskisinden kaç dakika ileride olduğu; eski bilinmiyorsa null. */
    val offsetDifferenceMinutes: Int?,
    val medications: List<MedicationReminderTimes>
)

/**
 * Bugün sekmesinin dozlardan bağımsız durum bilgisi (ADR-016 ile kaldırılan ana ekrandan taşındı):
 * hatırlatma sorunu uyarısı, saat dilimi değişikliği açıklaması, seri ve son 30 günün uyumu.
 */
@HiltViewModel
class TodayStatusViewModel @Inject constructor(
    getRemindersBetweenDatesUseCase: GetRemindersBetweenDatesUseCase,
    medicationRepository: MedicationRepository,
    appointmentRepository: AppointmentRepository,
    private val getAdherenceStreakUseCase: GetAdherenceStreakUseCase,
    private val notificationPreferences: NotificationPreferences,
    observeReminderHealthUseCase: ObserveReminderHealthUseCase
) : ViewModel() {

    /** Hatırlatma sağlığının değerlendirildiği an; ekran her ön plana geldiğinde ilerletilir. */
    private val reminderHealthCheckTime = MutableStateFlow(System.currentTimeMillis())

    /** Hatırlatma uyarı şeridinin içeriği (bkz. ReminderHealth). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val reminderHealth: StateFlow<ReminderHealthReport> = reminderHealthCheckTime
        .flatMapLatest { now -> observeReminderHealthUseCase(now) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReminderHealthReport())

    private val _timeZoneChange = MutableStateFlow<TimeZoneChange?>(null)

    /** Henüz gösterilmemiş saat dilimi değişikliğinin açıklaması (bkz. TimezoneChangeReceiver). */
    val timeZoneChangeDialog: StateFlow<TimeZoneChangeDialogState?> =
        combine(_timeZoneChange, medicationRepository.getAllMedications()) { change, meds ->
            change?.let {
                TimeZoneChangeDialogState(
                    change = it,
                    offsetDifferenceMinutes = TimeZoneChangeSummary.offsetDifferenceMinutes(
                        it.fromZoneId, it.toZoneId, System.currentTimeMillis()
                    ),
                    medications = TimeZoneChangeSummary.medicationTimes(meds)
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _streakDays = MutableStateFlow(0)

    /** Bugünden geriye, dozların eksiksiz alındığı art arda gün sayısı (bkz. GetAdherenceStreakUseCase). */
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    /**
     * Son 30 gündeki sonuçlanmış dozlar üzerinden uyum yüzdesi. Aralık bugünün sonuna kadar
     * uzanır: ekran açıkken yanıtlanan dozlar da hemen yansır; saati gelmemiş dozlar sonuçlanmadığı
     * için yüzdeye girmez. "Geç alındı" eşiği değişince yeniden hesaplanır.
     */
    val monthlyAdherencePercentage: StateFlow<Int?> = run {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -30)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val monthStart = calendar.timeInMillis
        getRemindersBetweenDatesUseCase(monthStart, endOfDay)
            .combine(notificationPreferences.lateDoseThresholdMinutesFlow) { reminders, lateThreshold ->
                DoseAdherence.percentage(reminders, lateThreshold)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    /** Bugünün henüz gidilmemiş randevuları, saate göre; Bugün ekranında küçük satır olarak gösterilir. */
    val todayAppointments: StateFlow<List<Appointment>> = run {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        appointmentRepository.getAllAppointments()
            .map { all -> all.filter { !it.isVisited && it.timeInMillis in start until end }.sortedBy { it.timeInMillis } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    init {
        notificationPreferences.rememberTimeZoneIfUnknown(ZoneId.systemDefault().id)
        refreshStreak()
    }

    /**
     * Ekran ön plana gelince çağrılır: izinler uygulama dışından değişebilir, zaman ilerledikçe yeni
     * dozlar "çalmadı" sayılabilir ve saat dilimi değişikliği arka planda kaydedilmiş olabilir.
     */
    fun refresh() {
        reminderHealthCheckTime.value = System.currentTimeMillis()
        _timeZoneChange.value = notificationPreferences.pendingTimeZoneChange
        refreshStreak()
    }

    fun dismissTimeZoneChange() {
        notificationPreferences.clearPendingTimeZoneChange()
        _timeZoneChange.value = null
    }

    private fun refreshStreak() {
        viewModelScope.launch { _streakDays.value = getAdherenceStreakUseCase() }
    }
}
