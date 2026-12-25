package com.example.tools

import java.util.Locale
import kotlin.math.abs

enum class SlashCommandId {
    FILES,
    MCP,
    PS4,
    NOORHUB,
    EXTENSIONS_HUB,
    PERF_PROFILE,
    KHATMAH,
    PASSWORD_GEN,
    WIFI,
    BLUETOOTH,
    DARK_MODE,
    TORCH,
    ROOT_ENGINE,
    QIBLA,
    SETTINGS,
    SYSTEM_HUB,
    IDLE,
    RAM_MONITOR,
    AZAN_PREVIEW,
    PRIVACY_LOCK
}

data class SlashCommandItem(
    val id: SlashCommandId,
    val trigger: String,
    val title: String,
    val subtitle: String
)

data class ConversionResult(
    val inputLabel: String,
    val outputValue: String,
    val categoryLabel: String,
    val note: String? = null
)

/**
 * Smart Search Engine for NoorOS v0.1.1:
 * - Instant Slash Commands (/files, /mcp, /ps4, /hub, /perf, /khatmah, /pass, /wifi, /bt, /dark, /torch, /root, /qibla, ...)
 * - Exact offline Unit Conversions (length, weight, temperature, data)
 * - Transparently labeled Reference Currency Conversions (clearly marked as local reference rates)
 */
object SmartSearchEngine {

    val allCommands: List<SlashCommandItem> = listOf(
        SlashCommandItem(SlashCommandId.PS4, "/ps4", "جسر PS4 / GoldHEN", "محرك نقل ذكي (RPI/FTP) • طابور دائم • Payload"),
        SlashCommandItem(SlashCommandId.NOORHUB, "/noorhub", "مركز NoorHub الموحّد (XMB)", "فحص 7 منافذ • ps4-payload-dev • QR • جلسة مؤقتة"),
        SlashCommandItem(SlashCommandId.FILES, "/files", "مدير الملفات المتطور", "تصفح المساحة المحلية وSAF وضغط ZIP"),
        SlashCommandItem(SlashCommandId.MCP, "/mcp", "عميل ربط MCP (HTTPS)", "الاتصال بخوادم MCP وتشغيل الأدوات"),
        SlashCommandItem(SlashCommandId.EXTENSIONS_HUB, "/hub", "مركز الإضافات (100 فكرة)", "تفعيل وإيقاف الإضافات حسب الحزم العشر"),
        SlashCommandItem(SlashCommandId.PERF_PROFILE, "/perf", "تبديل ملف الأداء الذكي", "متوازن · توفير OLED · تركيز عميق"),
        SlashCommandItem(SlashCommandId.KHATMAH, "/khatmah", "متتبع ختمة القرآن والسنن", "تقدم 604 صفحات والسنن اليومية"),
        SlashCommandItem(SlashCommandId.PASSWORD_GEN, "/pass", "مولّد كلمة مرور قوية", "توليد كلمة مرور عشوائية آمنة ونسخها فوراً"),
        SlashCommandItem(SlashCommandId.WIFI, "/wifi", "إعدادات Wi-Fi", "فتح الشبكات اللاسلكية فوراً"),
        SlashCommandItem(SlashCommandId.BLUETOOTH, "/bt", "البلوتوث", "فتح الأجهزة المقترنة"),
        SlashCommandItem(SlashCommandId.DARK_MODE, "/dark", "الوضع الداكن", "تفعيل أو فتح إعدادات الوضع الداكن"),
        SlashCommandItem(SlashCommandId.TORCH, "/torch", "الكشّاف (الفلاش)", "تشغيل أو إيقاف فلاش الكاميرا"),
        SlashCommandItem(SlashCommandId.ROOT_ENGINE, "/root", "محرك الروت البصري", "إدارة التراكبات والمقاييس والسجل"),
        SlashCommandItem(SlashCommandId.QIBLA, "/qibla", "بوصلة القبلة الحقيقية", "تحديد اتجاه الكعبة عبر مستشعرات الجهاز"),
        SlashCommandItem(SlashCommandId.SYSTEM_HUB, "/sys", "مركز إعدادات النظام", "التحكم الشامل في إعدادات أندرويد"),
        SlashCommandItem(SlashCommandId.SETTINGS, "/settings", "إعدادات SH7", "المظهر والمواقيت والأذكار والسكون"),
        SlashCommandItem(SlashCommandId.IDLE, "/idle", "وضع السكون (Idle Dhikr)", "الدخول لشاشة الأذكار الهادئة"),
        SlashCommandItem(SlashCommandId.RAM_MONITOR, "/ram", "مراقب النظام والأداء", "الذاكرة، البطارية، ومعدل التحديث"),
        SlashCommandItem(SlashCommandId.AZAN_PREVIEW, "/azan", "معاينة الأذان", "عرض تراكب الأذان الهادئ الآن"),
        SlashCommandItem(SlashCommandId.PRIVACY_LOCK, "/lock", "خزينة الخصوصية", "الوصول السريع للتطبيقات المخفية والمقفلة")
    )

    fun matchCommands(rawQuery: String): List<SlashCommandItem> {
        val q = rawQuery.trim().lowercase(Locale.US)
        if (!q.startsWith("/")) return emptyList()
        if (q == "/") return allCommands
        val key = q.removePrefix("/")
        return allCommands.filter {
            it.trigger.startsWith(q) ||
                it.trigger.contains(key) ||
                it.title.contains(key)
        }
    }

