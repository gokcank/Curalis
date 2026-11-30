package com.gokcank.curalis.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gokcank.curalis.R
import com.gokcank.curalis.core.theme.LocalCuralisColors
import com.gokcank.curalis.core.theme.SectionAdherenceGreen
import com.gokcank.curalis.core.theme.SectionStreakFlame
import com.gokcank.curalis.domain.usecase.ReminderHealthReport
import java.util.Locale

/** Ekran her ön plana geldiğinde Bugün durumunu yeniler (izinler, saat dilimi, seri). */
@Composable
fun RefreshTodayStatusOnResume(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

/** Seri ve son 30 günün uyumu; ikisi de yoksa hiçbir şey çizmez. */
@Composable
fun TodayStreakAndAdherence(streakDays: Int, monthlyAdherencePercentage: Int?) {
    if (streakDays <= 0 && monthlyAdherencePercentage == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (streakDays > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = null,
                    tint = SectionStreakFlame,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.today_streak, streakDays),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        monthlyAdherencePercentage?.let { pct ->
            Text(
                text = stringResource(R.string.today_adherence_30_days, pct),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SectionAdherenceGreen
            )
        }
    }
}

/**
 * Saat dilimi değişince eski ve yeni saat dilimini, aradaki farkı ve hatırlatmaların yeni
 * yerel saatlerini gösterir. Hatırlatmalar saatteki yerel saate bağlı olduğu için saatler
 * ilacın kendi saatleridir; yalnızca kullanıcıya açıklanır, hiçbir şey değiştirilmez.
 */
@Composable
fun TimeZoneChangeDialog(state: TimeZoneChangeDialogState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.time_zone_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.change.fromZoneId?.let {
                    Text(stringResource(R.string.time_zone_dialog_from, zoneLabel(it)))
                }
                Text(stringResource(R.string.time_zone_dialog_to, zoneLabel(state.change.toZoneId)))
                state.offsetDifferenceMinutes?.let {
                    Text(stringResource(R.string.time_zone_dialog_difference, offsetDifferenceLabel(it)))
                }
                if (state.medications.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.time_zone_dialog_explanation),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.medications.forEach { med ->
                        val times = med.times.joinToString(", ") {
                            String.format(Locale.getDefault(), "%02d:%02d", it.hour, it.minute)
                        }
                        Text(
                            text = "${med.name}: $times",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
        }
    )
}

/** "Europe/Istanbul (GMT+03:00)" — saat dilimi kimliği ve şu anki ofseti. */
private fun zoneLabel(zoneId: String): String {
    val offset = runCatching { java.time.ZoneId.of(zoneId).rules.getOffset(java.time.Instant.now()) }.getOrNull()
        ?: return zoneId
    val gmt = if (offset.totalSeconds == 0) "GMT" else "GMT${offset.id}"
    return "$zoneId ($gmt)"
}

/** Dakika cinsinden farkı "+8:00" / "−5:30" biçiminde yazar. */
internal fun offsetDifferenceLabel(minutes: Int): String {
    val sign = if (minutes < 0) "−" else "+"
    val abs = kotlin.math.abs(minutes)
    return String.format(Locale.ROOT, "%s%d:%02d", sign, abs / 60, abs % 60)
}

/**
 * Hatırlatmaların gelmeyebileceğini haber veren şerit: saati geçtiği halde çalmamış dozlar
 * ve kapalı izinler. Sorun giderilince kendiliğinden kaybolur; dokununca Hatırlatıcı Sorun
 * Giderme ekranı açılır. Hiçbir doz ya da ayar değiştirmez.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderHealthBanner(report: ReminderHealthReport, onClick: () -> Unit) {
    val semanticColors = LocalCuralisColors.current
    val issues = buildList {
        if (report.undeliveredDoseCount > 0) {
            add(
                pluralStringResource(
                    R.plurals.reminder_health_undelivered,
                    report.undeliveredDoseCount,
                    report.undeliveredDoseCount
                )
            )
        }
        if (report.notificationsBlocked) add(stringResource(R.string.reminder_health_notifications_blocked))
        if (report.exactAlarmsDenied) add(stringResource(R.string.reminder_health_exact_alarm_denied))
        if (report.batteryOptimized) add(stringResource(R.string.reminder_health_battery_optimized))
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = semanticColors.warningContainer,
            contentColor = semanticColors.onWarningContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.reminder_health_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                issues.forEach { issue ->
                    Text(text = "• $issue", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = stringResource(R.string.reminder_health_action),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
    }
}
