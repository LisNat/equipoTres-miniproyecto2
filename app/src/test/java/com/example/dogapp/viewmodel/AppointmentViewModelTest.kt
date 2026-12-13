package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.model.Appointment
import com.example.dogapp.repository.AppointmentRepository
import com.example.dogapp.repository.DogRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AppointmentViewModelTest {

    @get:Rule
    val rule = InstantTaskExecutorRule()

    private val appointments = mock<AppointmentRepository>()
    private val dogs = mock<DogRepository>()
    private lateinit var viewModel: AppointmentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = AppointmentViewModel(appointments, dogs)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `leer citas publica las citas de Firestore`() = runTest {
        val list = listOf(Appointment(petName = "Luna", turn = 4, documentId = "cita-4"))
        whenever(appointments.getListAppointmentFirestore()).thenReturn(list)

        viewModel.getListAppointmentFirestore()

        assertEquals(list, viewModel.listFirestore.value)
        assertEquals(false, viewModel.progresState.value)
    }

    @Test
    fun `guardar espera la confirmacion y evita una segunda escritura en curso`() = runTest {
        val appointment = Appointment(petName = "Luna", breed = "Akita")
        val image = "https://images.dog.ceo/breeds/akita/dog.jpg"
        val saved = appointment.copy(imageUrl = image)
        val confirmation = CompletableDeferred<Unit>()
        whenever(dogs.getBreedImage("akita")).thenReturn(image)
        whenever(appointments.saveAppointment(saved)).doSuspendableAnswer { confirmation.await() }

        viewModel.saveAppointment(appointment)
        viewModel.saveAppointment(appointment)

        assertEquals(true, viewModel.progresState.value)
        assertNull(viewModel.saveResult.value)
        confirmation.complete(Unit)

        verify(appointments).saveAppointment(saved)
        assertEquals(true, viewModel.saveResult.value?.getOrThrow())
        assertEquals(false, viewModel.progresState.value)
    }

    @Test
    fun `un fallo al guardar permite reintentar y la cita admite imagen ausente`() = runTest {
        val appointment = Appointment(petName = "Luna", breed = "Akita")
        whenever(dogs.getBreedImage("akita")).thenThrow(IllegalStateException("API no disponible"))
        whenever(appointments.saveAppointment(appointment))
            .thenThrow(IllegalStateException("Firestore no disponible"))
            .thenReturn(Unit)

        viewModel.saveAppointment(appointment)

        assertTrue(viewModel.saveResult.value?.isFailure == true)
        viewModel.clearSaveResult()
        assertNull(viewModel.saveResult.value)

        viewModel.saveAppointment(appointment)

        assertEquals(false, viewModel.saveResult.value?.getOrThrow())
    }

    @Test
    fun `editar cambia la imagen y conserva el turno y el documento`() = runTest {
        val appointment = Appointment(breed = "Akita", turn = 4, documentId = "cita-4")
        val image = "https://images.dog.ceo/breeds/akita/dog.jpg"
        whenever(dogs.getBreedImage("akita")).thenReturn(image)
        var updated = false

        viewModel.updateAppointment(appointment, "Pug") { updated = it }

        verify(appointments).updateAppointment(appointment.copy(imageUrl = image))
        assertTrue(updated)
    }

    @Test
    fun `editar sin cambiar la raza conserva la imagen existente`() = runTest {
        val image = "https://images.dog.ceo/breeds/akita/dog.jpg"
        val appointment = Appointment(breed = "Akita", imageUrl = image)
        var updated = false

        viewModel.updateAppointment(appointment, "Akita") { updated = it }

        verify(dogs, never()).getBreedImage("akita")
        verify(appointments).updateAppointment(appointment)
        assertTrue(updated)
    }

    @Test
    fun `editar sin imagen de la nueva raza actualiza y notifica`() = runTest {
        val appointment = Appointment(breed = "Akita", imageUrl = "imagen-anterior")
        whenever(dogs.getBreedImage("akita")).thenThrow(IllegalStateException("API no disponible"))
        var imageUnavailable = false
        var updated = false

        viewModel.updateAppointment(
            appointment,
            "Pug",
            onImageUnavailable = { imageUnavailable = it }
        ) { updated = it }

        verify(dogs).getBreedImage("akita")
        verify(appointments).updateAppointment(appointment.copy(imageUrl = null))
        assertTrue(imageUnavailable)
        assertTrue(updated)
    }

    @Test
    fun `editar informa fallo cuando Firestore no actualiza la cita`() = runTest {
        val appointment = Appointment(breed = "Akita", imageUrl = "imagen-actual")
        whenever(appointments.updateAppointment(appointment)).thenThrow(
            IllegalStateException("Firestore no disponible")
        )
        var updated = true

        viewModel.updateAppointment(appointment, "Akita") { updated = it }

        assertFalse(updated)
    }

    @Test
    fun `eliminar informa el fallo sin confirmar el borrado`() = runTest {
        val appointment = Appointment(documentId = "cita-4")
        whenever(appointments.deleteAppointment(appointment))
            .thenThrow(IllegalStateException("Firestore no disponible"))
        var deleted = true

        viewModel.deleteAppointment(appointment) { deleted = it }

        assertFalse(deleted)
        assertEquals(false, viewModel.progresState.value)
    }

    @Test
    fun `eliminar correctamente confirma el borrado`() = runTest {
        val appointment = Appointment(documentId = "cita-4")
        var deleted = false

        viewModel.deleteAppointment(appointment) { deleted = it }

        verify(appointments).deleteAppointment(appointment)
        assertTrue(deleted)
    }
}