    // Approximate reference rates relative to 1 USD (honestly labeled as reference/offline in UI)
    private val currencyPerUsd = mapOf(
        "usd" to 1.0, "دولار" to 1.0,
        "eur" to 0.92, "يورو" to 0.92,
        "gbp" to 0.79,
        "sar" to 3.75, "ريال" to 3.75,
        "aed" to 3.67, "درهم" to 3.67,
        "dzd" to 134.0, "دينار" to 134.0,
        "egp" to 49.5, "جنيه" to 49.5,
        "mad" to 10.0,
        "qar" to 3.64,
        "kwd" to 0.307,
        "try" to 34.5
    )

    private val currencyDisplay = mapOf(
        "usd" to "USD", "دولار" to "USD",
        "eur" to "EUR", "يورو" to "EUR",
        "gbp" to "GBP",
        "sar" to "SAR", "ريال" to "SAR",
        "aed" to "AED", "درهم" to "AED",
        "dzd" to "DZD", "دينار" to "DZD",
        "egp" to "EGP", "جنيه" to "EGP",
        "mad" to "MAD",
        "qar" to "QAR",
        "kwd" to "KWD",
        "try" to "TRY"
    )

    private val lengthToMeters = mapOf(
        "km" to 1000.0, "كم" to 1000.0,
        "m" to 1.0, "م" to 1.0, "متر" to 1.0,
        "cm" to 0.01, "سم" to 0.01,
        "mm" to 0.001,
        "mi" to 1609.344, "ميل" to 1609.344,
        "ft" to 0.3048, "قدم" to 0.3048,
        "in" to 0.0254
    )

    private val weightToGrams = mapOf(
        "kg" to 1000.0, "كغ" to 1000.0, "كيلو" to 1000.0,
        "g" to 1.0, "غ" to 1.0, "جرام" to 1.0,
        "lb" to 453.59237,
        "oz" to 28.34952
    )

    private val dataToBytes = mapOf(
        "tb" to 1024.0 * 1024.0 * 1024.0 * 1024.0,
        "gb" to 1024.0 * 1024.0 * 1024.0,
        "mb" to 1024.0 * 1024.0,
        "kb" to 1024.0,
        "b" to 1.0
    )

    private val CONVERSION_REGEX = Regex(
        """^\s*(-?\d+(?:[.,]\d+)?)\s*([a-zA-Z\u0600-\u06FF]+)\s+(?:to|in|إلى|الى|ل)\s+([a-zA-Z\u0600-\u06FF]+)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun tryConvert(rawQuery: String): ConversionResult? {
        val m = CONVERSION_REGEX.matchEntire(rawQuery) ?: return null
        val num = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val from = m.groupValues[2].lowercase(Locale.US)
        val to = m.groupValues[3].lowercase(Locale.US)
        if (from == to) return null

        if ((from == "c" || from == "f" || from == "k") && (to == "c" || to == "f" || to == "k")) {
            val c = when (from) {
                "c" -> num
                "f" -> (num - 32.0) * 5.0 / 9.0
                else -> num - 273.15
            }
            val out = when (to) {
                "c" -> c
                "f" -> c * 9.0 / 5.0 + 32.0
                else -> c + 273.15
            }
            return ConversionResult(
                inputLabel = "${formatNum(num)} °${from.uppercase(Locale.US)}",
                outputValue = "${formatNum(out)} °${to.uppercase(Locale.US)}",
                categoryLabel = "تحويل حرارة"
            )
        }

        val lFrom = lengthToMeters[from]
        val lTo = lengthToMeters[to]
        if (lFrom != null && lTo != null) {
            val out = num * lFrom / lTo
            return ConversionResult(
                inputLabel = "${formatNum(num)} $from",
                outputValue = "${formatNum(out)} $to",
                categoryLabel = "تحويل طول"
            )
        }

        val wFrom = weightToGrams[from]
        val wTo = weightToGrams[to]
        if (wFrom != null && wTo != null) {
            val out = num * wFrom / wTo
            return ConversionResult(
                inputLabel = "${formatNum(num)} $from",
                outputValue = "${formatNum(out)} $to",
                categoryLabel = "تحويل وزن"
            )
        }

        val dFrom = dataToBytes[from]
        val dTo = dataToBytes[to]
        if (dFrom != null && dTo != null) {
            val out = num * dFrom / dTo
            return ConversionResult(
                inputLabel = "${formatNum(num)} ${from.uppercase(Locale.US)}",
                outputValue = "${formatNum(out)} ${to.uppercase(Locale.US)}",
                categoryLabel = "تحويل بيانات"
            )
        }

        val cFrom = currencyPerUsd[from]
        val cTo = currencyPerUsd[to]
        if (cFrom != null && cTo != null) {
            val usd = num / cFrom
            val out = usd * cTo
            val fromLabel = currencyDisplay[from] ?: from.uppercase(Locale.US)
            val toLabel = currencyDisplay[to] ?: to.uppercase(Locale.US)
            return ConversionResult(
                inputLabel = "${formatNum(num)} $fromLabel",
                outputValue = "${formatNum(out)} $toLabel",
                categoryLabel = "تحويل عملة (مرجعي محلي)",
                note = "أسعار صرف مرجعية تقديرية بدون اتصال بنكي مباشر"
            )
        }

        return null
    }

    private fun formatNum(v: Double): String {
        return when {
            abs(v) >= 1000 -> String.format(Locale.US, "%,.2f", v)
            abs(v - v.toLong()) < 1e-6 -> String.format(Locale.US, "%d", v.toLong())
            else -> String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
        }
    }
}
