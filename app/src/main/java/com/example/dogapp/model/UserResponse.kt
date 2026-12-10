package com.example.dogapp.model

data class UserResponse(
    val email: String? = "",
    val isSuccess: Boolean,
    val message: String
)
