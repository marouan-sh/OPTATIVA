package cat.institutmarianao.aifridge.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Estado de la fecha de caducidad de un ingrediente. */
enum class ExpirationStatus { EXPIRED, EXPIRES_SOON, OK }

/**
 * Formato de las fechas de caducidad (dd/MM/yyyy) y avisos de caducidad.
 *
 * El DatePicker de Material devuelve la fecha a las 00:00 en UTC, por eso se trabaja
 * también en UTC: así siempre se muestra el mismo día que eligió el usuario.
 */
object DateUtils {

    /** A partir de cuántos días se avisa de que un ingrediente caduca pronto. */
    const val EXPIRES_SOON_DAYS = 3

    private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

    // Se crea una sola vez y se reutiliza (no un formateador nuevo por cada ingrediente de la lista)
    private val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun format(date: Date): String = formatter.format(date)

    /**
     * Días que faltan hasta la fecha de caducidad: 0 = hoy, 1 = mañana, negativo = ya caducado.
     *
     * @param today el día de hoy (se puede cambiar en los tests)
     */
    fun daysUntil(expiration: Date, today: Calendar = Calendar.getInstance()): Long {
        // "Hoy" a las 00:00 UTC, igual que las fechas que devuelve el DatePicker
        val todayUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH))
        }
        return Math.floorDiv(expiration.time - todayUtc.timeInMillis, DAY_MILLIS)
    }

    fun expirationStatus(daysUntil: Long): ExpirationStatus = when {
        daysUntil < 0 -> ExpirationStatus.EXPIRED
        daysUntil <= EXPIRES_SOON_DAYS -> ExpirationStatus.EXPIRES_SOON
        else -> ExpirationStatus.OK
    }

    /** Texto que se muestra en la tarjeta: la fecha, o un aviso si caduca pronto o ya ha caducado. */
    fun expirationLabel(expiration: Date, daysUntil: Long): String = when {
        daysUntil < 0 -> "Expired · ${format(expiration)}"
        daysUntil == 0L -> "Expires today"
        daysUntil == 1L -> "Expires tomorrow"
        daysUntil <= EXPIRES_SOON_DAYS -> "Expires in $daysUntil days"
        else -> format(expiration)
    }
}
