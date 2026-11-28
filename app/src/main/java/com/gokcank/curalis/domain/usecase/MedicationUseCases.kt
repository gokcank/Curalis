package com.gokcank.curalis.domain.usecase

import com.gokcank.curalis.core.utils.MedicationPhotoStorage
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.domain.repository.MedicationPauseRepository
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.repository.ReminderRepository
import javax.inject.Inject

class AddMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository
) {
    suspend operator fun invoke(medication: Medication) {
        repository.insertMedication(medication)
    }
}

class UpdateMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository
) {
    suspend operator fun invoke(medication: Medication) {
        repository.updateMedication(medication)
    }
}

class DeleteMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository,
    private val photoStorage: MedicationPhotoStorage
) {
    suspend operator fun invoke(medication: Medication) {
        repository.deleteMedication(medication)
        // Arşivlemede satır silinmediği için fotoğraf da silinmez; bu yalnızca kalıcı
        // silmede çalışır, aksi halde hâlâ görüntülenen bir arşiv kaydının fotoğrafı kaybolurdu.
        photoStorage.delete(medication.photoPath)
    }
}

/**
 * İlacı gerçekten silmek yerine aktif listelerden gizler ("arşivler"). Geçmiş
 * hatırlatıcı kayıtları (alındı/atlandı/kaçırıldı) etkilenmez; bu sayede uyum
 * geçmişi ilaç silindikten sonra da anlamlı kalır.
 */
class ArchiveMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository,
    private val reminderRepository: ReminderRepository,
    private val pauseRepository: MedicationPauseRepository
) {
    suspend operator fun invoke(medication: Medication, now: Long = System.currentTimeMillis()) {
        repository.updateMedication(medication.copy(isArchived = true))
        // Arşivde kalınan dönem saklanır; geri alınınca o günler doz göstermez (ADR-014).
        pauseRepository.openPause(medication.id, PauseReason.ARCHIVED, now)
        // Önümüzdeki günler için önceden yazılmış dozlar silinir; yoksa zaman çizelgesinde
        // 30 gün boyunca görünmeye devam eder, ilaç yeniden başlatılınca da aradaki günler
        // "kaçırıldı" sayılabilirdi. Devam ettirilince dozlar yeniden üretilir.
        reminderRepository.deleteUpcomingScheduledReminders(medication.id, now)
    }
}

/** Arşivlenmiş bir ilacı Aktif sekmesine geri döndürür. Hatırlatıcı üretimi ve alarm
 *  kurulumu bunu çağıran tarafın sorumluluğundadır (bkz. MedicationListViewModel). */
class UnarchiveMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository,
    private val pauseRepository: MedicationPauseRepository
) {
    suspend operator fun invoke(medication: Medication, now: Long = System.currentTimeMillis()) {
        repository.updateMedication(medication.copy(isArchived = false))
        pauseRepository.closePause(medication.id, PauseReason.ARCHIVED, now)
    }
}

/** İlacı geçici olarak duraklatır — arşivden farklı, ilaç listede kalır ama yeni
 *  hatırlatıcı üretilmez/alarm kurulmaz. */
class SuspendMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository,
    private val reminderRepository: ReminderRepository,
    private val pauseRepository: MedicationPauseRepository
) {
    suspend operator fun invoke(medication: Medication, now: Long = System.currentTimeMillis()) {
        repository.updateMedication(medication.copy(isSuspended = true, manuallySuspended = true))
        // Ara dönemi saklanır; devam edilince bu günler doz göstermez (ADR-014).
        pauseRepository.openPause(medication.id, PauseReason.SUSPENDED, now)
        // Önümüzdeki günler için önceden yazılmış dozlar silinir; yoksa zaman çizelgesinde
        // 30 gün boyunca görünmeye devam eder, ilaç yeniden başlatılınca da aradaki günler
        // "kaçırıldı" sayılabilirdi. Devam ettirilince dozlar yeniden üretilir.
        reminderRepository.deleteUpcomingScheduledReminders(medication.id, now)
    }
}

/** Askıya alınmış bir ilacı devam ettirir. Hatırlatıcı üretimi ve alarm kurulumu
 *  bunu çağıran tarafın sorumluluğundadır (bkz. MedicationListViewModel). */
class ResumeMedicationUseCase @Inject constructor(
    private val repository: MedicationRepository,
    private val pauseRepository: MedicationPauseRepository
) {
    suspend operator fun invoke(medication: Medication, now: Long = System.currentTimeMillis()) {
        repository.updateMedication(medication.copy(isSuspended = false, manuallySuspended = false))
        pauseRepository.closePause(medication.id, PauseReason.SUSPENDED, now)
    }
}

class GetMedicationsUseCase @Inject constructor(
    private val repository: MedicationRepository
) {
    operator fun invoke() = repository.getAllMedications()
}

class GetMedicationByIdUseCase @Inject constructor(
    private val repository: MedicationRepository
) {
    operator fun invoke(id: String) = repository.getMedicationById(id)
}

class SearchMedicationsUseCase @Inject constructor(
    private val repository: MedicationRepository
) {
    operator fun invoke(query: String) = repository.searchMedications(query)
}

class ValidateMedicationUseCase @Inject constructor() {
    operator fun invoke(name: String): Boolean {
        return name.isNotBlank()
    }
}
