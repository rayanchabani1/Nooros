package com.example.tools

import java.util.Calendar
import kotlin.math.floor

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
)

data class HijriOccasionCountdown(
    val name: String,
    val hijriLabel: String,
    val daysRemaining: Int,
    val progressYear: Float
)

/**
 * Astronomical tabular Islamic (Hijri) calendar calculator for accurate upcoming
 * Ramadan, Eid al-Fitr, Arafah, Eid al-Adha, Islamic New Year, and Ashura countdowns.
 */
object HijriOccasionsCalculator {

    private val monthNames = arrayOf(
        "", "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + ((153 * m + 2) / 5).toLong() + 365L * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun jdnToHijri(jdn: Long): HijriDate {
        var l = jdn - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toLong()
        l = l - 10631 * n + 354
        val j = (floor((10985 - l) / 5316.0).toLong()) * (floor((50 * l) / 17719.0).toLong()) +
            (floor(l / 5670.0).toLong()) * (floor((43 * l) / 15238.0).toLong())
        l = l - (floor((30 - j) / 15.0).toLong()) * (floor((17719 * j) / 50.0).toLong()) -
            (floor(j / 16.0).toLong()) * (floor((15238 * j) / 43.0).toLong()) + 29
        val m = floor((24 * l) / 709.0).toInt()
        val d = (l - floor((709 * m) / 24.0).toLong()).toInt()
        val y = (30 * n + j - 30).toInt()
        return HijriDate(year = y, month = m.coerceIn(1, 12), day = d.coerceIn(1, 30))
    }

    fun hijriToJdn(year: Int, month: Int, day: Int): Long {
        return day +
            Math.ceil(29.5 * (month - 1)).toLong() +
            (year - 1) * 354L +
            floor((3 + 11 * year) / 30.0).toLong() +
            1948440L - 385L
    }

    fun upcomingOccasions(calendar: Calendar = Calendar.getInstance()): List<HijriOccasionCountdown> {
        val todayJdn = gregorianToJdn(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        val todayHijri = jdnToHijri(todayJdn)

        val defs = listOf(
            Triple("بداية شهر رمضان", 9, 1),
            Triple("عيد الفطر المبارك", 10, 1),
            Triple("يوم عرفة", 12, 9),
            Triple("عيد الأضحى المبارك", 12, 10),
            Triple("رأس السنة الهجرية", 1, 1),
            Triple("يوم عاشوراء", 1, 10)
        )

        return defs.map { (name, m, d) ->
            var targetJdn = hijriToJdn(todayHijri.year, m, d)
            var targetYear = todayHijri.year
            if (targetJdn < todayJdn) {
                targetYear++
                targetJdn = hijriToJdn(targetYear, m, d)
            }
            val daysLeft = (targetJdn - todayJdn).toInt().coerceAtLeast(0)
            val progress = (1f - (daysLeft / 354f)).coerceIn(0f, 1f)
            HijriOccasionCountdown(
                name = name,
                hijriLabel = "$d ${monthNames[m]} $targetYear هـ",
                daysRemaining = daysLeft,
                progressYear = progress
            )
        }.sortedBy { it.daysRemaining }
    }
}
