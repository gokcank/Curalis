package com.gokcank.curalis.core.notification

import android.util.Log
import com.gokcank.curalis.domain.usecase.TreatmentPauseCoordinator
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Otomatik dönüş (ADR-015): dönüş günü gelmiş ilaçları ve grupları sürdürür, bildirim gösterir ve
 * bir sonraki dönüş alarmını kurar. Alarm kaçarsa (telefon kapalı, uygulama durdurulmuş) açılışta,
 * telefon açılışında ve günlük onarımda da çağrılır; tekrar çağrılması zararsızdır.
 */
@Singleton
class AutoResume @Inject constructor(
    private val coordinator: TreatmentPauseCoordinator,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {
    suspend fun run(now: Long = System.currentTimeMillis()) {
        try {
            val resumed = coordinator.resumeDue(now)
            if (resumed.isNotEmpty()) notificationHelper.showTreatmentResumedNotification(resumed.size)
        } catch (e: Exception) {
            Log.e(TAG, "Otomatik dönüş yapılamadı", e)
        }
        reschedule()
    }

    /** Planlanan dönüşler değiştiğinde (duraklatma, devam) alarmı yeniden kurar. */
    suspend fun reschedule() {
        alarmScheduler.scheduleAutoResume(coordinator.nextPlannedResume())
    }

    private companion object {
        const val TAG = "AutoResume"
    }
}
