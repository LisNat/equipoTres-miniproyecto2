package com.example.dogapp.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class Appointment(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val petName: String = "",
    val breed: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val symptom: String = "",
    val imageUrl: String? = null
) : Serializable {

    // Turno que se guarda en Firestore (HU 2.0 c3). Va fuera del constructor y con @Ignore:
    // Room no crea una columna nueva, así no hace falta migrar la base de datos.
    @Ignore
    var turn: Long = 0

    // Uid del usuario que creó la cita (HU 2.0: "citas que tengo creadas").
    // Va con @Ignore por la misma razón que turn: Room no crea columna nueva.
    @Ignore
    var userId: String = ""
}
