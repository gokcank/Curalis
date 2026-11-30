package com.gokcank.curalis.presentation.medication.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gokcank.curalis.R
import com.gokcank.curalis.domain.model.Medication

/**
 * Silme penceresi: arşive taşı (yalnızca arşivde değilse) ya da geçmişiyle birlikte tamamen sil.
 * Yıkıcı "hepsini sil" eylemi kasıtlı olarak pencerenin "vazgeç" yerinde değil, ayrı ve bariz bir
 * yerde durur; "vazgeç" gerçekten yalnızca iptal anlamına gelir.
 */
@Composable
fun DeleteMedicationDialog(
    medication: Medication,
    onArchive: () -> Unit,
    onDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_medication_title)) },
        text = {
            Column {
                Text(stringResource(R.string.delete_medication_message, medication.name))
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDeleteAll, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.delete_medication_all_button), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (!medication.isArchived) {
                TextButton(onClick = onArchive) { Text(stringResource(R.string.delete_medication_archive_button)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/**
 * "Tedaviyi bitir" onayı. Tedaviyi bitirmek arşivlemektir: hatırlatmalar ve gelecek dozlar kalkar,
 * geçmiş korunur, ilaç Arşiv sekmesinden geri alınabilir.
 */
@Composable
fun EndTreatmentDialog(medication: Medication, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.end_treatment_dialog_title)) },
        text = { Text(stringResource(R.string.end_treatment_dialog_message, medication.name)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.end_treatment_action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/**
 * Stok penceresi: bir kutu (başlangıç stoğu kadar) eklemek ya da stoğu elle girmek. Başlangıç
 * stoğu yoksa yalnızca elle giriş gösterilir.
 */
@Composable
fun StockDialog(
    medication: Medication,
    onAddBox: () -> Unit,
    onSetStock: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    val boxSize = medication.initialStock?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(medication.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.stock_current, medication.currentStock ?: 0))
                if (boxSize != null) {
                    FilledTonalButton(onClick = onAddBox, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.stock_add_box, boxSize))
                    }
                }
                OutlinedTextField(
                    value = entered,
                    onValueChange = { value -> entered = value.filter { it.isDigit() }.take(5) },
                    label = { Text(stringResource(R.string.stock_enter_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { entered.toIntOrNull()?.let(onSetStock) },
                enabled = entered.toIntOrNull() != null
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
