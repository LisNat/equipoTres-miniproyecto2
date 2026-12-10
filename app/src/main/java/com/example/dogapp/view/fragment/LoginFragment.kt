package com.example.dogapp.view.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentLoginBinding
import com.example.dogapp.model.UserRequest
import com.example.dogapp.viewmodel.LoginViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : Fragment() {

    private lateinit var binding: FragmentLoginBinding
    private val loginViewModel: LoginViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLoginBinding.inflate(inflater)
        binding.lifecycleOwner = this
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        controladores()
        validarCampos()
        observadorViewModel()
    }

    // Configura los eventos de clic de los botones de login y registro
    private fun controladores() {
        binding.btnLogin.setOnClickListener {
            loginUser()
        }
        binding.tvRegistrate.setOnClickListener {
            if (binding.tvRegistrate.isEnabled) {
                registerUser()
            }
        }
    }

    // Escucha cambios en Email y Password para habilitar o deshabilitar botones (HU 1.0 C8, C9, C12, C13)
    private fun validarCampos() {
        val listEditText = listOf(binding.etEmail, binding.etPassword)
        listEditText.forEach { editText ->
            editText.addTextChangedListener {
                actualizarEstadoBotones()
            }
        }
        actualizarEstadoBotones()
    }

    private fun actualizarEstadoBotones() {
        val email = binding.etEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val llenos = loginViewModel.camposLlenos(email, password)
        binding.btnLogin.isEnabled = llenos
        binding.tvRegistrate.isEnabled = llenos
    }

    // Observa la respuesta de Firebase Auth y el estado de carga
    private fun observadorViewModel() {
        loginViewModel.userResponse.observe(viewLifecycleOwner) { userResponse ->
            if (userResponse.isSuccess) {
                goToHome()
            } else {
                Toast.makeText(requireContext(), userResponse.message, Toast.LENGTH_SHORT).show()
            }
        }

        loginViewModel.progresState.observe(viewLifecycleOwner) { isLoading ->
            binding.pbLogin.visibility = if (isLoading) View.VISIBLE else View.GONE
            if (isLoading) {
                binding.btnLogin.isEnabled = false
                binding.tvRegistrate.isEnabled = false
            } else {
                actualizarEstadoBotones()
            }
        }
    }

    // Ejecuta el inicio de sesión con las credenciales ingresadas (HU 1.0 C10, C11)
    private fun loginUser() {
        val email = binding.etEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        loginViewModel.loginUser(UserRequest(email, password))
    }

    // Ejecuta el registro de usuario con las credenciales ingresadas (HU 1.0 C14, C15)
    private fun registerUser() {
        val email = binding.etEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        loginViewModel.registerUser(UserRequest(email, password))
    }

    // Navega hacia Home eliminando Login de la pila de navegación (HU 2.0 C1)
    private fun goToHome() {
        findNavController().navigate(R.id.action_loginFragment_to_homeAppointmentFragment)
    }
}
