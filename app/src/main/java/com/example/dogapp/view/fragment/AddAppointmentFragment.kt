package com.example.dogapp.view.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentAddAppointmentBinding
import com.example.dogapp.model.Appointment
import com.example.dogapp.viewmodel.AppointmentViewModel
import com.example.dogapp.viewmodel.DogViewModel
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class AddAppointmentFragment : Fragment() {

    private lateinit var binding: FragmentAddAppointmentBinding
    private val dogViewModel: DogViewModel by viewModels()
    private val appointmentViewModel: AppointmentViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAddAppointmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.lifecycleOwner = viewLifecycleOwner
        controladores()
        observadorViewModel()
    }

    private fun controladores() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        val fields = listOf(binding.etPetName, binding.autoCompleteBreed, binding.etOwner, binding.etPhone)
        fields.forEach { field -> field.doAfterTextChanged { updateSaveButtonState() } }
        binding.autoCompleteBreed.doAfterTextChanged { binding.layoutBreed.error = null }

        binding.btnSaveAppointment.setOnClickListener {
            if (binding.spinnerSymptoms.selectedItemPosition == 0) {
                Toast.makeText(
                    requireContext(),
                    R.string.select_symptom_validation,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val breed = binding.autoCompleteBreed.text.toString().trim()
            val knownBreeds = dogViewModel.listBreed.value.orEmpty()
            if (knownBreeds.isNotEmpty() && knownBreeds.none { it.equals(breed, ignoreCase = true) }) {
                binding.layoutBreed.error = getString(R.string.select_valid_breed)
                return@setOnClickListener
            }

            saveAppointment()
        }
    }

    private fun saveAppointment() {
        val appointment = Appointment(
            petName = binding.etPetName.text.toString().trim(),
            breed = binding.autoCompleteBreed.text.toString().trim(),
            ownerName = binding.etOwner.text.toString().trim(),
            phone = binding.etPhone.text.toString().trim(),
            symptom = binding.spinnerSymptoms.selectedItem.toString()
        )
        appointmentViewModel.saveAppointment(appointment)
    }

    private fun observadorViewModel() {
        setupBreedSuggestions()
        appointmentViewModel.progresState.observe(viewLifecycleOwner) {
            updateSaveButtonState()
        }
        appointmentViewModel.saveResult.observe(viewLifecycleOwner) { result ->
            if (result == null) return@observe
            appointmentViewModel.clearSaveResult()
            result.onSuccess { imageLoaded ->
                if (!imageLoaded) {
                    Toast.makeText(
                        requireContext(),
                        R.string.appointment_saved_without_image,
                        Toast.LENGTH_LONG
                    ).show()
                }
                findNavController().popBackStack(R.id.homeAppointmentFragment, false)
            }.onFailure { error ->
                val message = when ((error as? FirebaseFirestoreException)?.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED,
                    FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.appointment_save_denied
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> R.string.appointment_save_unavailable
                    else -> R.string.appointment_save_error
                }
                Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setupBreedSuggestions() {
        dogViewModel.listBreed.observe(viewLifecycleOwner) { breeds ->
            val readableBreeds = breeds.map { breed ->
                breed.replaceFirstChar { character ->
                    if (character.isLowerCase()) character.titlecase(Locale.getDefault())
                    else character.toString()
                }
            }
            binding.autoCompleteBreed.setAdapter(
                ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    readableBreeds
                )
            )
        }

        dogViewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
            }
        }

        if (dogViewModel.listBreed.value.isNullOrEmpty()) {
            dogViewModel.loadListBreed()
        }
    }

    private fun updateSaveButtonState() {
        binding.btnSaveAppointment.isEnabled =
            appointmentViewModel.progresState.value != true &&
            !binding.etPetName.text.isNullOrBlank() &&
            !binding.autoCompleteBreed.text.isNullOrBlank() &&
            !binding.etOwner.text.isNullOrBlank() &&
            !binding.etPhone.text.isNullOrBlank()
    }
}
