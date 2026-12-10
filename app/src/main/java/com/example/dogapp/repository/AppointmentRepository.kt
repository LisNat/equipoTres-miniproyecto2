package com.example.dogapp.repository

import android.content.Context
import androidx.lifecycle.LiveData
import com.example.dogapp.data.AppointmentDB
import com.example.dogapp.data.AppointmentDao
import com.example.dogapp.model.Appointment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

// Hilt entrega el context, FirebaseFirestore y FirebaseAuth (AppModule), igual que InventoryRepository en la clase 11.
class AppointmentRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) {
    private var appointmentDao: AppointmentDao = AppointmentDB.getDatabase(context).appointmentDao()

    suspend fun saveAppointment(appointment: Appointment) {
        withContext(Dispatchers.IO) {
            appointmentDao.saveAppointment(appointment)
        }
    }

    fun getListAppointment(): LiveData<List<Appointment>> {
        return appointmentDao.getListAppointment()
    }

    fun getAppointmentById(id: Int): LiveData<Appointment?> {
        return appointmentDao.getAppointmentById(id)
    }

    suspend fun deleteAppointment(appointment: Appointment) {
        withContext(Dispatchers.IO) {
            appointmentDao.deleteAppointment(appointment)
        }
    }

    suspend fun updateAppointment(appointment: Appointment) {
        withContext(Dispatchers.IO) {
            appointmentDao.updateAppointment(appointment)
        }
    }

    // HU 2.0 c6: lee la lista de citas de Firestore una vez, con callbacks.
    // Solo trae las citas creadas por el usuario que inició sesión ("citas que tengo creadas").
    suspend fun getListAppointmentFirestore(
        onResult: (List<Appointment>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            onResult(emptyList())
            return
        }
        withContext(Dispatchers.IO) {
            firestore.collection("appointments")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener { snapshot ->
                    onResult(snapshot.toObjects(Appointment::class.java))
                }
                .addOnFailureListener { error ->
                    onError(error)
                }
        }
    }
}
