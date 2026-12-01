package cat.institutmarianao.aifridge

import cat.institutmarianao.aifridge.data.DateUtils
import cat.institutmarianao.aifridge.data.ExpirationStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Tests unitarios de los avisos de caducidad.
 * "Hoy" se fija al 10/12/2026 para que los resultados no dependan del día en que se ejecutan.
 */
class DateUtilsTest {

    private val today: Calendar = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, 10)
    }

    /** Fecha a las 00:00 UTC, igual que las que devuelve el DatePicker. */
    private fun utcDate(year: Int, month: Int, day: Int): Date =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day)
        }.time

    // ---------- Días que faltan ----------

    @Test
    fun daysUntil_today_isZero() {
        assertEquals(0L, DateUtils.daysUntil(utcDate(2026, Calendar.DECEMBER, 10), today))
    }

    @Test
    fun daysUntil_futureDate_isPositive() {
        assertEquals(1L, DateUtils.daysUntil(utcDate(2026, Calendar.DECEMBER, 11), today))
        assertEquals(21L, DateUtils.daysUntil(utcDate(2026, Calendar.DECEMBER, 31), today))
    }

    @Test
    fun daysUntil_pastDate_isNegative() {
        assertEquals(-1L, DateUtils.daysUntil(utcDate(2026, Calendar.DECEMBER, 9), today))
    }

    // ---------- Estado ----------

    @Test
    fun status_dependsOnDaysLeft() {
        assertEquals(ExpirationStatus.EXPIRED, DateUtils.expirationStatus(-1))
        assertEquals(ExpirationStatus.EXPIRES_SOON, DateUtils.expirationStatus(0))
        assertEquals(ExpirationStatus.EXPIRES_SOON, DateUtils.expirationStatus(3))
        assertEquals(ExpirationStatus.OK, DateUtils.expirationStatus(4))
    }

    // ---------- Texto de la tarjeta ----------

    @Test
    fun label_showsWarningOrDate() {
        val date = utcDate(2026, Calendar.DECEMBER, 31)
        assertEquals("Expired · 31/12/2026", DateUtils.expirationLabel(date, -2))
        assertEquals("Expires today", DateUtils.expirationLabel(date, 0))
        assertEquals("Expires tomorrow", DateUtils.expirationLabel(date, 1))
        assertEquals("Expires in 3 days", DateUtils.expirationLabel(date, 3))
        assertEquals("31/12/2026", DateUtils.expirationLabel(date, 10))
    }
}
