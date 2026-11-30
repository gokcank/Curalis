package com.gokcank.curalis.presentation.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.gokcank.curalis.R
import com.gokcank.curalis.presentation.analytics.StatisticsTab
import com.gokcank.curalis.presentation.calendar.AdherenceCalendarViewModel
import com.gokcank.curalis.presentation.calendar.CalendarTab
import com.gokcank.curalis.presentation.components.PdfReportButton

/**
 * Geçmiş sekmesi (ADR-016): takvim ve istatistik tek ekranda, üstte "Takvim | İstatistik" seçimi.
 * PDF rapor bu ekranın üst çubuğundadır. Seçilen bölüm sekmeler arasında gidip gelince korunur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onNavigateToSettings: () -> Unit,
    calendarViewModel: AdherenceCalendarViewModel = hiltViewModel()
) {
    val medicationsMap by calendarViewModel.medicationsMap.collectAsState()
    var section by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(stringResource(R.string.history_calendar), stringResource(R.string.history_statistics))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_history), fontWeight = FontWeight.Bold) },
                actions = {
                    PdfReportButton(medications = medicationsMap.values.toList())
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                labels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = section == index,
                        onClick = { section = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size)
                    ) { Text(label) }
                }
            }
            when (section) {
                0 -> CalendarTab(calendarViewModel)
                else -> StatisticsTab()
            }
        }
    }
}
