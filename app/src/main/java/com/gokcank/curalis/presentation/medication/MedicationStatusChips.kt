package com.gokcank.curalis.presentation.medication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.LocalCuralisColors
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.usecase.FrequencyCalculator
import com.gokcank.curalis.presentation.components.InfoChip
import java.text.DateFormat
import java.util.Date

/** Stok uyarısı açıksa ve kalan stok eşiğe (varsayılan 5) indiyse. */
val Medication.isLowStock: Boolean
    get() = isRefillReminderEnabled && currentStock?.let { it <= (refillThreshold ?: DEFAULT_REFILL_THRESHOLD) } == true

private const val DEFAULT_REFILL_THRESHOLD = 5

/** İlaçta dikkat isteyen bir durum var mı (askıda, tedavi süresi doldu, stok azaldı). */
fun Medication.hasStatus(): Boolean =
    isSuspended || FrequencyCalculator.remainingTreatmentDays(this) == 0 || isLowStock

/**
 * İlacın dikkat isteyen durumları: askıda (neden ve dönüş tarihiyle), tedavi süresi doldu, stok
 * azaldı. İlaçlar listesinde ve İlaç sayfasında aynı görünür. Durum yoksa hiçbir şey çizmez.
 * Düşük stok bir hata değil, dikkat gerektiren bir durumdur: uyarı rengi kullanılır (design-system.md).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationStatusChips(
    medication: Medication,
    pausedGroupNames: List<String>,
    plannedResumeMillis: Long?,
    modifier: Modifier = Modifier
) {
    if (!medication.hasStatus()) return
    val semantic = LocalCuralisColors.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (medication.isSuspended) {
            val resumeDate = plannedResumeMillis?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) }
            InfoChip(
                icon = Icons.Default.PauseCircle,
                // Neden durduğu: kendi askısı (dönüş tarihiyle) ya da duraklatılan grupları.
                text = when {
                    medication.manuallySuspended && resumeDate != null -> stringResource(R.string.suspended_until_chip, resumeDate)
                    medication.manuallySuspended -> stringResource(R.string.suspended_chip_label)
                    else -> stringResource(R.string.paused_by_groups_chip, pausedGroupNames.joinToString(", "))
                },
                containerColor = semantic.warningContainer,
                contentColor = semantic.onWarningContainer
            )
        }
        if (FrequencyCalculator.remainingTreatmentDays(medication) == 0) {
            InfoChip(
                icon = Icons.Default.EventBusy,
                text = stringResource(R.string.treatment_ended_chip),
                containerColor = semantic.warningContainer,
                contentColor = semantic.onWarningContainer
            )
        }
        if (medication.isLowStock) {
            InfoChip(
                icon = Icons.Default.Warning,
                text = stringResource(R.string.stock_low_chip, medication.currentStock ?: 0),
                containerColor = semantic.warningContainer,
                contentColor = semantic.onWarningContainer
            )
        }
    }
}
