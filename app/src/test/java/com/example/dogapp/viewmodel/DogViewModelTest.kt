package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.repository.DogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class DogViewModelTest {

    @get:Rule
    val rule = InstantTaskExecutorRule()

    private val dogs = mock<DogRepository>()
    private lateinit var viewModel: DogViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = DogViewModel(dogs)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `cargar razas publica la lista y limpia el error al reintentar`() = runTest {
        val breeds = listOf("akita", "pug")
        whenever(dogs.getListBreed())
            .thenThrow(IllegalStateException("API no disponible"))
            .thenReturn(breeds)

        viewModel.loadListBreed()
        assertEquals("No se pudo cargar la lista de razas", viewModel.error.value)

        viewModel.loadListBreed()
        assertEquals(breeds, viewModel.listBreed.value)
        assertNull(viewModel.error.value)
    }
}
