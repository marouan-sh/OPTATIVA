package cat.institutmarianao.aifridge.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cat.institutmarianao.aifridge.R
import cat.institutmarianao.aifridge.data.AuthRepository
import cat.institutmarianao.aifridge.data.FormValidator
import cat.institutmarianao.aifridge.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla de inicio con el logo: se llama ANTES de super.onCreate()
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Si ya hay sesión iniciada, se salta el login
        if (authRepository.isLoggedIn()) {
            goToFridge()
            return
        }

        binding.loginButton.setOnClickListener { login() }

        binding.signUpButton.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login() {
        val email = binding.emailEditText.text.toString().trim()
        val password = binding.passwordEditText.text.toString()

        if (!validateForm(email, password)) return

        setLoading(true)
        binding.loginErrorTextView.visibility = View.GONE

        authRepository.login(email, password) { result ->
            setLoading(false)
            result
                .onSuccess { goToFridge() }
                .onFailure { showError(AuthErrorMessages.get(this, it, R.string.error_login_generic)) }
        }
    }

    /** Valida TODOS los campos a la vez. No borra lo que ha escrito el usuario. */
    private fun validateForm(email: String, password: String): Boolean {
        val emailError = FormValidator.validateEmail(email)
        val passwordError = FormValidator.validateLoginPassword(password)

        // FormValidator devuelve el id del texto: getString() lo pone en el idioma de la app
        binding.emailLayout.error = emailError?.let { getString(it) }
        binding.passwordLayout.error = passwordError?.let { getString(it) }

        return emailError == null && passwordError == null
    }

    private fun showError(message: String) {
        binding.loginErrorTextView.text = message
        binding.loginErrorTextView.visibility = View.VISIBLE
    }

    /** Desactiva los botones mientras Firebase responde (evita dobles clics). */
    private fun setLoading(isLoading: Boolean) {
        binding.loginButton.isEnabled = !isLoading
        binding.signUpButton.isEnabled = !isLoading
    }

    private fun goToFridge() {
        startActivity(Intent(this, FridgeActivity::class.java))
        finish()
    }
}
