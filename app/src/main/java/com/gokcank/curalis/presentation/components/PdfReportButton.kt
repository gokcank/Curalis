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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfReportGenerator = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, PdfReportGeneratorEntryPoint::class.java)
            .pdfReportGenerator()
    }
    var showOptions by remember { mutableStateOf(false) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var summary by remember { mutableStateOf<ReportSummary?>(null) }

    IconButton(onClick = { showOptions = true }) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = stringResource(R.string.generate_pdf_report_content_desc)
        )
    }

    if (showOptions) {
        ReportOptionsDialog(
            medications = medications,
            onDismiss = { showOptions = false },
            onConfirm = { start, end, medicationId, includeAdherence, includeMedList, includeVitals, language ->
                showOptions = false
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
