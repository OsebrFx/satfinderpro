package com.example.satfinderpro.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.satfinderpro.databinding.ActivityRegisterBinding
import com.example.satfinderpro.data.entity.User
import com.example.satfinderpro.data.repository.UserRepository
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var userRepository: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userRepository = UserRepository(this)

        setupListeners()
    }

    private fun setupListeners() {
        binding.btnRegister.setOnClickListener {
            attemptRegistration()
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun attemptRegistration() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (!validateInputs(name, email, password, confirmPassword)) {
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnRegister.isEnabled = false

        lifecycleScope.launch {
            try {
                if (userRepository.isEmailTaken(email)) {
                    binding.etEmail.error = "Cet email est déjà utilisé"
                    binding.progressBar.visibility = View.GONE
                    binding.btnRegister.isEnabled = true
                    return@launch
                }

                val user = User(name = name, email = email, password = password)
                val id = userRepository.registerUser(user)

                if (id > 0) {
                    Toast.makeText(this@RegisterActivity, "Inscription réussie!", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                } else {
                    Toast.makeText(this@RegisterActivity, "Erreur lors de l'inscription", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnRegister.isEnabled = true
            }
        }
    }

    private fun validateInputs(name: String, email: String, password: String, confirmPassword: String): Boolean {
        if (name.isEmpty()) {
            binding.etName.error = "Nom requis"
            return false
        }
        if (email.isEmpty()) {
            binding.etEmail.error = "Email requis"
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Email invalide"
            return false
        }
        if (password.isEmpty()) {
            binding.etPassword.error = "Mot de passe requis"
            return false
        }
        if (password.length < 6) {
            binding.etPassword.error = "Mot de passe doit contenir au moins 6 caractères"
            return false
        }
        if (password != confirmPassword) {
            binding.etConfirmPassword.error = "Les mots de passe ne correspondent pas"
            return false
        }
        return true
    }

    private fun navigateToLogin() {
        finish()
    }
}
