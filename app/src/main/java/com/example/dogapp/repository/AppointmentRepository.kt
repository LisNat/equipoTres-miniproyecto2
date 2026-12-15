package com.example.dogapp.repository

import com.example.dogapp.model.Appointment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AppointmentRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) {
    private val appointments = firestore.collection("appointments")
    private val turnCounter = appointments.document("_turnCounter")

    suspend fun saveAppointment(appointment: Appointment) {
        try {
            val uid = checkNotNull(firebaseAuth.currentUser?.uid) { "Inicia sesión para guardar una cita" }
            val document = appointments.document()
            val lastExistingTurn = if (turnCounter.get(Source.SERVER).await().exists()) {
                0L
            } else {
                appointments.get(Source.SERVER).await().documents.maxOfOrNull { document ->
                    document.getLong("turn")?.takeIf { it > 0 } ?: document.getLong("id") ?: document.id.toLongOrNull() ?: 0L
                } ?: 0L
            }

            // La cita y su turno se confirman juntos, incluso con varios administradores.
            firestore.runTransaction { transaction ->
                val lastAssignedTurn = transaction.get(turnCounter).getLong("lastTurn") ?: 0L
                val turn = maxOf(lastAssignedTurn, lastExistingTurn) + 1

                transaction.set(turnCounter, mapOf("lastTurn" to turn))
                transaction.set(document, appointment.copy(turn = turn, userId = uid))
                Unit
            }.await()
        } catch (error: FirebaseFirestoreException) {
            throw Exception(toSaveMessage(error), error)
        }
    }

    suspend fun getListAppointmentFirestore(source: Source = Source.DEFAULT): List<Appointment> {
        val uid = firebaseAuth.currentUser?.uid ?: return emptyList()
        return appointments.whereEqualTo("userId", uid).get(source).await().documents.mapNotNull { document ->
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

    // Traduce el error de Firestore a un mensaje para el usuario (HU 3.0 C10)
    private fun toSaveMessage(error: FirebaseFirestoreException): String = when (error.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Firestore rechazó el guardado por falta de permisos."
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "No hay conexión con Firestore. Intenta de nuevo."
        else -> "No se pudo guardar la cita. Intenta de nuevo."
    }
}
