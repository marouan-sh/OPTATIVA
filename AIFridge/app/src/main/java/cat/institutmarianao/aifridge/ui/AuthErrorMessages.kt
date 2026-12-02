package cat.institutmarianao.aifridge.ui

import android.content.Context
import cat.institutmarianao.aifridge.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException

/**
 * Traduce los errores de Firebase Authentication al idioma de la app.
 * Firebase los envía siempre en inglés; aquí se convierten los más habituales.
 * Si el error no es uno de estos, se muestra el mensaje original de Firebase.
 */
object AuthErrorMessages {

    fun get(context: Context, exception: Throwable, fallback: Int): String {
        val messageId = when (exception) {
            is FirebaseNetworkException -> R.string.auth_error_network
            is FirebaseTooManyRequestsException -> R.string.auth_error_too_many_requests
            is FirebaseAuthException -> when (exception.errorCode) {
                "ERROR_INVALID_EMAIL" -> R.string.auth_error_invalid_email
                "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.auth_error_email_in_use
                "ERROR_WEAK_PASSWORD" -> R.string.auth_error_weak_password
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND" -> R.string.auth_error_invalid_credentials
                "ERROR_USER_DISABLED" -> R.string.auth_error_user_disabled
                else -> null
            }
            else -> null
        }
        return when {
            messageId != null -> context.getString(messageId)
            !exception.message.isNullOrBlank() -> exception.message!!
            else -> context.getString(fallback)
        }
    }
}
