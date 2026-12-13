package com.example.dogapp.model

import com.google.firebase.firestore.Exclude
import java.io.Serializable

data class Appointment(
    val petName: String = "",
    val breed: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val symptom: String = "",
    val imageUrl: String? = null,
    val turn: Long = 0,
    @get:Exclude val documentId: String = "",
    val userId: String = ""
) : Serializable
