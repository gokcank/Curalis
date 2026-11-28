package com.gokcank.curalis.domain.model

/**
 * "Kaldığı yerden devam" (ADR-015): [fromDayMillis] gününden (devam edilen günün başı) itibaren
 * "X günde bir" ve döngülü sayım ile tedavi bitişi [days] tam gün kayar. Önceki günler değişmez.
 */
data class ScheduleShift(val fromDayMillis: Long, val days: Int)
