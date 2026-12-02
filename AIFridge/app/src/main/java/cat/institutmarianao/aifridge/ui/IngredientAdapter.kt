package cat.institutmarianao.aifridge.ui

import android.content.res.Resources
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import cat.institutmarianao.aifridge.R
import cat.institutmarianao.aifridge.data.DateUtils
import cat.institutmarianao.aifridge.data.ExpirationStatus
import cat.institutmarianao.aifridge.data.IngredientOptions
import cat.institutmarianao.aifridge.data.ItemIngredient
import cat.institutmarianao.aifridge.databinding.ItemIngredientBinding
import com.google.android.material.color.MaterialColors
import java.util.Date

/**
 * Pinta cada ingrediente de la lista usando item_ingredient.xml.
 *
 * Es un ListAdapter: cuando llega una lista nueva (submitList), compara con la anterior
 * y solo vuelve a pintar las tarjetas que han cambiado.
 *
 * @param onItemClick   qué hacer al pulsar una tarjeta (cargarla en el formulario)
 * @param onDeleteClick qué hacer al pulsar la papelera (pedir confirmación)
 */
class IngredientAdapter(
    private val onItemClick: (ItemIngredient) -> Unit,
    private val onDeleteClick: (ItemIngredient) -> Unit
) : ListAdapter<ItemIngredient, IngredientAdapter.IngredientViewHolder>(IngredientDiffCallback) {

    /** Nombres de las unidades en el idioma de la app. Se leen una sola vez. */
    private var unitLabels: Array<String> = emptyArray()

    inner class IngredientViewHolder(
        private val binding: ItemIngredientBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val resources: Resources = binding.root.resources

        fun bind(ingredient: ItemIngredient) {
            binding.itemNameTextView.text = ingredient.name

            // "12 gramos", o solo "12" si no tiene unidad. En Firestore está el código ("grams")
            val unit = IngredientOptions.label(ingredient.unit, IngredientOptions.UNITS, unitLabels)
            binding.itemQuantityTextView.text =
                listOfNotNull(ingredient.quantity.toString(), unit).joinToString(" ")

            val expiration = ingredient.expiration
            if (expiration != null) {
                val daysUntil = DateUtils.daysUntil(expiration)
                binding.itemExpirationTextView.text = expirationLabel(expiration, daysUntil)
                showExpirationStatus(binding.itemExpirationTextView, DateUtils.expirationStatus(daysUntil))
                binding.itemExpirationTextView.visibility = View.VISIBLE
            } else {
                binding.itemExpirationTextView.visibility = View.GONE
            }

            binding.ingredientCard.setOnClickListener { onItemClick(ingredient) }
            binding.deleteButton.setOnClickListener { onDeleteClick(ingredient) }
        }

        /** Texto de la fecha: la fecha, o un aviso si caduca pronto o ya ha caducado (traducido). */
        private fun expirationLabel(expiration: Date, daysUntil: Long): String = when {
            daysUntil < 0 -> resources.getString(R.string.expired_on, DateUtils.format(expiration))
            daysUntil == 0L -> resources.getString(R.string.expires_today)
            daysUntil == 1L -> resources.getString(R.string.expires_tomorrow)
            daysUntil <= DateUtils.EXPIRES_SOON_DAYS -> {
                val days = daysUntil.toInt()
                resources.getQuantityString(R.plurals.expires_in_days, days, days)
            }
            else -> DateUtils.format(expiration)
        }

        /**
         * Colorea la fecha según el estado: rojo si ha caducado, naranja si caduca pronto
         * y gris normal si no. Se pone siempre, porque las tarjetas se reutilizan al hacer scroll.
         */
        private fun showExpirationStatus(textView: TextView, status: ExpirationStatus) {
            val colorAttr = when (status) {
                ExpirationStatus.EXPIRED -> androidx.appcompat.R.attr.colorError
                ExpirationStatus.EXPIRES_SOON -> androidx.appcompat.R.attr.colorPrimary
                ExpirationStatus.OK -> com.google.android.material.R.attr.colorOnSurfaceVariant
            }
            textView.setTextColor(MaterialColors.getColor(textView, colorAttr))
            textView.setTypeface(null, if (status == ExpirationStatus.OK) Typeface.NORMAL else Typeface.BOLD)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IngredientViewHolder {
        if (unitLabels.isEmpty()) {
            unitLabels = parent.resources.getStringArray(R.array.unit_labels)
        }
        val binding = ItemIngredientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IngredientViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IngredientViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /** Le dice al ListAdapter cómo comparar dos ingredientes. */
    private object IngredientDiffCallback : DiffUtil.ItemCallback<ItemIngredient>() {
        override fun areItemsTheSame(oldItem: ItemIngredient, newItem: ItemIngredient) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ItemIngredient, newItem: ItemIngredient) =
            oldItem == newItem
    }
}
