package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.model.Appointment
import com.example.dogapp.repository.AppointmentRepository
import com.example.dogapp.repository.DogRepository
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class AppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository
) : ViewModel() {
    private val dogRepository = DogRepository()

    private val _progresState = MutableLiveData(false)
    val progresState: LiveData<Boolean> = _progresState

    val listAppointment: LiveData<List<Appointment>> = appointmentRepository.getListAppointment()

    // Lista de citas leída desde Firestore (HU 2.0 c6)
    private val _listFirestore = MutableLiveData<List<Appointment>>()
    val listFirestore: LiveData<List<Appointment>> = _listFirestore

    fun getListAppointmentFirestore() {
        viewModelScope.launch {
            _progresState.value = true
            try {
                appointmentRepository.getListAppointmentFirestore(
                    onResult = { lista ->
                        _listFirestore.value = lista
                        _progresState.value = false
                    },
                    onError = { error ->
                        error.printStackTrace()
                        _progresState.value = false
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _progresState.value = false
            }
        }
    }

    fun saveAppointment(appointment: Appointment, onSaved: (Result<Boolean>) -> Unit) {
        viewModelScope.launch {
            _progresState.value = true
            val result = try {
                val imageUrl = try {
                    dogRepository.getBreedImage(appointment.breed.lowercase(Locale.ROOT))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }

                appointmentRepository.saveAppointment(appointment.copy(imageUrl = imageUrl))
                Result.success(imageUrl != null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                _progresState.value = false
            }
            onSaved(result)
        }
    }

    // Eliminar cita con callback para navegar después de completar el borrado
    fun deleteAppointment(appointment: Appointment, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _progresState.value = true
            try {
                appointmentRepository.deleteAppointment(appointment)
                onDeleted()
            } finally {
                _progresState.value = false
            }
        }
    }

    // Actualiza la cita en Room (HU-05 c8). Si la raza cambió se pide una imagen
    // aleatoria de la nueva raza a la API Dog CEO; si falla se conserva la anterior.
    fun updateAppointment(
        appointment: Appointment,
        previousBreed: String,
        onUpdated: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _progresState.value = true
            try {
                var imageUrl = appointment.imageUrl
                if (!appointment.breed.equals(previousBreed, ignoreCase = true)) {
                    try {
                        imageUrl = dogRepository.getBreedImage(appointment.breed.lowercase(Locale.ROOT))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                appointmentRepository.updateAppointment(appointment.copy(imageUrl = imageUrl))
                _progresState.value = false
                onUpdated(true)
            } catch (e: Exception) {
                _progresState.value = false
                onUpdated(false)
            }
        }
    }
}
