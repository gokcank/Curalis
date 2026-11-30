package com.gokcank.curalis.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import com.gokcank.curalis.core.theme.SectionGradientBottom
import com.gokcank.curalis.core.theme.ThemeMode
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.gokcank.curalis.core.theme.rememberSectionThemeMode
import com.gokcank.curalis.core.theme.sectionBackgroundModifier
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gokcank.curalis.presentation.medication.addedit.AddEditMedicationScreen
import com.gokcank.curalis.presentation.medication.list.MedicationListScreen
import com.gokcank.curalis.presentation.lock.AppLockSettingsScreen
import com.gokcank.curalis.presentation.settings.SettingsScreen
import com.gokcank.curalis.presentation.backup.BackupScreen
import com.gokcank.curalis.presentation.about.AboutScreen
import com.gokcank.curalis.presentation.doctor.DoctorListScreen
import com.gokcank.curalis.presentation.doctor.AddEditDoctorScreen
import com.gokcank.curalis.presentation.appointment.AppointmentListScreen
import com.gokcank.curalis.presentation.appointment.AddEditAppointmentScreen
import com.gokcank.curalis.presentation.vital.VitalListScreen
import com.gokcank.curalis.presentation.vital.AddEditVitalScreen

@Composable
fun NavGraph(
    pendingRoute: String? = null,
    onPendingRouteOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = TopLevelTab.forRoute(backStackEntry?.destination?.route)

    // Bir bildirimin istediği ekran (bkz. OpenDestination) açılır: bir sekmenin köküyse o sekmeye
    // geçilir, değilse açık sekmenin üstüne açılır ve geri tuşu oraya döner.
    LaunchedEffect(pendingRoute) {
        if (pendingRoute != null) {
            val tab = TopLevelTab.forRoute(pendingRoute)
            if (tab != null) navController.navigateToTab(tab)
            else navController.navigate(pendingRoute) { launchSingleTop = true }
            onPendingRouteOpened()
        }
    }

    // ADR-016: açık temada her ekranın zemini ekrana sabit bölüm gradyanıdır. Gradyan bir kez
    // burada çizilir; içerideki ekranların Scaffold zemini (colorScheme.background) saydam
    // yapılarak gradyan görünür bırakılır. Koyu temalarda bu kutu düz zemin rengini çizer.
    val themeMode by rememberSectionThemeMode()
    Box(modifier = Modifier.fillMaxSize().then(sectionBackgroundModifier(themeMode))) {
        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(background = Color.Transparent)) {
        // Alt menü yalnızca sekme köklerinde görünür (ADR-016). Dış Scaffold sistem çubuklarına pay
        // bırakmaz; alt menü kendi payını alır, içerideki ekranlar kendi üst/alt paylarını yönetir.
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (currentTab != null) {
                    CuralisBottomBar(
                        selected = currentTab,
                        onSelect = { navController.navigateToTab(it) }
                    )
                }
            }
        ) { barPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelTab.START.route,
                modifier = Modifier
                    .padding(barPadding)
                    .consumeWindowInsets(barPadding)
            ) {
                composable(route = Screen.Settings.route) {
                    SettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToBackup = { navController.navigate(Screen.Backup.route) },
                        onNavigateToNotificationSettings = { navController.navigate(Screen.NotificationSettings.route) },
                        onNavigateToAppLockSettings = { navController.navigate(Screen.AppLockSettings.route) },
                        onNavigateToHelpCenter = { navController.navigate(Screen.HelpCenter.route) },
                        onNavigateToAbout = { navController.navigate(Screen.About.route) }
                    )
                }

                composable(route = Screen.HelpCenter.route) {
                    com.gokcank.curalis.presentation.help.HelpCenterScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(route = Screen.NotificationSettings.route) {
                    com.gokcank.curalis.presentation.notificationsettings.NotificationSettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToTroubleshooting = { navController.navigate(Screen.ReminderTroubleshooting.route) }
                    )
                }

                composable(route = Screen.ReminderTroubleshooting.route) {
                    com.gokcank.curalis.presentation.troubleshooting.ReminderTroubleshootingScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(route = Screen.AppLockSettings.route) {
                    AppLockSettingsScreen(onNavigateBack = { navController.popBackStack() })
                }

                composable(route = Screen.Backup.route) {
                    BackupScreen(onNavigateBack = { navController.popBackStack() })
                }
                
                composable(route = Screen.About.route) {
                    AboutScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) }
                    )
                }

                composable(route = Screen.PrivacyPolicy.route) {
                    com.gokcank.curalis.presentation.about.PrivacyPolicyScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(route = Screen.MedicationList.route) {
                    MedicationListScreen(
                        onNavigateToAddEdit = { medicationId ->
                            navController.navigate(Screen.AddEditMedication.passMedicationId(medicationId))
                        },
                        onOpenMedication = { medicationId ->
                            navController.navigate(Screen.MedicationDetail.passMedicationId(medicationId))
                        },
                        onNavigateToStockHistory = { navController.navigate(Screen.StockHistoryList.route) },
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                    )
                }
                composable(
                    route = Screen.MedicationDetail.route,
                    arguments = listOf(navArgument("medicationId") { type = NavType.StringType })
                ) {
                    com.gokcank.curalis.presentation.medication.detail.MedicationDetailScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onEdit = { medicationId ->
                            navController.navigate(Screen.AddEditMedication.passMedicationId(medicationId))
                        }
                    )
                }
                composable(route = Screen.StockHistoryList.route) {
                    com.gokcank.curalis.presentation.stockhistory.StockHistoryListScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AddEditMedication.route,
                    arguments = listOf(
                        navArgument("medicationId") {
                            type = NavType.StringType
                            nullable = true
                        }
                    )
                ) {
                    AddEditMedicationScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }

                // Doctors
                composable(route = Screen.DoctorList.route) {
                    DoctorListScreen(
                        onAddDoctorClick = { navController.navigate(Screen.AddEditDoctor.route) },
                        onDoctorClick = { doctorId ->
                            navController.navigate(Screen.AddEditDoctor.passDoctorId(doctorId))
                        },
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToEmergencyContacts = { navController.navigate(Screen.EmergencyContactList.route) }
                    )
                }
                composable(
                    route = Screen.AddEditDoctor.route,
                    arguments = listOf(navArgument("doctorId") { type = NavType.StringType; nullable = true })
                ) {
                    AddEditDoctorScreen(onNavigateBack = { navController.popBackStack() })
                }

                // Emergency Contacts
                composable(route = Screen.EmergencyContactList.route) {
                    com.gokcank.curalis.presentation.emergencycontact.EmergencyContactListScreen(
                        onAddContactClick = { navController.navigate(Screen.AddEditEmergencyContact.route) },
                        onContactClick = { contactId ->
                            navController.navigate(Screen.AddEditEmergencyContact.passContactId(contactId))
                        },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AddEditEmergencyContact.route,
                    arguments = listOf(navArgument("contactId") { type = NavType.StringType; nullable = true })
                ) {
                    com.gokcank.curalis.presentation.emergencycontact.AddEditEmergencyContactScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Appointments
                composable(route = Screen.AppointmentList.route) {
                    AppointmentListScreen(
                        onAddAppointmentClick = { navController.navigate(Screen.AddEditAppointment.route) },
                        onAppointmentClick = { appointmentId -> 
                            navController.navigate(Screen.AddEditAppointment.passAppointmentId(appointmentId))
                        },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AddEditAppointment.route,
                    arguments = listOf(navArgument("appointmentId") { type = NavType.StringType; nullable = true })
                ) {
                    AddEditAppointmentScreen(onNavigateBack = { navController.popBackStack() })
                }

                // Vitals
                composable(route = Screen.VitalList.route) {
                    VitalListScreen(
                        onAddVitalClick = { navController.navigate(Screen.AddEditVital.route) },
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToReminderSettings = { navController.navigate(Screen.VitalReminderSettings.route) }
                    )
                }
                composable(route = Screen.VitalReminderSettings.route) {
                    com.gokcank.curalis.presentation.vital.VitalReminderSettingsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AddEditVital.route,
                    arguments = listOf(navArgument("vitalId") { type = NavType.StringType; nullable = true })
                ) {
                    AddEditVitalScreen(onNavigateBack = { navController.popBackStack() })
                }

                // Calendar, Timeline & Analytics
                composable(route = Screen.Calendar.route) {
                    com.gokcank.curalis.presentation.calendar.AdherenceCalendarScreen(
                        onNavigateToAnalytics = { navController.navigate(Screen.Analytics.route) },
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                    )
                }
                composable(route = Screen.DailyTimeline.route) {
                    com.gokcank.curalis.presentation.timeline.DailyTimelineScreen(
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                        onNavigateToTroubleshooting = { navController.navigate(Screen.ReminderTroubleshooting.route) },
                        onNavigateToAppointments = { navController.navigate(Screen.AppointmentList.route) }
                    )
                }
                composable(route = Screen.HealthHub.route) {
                    com.gokcank.curalis.presentation.health.HealthHubScreen(
                        onNavigateToVitals = { navController.navigate(Screen.VitalList.route) },
                        onNavigateToSymptoms = { navController.navigate(Screen.SymptomList.route) },
                        onNavigateToDailyNotes = { navController.navigate(Screen.DailyNoteList.route) },
                        onNavigateToAppointments = { navController.navigate(Screen.AppointmentList.route) },
                        onNavigateToDoctors = { navController.navigate(Screen.DoctorList.route) },
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                    )
                }
                composable(route = Screen.Analytics.route) {
                    com.gokcank.curalis.presentation.analytics.AdherenceAnalyticsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Symptoms
                composable(route = Screen.SymptomList.route) {
                    com.gokcank.curalis.presentation.symptom.SymptomListScreen(
                        onAddSymptomClick = { navController.navigate(Screen.AddEditSymptom.route) },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(route = Screen.AddEditSymptom.route) {
                    com.gokcank.curalis.presentation.symptom.AddEditSymptomScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Daily Notes
                composable(route = Screen.DailyNoteList.route) {
                    com.gokcank.curalis.presentation.dailynote.DailyNoteListScreen(
                        onOpenNote = { dateMillis -> navController.navigate(Screen.AddEditDailyNote.passDateMillis(dateMillis)) },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AddEditDailyNote.route,
                    arguments = listOf(navArgument("dateMillis") { type = NavType.LongType })
                ) {
                    com.gokcank.curalis.presentation.dailynote.AddEditDailyNoteScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
        }
    }
}

/** Sekmeye geçer: o sekmenin kaydedilmiş yığınını geri getirir, öteki sekmeninkini saklar. */
private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun CuralisBottomBar(selected: TopLevelTab, onSelect: (TopLevelTab) -> Unit) {
    // Açık temada gradyanın alt rengi (ADR-016), üstte ince bir çizgi; koyu temalarda varsayılan.
    val themeMode by rememberSectionThemeMode()
    val light = themeMode == ThemeMode.LIGHT
    Column {
        if (light) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = if (light) SectionGradientBottom else NavigationBarDefaults.containerColor
        ) {
            TopLevelTab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == selected,
                    onClick = { if (tab != selected) onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = { Text(stringResource(tab.labelRes)) }
                )
            }
        }
    }
}
