package com.gokcank.curalis.presentation.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gokcank.curalis.domain.model.Appointment
import com.gokcank.curalis.domain.model.Vital
import com.gokcank.curalis.domain.repository.AppointmentRepository
import com.gokcank.curalis.domain.repository.VitalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Henüz gidilmemiş ve saati geçmemiş randevuların en yakını; yoksa null. */
fun nextAppointment(appointments: List<Appointment>, nowMillis: Long): Appointment? =
    appointments.filter { !it.isVisited && it.timeInMillis >= nowMillis }.minByOrNull { it.timeInMillis }

/** En son girilen ölçüm; yoksa null. */
fun latestVital(vitals: List<Vital>): Vital? = vitals.maxByOrNull { it.timeInMillis }

/**
 * Sağlık sekmesinin üstündeki özet (ADR-016): sıradaki randevu ve son ölçüm. Yalnızca kullanıcının
 * girdiği kayıtlar gösterilir; değerler yorumlanmaz.
 */
@HiltViewModel
class HealthHubViewModel @Inject constructor(
    appointmentRepository: AppointmentRepository,
    vitalRepository: VitalRepository
) : ViewModel() {

    val nextAppointment: StateFlow<Appointment?> = appointmentRepository.getAllAppointments()
        .map { nextAppointment(it, System.currentTimeMillis()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val latestVital: StateFlow<Vital?> = vitalRepository.getAllVitals()
        .map { latestVital(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
