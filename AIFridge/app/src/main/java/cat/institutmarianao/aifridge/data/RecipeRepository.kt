package cat.institutmarianao.aifridge.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import kotlin.coroutines.cancellation.CancellationException

/** Error que se devuelve cuando ninguno de los ingredientes es comestible (por ejemplo, un móvil). */
class NoEdibleIngredientsException : Exception("No edible ingredients")

/**
 * Única clase que habla con la IA de Firebase (Firebase AI Logic · Gemini Developer API).
 */
class RecipeRepository {

    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = MODEL_NAME,
            // Si la IA no responde en 90 s, se corta y se muestra un error (por defecto son 180 s)
            requestOptions = RequestOptions(timeoutInMillis = TIMEOUT_MILLIS)
        )

    /**
     * Pide a la IA una receta con los ingredientes. Devuelve el texto en Markdown.
     *
     * @param language idioma en el que se tiene que escribir la receta, en inglés ("Spanish"...).
     *                 Lo decide la pantalla según el idioma de la app (R.string.recipe_language).
     *
     * Es "suspend": espera la respuesta SIN bloquear la pantalla (no usa el hilo principal).
     */
    suspend fun generateRecipe(ingredients: List<ItemIngredient>, language: String): Result<String> {
        return try {
            Log.d(TAG, "Requesting recipe from $MODEL_NAME with ${ingredients.size} ingredients")
            val response = model.generateContent(buildPrompt(ingredients, language))
            val text = response.text
            Log.d(TAG, "Recipe received (${text?.length ?: 0} characters)")
            when {
                text.isNullOrBlank() -> Result.failure(Exception("The AI returned an empty recipe"))
                // La IA responde NO_FOOD cuando no hay nada comestible (ver buildPrompt)
                text.contains(NO_FOOD_ANSWER) -> Result.failure(NoEdibleIngredientsException())
                else -> Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e // se ha cerrado la pantalla: no es un error, se deja cancelar
        } catch (e: Exception) {
            Log.e(TAG, "Error generating recipe", e)
            Result.failure(e)
        }
    }

    /**
     * El prompt del enunciado, con una línea por ingrediente: "- 12 units Eggs".
     *
     * Se añaden:
     * - una regla de idioma, para que TODO salga en el idioma de la app (sin mezclar idiomas);
     * - reglas para que la receta sea corta (cuanto menos texto escribe la IA, antes responde);
     * - que ignore lo que no es comida, y que responda NO_FOOD si no hay nada comestible;
     * - una estructura fija con título grande, datos, secciones y emojis, para que se vea organizada.
     */
    private fun buildPrompt(ingredients: List<ItemIngredient>, language: String): String {
        val ingredientList = ingredients.joinToString("\n") { ingredient ->
            listOfNotNull("-", ingredient.quantity.toString(), ingredient.unit, ingredient.name)
                .joinToString(" ")
        }
        return """
            |IMPORTANT: Write the ENTIRE answer in $language only. Translate everything into $language:
            |the recipe name, the section titles and the ingredient names (the ingredients below
            |may be written in another language). Do not mix languages.
            |
            |Suggest a simple recipe I can make with the following ingredients:
            |$ingredientList
            |
            |Rules:
            |- Use only these ingredients plus basic pantry staples (salt, pepper, oil, water).
            |- You don't need to use every ingredient: choose the ones that go well together.
            |- Keep it short: at most 6 instruction steps, one or two sentences each.
            |- Reply only with the recipe, without any introduction or final comments.
            |- Use emojis exactly where the structure shows them, and no others.
            |- Ignore anything that is not an edible food ingredient (objects, devices, etc.)
            |  and never write joke or non-food recipes.
            |- If none of the ingredients is edible, reply ONLY with the word $NO_FOOD_ANSWER
            |  (exactly like that, without translating it) and nothing else.
            |
            |Format the response in Markdown with EXACTLY this structure
            |(the text in brackets explains what to write; the section titles must be in $language):
            |
            |# (One emoji that matches the dish) (Recipe name, in $language)
            |
            |*(One sentence describing the dish.)*
            |
            |⏱️ **(Time):** (total minutes) · 👥 **(Servings):** (number) · 📊 **(Difficulty):** (easy, medium or hard)
            |
            |---
            |
            |## 🛒 (Ingredients)
            |- (One food emoji that matches the ingredient) **(quantity and unit)** (ingredient)
            |
            |## 👨‍🍳 (Instructions)
            |1. **(Short action):** (what to do)
            |
            |## 💡 (Tip)
            |(One short practical tip.)
        """.trimMargin()
    }

    companion object {
        private const val TAG = "RecipeRepository"
        // Flash-Lite: modelo ligero y rápido, suficiente para una receta sencilla
        private const val MODEL_NAME = "gemini-3.5-flash-lite"
        private const val TIMEOUT_MILLIS = 90_000L

        /** Respuesta fija que pide el prompt cuando no hay ningún ingrediente comestible. */
        private const val NO_FOOD_ANSWER = "NO_FOOD"
    }
}
