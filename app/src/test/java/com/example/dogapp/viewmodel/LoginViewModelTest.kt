package com.example.dogapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.dogapp.model.UserRequest
import com.example.dogapp.model.UserResponse
import com.example.dogapp.repository.LoginRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val rule = InstantTaskExecutorRule()

    @Mock
    lateinit var loginRepository: LoginRepository

    private lateinit var loginViewModel: LoginViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        loginViewModel = LoginViewModel(loginRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> anyObject(): T {
        Mockito.any<T>()
        return null as T
    }

    @Test
    fun `camposLlenos retorna true cuando email y password tienen texto`() {
        // given
        val email = "medinawalter@gmail.com"
        val password = "123456"

        // when
        val result = loginViewModel.camposLlenos(email, password)

        // then
        assertTrue(result)
    }

    @Test
    fun `camposLlenos retorna false cuando falta email o password`() {
        // given
        val emailVacio = ""
        val passwordLleno = "123456"

        // when
        val resultEmailVacio = loginViewModel.camposLlenos(emailVacio, passwordLleno)
        val resultPasswordVacio = loginViewModel.camposLlenos("user@test.com", "")

        // then
        assertFalse(resultEmailVacio)
        assertFalse(resultPasswordVacio)
    }

    @Test
    fun `registerUser actualiza userResponse con exito cuando el registro es exitoso`() = runTest {
        // given
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val userRequest = UserRequest("nuevo@dogapp.com", "123456")
        val expectedResponse = UserResponse(
            email = userRequest.email,
            isSuccess = true,
            message = "Registro Exitoso"
        )
        Mockito.doAnswer { invocation ->
            val callback = invocation.getArgument<(UserResponse) -> Unit>(1)
            callback(expectedResponse)
            Unit
        }.`when`(loginRepository).registerUser(anyObject(), anyObject())

        // when
        loginViewModel.registerUser(userRequest)

        // then
        assertEquals(expectedResponse, loginViewModel.userResponse.value)
        assertEquals(false, loginViewModel.progresState.value)
    }

    @Test
    fun `registerUser actualiza userResponse con error cuando falla el registro`() = runTest {
        // given
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val userRequest = UserRequest("existente@dogapp.com", "123456")
        val expectedResponse = UserResponse(
            isSuccess = false,
            message = "Error en el registro"
        )
        Mockito.doAnswer { invocation ->
            val callback = invocation.getArgument<(UserResponse) -> Unit>(1)
            callback(expectedResponse)
            Unit
        }.`when`(loginRepository).registerUser(anyObject(), anyObject())

        // when
        loginViewModel.registerUser(userRequest)

        // then
        assertEquals(expectedResponse, loginViewModel.userResponse.value)
        assertEquals(false, loginViewModel.progresState.value)
    }

    @Test
    fun `loginUser actualiza userResponse con exito cuando el login es exitoso`() = runTest {
        // given
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val userRequest = UserRequest("usuario@dogapp.com", "123456")
        val expectedResponse = UserResponse(
            email = userRequest.email,
            isSuccess = true,
            message = "Login exitoso"
        )
        Mockito.doAnswer { invocation ->
            val callback = invocation.getArgument<(UserResponse) -> Unit>(1)
            callback(expectedResponse)
            Unit
        }.`when`(loginRepository).loginUser(anyObject(), anyObject())

        // when
        loginViewModel.loginUser(userRequest)

        // then
        assertEquals(expectedResponse, loginViewModel.userResponse.value)
        assertEquals(false, loginViewModel.progresState.value)
    }

    @Test
    fun `loginUser actualiza userResponse con error cuando el login es incorrecto`() = runTest {
        // given
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val userRequest = UserRequest("usuario@dogapp.com", "000000")
        val expectedResponse = UserResponse(
            isSuccess = false,
            message = "Login incorrecto"
        )
        Mockito.doAnswer { invocation ->
            val callback = invocation.getArgument<(UserResponse) -> Unit>(1)
            callback(expectedResponse)
            Unit
        }.`when`(loginRepository).loginUser(anyObject(), anyObject())

        // when
        loginViewModel.loginUser(userRequest)

        // then
        assertEquals(expectedResponse, loginViewModel.userResponse.value)
        assertEquals(false, loginViewModel.progresState.value)
    }
}
