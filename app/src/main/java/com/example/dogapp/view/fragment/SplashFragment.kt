package com.example.dogapp.view.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentSplashBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Ventana splash que se muestra al abrir la app (HU 0.1)
class SplashFragment : Fragment() {

    private lateinit var binding: FragmentSplashBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentSplashBinding.inflate(inflater)
        binding.lifecycleOwner = this
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        irAlLoginDespuesDeEsperar()
    }

    // Espera 5 segundos y luego navega al login (HU 0.1 criterio 4).
    // Si el usuario sale de la pantalla antes, la corrutina se cancela sola.
    private fun irAlLoginDespuesDeEsperar() {
        viewLifecycleOwner.lifecycleScope.launch {
            delay(SPLASH_DURATION_MS)
            findNavController().navigate(R.id.action_splashFragment_to_loginFragment)
        }
    }

    companion object {
        private const val SPLASH_DURATION_MS = 5000L
    }
}
