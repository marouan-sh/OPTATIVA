package cat.institutmarianao.aifridge.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import cat.institutmarianao.aifridge.R
import cat.institutmarianao.aifridge.data.AuthRepository
import cat.institutmarianao.aifridge.data.DateUtils
import cat.institutmarianao.aifridge.data.FormValidator
import cat.institutmarianao.aifridge.data.IngredientOptions
import cat.institutmarianao.aifridge.data.IngredientRepository
import cat.institutmarianao.aifridge.data.RecipeRepository
import cat.institutmarianao.aifridge.data.ItemIngredient
import cat.institutmarianao.aifridge.data.NoEdibleIngredientsException
import cat.institutmarianao.aifridge.databinding.ActivityFridgeBinding
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import java.util.Date

class FridgeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFridgeBinding
    private val authRepository = AuthRepository()
    private val recipeRepository = RecipeRepository()
    private lateinit var ingredientRepository: IngredientRepository
    private lateinit var adapter: IngredientAdapter

    /** Listener de Firestore activo (se para en onStop para no gastar recursos). */
    private var ingredientsListener: ListenerRegistration? = null

    /** null = estamos añadiendo; con valor = id del ingrediente que estamos editando. */
    private var editingIngredientId: String? = null

    /** Fecha elegida en el DatePicker (null = sin fecha de caducidad). */
    private var selectedExpiration: Date? = null

    /** Diálogo "Generating Recipe" mientras la IA responde (null = no se está generando). */
    private var progressDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Sin usuario no hay nevera: volvemos al login
        val user = authRepository.currentUser
        if (user == null) {
            goToLogin()
            return
        }
        ingredientRepository = IngredientRepository(user.uid)

        setSupportActionBar(binding.fridgeToolbar)
        setupSpinners()
        setupRecyclerView()
        setupForm()

        if (savedInstanceState != null) {
            restoreFormState(savedInstanceState)
        }
    }

    // ---------- Ciclo de vida: listener de Firestore ----------

    override fun onStart() {
        super.onStart()
        if (!::ingredientRepository.isInitialized) return

        // La lista se actualiza sola cada vez que algo cambia en Firestore
        ingredientsListener = ingredientRepository.listenIngredients { result ->
            result
                .onSuccess { ingredients ->
                    adapter.submitList(ingredients)
                    // Si no hay ingredientes, se muestra el mensaje de nevera vacía
                    binding.emptyStateView.visibility = if (ingredients.isEmpty()) View.VISIBLE else View.GONE
                }
                .onFailure { showMessage(getString(R.string.error_loading_ingredients, it.message.orEmpty())) }
        }
    }

    override fun onStop() {
        super.onStop()
        stopListeningIngredients()
    }

    /** Para el listener de Firestore (al salir de la pantalla o antes de cerrar la sesión). */
    private fun stopListeningIngredients() {
        ingredientsListener?.remove()
        ingredientsListener = null
    }

    // ---------- Rotación: guardar lo que Android no guarda solo ----------

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_EDITING_ID, editingIngredientId)
        selectedExpiration?.let { outState.putLong(KEY_EXPIRATION, it.time) }
    }

    private fun restoreFormState(state: Bundle) {
        editingIngredientId = state.getString(KEY_EDITING_ID)
        if (state.containsKey(KEY_EXPIRATION)) {
            selectedExpiration = Date(state.getLong(KEY_EXPIRATION))
        }
        updateFormMode()
    }

    // ---------- Menú de la toolbar ----------

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_fridge, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_generate_recipe -> {
            generateRecipe()
            true
        }
        R.id.action_logout -> {
            // Se para el listener ANTES de cerrar la sesión, para que Firestore no dé PERMISSION_DENIED
            LogoutDialog.show(this, authRepository) { stopListeningIngredients() }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    /**
     * Botón ✨ del menú: pide a la IA una receta con los ingredientes de la nevera.
     *
     * Los ingredientes ya están en adapter.currentList (el listener de Firestore los mantiene
     * al día), así que no hace falta volver a pedirlos a Firestore.
     */
    private fun generateRecipe() {
        // A la IA solo se le envían los ingredientes que NO han caducado
        val allIngredients = adapter.currentList
        val ingredients = allIngredients.filterNot { DateUtils.isExpired(it.expiration) }
        val expiredCount = allIngredients.size - ingredients.size

        if (ingredients.isEmpty()) {
            val message = if (expiredCount > 0) R.string.msg_all_ingredients_expired else R.string.msg_add_ingredients_first
            showMessage(getString(message))
            return
        }
        if (expiredCount > 0) {
            showMessage(resources.getQuantityString(R.plurals.msg_expired_not_used, expiredCount, expiredCount))
        }

        progressDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_generating_title)
            .setMessage(R.string.dialog_generating_message)
            .setCancelable(false)
            .show()

        // La receta se escribe en el idioma de la app ("English", "Spanish" o "French")
        val language = getString(R.string.recipe_language)

        // Corrutina: espera a la IA sin bloquear la pantalla.
        // Si se cierra la Activity, se cancela sola.
        lifecycleScope.launch {
            val result = recipeRepository.generateRecipe(ingredients, language)
            dismissProgressDialog()

            result
                .onSuccess { recipeText -> openRecipe(recipeText) }
                .onFailure { error ->
                    // Si no había nada comestible, se avisa con un mensaje claro (no es un error técnico)
                    val message = if (error is NoEdibleIngredientsException) {
                        getString(R.string.msg_no_edible_ingredients)
                    } else {
                        getString(R.string.error_generating_recipe, error.message.orEmpty())
                    }
                    showMessage(message)
                }
        }
    }

    private fun openRecipe(recipeText: String) {
        val intent = Intent(this, RecipeActivity::class.java)
        intent.putExtra(RecipeActivity.EXTRA_RECIPE, recipeText)
        startActivity(intent)
    }

    private fun dismissProgressDialog() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    override fun onDestroy() {
        dismissProgressDialog() // evita dejar el diálogo "colgado" si se gira la pantalla
        super.onDestroy()
    }

    // ---------- Spinners ----------

    /**
     * Los spinners MUESTRAN los textos traducidos (R.array.unit_labels / category_labels),
     * pero se GUARDA el código de IngredientOptions, que no depende del idioma.
     * La posición 0 es "[Unit]" / "[Category]" y significa "sin valor".
     */
    private fun setupSpinners() {
        binding.unitSpinner.adapter = createSpinnerAdapter(
            getString(R.string.spinner_unit_placeholder), resources.getStringArray(R.array.unit_labels)
        )
        binding.categorySpinner.adapter = createSpinnerAdapter(
            getString(R.string.spinner_category_placeholder), resources.getStringArray(R.array.category_labels)
        )
    }

    private fun createSpinnerAdapter(placeholder: String, labels: Array<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf(placeholder) + labels).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    /** Código de la opción elegida ("grams"...), o null si está en la posición 0. */
    private fun selectedCode(spinner: Spinner, codes: List<String>): String? {
        val position = spinner.selectedItemPosition
        return if (position > 0) codes[position - 1] else null
    }

    /** Selecciona la opción de un código guardado (+1 por el placeholder; si no existe, posición 0). */
    private fun selectCode(spinner: Spinner, codes: List<String>, code: String?) {
        val index = codes.indexOf(code)
        spinner.setSelection(if (index >= 0) index + 1 else 0)
    }

    // ---------- Lista ----------

    private fun setupRecyclerView() {
        adapter = IngredientAdapter(
            onItemClick = { ingredient -> loadIngredientIntoForm(ingredient) },
            onDeleteClick = { ingredient -> confirmDelete(ingredient) }
        )
        binding.ingredientsRecyclerView.adapter = adapter
    }

    // ---------- Formulario ----------

    private fun setupForm() {
        binding.addButton.setOnClickListener { saveIngredient() }
        binding.clearButton.setOnClickListener { clearForm() }

        // Fecha: se elige con el calendario (el campo no se puede escribir a mano)
        binding.expirationEditText.setOnClickListener { showDatePicker() }
        binding.expirationLayout.setEndIconOnClickListener { showDatePicker() }

        // Si se giró la pantalla con el calendario abierto, se vuelve a conectar su botón OK
        findDatePicker()?.addOnPositiveButtonClickListener { millis -> setExpiration(Date(millis)) }
    }

    private fun saveIngredient() {
        val name = binding.nameEditText.text.toString().trim()
        val quantityText = binding.quantityEditText.text.toString().trim()

        // Errores de todos los campos a la vez
        val nameError = FormValidator.validateIngredientName(name)
        val quantityError = FormValidator.validateQuantity(quantityText)
        binding.nameLayout.error = nameError?.let { getString(it) }
        binding.quantityLayout.error = quantityError?.let { getString(it) }
        if (nameError != null || quantityError != null) return

        val ingredient = ItemIngredient(
            id = editingIngredientId ?: "",
            name = name,
            quantity = quantityText.toInt(),
            unit = selectedCode(binding.unitSpinner, IngredientOptions.UNITS),
            category = selectedCode(binding.categorySpinner, IngredientOptions.CATEGORIES),
            expiration = selectedExpiration
        )

        val onResult: (Result<Unit>) -> Unit = { result ->
            result.onFailure { showMessage(getString(R.string.error_saving_ingredient, it.message.orEmpty())) }
        }

        if (editingIngredientId == null) {
            ingredientRepository.addIngredient(ingredient, onResult)
        } else {
            ingredientRepository.updateIngredient(ingredient, onResult)
        }

        // No hace falta esperar a Firestore: el listener actualizará la lista solo
        clearForm()
    }

    /** Al pulsar una tarjeta: sus datos pasan al formulario y el botón cambia a "Update". */
    private fun loadIngredientIntoForm(ingredient: ItemIngredient) {
        editingIngredientId = ingredient.id
        binding.nameEditText.setText(ingredient.name)
        binding.quantityEditText.setText(ingredient.quantity.toString())
        selectCode(binding.unitSpinner, IngredientOptions.UNITS, ingredient.unit)
        selectCode(binding.categorySpinner, IngredientOptions.CATEGORIES, ingredient.category)
        setExpiration(ingredient.expiration)
        clearErrors()
        updateFormMode()
    }

    private fun clearForm() {
        editingIngredientId = null
        binding.nameEditText.setText("")
        binding.quantityEditText.setText("")
        binding.unitSpinner.setSelection(0)
        binding.categorySpinner.setSelection(0)
        setExpiration(null)
        clearErrors()
        updateFormMode()
        binding.nameEditText.clearFocus()
        binding.quantityEditText.clearFocus()
    }

    private fun clearErrors() {
        binding.nameLayout.error = null
        binding.quantityLayout.error = null
    }

    /** Texto del botón según si estamos añadiendo o editando. */
    private fun updateFormMode() {
        binding.addButton.setText(
            if (editingIngredientId == null) R.string.button_add_ingredient else R.string.button_update_ingredient
        )
    }

    // ---------- Fecha de caducidad ----------

    private fun showDatePicker() {
        if (findDatePicker() != null) return // ya está abierto

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.date_picker_title)
            .setSelection(selectedExpiration?.time ?: MaterialDatePicker.todayInUtcMilliseconds())
            .build()
        picker.addOnPositiveButtonClickListener { millis -> setExpiration(Date(millis)) }
        picker.show(supportFragmentManager, DATE_PICKER_TAG)
    }

    @Suppress("UNCHECKED_CAST")
    private fun findDatePicker(): MaterialDatePicker<Long>? =
        supportFragmentManager.findFragmentByTag(DATE_PICKER_TAG) as? MaterialDatePicker<Long>

    private fun setExpiration(date: Date?) {
        selectedExpiration = date
        binding.expirationEditText.setText(date?.let { DateUtils.format(it) } ?: "")
    }

    // ---------- Borrar ----------

    private fun confirmDelete(ingredient: ItemIngredient) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_title)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setMessage(getString(R.string.dialog_delete_message, ingredient.name))
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                ingredientRepository.deleteIngredient(ingredient.id) { result ->
                    result.onFailure { showMessage(getString(R.string.error_deleting_ingredient, it.message.orEmpty())) }
                }
                // Si estábamos editando ese mismo ingrediente, se limpia el formulario
                if (editingIngredientId == ingredient.id) clearForm()
            }
            .show()
    }

    // ---------- Utilidades ----------

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    companion object {
        private const val DATE_PICKER_TAG = "expirationDatePicker"
        private const val KEY_EDITING_ID = "editingIngredientId"
        private const val KEY_EXPIRATION = "selectedExpiration"
    }
}
