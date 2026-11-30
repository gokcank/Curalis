package com.gokcank.curalis.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.gokcank.curalis.R
import com.gokcank.curalis.core.utils.PdfReportGeneratorEntryPoint
import com.gokcank.curalis.core.utils.ReportSummary
import com.gokcank.curalis.domain.model.Medication
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch
import java.io.File

/**
 * Üst çubuktaki "PDF rapor" düğmesi: rapor seçenekleri penceresini açar, raporu üretir ve
 * önizlemesini gösterir. [medications] rapor seçeneklerindeki ilaç filtresini doldurur.
 */
@Composable
fun PdfReportButton(medications: List<Medication>) {
    var showOptions by remember { mutableStateOf(false) }
    IconButton(onClick = { showOptions = true }) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = stringResource(R.string.generate_pdf_report_content_desc)
        )
    }
    PdfReportFlow(medications = medications, showOptions = showOptions, onOptionsClosed = { showOptions = false })
}

/**
 * PDF rapor akışı: [showOptions] açıkken seçenekler penceresi, ardından üretilen raporun önizlemesi.
 * Düğmesi başka yerde olan ekranlar (ör. üç nokta menüsü) bunu doğrudan kullanır.
 */
@Composable
fun PdfReportFlow(medications: List<Medication>, showOptions: Boolean, onOptionsClosed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfReportGenerator = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, PdfReportGeneratorEntryPoint::class.java)
            .pdfReportGenerator()
    }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var summary by remember { mutableStateOf<ReportSummary?>(null) }

    if (showOptions) {
        ReportOptionsDialog(
            medications = medications,
            onDismiss = onOptionsClosed,
            onConfirm = { start, end, medicationId, includeAdherence, includeMedList, includeVitals, language ->
                onOptionsClosed()
                scope.launch {
                    val result = pdfReportGenerator.generateReport(
                        startMillis = start,
                        endMillis = end,
                        medicationIds = medicationId?.let { setOf(it) },
                        includeAdherenceSummary = includeAdherence,
                        includeMedicationList = includeMedList,
                        includeVitals = includeVitals,
                        language = language
                    )
                    previewFile = result.file
                    summary = result.summary
                }
            }
        )
    }

    previewFile?.let { file ->
        PdfPreviewDialog(
            file = file,
            onDismiss = { previewFile = null; summary = null },
            onShare = { pdfReportGenerator.shareReport(context, file) },
            summary = summary
        )
    }
}
