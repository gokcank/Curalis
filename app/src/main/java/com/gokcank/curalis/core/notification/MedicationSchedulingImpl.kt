package com.gokcank.curalis.core.notification

import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.ReminderState
import com.gokcank.curalis.domain.repository.MedicationScheduling
import com.gokcank.curalis.domain.repository.ReminderRepository
import com.gokcank.curalis.domain.usecase.GenerateUpcomingRemindersUseCase
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** [MedicationScheduling]'in Android tarafı: alarm planlayıcısı ve bildirimler. */
@Singleton
class MedicationSchedulingImpl @Inject constructor(
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val reminderRepository: ReminderRepository,
    private val generateUpcomingReminders: GenerateUpcomingRemindersUseCase
) : MedicationScheduling {

    override suspend fun disarm(medication: Medication, now: Long) {
        reminderRepository.getRemindersForMedication(medication.id).firstOrNull()?.forEach { reminder ->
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
        // Önceden yazılmış ileri dozlar silinir; devam edilince yeniden üretilir (ADR-014).
        reminderRepository.deleteUpcomingScheduledReminders(medication.id, now)
    }

    override suspend fun arm(medication: Medication) {
        generateUpcomingReminders(medication)
        alarmScheduler.scheduleMedicationAlarms(medication)
    }
}
