package com.example.dogapp.repository

import com.example.dogapp.model.Appointment
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AppointmentRepository @Inject constructor(private val firestore: FirebaseFirestore) {
    private val appointments = firestore.collection("appointments")
    private val turnCounter = appointments.document("_turnCounter")

    suspend fun saveAppointment(appointment: Appointment) {
        val document = appointments.document()
        val lastExistingTurn = if (turnCounter.get(Source.SERVER).await().exists()) {
            0L
        } else {
            getListAppointmentFirestore(Source.SERVER).maxOfOrNull { it.turn } ?: 0L
        }

        // La cita y su turno se confirman juntos, incluso con varios administradores.
        firestore.runTransaction { transaction ->
            val lastAssignedTurn = transaction.get(turnCounter).getLong("lastTurn") ?: 0L
            val turn = maxOf(lastAssignedTurn, lastExistingTurn) + 1

            transaction.set(turnCounter, mapOf("lastTurn" to turn))
            transaction.set(document, appointment.copy(turn = turn))
            Unit
        }.await()
    }

    suspend fun getListAppointmentFirestore(source: Source = Source.DEFAULT): List<Appointment> {
        return appointments.get(source).await().documents.mapNotNull { document ->
            if (document.id == turnCounter.id) return@mapNotNull null

            document.toObject(Appointment::class.java)?.let { appointment ->
                val turn = if (appointment.turn > 0) {
                    appointment.turn
                } else {
                    (document.get("id") as? Number)?.toLong() ?: document.id.toLongOrNull() ?: 0L
                }
                appointment.copy(turn = turn, documentId = document.id)
            }
        }.sortedBy { it.turn }
    }

    suspend fun deleteAppointment(appointment: Appointment) {
        appointments.document(appointment.documentId).delete().await()
    }

    suspend fun updateAppointment(appointment: Appointment) {
        appointments.document(appointment.documentId).update(
            mapOf(
                "petName" to appointment.petName,
                "breed" to appointment.breed,
                "ownerName" to appointment.ownerName,
                "phone" to appointment.phone,
                "imageUrl" to appointment.imageUrl
            )
        ).await()
    }
}
