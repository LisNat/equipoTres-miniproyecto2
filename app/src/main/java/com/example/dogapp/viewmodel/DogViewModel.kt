package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.repository.DogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DogViewModel @Inject constructor(private val dogRepository: DogRepository) : ViewModel() {
    private val _listBreed = MutableLiveData<List<String>>(emptyList())
    val listBreed: LiveData<List<String>> = _listBreed

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadListBreed() {
        viewModelScope.launch {
            try {
                _error.value = null
                _listBreed.value = dogRepository.getListBreed()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo cargar la lista de razas"
            }
        }
    }
}
