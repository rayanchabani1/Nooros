package com.example.prayer

enum class PrayerName(val arabicName: String, val notificationId: Int) {
    FAJR("الفجر", 1001),
    SUNRISE("الشروق", 1002),
    DHUHR("الظهر", 1003),
    ASR("العصر", 1004),
    MAGHRIB("المغرب", 1005),
    ISHA("العشاء", 1006);

    val isObligatory: Boolean
        get() = this != SUNRISE
}

enum class TimePhase(val arabicTitle: String, val sereneLine: String) {
    FAJR("وقت الفجر", "نورٌ وسكينة لبداية اليوم"),
    MORNING("وقت الضحى", "إشراقة طيبة وهمّة متجددة"),
    DHUHR("وقت الظهر", "استراحة قلب وسط النهار"),
    ASR("وقت العصر", "اغتنام ما تبقى من نور اليوم"),
    MAGHRIB("وقت المغرب", "سكون المساء وأذكار الطمأنينة"),
    ISHA("وقت العشاء", "هدوء الليل وصفاء الذكر"),
    NIGHT("قيام الليل", "سكينة الأسحار وراحة النفس")
}

enum class CalculationMethod(
    val id: String,
    val arabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaOffsetMinutes: Int? = null
) {
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة)", 18.5, 0.0, 90),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    EGYPT("egypt", "الهيئة المصرية العامة", 19.5, 17.5),
    ISNA("isna", "ISNA (أمريكا الشمالية)", 15.0, 15.0),
    ALGERIA("algeria", "وزارة الشؤون الدينية (الجزائر)", 18.0, 17.0),
    MOROCCO("morocco", "وزارة الأوقاف (المغرب)", 19.0, 17.0),
    TURKEY("turkey", "رئاسة الشؤون الدينية (تركيا)", 18.0, 17.0);

    companion object {
        fun fromId(id: String?): CalculationMethod =
            entries.firstOrNull { it.id == id } ?: UMM_AL_QURA
    }
}

data class CityPreset(
    val id: String,
    val arabicName: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val defaultMethod: CalculationMethod
)

object PrayerCities {
    val presets: List<CityPreset> = listOf(
        CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, CalculationMethod.UMM_AL_QURA),
        CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, CalculationMethod.UMM_AL_QURA),
        CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, CalculationMethod.UMM_AL_QURA),
        CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357, CalculationMethod.EGYPT),
        CityPreset("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, CalculationMethod.ALGERIA),
        CityPreset("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, CalculationMethod.MOROCCO),
        CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708, CalculationMethod.MWL),
        CityPreset("amman", "عمّان", "الأردن", 31.9454, 35.9284, CalculationMethod.MWL),
        CityPreset("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, CalculationMethod.TURKEY),
        CityPreset("london", "لندن", "المملكة المتحدة", 51.5072, -0.1276, CalculationMethod.MWL)
    )

    fun byId(id: String?): CityPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()
}

data class PrayerEntry(
    val name: PrayerName,
    val minutesFromMidnight: Int,
    val timeEpochMillis: Long
)

data class DailyPrayerSchedule(
    val dateKey: String,
    val cityId: String,
    val methodId: String,
    val prayers: List<PrayerEntry>,
    val hijriDisplay: String,
    val gregorianDisplay: String
)

data class NextPrayerState(
    val currentPhase: TimePhase,
    val nextPrayer: PrayerName,
    val nextPrayerTimeMillis: Long,
    val nextPrayerMinutes: Int,
    val previousPrayerTimeMillis: Long,
    val remainingMillis: Long,
    val progress: Float,
    val isFocusWindowAuto: Boolean
)
