package com.example.dogapp.repository

import com.example.dogapp.model.UserRequest
import com.example.dogapp.model.UserResponse
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class LoginRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) {

    // Registra un usuario nuevo en Firebase Authentication (HU 1.0 C14, C15)
    suspend fun registerUser(userRequest: UserRequest, userResponse: (UserResponse) -> Unit) {
        withContext(Dispatchers.IO) {
            try {
                firebaseAuth.createUserWithEmailAndPassword(userRequest.email, userRequest.password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            userResponse(
                                UserResponse(
                                    email = userRequest.email,
                                    isSuccess = true,
                                    message = "Registro Exitoso"
                                )
                            )
                        } else {
                            userResponse(
                                UserResponse(
                                    isSuccess = false,
                                    message = "Error en el registro"
                                )
                            )
                        }
                    }
            } catch (e: Exception) {
                userResponse(
                    UserResponse(
                        isSuccess = false,
                        message = "Error en el registro"
                    )
                )
            }
        }
    }

    // Inicia sesión con email y contraseña en Firebase Authentication (HU 1.0 C10, C11)
    suspend fun loginUser(userRequest: UserRequest, userResponse: (UserResponse) -> Unit) {
        withContext(Dispatchers.IO) {
            try {
                firebaseAuth.signInWithEmailAndPassword(userRequest.email, userRequest.password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            userResponse(
                                UserResponse(
                                    email = userRequest.email,
                                    isSuccess = true,
                                    message = "Login exitoso"
                                )
                            )
                        } else {
                            userResponse(
                                UserResponse(
                                    isSuccess = false,
                                    message = "Login incorrecto"
                                )
                            )
                        }
                    }
            } catch (e: Exception) {
                userResponse(
                    UserResponse(
                        isSuccess = false,
                        message = "Login incorrecto"
                    )
                )
            }
        }
    }
}
