package cat.institutmarianao.aifridge.data

import androidx.annotation.StringRes
import cat.institutmarianao.aifridge.R

/**
 * Reglas de validación de todos los formularios de la app.
 * Cada función devuelve el id del texto de error (R.string...), o null si el valor es correcto.
 * La pantalla lo traduce con getString(), así el mensaje sale en el idioma de la app.
 *
 * Está separada de las Activities para poder reutilizarla y probarla con tests (FormValidatorTest).
 */
object FormValidator {

    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    @StringRes
    fun validateEmail(email: String): Int? = when {
        email.isBlank() -> R.string.error_email_required
        !EMAIL_REGEX.matches(email.trim()) -> R.string.error_email_invalid
        else -> null
    }

    /** Login: solo comprobamos que no esté vacía. */
    @StringRes
    fun validateLoginPassword(password: String): Int? =
        if (password.isEmpty()) R.string.error_password_required else null

    /** Registro: Firebase exige un mínimo de 6 caracteres. */
    @StringRes
    fun validateNewPassword(password: String): Int? =
        if (password.length < MIN_PASSWORD_LENGTH) R.string.error_password_too_short else null

    @StringRes
    fun validatePasswordConfirmation(password: String, confirmation: String): Int? =
        if (password != confirmation) R.string.error_passwords_do_not_match else null

    @StringRes
    fun validateIngredientName(name: String): Int? =
        if (name.isBlank()) R.string.error_name_required else null

    @StringRes
    fun validateQuantity(quantity: String): Int? {
        if (quantity.isBlank()) return R.string.error_quantity_required
        val number = quantity.trim().toIntOrNull()
        return if (number == null || number <= 0) R.string.error_quantity_invalid else null
    }
}
