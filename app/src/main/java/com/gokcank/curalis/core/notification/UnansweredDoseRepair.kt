package com.gokcank.curalis.core.notification

import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import com.gokcank.curalis.domain.repository.MedicationPauseRepository
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.repository.ReminderRepository
import com.gokcank.curalis.domain.usecase.FrequencyCalculator
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saati geçmiş ama yanıtsız kalan dozları kendi süresinde sonuçlandırır.
 *
 * Bir dozun tekrar hatırlatmaları ve "kaçırıldı" kontrolü ayrı alarmlarla yürür (bkz.
 * [MissedDoseCheckReceiver]). Uygulama zorla durdurulunca ya da telefon yeniden başlayınca bu
 * alarmlar silinir ve doz süresiz "bekliyor" kalırdı; uyum istatistiği yalnızca sonuçlanmış
 * dozları saydığı için bu dozlar hiç sayılmazdı. Burada her doz için hatırlatma süresi
 * (ilk hatırlatma + tekrar sayısı × aralık) dolduysa doz bildirimsiz "kaçırıldı" yapılır;
 * dolmadıysa kalan tekrar hatırlatmaları kaldığı yerden yeniden kurulur.
 */
@Singleton
class UnansweredDoseRepair @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val reminderRepository: ReminderRepository,
    private val pauseRepository: MedicationPauseRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val notificationPreferences: NotificationPreferences
) {
    suspend fun run(now: Long = System.currentTimeMillis()) {
        val attempts = notificationPreferences.reminderAttempts
        val intervalMinutes = notificationPreferences.reminderRetryIntervalMinutes
        val pausesByMedication = pauseRepository.getAllPauses().firstOrNull().orEmpty()
            .groupBy { it.medicationId }

        medicationRepository.getAllMedications().firstOrNull().orEmpty()
            .filter { !it.isArchived && !it.isSuspended && it.frequencyType != FrequencyType.AS_NEEDED }
            .forEach { medication ->
                val treatmentEnd = FrequencyCalculator.treatmentEndMillis(medication)
                val pauses = pausesByMedication[medication.id].orEmpty()
                val reminders = reminderRepository.getRemindersForMedication(medication.id).firstOrNull().orEmpty()

                unansweredDoseActions(reminders, now, attempts, intervalMinutes) { reminder ->
                    val time = reminder.effectiveTimeMillis
                    // Tedavi bitişinden sonraki ve ara dönemine düşen dozlar zaten gösterilmez;
                    // bunlar "kaçırıldı" yapılırsa görünür hâle gelirdi.
                    (treatmentEnd != null && reminder.timeInMillis >= treatmentEnd) ||
                        pauses.any { it.covers(time) }
                }.forEach { action ->
                    when (action) {
                        is UnansweredDoseAction.MarkMissed -> {
                            reminderRepository.updateReminder(action.reminder.copy(state = ReminderState.MISSED))
                            alarmScheduler.cancelMissedDoseCheck(action.reminder.id)
                            notificationHelper.dismissNotification(action.reminder.id)
                        }
                        is UnansweredDoseAction.Rearm -> alarmScheduler.scheduleMissedDoseCheckAt(
                            reminderId = action.reminder.id,
                            medicationId = medication.id,
                            medicationName = medication.name,
                            triggerAtMillis = action.triggerAtMillis,
                            attempt = action.attempt
                        )
                    }
                }
            }
    }
}

/** Yanıtsız bir doza yapılacak iş. */
internal sealed interface UnansweredDoseAction {
    val reminder: Reminder

    /** Hatırlatma süresi doldu: doz "kaçırıldı" olur. */
    data class MarkMissed(override val reminder: Reminder) : UnansweredDoseAction

    /** Süre dolmadı: [attempt]. kontrol [triggerAtMillis] anında yeniden kurulur. */
    data class Rearm(override val reminder: Reminder, val attempt: Int, val triggerAtMillis: Long) : UnansweredDoseAction
}

private val Reminder.effectiveTimeMillis: Long get() = rescheduledToMillis ?: timeInMillis

/**
 * Saati (yeniden planlandıysa yeni saati) geçmiş, hâlâ SCHEDULED ya da DELIVERED dozlar için ne
 * yapılacağı. Kontroller dozun saatinden itibaren her [intervalMinutes] dakikada bir gelir
 * ([ReminderRetryPolicy]); [attempts]. kontrol dozu kaçırıldı yapar. [excluded] dozlar atlanır.
 */
internal fun unansweredDoseActions(
    reminders: List<Reminder>,
    now: Long,
    attempts: Int,
    intervalMinutes: Int,
    excluded: (Reminder) -> Boolean = { false }
): List<UnansweredDoseAction> {
    val intervalMillis = ReminderRetryPolicy.coerceInterval(intervalMinutes) * 60_000L
    val maxAttempts = ReminderRetryPolicy.coerceAttempts(attempts)
    return reminders
        .filter { it.state == ReminderState.SCHEDULED || it.state == ReminderState.DELIVERED }
        .filter { it.effectiveTimeMillis < now && !excluded(it) }
        .map { reminder ->
            val elapsed = now - reminder.effectiveTimeMillis
            if (elapsed >= maxAttempts * intervalMillis) {
                UnansweredDoseAction.MarkMissed(reminder)
            } else {
                val attempt = (elapsed / intervalMillis).toInt() + 1
                UnansweredDoseAction.Rearm(reminder, attempt, reminder.effectiveTimeMillis + attempt * intervalMillis)
            }
        }
}
