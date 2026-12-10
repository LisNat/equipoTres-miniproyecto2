package com.example.dogapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dogapp.model.UserRequest
import com.example.dogapp.model.UserResponse
import com.example.dogapp.repository.LoginRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginRepository: LoginRepository
) : ViewModel() {

    private val _userResponse = MutableLiveData<UserResponse>()
    val userResponse: LiveData<UserResponse> = _userResponse

    private val _progresState = MutableLiveData(false)
    val progresState: LiveData<Boolean> = _progresState

    // Verifica si ambos campos tienen texto (HU 1.0 C8, C9, C12, C13)
    fun camposLlenos(email: String, password: String): Boolean {
        return email.isNotEmpty() && password.isNotEmpty()
    }

    // Solicita el registro del usuario al repositorio
    fun registerUser(userRequest: UserRequest) {
        viewModelScope.launch {
            _progresState.value = true
            loginRepository.registerUser(userRequest) { response ->
                _progresState.value = false
                _userResponse.value = response
            }
        }
    }

    // Solicita el inicio de sesión del usuario al repositorio
    fun loginUser(userRequest: UserRequest) {
        viewModelScope.launch {
            _progresState.value = true
            loginRepository.loginUser(userRequest) { response ->
                _progresState.value = false
                _userResponse.value = response
            }
        }
    }
}
