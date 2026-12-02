package cat.institutmarianao.aifridge.ui

import android.app.Activity
import android.content.Intent
import cat.institutmarianao.aifridge.R
import cat.institutmarianao.aifridge.data.AuthRepository
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Diálogo de "cerrar sesión" compartido por FridgeActivity y RecipeActivity.
 * Pide confirmación y, si el usuario acepta, vuelve al login borrando el historial de pantallas.
 */
object LogoutDialog {

    /**
     * @param onLogout lo que hay que hacer justo ANTES de cerrar la sesión
     *                 (por ejemplo, parar el listener de Firestore). Por defecto, nada.
     */
    fun show(activity: Activity, authRepository: AuthRepository, onLogout: () -> Unit = {}) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                onLogout()
                authRepository.logout()
                val intent = Intent(activity, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                activity.startActivity(intent)
            }
            .show()
    }
}
