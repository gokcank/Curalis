package com.gokcank.curalis.domain.usecase

import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.repository.MedicationPauseRepository
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.repository.MedicationScheduling
import com.gokcank.curalis.domain.repository.TreatmentGroupRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * İlaçların ve tedavi gruplarının duraklatılıp sürdürülmesi tek yerden yürür (ADR-015): bayraklar,
 * ara dönemleri (ADR-014), ileri dozlar ve alarmlar birlikte güncellenir.
 *
 * Kural: Bir ilaç, kendisi duraklatıldıysa ya da en az bir grubu olup bütün grupları
 * duraklatıldıysa durur. Arşivdeki ilaçlar gruplardan etkilenmez.
 */
@Singleton
class TreatmentPauseCoordinator @Inject constructor(
    private val medications: MedicationRepository,
    private val pauses: MedicationPauseRepository,
    private val groups: TreatmentGroupRepository,
    private val scheduling: MedicationScheduling
) {
    private val mutex = Mutex()

    /** Devam ederken ilacın düzeni "kaldığı yerden" mi sürsün; yalnızca [isAffectedByShift] ilaçlar için sorulur. */
    fun interface ShiftChoice {
        fun continueWhereStopped(medicationId: String): Boolean
    }

    // --- İlacın kendi askısı (tek tek ya da çoklu seçimle) ---

    suspend fun pauseMedications(
        medicationIds: Collection<String>,
        now: Long,
        plannedResumeMillis: Long? = null,
        shiftOnAutoResume: Boolean = false
    ) = mutex.withLock {
        for (id in medicationIds) {
            val medication = medication(id) ?: continue
            if (medication.isArchived) continue
            pauses.openPause(id, PauseReason.SUSPENDED, now, plannedResumeMillis, shiftOnAutoResume)
            reconcile(medication.copy(manuallySuspended = true), now, ShiftChoice { false })
        }
    }

    suspend fun resumeMedications(medicationIds: Collection<String>, now: Long, shift: ShiftChoice) = mutex.withLock {
        for (id in medicationIds) {
            val medication = medication(id) ?: continue
            if (medication.isArchived || !medication.manuallySuspended) continue
            reconcile(medication.copy(manuallySuspended = false), now, shift)
        }
    }

    // --- Gruplar ---

    suspend fun createGroup(name: String, medicationIds: Collection<String>, now: Long): String = mutex.withLock {
        val group = TreatmentGroup(name = name.trim(), createdAt = now)
        groups.insertGroup(group)
        groups.addMembers(group.id, medicationIds)
        reconcileAll(medicationIds, now)
        group.id
    }

    suspend fun renameGroup(groupId: String, name: String) = mutex.withLock {
        groups.getGroup(groupId)?.let { groups.updateGroup(it.copy(name = name.trim())) }
    }

    suspend fun addToGroup(groupId: String, medicationIds: Collection<String>, now: Long) = mutex.withLock {
        groups.addMembers(groupId, medicationIds)
        reconcileAll(medicationIds, now)
    }

    suspend fun removeFromGroup(groupId: String, medicationId: String, now: Long, shift: ShiftChoice) = mutex.withLock {
        groups.removeMember(groupId, medicationId)
        medication(medicationId)?.let { reconcile(it, now, shift) }
    }

    suspend fun pauseGroup(groupId: String, now: Long, plannedResumeMillis: Long? = null, shiftOnAutoResume: Boolean = false) =
        mutex.withLock {
            val group = groups.getGroup(groupId) ?: return@withLock
            groups.updateGroup(
                group.copy(
                    pausedSince = group.pausedSince ?: now,
                    plannedResumeMillis = plannedResumeMillis,
                    shiftOnAutoResume = shiftOnAutoResume
                )
            )
            reconcileAll(memberIds(groupId), now)
        }

    suspend fun resumeGroup(groupId: String, now: Long, shift: ShiftChoice) = mutex.withLock {
        resumeGroupLocked(groupId, now, shift)
    }

    /**
     * Grubu siler; ilaçlar silinmez. Yalnızca bu grup yüzünden duran ilaçlar (başka grubu
     * kalmayan) kendi askılarına çevrilir ve durmaya devam eder.
     */
    suspend fun deleteGroup(groupId: String, now: Long) = mutex.withLock {
        val group = groups.getGroup(groupId) ?: return@withLock
        val members = memberIds(groupId)
        val allMembers = groups.getMembers().first()
        if (group.isPaused) {
            for (id in members) {
                val medication = medication(id) ?: continue
                val otherGroups = allMembers.count { it.medicationId == id && it.groupId != groupId }
                if (medication.isSuspended && !medication.manuallySuspended && otherGroups == 0) {
                    pauses.openPause(id, PauseReason.SUSPENDED, now)
                    medications.updateMedication(medication.copy(manuallySuspended = true))
                }
            }
        }
        groups.deleteGroup(groupId)
        reconcileAll(members, now)
    }

    /** Arşivden çıkan ya da başka yoldan değişen ilaçların durumunu gruplarıyla yeniden hesaplar. */
    suspend fun refresh(medicationIds: Collection<String>, now: Long) = mutex.withLock {
        reconcileAll(medicationIds, now)
    }

    // --- Otomatik dönüş ---

    /** Sonraki planlanmış dönüş anı (alarm için); yoksa null. */
    suspend fun nextPlannedResume(): Long? {
        val groupTimes = groups.getGroups().first().filter { it.isPaused }.mapNotNull { it.plannedResumeMillis }
        val pauseTimes = pauses.getAllPauses().first()
            .filter { it.reason == PauseReason.SUSPENDED && it.endMillis == null }
            .mapNotNull { it.plannedEndMillis }
        return (groupTimes + pauseTimes).minOrNull()
    }

    /**
     * Dönüş zamanı gelmiş grupları ve ilaçları sürdürür; kaçırılmış dönüşleri de yakalar.
     * Yeniden başlayan ilaçların adlarını döndürür (bildirim için).
     */
    suspend fun resumeDue(now: Long): List<String> = mutex.withLock {
        val before = medications.getAllMedications().first().filter { it.isSuspended }.map { it.id }.toSet()
        for (group in groups.getGroups().first()) {
            val due = group.plannedResumeMillis ?: continue
            if (group.isPaused && due <= now) {
                resumeGroupLocked(group.id, now, ShiftChoice { group.shiftOnAutoResume })
            }
        }
        val duePauses = pauses.getAllPauses().first().filter {
            it.reason == PauseReason.SUSPENDED && it.endMillis == null && (it.plannedEndMillis ?: Long.MAX_VALUE) <= now
        }
        for (pause in duePauses) {
            val medication = medication(pause.medicationId) ?: continue
            if (medication.isArchived) continue
            reconcile(medication.copy(manuallySuspended = false), now, ShiftChoice { pause.shiftOnAutoResume })
        }
        medications.getAllMedications().first().filter { it.id in before && !it.isSuspended }.map { it.name }
    }

    // --- İç işleyiş ---

    private suspend fun resumeGroupLocked(groupId: String, now: Long, shift: ShiftChoice) {
        val group = groups.getGroup(groupId) ?: return
        groups.updateGroup(group.copy(pausedSince = null, plannedResumeMillis = null, shiftOnAutoResume = false))
        for (id in memberIds(groupId)) medication(id)?.let { reconcile(it, now, shift) }
    }

    private suspend fun reconcileAll(medicationIds: Collection<String>, now: Long) {
        for (id in medicationIds) medication(id)?.let { reconcile(it, now, ShiftChoice { false }) }
    }

    /**
     * [medication]'ın (kendi askısı güncellenmiş haliyle) durumunu gruplarıyla birlikte hesaplar;
     * ara dönemlerini açar/kapatır, değiştiyse alarmları kapatır ya da kurar.
     */
    private suspend fun reconcile(medication: Medication, now: Long, shift: ShiftChoice) {
        if (medication.isArchived) {
            medications.updateMedication(medication)
            return
        }
        val groupPaused = isPausedByGroups(medication.id)
        if (groupPaused) pauses.openPause(medication.id, PauseReason.GROUP, now)
        val inactive = medication.manuallySuspended || groupPaused
        val wasInactive = medication.isSuspended

        if (inactive) {
            if (!medication.manuallySuspended) pauses.closePause(medication.id, PauseReason.SUSPENDED, now)
            if (!groupPaused) pauses.closePause(medication.id, PauseReason.GROUP, now)
            val updated = medication.copy(isSuspended = true)
            medications.updateMedication(updated)
            if (!wasInactive) scheduling.disarm(updated, now)
            return
        }

        // Etkin: açık dönemler kapanır; "kaldığı yerden" seçildiyse kayma kaydedilir.
        // Kayma, durmanın başladığı günden bugüne kadar sayılır ve şimdi kapanan döneme yazılır;
        // böylece devam edilen günden itibaren geçerli olur (ScheduleShift.fromDayMillis).
        val periods = pauses.getAllPauses().first().filter { it.medicationId == medication.id }
        val inactiveSince = PausePeriods.inactiveSince(periods)
        val closingNow = periods.filter { it.endMillis == null && it.reason != PauseReason.ARCHIVED }.minByOrNull { it.startMillis }
        pauses.closePause(medication.id, PauseReason.SUSPENDED, now)
        pauses.closePause(medication.id, PauseReason.GROUP, now)
        if (wasInactive && inactiveSince != null && closingNow != null && isAffectedByShift(medication) &&
            shift.continueWhereStopped(medication.id)
        ) {
            val days = FrequencyCalculator.calendarDaysBetween(inactiveSince.startMillis, now)
            if (days > 0) pauses.setShiftDays(closingNow.id, days)
        }
        medications.updateMedication(medication.copy(isSuspended = false))
        if (wasInactive) {
            // Kaymalar ilaç okunurken ara dönemlerinden yüklenir; güncel hâliyle kurulur.
            scheduling.arm(medication(medication.id) ?: medication.copy(isSuspended = false))
        }
    }

    private suspend fun isPausedByGroups(medicationId: String): Boolean {
        val groupIds = groups.getMembers().first().filter { it.medicationId == medicationId }.map { it.groupId }.toSet()
        if (groupIds.isEmpty()) return false
        return groups.getGroups().first().filter { it.id in groupIds }.all { it.isPaused }
    }

    private suspend fun memberIds(groupId: String): List<String> =
        groups.getMembers().first().filter { it.groupId == groupId }.map { it.medicationId }

    private suspend fun medication(id: String): Medication? = medications.getMedicationById(id).firstOrNull()

    companion object {
        /** "Takvime göre / kaldığı yerden" sorusu yalnızca bu ilaçlarda anlamlıdır. */
        fun isAffectedByShift(medication: Medication): Boolean =
            medication.frequencyType == FrequencyType.INTERVAL ||
                medication.frequencyType == FrequencyType.CYCLIC ||
                (medication.treatmentDurationDays ?: 0) > 0
    }
}

/** Ara dönemleri üzerinde saf hesaplar. */
object PausePeriods {
    /**
     * İlacın şu an süren kesintisiz durma döneminin ilk ara kaydı: açık askı ya da grup dönemlerinden
     * başlayıp, bunlarla örtüşen ya da bitişik eski dönemlere doğru geriye gider. Arşiv sayılmaz.
     */
    fun inactiveSince(periods: List<MedicationPause>): MedicationPause? {
        val relevant = periods.filter { it.reason != PauseReason.ARCHIVED }
        val open = relevant.filter { it.endMillis == null }
        if (open.isEmpty()) return null
        var earliest = open.minBy { it.startMillis }
        var changed = true
        while (changed) {
            changed = false
            relevant.filter { it.endMillis != null && it.endMillis >= earliest.startMillis && it.startMillis < earliest.startMillis }
                .minByOrNull { it.startMillis }
                ?.let { earliest = it; changed = true }
        }
        return earliest
    }
}
