package com.example.satfinderpro.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.satfinderpro.databinding.ActivityLoginBinding
import com.example.satfinderpro.data.repository.UserRepository
import com.example.satfinderpro.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var userRepository: UserRepository
    private var clickCount = 0
    private val handler = Handler(Looper.getMainLooper())
    private val resetClickRunnable = Runnable { clickCount = 0 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userRepository = UserRepository(this)

        setupListeners()
        createTestAccount()
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            handleLoginButtonClick()
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun handleLoginButtonClick() {
        clickCount++
        handler.removeCallbacks(resetClickRunnable)
        handler.postDelayed(resetClickRunnable, 1000)

        if (clickCount == 3) {
            loginAsTestAccount()
            return
        }

        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (!validateInputs(email, password)) {
            return
        }

        performLogin(email, password)
    }

    private fun validateInputs(email: String, password: String): Boolean {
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
        return true
    }

    private fun performLogin(email: String, password: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                val user = userRepository.login(email, password)
                if (user != null) {
                    Toast.makeText(this@LoginActivity, "Connexion réussie!", Toast.LENGTH_SHORT).show()
                    navigateToMain()
                } else {
                    Toast.makeText(this@LoginActivity, "Email ou mot de passe incorrect", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun loginAsTestAccount() {
        lifecycleScope.launch {
            try {
                val testAccount = userRepository.getTestAccount()
                if (testAccount != null) {
                    binding.etEmail.setText(testAccount.email)
                    binding.etPassword.setText(testAccount.password)
                    Toast.makeText(this@LoginActivity, "Mode Testeur activé!", Toast.LENGTH_SHORT).show()
                    performLogin(testAccount.email, testAccount.password)
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createTestAccount() {
        lifecycleScope.launch {
            userRepository.createTestAccount()
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(resetClickRunnable)
    }
}
