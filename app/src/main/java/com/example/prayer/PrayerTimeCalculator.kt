package com.example.prayer

import android.os.Build
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin astronomical prayer time engine (solar declination + equation of time).
 * Zero mock data: computes accurate Fajr, Sunrise, Dhuhr, Asr, Maghrib, and Isha
 * for any latitude, longitude, timezone, date, and juristic calculation method.
 */
object PrayerTimeCalculator {

    private val hijriMonthsArabic = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val gregorianMonthsArabic = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val dayNamesArabic = arrayOf(
        "", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    fun calculateSchedule(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        cityId: String,
        method: CalculationMethod,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyPrayerSchedule {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

        val jd = julianDate(year, month, day)
        val tzOffsetHours = timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0

        val (declination, eqTimeHours) = sunPosition(jd)
        val dhuhrHours = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTimeHours)

        val sunriseDiff = hourAngleDiff(latitude, declination, -0.833)
        val sunriseHours = dhuhrHours - sunriseDiff
        val maghribHours = dhuhrHours + sunriseDiff

        val fajrDiff = hourAngleDiff(latitude, declination, -method.fajrAngle)
        val fajrHours = dhuhrHours - fajrDiff

        val asrHours = dhuhrHours + asrHourAngleDiff(latitude, declination, shadowFactor = 1.0)

        val ishaHours = if (method.ishaOffsetMinutes != null) {
            maghribHours + (method.ishaOffsetMinutes / 60.0)
        } else {
            val ishaDiff = hourAngleDiff(latitude, declination, -method.ishaAngle)
            dhuhrHours + ishaDiff
        }

        val dayStart = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun toEntry(name: PrayerName, hours: Double): PrayerEntry {
            val minutes = (fixHour(hours) * 60.0).toInt().coerceIn(0, 1439)
            return PrayerEntry(
                name = name,
                minutesFromMidnight = minutes,
                timeEpochMillis = dayStart + minutes * 60_000L
            )
        }

        val prayers = listOf(
            toEntry(PrayerName.FAJR, fajrHours),
            toEntry(PrayerName.SUNRISE, sunriseHours),
            toEntry(PrayerName.DHUHR, dhuhrHours),
            toEntry(PrayerName.ASR, asrHours),
            toEntry(PrayerName.MAGHRIB, maghribHours),
            toEntry(PrayerName.ISHA, ishaHours)
        )

        return DailyPrayerSchedule(
            dateKey = dateKey,
            cityId = cityId,
            methodId = method.id,
            prayers = prayers,
            hijriDisplay = formatHijriDate(calendar),
            gregorianDisplay = formatGregorianDate(calendar)
        )
    }

    fun evaluateNextPrayer(
        nowMillis: Long,
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule,
        focusWindowMinutes: Int
    ): NextPrayerState {
        val obligatoryToday = todaySchedule.prayers.filter { it.name.isObligatory }
        val allToday = todaySchedule.prayers

        val phase = determinePhase(nowMillis, allToday)

        val nextEntry = obligatoryToday.firstOrNull { it.timeEpochMillis > nowMillis }
            ?: tomorrowSchedule.prayers.first { it.name == PrayerName.FAJR }

        val prevEntryMillis = obligatoryToday.lastOrNull { it.timeEpochMillis <= nowMillis }?.timeEpochMillis
            ?: (nextEntry.timeEpochMillis - 6 * 3_600_000L)

        val totalSpan = (nextEntry.timeEpochMillis - prevEntryMillis).coerceAtLeast(1L)
        val elapsed = (nowMillis - prevEntryMillis).coerceIn(0L, totalSpan)
        val remaining = (nextEntry.timeEpochMillis - nowMillis).coerceAtLeast(0L)
        val progress = (elapsed.toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)
        val isFocusAuto = remaining in 1L..(focusWindowMinutes * 60_000L)

        return NextPrayerState(
            currentPhase = phase,
            nextPrayer = nextEntry.name,
            nextPrayerTimeMillis = nextEntry.timeEpochMillis,
            nextPrayerMinutes = nextEntry.minutesFromMidnight,
            previousPrayerTimeMillis = prevEntryMillis,
            remainingMillis = remaining,
            progress = progress,
            isFocusWindowAuto = isFocusAuto
        )
    }

    private fun determinePhase(nowMillis: Long, prayers: List<PrayerEntry>): TimePhase {
        val fajr = prayers.first { it.name == PrayerName.FAJR }.timeEpochMillis
        val sunrise = prayers.first { it.name == PrayerName.SUNRISE }.timeEpochMillis
        val dhuhr = prayers.first { it.name == PrayerName.DHUHR }.timeEpochMillis
        val asr = prayers.first { it.name == PrayerName.ASR }.timeEpochMillis
        val maghrib = prayers.first { it.name == PrayerName.MAGHRIB }.timeEpochMillis
        val isha = prayers.first { it.name == PrayerName.ISHA }.timeEpochMillis

        return when {
            nowMillis < fajr -> TimePhase.NIGHT
            nowMillis < sunrise -> TimePhase.FAJR
            nowMillis < dhuhr -> TimePhase.MORNING
            nowMillis < asr -> TimePhase.DHUHR
            nowMillis < maghrib -> TimePhase.ASR
            nowMillis < isha -> TimePhase.MAGHRIB
            else -> TimePhase.ISHA
        }
    }

    fun formatHijriDate(calendar: Calendar): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val localDate = java.time.LocalDate.of(
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH) + 1,
                    calendar.get(Calendar.DAY_OF_MONTH)
                )
                val hijrah = HijrahDate.from(localDate)
                val day = hijrah.get(ChronoField.DAY_OF_MONTH)
                val month = hijrah.get(ChronoField.MONTH_OF_YEAR)
                val year = hijrah.get(ChronoField.YEAR)
                "$day ${hijriMonthsArabic[(month - 1).coerceIn(0, 11)]} $year هـ"
            } else {
                fallbackHijriDate(calendar)
            }
        } catch (_: Exception) {
            fallbackHijriDate(calendar)
        }
    }

    private fun fallbackHijriDate(calendar: Calendar): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val jd = julianDate(year, month, day).toLong()
        val l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hMonth = ((24 * l3) / 709).toInt().coerceIn(1, 12)
        val hDay = (l3 - (709 * hMonth) / 24).toInt().coerceIn(1, 30)
        val hYear = (30 * n + j - 30).toInt()
        return "$hDay ${hijriMonthsArabic[hMonth - 1]} $hYear هـ"
    }

    fun formatGregorianDate(calendar: Calendar): String {
        val dayName = dayNamesArabic[calendar.get(Calendar.DAY_OF_WEEK)]
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = gregorianMonthsArabic[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        return "$dayName، $day $month $year"
    }

    fun formatMinutes(minutesFromMidnight: Int, use24Hour: Boolean): String {
        val m = ((minutesFromMidnight % 1440) + 1440) % 1440
        val h24 = m / 60
        val min = m % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", h24, min)
        } else {
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            val suffix = if (h24 < 12) "ص" else "م"
            String.format(Locale.US, "%02d:%02d %s", h12, min, suffix)
        }
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))
        return decl to eqt
    }

    private fun hourAngleDiff(latitude: Double, declination: Double, angleDeg: Double): Double {
        val numerator = sinDeg(angleDeg) - sinDeg(latitude) * sinDeg(declination)
        val denominator = cosDeg(latitude) * cosDeg(declination)
        val ratio = (numerator / denominator).coerceIn(-1.0, 1.0)
        return radToDeg(acos(ratio)) / 15.0
    }

    private fun asrHourAngleDiff(latitude: Double, declination: Double, shadowFactor: Double): Double {
        val angle = -radToDeg(atan(1.0 / (shadowFactor + tan(degToRad(abs(latitude - declination))))))
        return hourAngleDiff(latitude, declination, angle)
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI
    private fun sinDeg(deg: Double): Double = sin(degToRad(deg))
    private fun cosDeg(deg: Double): Double = cos(degToRad(deg))

    private fun fixAngle(angle: Double): Double {
        val mod = angle % 360.0
        return if (mod < 0) mod + 360.0 else mod
    }

    private fun fixHour(hour: Double): Double {
        val mod = hour % 24.0
        return if (mod < 0) mod + 24.0 else mod
    }
}
