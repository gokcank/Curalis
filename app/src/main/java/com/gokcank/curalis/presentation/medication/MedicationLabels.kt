package com.gokcank.curalis.presentation.medication

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.gokcank.curalis.R
import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.Medication
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * İlacın sıklığını kısa metne çeviren işlev: "Her gün", "Pzt, Çar, Cum", "2 günde bir", "21 gün
 * kullan / 7 gün ara", "Gerektiğinde". Dönen işlev Compose dışında da (ör. paylaşma metninde)
 * çağrılabilir.
 */
@Composable
fun rememberFrequencyLabel(): (Medication) -> String {
    val locale = LocalConfiguration.current.locales[0]
    val daily = stringResource(R.string.freq_every_day_chip)
    val asNeeded = stringResource(R.string.freq_as_needed_chip)
    val intervalPattern = stringResource(R.string.freq_every_x_days_chip)
    val cyclicPattern = stringResource(R.string.freq_cyclic_chip)
    return { med ->
        when (med.frequencyType) {
            FrequencyType.DAILY -> daily
            FrequencyType.SPECIFIC_DAYS -> med.specificDays.sorted().joinToString(", ") { day ->
                DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, locale)
            }
            FrequencyType.INTERVAL -> String.format(locale, intervalPattern, med.intervalDays ?: 2)
            FrequencyType.CYCLIC -> String.format(locale, cyclicPattern, med.activeDays ?: 21, med.restDays ?: 7)
            FrequencyType.AS_NEEDED -> asNeeded
        }
    }
}

/** Hatırlatma saatleri "08:00, 20:00" biçiminde; saat yoksa boş. */
fun timesLabel(medication: Medication): String =
    medication.times.joinToString(", ") { String.format(Locale.getDefault(), "%02d:%02d", it.hour, it.minute) }
