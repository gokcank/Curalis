package com.gokcank.curalis.presentation.timeline

import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState

/** Yanıt bekleyen doz: alınabilir, atlanabilir; tek yerde tanımlı (ekran ve toplu işlemler aynı kuralı kullanır). */
val ReminderState.isPending: Boolean
    get() = this == ReminderState.SCHEDULED || this == ReminderState.DELIVERED || this == ReminderState.SNOOZED

/** Yeniden planlanabilen ve ertelenebilen doz: henüz ertelenmemiş, bekleyen doz. */
val ReminderState.canReschedule: Boolean
    get() = this == ReminderState.SCHEDULED || this == ReminderState.DELIVERED

/** "Aslında aldım" ile düzeltilebilen karar: kaçırıldı ya da atlandı. */
val ReminderState.isCorrectable: Boolean
    get() = this == ReminderState.MISSED || this == ReminderState.SKIPPED

/** Dozun geçerli saati: yeniden planlandıysa yeni saati. */
val Reminder.effectiveTimeMillis: Long
    get() = rescheduledToMillis ?: timeInMillis

/**
 * Seçili günün özeti: alınan doz sayısı / toplam doz. Plasebo dozları sayılmaz; ertelenmiş bir
 * dozun yerini ertelemeyle kurulan yeni doz aldığı için ertelenen asıl doz da ayrıca sayılmaz.
 */
data class DaySummary(val taken: Int, val total: Int)

fun daySummary(items: List<TimelineItem>): DaySummary {
    val counted = items.filterNot { it.reminder.isPlacebo || it.reminder.state == ReminderState.SNOOZED }
    return DaySummary(
        taken = counted.count { it.reminder.state == ReminderState.TAKEN },
        total = counted.size
    )
}

/**
 * "Sıradaki" kartında gösterilecek doz: henüz ertelenmemiş bekleyen dozlar içinde saati en erken
 * olan. Saati geçmiş ama hâlâ yanıt bekleyen doz da sayılır; yapılacak ilk iş odur.
 */
fun nextDose(items: List<TimelineItem>): TimelineItem? =
    items.filter { it.reminder.state.canReschedule }
        .minByOrNull { it.reminder.effectiveTimeMillis }
