package com.gokcank.curalis.domain.model

import java.util.UUID

data class Medication(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val barcode: String? = null,
    val activeIngredient: String? = null,
    val form: String? = null,
    val formType: MedicationForm = MedicationForm.PILL,
    val colorHex: String = "#1E88E5",
    val iconShape: String = "PILL",
    val dosage: String? = null,
    val unit: String? = null,
    val notes: String? = null,
    val mealInstruction: MealInstruction = MealInstruction.DOES_NOT_MATTER,
    val expiryDate: Long? = null,
    val frequencyType: FrequencyType = FrequencyType.DAILY,
    val intervalDays: Int? = null,
    val specificDays: List<Int> = emptyList(), // 1=Mon, 7=Sun
    val activeDays: Int? = null, // for cyclic (e.g. 21)
    val restDays: Int? = null, // for cyclic (e.g. 7)
    // Yalnızca CYCLIC için anlamlıdır: açıksa dinlenme günlerinde de bir hatırlatıcı
    // üretilir (plasebo hap — ör. doğum kontrol paketindeki boş/plasebo haplar), ama
    // bu dozlar uyum yüzdesi hesaplarına dahil edilmez (bkz. Reminder.isPlacebo).
    val hasPlaceboDays: Boolean = false,
    val startDate: Long = System.currentTimeMillis(),
    val initialStock: Int? = null,
    val currentStock: Int? = null,
    val refillThreshold: Int? = null,
    val isRefillReminderEnabled: Boolean = false,
    // Kullanıcı bu ilacı resmi ilaç veritabanından (TİTCK önerisi) mi seçti,
    // yoksa adını elle mi girdi. Bkz. glossary.md "Verified Information / User Information".
    val isVerifiedSource: Boolean = false,
    // Kullanıcı ilacı sildiğinde geçmiş doz kayıtlarını korumayı seçtiyse, ilaç satırı
    // gerçekten silinmez; yalnızca aktif listelerden gizlenir ("arşivlenir"). Böylece
    // geçmiş hatırlatıcılar hâlâ bu ilacın adını/detaylarını çözebilir.
    val isArchived: Boolean = false,
    // Arşivden farklı: ilaç silinmez/gizlenmez, listede kalır ama yeni hatırlatıcı
    // üretilmez ve alarmlar kurulmaz — geçici duraklatma (ör. tedaviye ara verildi).
    // Kullanıcı istediğinde "Devam Et" ile kaldığı yerden devam eder.
    val isSuspended: Boolean = false,
    // İlacın kendisi "Askıya Al" ile durduruldu mu (ADR-015). [isSuspended] bunun ve tedavi
    // gruplarının birlikte sonucudur; uygulamanın geri kalanı yalnızca [isSuspended]'ı okur.
    val manuallySuspended: Boolean = false,
    // Tedavi süresi (gün) — ilaç kutusunun son kullanma tarihinden (expiryDate) farklı
    // olarak, bu tedavinin kaç gün süreceğini belirtir (ör. "10 günlük antibiyotik").
    // Yalnızca bilgilendirme amaçlıdır; süre dolduğunda ilaç otomatik arşivlenmez.
    val treatmentDurationDays: Int? = null,
    // Reçete (Rx) numarası — eczaneden yenileme talep ederken referans olarak kullanılır.
    val rxNumber: String? = null,
    // Cihazda saklanan bir ilaç fotoğrafının dosya yolu (bkz. MedicationPhotoStorage).
    // Hiçbir sunucuya yüklenmez.
    val photoPath: String? = null,
    // Bu ilacı reçete eden/takip eden doktor (bkz. Doctor). İsteğe bağlıdır.
    val doctorId: String? = null,
    // Saatler "yarından itibaren" değiştirildiyse yeni [times] listesinin geçerli olduğu an
    // (yarının başlangıcı). Bu andan önce yeni saatler için doz kaydı üretilmez ve alarm
    // kurulmaz; bugünün eski saatteki dozları korunur. null = saatler zaten geçerli.
    val timesEffectiveFrom: Long? = null,
    val times: List<MedicationTime> = emptyList(),
    // "Kaldığı yerden devam" kaymaları (ADR-015); ara dönemlerinden okunur, ilaç satırında saklanmaz.
    val scheduleShifts: List<ScheduleShift> = emptyList()
)

data class MedicationTime(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int,
    val minute: Int,
    val dose: String? = null
)
