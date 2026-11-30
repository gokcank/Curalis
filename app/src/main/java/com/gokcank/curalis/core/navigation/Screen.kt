package com.gokcank.curalis.core.navigation

sealed class Screen(val route: String) {
    data object MedicationList : Screen("medication_list_screen")
    /** İlaç sayfası (ADR-016): bilgiler, program, stok, gruplar, son dozlar ve işlemler. */
    data object MedicationDetail : Screen("medication_detail_screen/{medicationId}") {
        fun passMedicationId(medicationId: String): String = "medication_detail_screen/$medicationId"
    }
    data object AddEditMedication : Screen("add_edit_medication_screen?medicationId={medicationId}") {
        fun passMedicationId(medicationId: String?): String {
            return "add_edit_medication_screen?medicationId=$medicationId"
        }
    }

    /** Sağlık sekmesinin kökü (ADR-016): ölçümler, semptomlar, notlar, randevular, doktorlar. */
    data object HealthHub : Screen("health_hub_screen")
    data object Settings : Screen("settings_screen")
    data object NotificationSettings : Screen("notification_settings_screen")
    data object ReminderTroubleshooting : Screen("reminder_troubleshooting_screen")
    data object AppLockSettings : Screen("app_lock_settings_screen")
    data object About : Screen("about_screen")
    data object PrivacyPolicy : Screen("privacy_policy_screen")
    data object Backup : Screen("backup_screen")
    data object HelpCenter : Screen("help_center_screen")
    
    data object DoctorList : Screen("doctor_list_screen")
    data object AddEditDoctor : Screen("add_edit_doctor_screen?doctorId={doctorId}") {
        fun passDoctorId(doctorId: String?): String {
            return "add_edit_doctor_screen?doctorId=$doctorId"
        }
    }
    
    data object EmergencyContactList : Screen("emergency_contact_list_screen")
    data object AddEditEmergencyContact : Screen("add_edit_emergency_contact_screen?contactId={contactId}") {
        fun passContactId(contactId: String?): String {
            return "add_edit_emergency_contact_screen?contactId=$contactId"
        }
    }

    data object AppointmentList : Screen("appointment_list_screen")
    data object AddEditAppointment : Screen("add_edit_appointment_screen?appointmentId={appointmentId}") {
        fun passAppointmentId(appointmentId: String?): String {
            return "add_edit_appointment_screen?appointmentId=$appointmentId"
        }
    }
    
    data object VitalList : Screen("vital_list_screen")
    data object AddEditVital : Screen("add_edit_vital_screen?vitalId={vitalId}")
    
    /** Geçmiş sekmesinin kökü: takvim ve istatistik (ADR-016). */
    data object Calendar : Screen("calendar_screen")
    data object DailyTimeline : Screen("daily_timeline_screen")
    data object StockHistoryList : Screen("stock_history_list_screen")

    data object SymptomList : Screen("symptom_list_screen")
    data object AddEditSymptom : Screen("add_edit_symptom_screen")

    data object VitalReminderSettings : Screen("vital_reminder_settings_screen")

    data object DailyNoteList : Screen("daily_note_list_screen")
    data object AddEditDailyNote : Screen("add_edit_daily_note_screen/{dateMillis}") {
        fun passDateMillis(dateMillis: Long): String = "add_edit_daily_note_screen/$dateMillis"
    }
}
