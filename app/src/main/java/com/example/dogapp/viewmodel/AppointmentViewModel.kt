package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.model.Appointment
import com.example.dogapp.repository.AppointmentRepository
import com.example.dogapp.repository.DogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class AppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val dogRepository: DogRepository
) : ViewModel() {
    private val _progresState = MutableLiveData(false)
    val progresState: LiveData<Boolean> = _progresState

    private val _listFirestore = MutableLiveData<List<Appointment>>()
    val listFirestore: LiveData<List<Appointment>> = _listFirestore

    private val _saveResult = MutableLiveData<Result<Boolean>?>()
    val saveResult: LiveData<Result<Boolean>?> = _saveResult

    fun getListAppointmentFirestore() {
        viewModelScope.launch {
            _progresState.value = true
            try {
                _listFirestore.value = appointmentRepository.getListAppointmentFirestore()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _progresState.value = false
            }
        }
    }

    fun saveAppointment(appointment: Appointment) {
        if (_progresState.value == true || _saveResult.value != null) return

        viewModelScope.launch {
            _progresState.value = true
            try {
                val imageUrl = getBreedImage(appointment.breed)
                appointmentRepository.saveAppointment(appointment.copy(imageUrl = imageUrl))
                _saveResult.value = Result.success(imageUrl != null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveResult.value = Result.failure(e)
            } finally {
                _progresState.value = false
            }
        }
    }

    fun clearSaveResult() {
        _saveResult.value = null
    }

    fun deleteAppointment(appointment: Appointment, onDeleted: (Boolean) -> Unit) {
        if (_progresState.value == true) return

        viewModelScope.launch {
            _progresState.value = true
            val deleted = try {
                appointmentRepository.deleteAppointment(appointment)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            } finally {
                _progresState.value = false
            }
            onDeleted(deleted)
        }
    }

    fun updateAppointment(
        appointment: Appointment,
        previousBreed: String,
        onImageUnavailable: (Boolean) -> Unit = {},
        onUpdated: (Boolean) -> Unit
    ) {
        if (_progresState.value == true) return

        viewModelScope.launch {
            _progresState.value = true
            var imageUnavailable = false
            val updated = try {
                val breedChanged = !appointment.breed.equals(previousBreed, ignoreCase = true)
                val imageUrl = if (breedChanged) getBreedImage(appointment.breed) else appointment.imageUrl
                imageUnavailable = breedChanged && imageUrl.isNullOrBlank()
                appointmentRepository.updateAppointment(appointment.copy(imageUrl = imageUrl))
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            } finally {
                _progresState.value = false
            }
            if (updated) onImageUnavailable(imageUnavailable)
            onUpdated(updated)
        }
    }

    private suspend fun getBreedImage(breed: String): String? {
        return try {
            dogRepository.getBreedImage(breed.lowercase(Locale.ROOT))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
