package cat.institutmarianao.aifridge.data

/**
 * Códigos de las unidades y categorías que se guardan en Firestore.
 *
 * En Firestore siempre se guarda el CÓDIGO (no depende del idioma de la app).
 * En pantalla se muestra su traducción: R.array.unit_labels y R.array.category_labels,
 * que tienen las opciones en el MISMO ORDEN que estas listas.
 *
 * Los códigos son los textos en inglés que se usaban antes de traducir la app,
 * así los ingredientes que ya estaban guardados siguen funcionando.
 */
object IngredientOptions {

    val UNITS = listOf("units", "grams", "kg", "liters", "ml", "packs")

    val CATEGORIES = listOf(
        "Fruit & Vegs", "Meat & Fish", "Dairy & Eggs", "Bakery & Bread", "Grains & Pasta",
        "Sauces & Condiments", "Drinks", "Leftovers", "Other"
    )

    /**
     * Traduce un código a su texto en el idioma de la app.
     * Si el código no se conoce (por ejemplo, un dato antiguo), se muestra tal cual.
     */
    fun label(code: String?, codes: List<String>, labels: Array<String>): String? {
        if (code == null) return null
        val index = codes.indexOf(code)
        return if (index in labels.indices) labels[index] else code
    }
}
