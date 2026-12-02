package cat.institutmarianao.aifridge

import cat.institutmarianao.aifridge.data.DateUtils
import cat.institutmarianao.aifridge.data.FormValidator
import cat.institutmarianao.aifridge.data.IngredientOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

/**
 * Tests unitarios de las validaciones.
 * Se ejecutan en el ordenador, sin emulador: clic derecho en el archivo → Run 'FormValidatorTest'.
 *
 * FormValidator devuelve el id del texto de error (R.string...), así los tests
 * funcionan igual sea cual sea el idioma de la app.
 */
class FormValidatorTest {

    // ---------- Email ----------

    @Test
    fun emptyEmail_isRequired() {
        assertEquals(R.string.error_email_required, FormValidator.validateEmail(""))
        assertEquals(R.string.error_email_required, FormValidator.validateEmail("   "))
    }

    @Test
    fun malformedEmail_isRejected() {
        assertEquals(R.string.error_email_invalid, FormValidator.validateEmail("hola"))
        assertEquals(R.string.error_email_invalid, FormValidator.validateEmail("hola@gmail"))
    }

    @Test
    fun validEmail_hasNoError() {
        assertNull(FormValidator.validateEmail("marouan@gmail.com"))
    }

    // ---------- Contraseñas ----------

    @Test
    fun loginPassword_isRequired() {
        assertEquals(R.string.error_password_required, FormValidator.validateLoginPassword(""))
        assertNull(FormValidator.validateLoginPassword("x"))
    }

    @Test
    fun newPassword_needsSixCharacters() {
        assertEquals(R.string.error_password_too_short, FormValidator.validateNewPassword("12345"))
        assertNull(FormValidator.validateNewPassword("123456"))
    }

    @Test
    fun passwordConfirmation_mustMatch() {
        assertEquals(
            R.string.error_passwords_do_not_match,
            FormValidator.validatePasswordConfirmation("abcdef", "abcdeg")
        )
        assertNull(FormValidator.validatePasswordConfirmation("abcdef", "abcdef"))
    }

    // ---------- Ingredientes ----------

    @Test
    fun ingredientName_isRequired() {
        assertEquals(R.string.error_name_required, FormValidator.validateIngredientName(" "))
        assertNull(FormValidator.validateIngredientName("Eggs"))
    }

    @Test
    fun quantity_mustBePositiveNumber() {
        assertEquals(R.string.error_quantity_required, FormValidator.validateQuantity(""))
        assertEquals(R.string.error_quantity_invalid, FormValidator.validateQuantity("0"))
        assertEquals(R.string.error_quantity_invalid, FormValidator.validateQuantity("-3"))
        assertEquals(R.string.error_quantity_invalid, FormValidator.validateQuantity("abc"))
        assertNull(FormValidator.validateQuantity("12"))
    }

    // ---------- Unidades y categorías (traducción de los códigos) ----------

    @Test
    fun optionLabel_translatesKnownCodes() {
        val spanishUnits = arrayOf("unidades", "gramos", "kg", "litros", "ml", "paquetes")
        assertEquals("gramos", IngredientOptions.label("grams", IngredientOptions.UNITS, spanishUnits))
        assertNull(IngredientOptions.label(null, IngredientOptions.UNITS, spanishUnits))
    }

    @Test
    fun optionLabel_keepsUnknownCodes() {
        // Un dato antiguo o desconocido se muestra tal cual, sin que la app pete
        val labels = arrayOf("unidades", "gramos", "kg", "litros", "ml", "paquetes")
        assertEquals("cups", IngredientOptions.label("cups", IngredientOptions.UNITS, labels))
    }

    // ---------- Fechas ----------

    @Test
    fun date_isFormattedAsDayMonthYear() {
        // 31/12/2025 a las 00:00 UTC (como la devuelve el DatePicker)
        val date = Date(1767139200000L)
        assertEquals("31/12/2025", DateUtils.format(date))
    }
}
