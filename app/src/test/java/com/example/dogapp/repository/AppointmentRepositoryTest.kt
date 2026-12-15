package com.example.dogapp.repository

import com.example.dogapp.model.Appointment
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AppointmentRepositoryTest {

    private val firestore = mock<FirebaseFirestore>()
    private val firebaseAuth = mock<FirebaseAuth>()
    private val firebaseUser = mock<FirebaseUser>()
    private val appointments = mock<CollectionReference>()
    private val query = mock<Query>()
    private val counter = mock<DocumentReference>()

    private fun repository(): AppointmentRepository {
        whenever(firestore.collection("appointments")).thenReturn(appointments)
        whenever(firebaseAuth.currentUser).thenReturn(firebaseUser)
        whenever(firebaseUser.uid).thenReturn("user-1")
        whenever(appointments.document("_turnCounter")).thenReturn(counter)
        whenever(appointments.whereEqualTo("userId", "user-1")).thenReturn(query)
        whenever(counter.id).thenReturn("_turnCounter")
        return AppointmentRepository(firestore, firebaseAuth)
    }

    @Test
    fun `leer citas conserva el turno antiguo y omite el contador`() = runTest {
        val repo = repository()
        val snapshot = mock<QuerySnapshot>()
        val document = mock<DocumentSnapshot>()
        val counterDocument = mock<DocumentSnapshot>()
        val appointment = Appointment(petName = "Luna", userId = "user-1")
        whenever(query.get(Source.DEFAULT)).thenReturn(Tasks.forResult(snapshot))
        whenever(snapshot.documents).thenReturn(listOf(counterDocument, document))
        whenever(counterDocument.id).thenReturn("_turnCounter")
        whenever(document.toObject(Appointment::class.java)).thenReturn(appointment)
        whenever(document.get("id")).thenReturn(4L)
        whenever(document.id).thenReturn("cita-4")

        assertEquals(
            listOf(appointment.copy(turn = 4, documentId = "cita-4")),
            repo.getListAppointmentFirestore()
        )
        verify(counterDocument, never()).toObject(Appointment::class.java)
    }

    @Test
    fun `primer guardado continua el turno anterior y escribe ambos documentos juntos`() = runTest {
        val repo = repository()
        val appointment = Appointment(petName = "Luna")
        val document = mock<DocumentReference>()
        val existingAppointment = mock<DocumentSnapshot>()
        val snapshot = mock<QuerySnapshot>()
        val counterSnapshot = mock<DocumentSnapshot>()
        val transaction = mock<Transaction>()
        whenever(appointments.document()).thenReturn(document)
        whenever(counter.get(Source.SERVER)).thenReturn(Tasks.forResult(counterSnapshot))
        whenever(appointments.get(Source.SERVER)).thenReturn(Tasks.forResult(snapshot))
        whenever(snapshot.documents).thenReturn(listOf(existingAppointment))
        whenever(existingAppointment.id).thenReturn("cita-4")
        whenever(existingAppointment.getLong("turn")).thenReturn(4L)
        whenever(transaction.get(counter)).thenReturn(counterSnapshot)
        whenever(firestore.runTransaction(any<Transaction.Function<Unit>>())).thenAnswer {
            val operation = it.getArgument<Transaction.Function<Unit>>(0)
            Tasks.forResult(operation.apply(transaction))
        }

        repo.saveAppointment(appointment)

        verify(transaction).set(counter, mapOf("lastTurn" to 5L))
        verify(transaction).set(document, appointment.copy(turn = 5, userId = "user-1"))
    }
}
