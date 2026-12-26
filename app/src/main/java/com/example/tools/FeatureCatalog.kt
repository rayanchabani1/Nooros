package com.example.tools

enum class FeaturePack(val id: String, val number: Int, val arabicTitle: String) {
    OLED_APPEARANCE("oled", 1, "المظهر والـ OLED الحية"),
    GESTURES_MOTION("gestures", 2, "الإيماءات والحركة الذكية"),
    HOME_CARDS("home_cards", 3, "الشاشة الرئيسية والبطاقات"),
    ICONS_FOLDERS("icons", 4, "الأيقونات والمجلدات المتقدمة"),
    IDLE_SERENITY("idle", 5, "وضع السكون وشاشة الهدوء"),
    SEARCH_TOOLS("search", 6, "البحث والأدوات الفورية"),
    PERF_BATTERY("perf", 7, "البطارية والأداء والمراقبة"),
    PRIVACY_ROOT("privacy_root", 8, "الخصوصية والروت البصري الآمن"),
    WORSHIP_KHATMAH("worship", 9, "العبادة وختمة القرآن والسنن"),
    FILES_MCP_PROD("files_mcp", 10, "مدير الملفات وMCP والإنتاجية")
}

data class FeatureItem(
    val id: String,
    val number: Int,
    val pack: FeaturePack,
    val title: String,
    val description: String,
    val defaultEnabled: Boolean = true,
    val isNewV008: Boolean = false
)

/**
 * Complete 100-idea modular Extensions & Features Registry for NoorOS v0.1.4.
 * Every item can be toggled on/off persistently inside ExtensionsHubScreen.
 * Additional NoorHub (70 ideas, XMB OLED, 7-port PS4 probing & /data/noorhub/ session mode)
 * lives in com.example.ps4.NoorHubCatalog.
 */
object FeatureCatalog {

    // Well-known live toggle IDs used across UI
    const val SOFT_GLASS_GLOW = "f01"
    const val DOCK_PHASE_GLOW = "f04"
    const val AMBIENT_HALO = "f05"
    const val REDUCED_NIGHT_GLOW = "f10"
    const val SWIPE_DOWN_SEARCH = "f11"
    const val DOUBLE_TAP_IDLE = "f12"
    const val SWIPE_UP_DRAWER = "f13"
    const val LONG_PRESS_CLOCK_HUB = "f14"
    const val HAPTIC_FEEDBACK = "f15"
    const val GREETING_HEADER = "f21"
    const val DAILY_WRAP_PILL = "f22"
    const val CONTEXTUAL_ROW = "f23"
    const val PERF_CHIP_HOME = "f24"
    const val KHATMAH_HOME_MINI = "f27"
    const val SHOW_BATTERY_HEADER = "f29"
    const val SHOW_APP_LABELS = "f33"
    const val USAGE_BADGE_MICRO = "f35"
    const val PIXEL_SHIFT_IDLE = "f41"
    const val SLASH_COMMANDS = "f51"
    const val PASSWORD_GEN = "f52"
    const val UNIT_CURRENCY_CONV = "f54"
    const val INSTANT_CALC = "f56"
    const val SEARCH_HISTORY = "f57"
    const val REFRESH_RATE_CHIP = "f64"
    const val THERMAL_ALERT_CHIP = "f65"
    const val VAULT_AUTO_LOCK = "f71"
    const val KHATMAH_TRACKER = "f81"
    const val SUNNAH_TRACKER = "f84"
    const val QIBLA_COMPASS = "f86"
    const val HIJRI_COUNTDOWN = "f87"
    const val EYE_REST_TIMER = "f89"
    const val FILE_MANAGER = "f91"
    const val MCP_HTTPS_CLIENT = "f94"
    const val MCP_FILE_BRIDGE = "f97"

    val allFeatures: List<FeatureItem> = listOf(
        // ── Pack 1: المظهر والـ OLED الحية (#01–#10) ──
        FeatureItem("f01", 1, FeaturePack.OLED_APPEARANCE, "الزجاج الناعم وتوهج الحدود", "إطارات زجاجية شبه شفافة بتوهج خفيف متناسق مع الثيم", true, true),
        FeatureItem("f02", 2, FeaturePack.OLED_APPEARANCE, "ثيم ياقوتي ليلي (Sapphire)", "خلفية سوداء نقية مع أزرق سماوي هادئ", true, true),
        FeatureItem("f03", 3, FeaturePack.OLED_APPEARANCE, "ثيم عنبري دافئ (Amber)", "ألوان كهرمانية مريحة للعين في المساء", true, true),
        FeatureItem("f04", 4, FeaturePack.OLED_APPEARANCE, "توهج الشريط السفلي المتكيّف", "يتغير لون توهج الدوك العائم حسب وقت الصلاة", true),
        FeatureItem("f05", 5, FeaturePack.OLED_APPEARANCE, "هالة وقت الصلاة العلوية", "تدرّج ضوئي هادئ يتنفس أعلى الشاشة الرئيسية", true),
        FeatureItem("f06", 6, FeaturePack.OLED_APPEARANCE, "ساعة رقمية بخط أحادي", "استقرار الأرقام بدون اهتزاز عند تغير الثواني", true),
        FeatureItem("f07", 7, FeaturePack.OLED_APPEARANCE, "تباين قراءة عالٍ", "تحسين وضوح النصوص فوق البطاقات الزجاجية", true),
        FeatureItem("f08", 8, FeaturePack.OLED_APPEARANCE, "شريط حالة OLED داكن", "دمج حواف الشاشة بسلاسة بدون فواصل حادة", true),
        FeatureItem("f09", 9, FeaturePack.OLED_APPEARANCE, "انحناءات بطاقات متناسقة", "زوايا ناعمة موحّدة عبر كافة الشاشات والنوافذ", true),
        FeatureItem("f10", 10, FeaturePack.OLED_APPEARANCE, "تخفيف التوهج ليلاً", "خفض سطوع الحدود المتوهجة تلقائياً بعد العشاء", false, true),

        // ── Pack 2: الإيماءات والحركة الذكية (#11–#20) ──
        FeatureItem("f11", 11, FeaturePack.GESTURES_MOTION, "سحب لأسفل للبحث الفوري", "يركز شريط البحث ويفتح لوحة المفاتيح مباشرة", true),
        FeatureItem("f12", 12, FeaturePack.GESTURES_MOTION, "نقرة مزدوجة لوضع السكون", "الدخول الهادئ لشاشة الأذكار من البطاقة العلوية", true),
        FeatureItem("f13", 13, FeaturePack.GESTURES_MOTION, "سحب لأعلى لدرج المجلدات", "فتح سريع للمجلدات وخزينة التطبيقات المخفية", true),
        FeatureItem("f14", 14, FeaturePack.GESTURES_MOTION, "نقرة مطوّلة على الساعة", "فتح مركز الإضافات الـ 100 مباشرة من الهيدر", true, true),
        FeatureItem("f15", 15, FeaturePack.GESTURES_MOTION, "اهتزاز تفاعلي هادئ", "استجابة لمسية خفيفة للأزرار والسبحة والقبلة", true),
        FeatureItem("f16", 16, FeaturePack.GESTURES_MOTION, "حركات نابضة للبطاقات", "انتقالات spring() لطيفة وسريعة عند التفاعل", true),
        FeatureItem("f17", 17, FeaturePack.GESTURES_MOTION, "تمرير أفقي انسيابي", "التبديل بين صفحات التطبيقات والعبادة والتحكم", true),
        FeatureItem("f18", 18, FeaturePack.GESTURES_MOTION, "تقليص الحركة للتوفير", "يتبع ملف توفير OLED لإيقاف النبضات المستمرة", true, true),
        FeatureItem("f19", 19, FeaturePack.GESTURES_MOTION, "إيماءة رجوع ذكية", "العودة التلقائية للصفحة الرئيسية قبل الخروج", true),
        FeatureItem("f20", 20, FeaturePack.GESTURES_MOTION, "شريط تبويب دوقي متحرك", "اتساع ناعم لمؤشر الصفحة النشطة أسفل الشاشة", true),

        // ── Pack 3: الشاشة الرئيسية والبطاقات (#21–#30) ──
        FeatureItem("f21", 21, FeaturePack.HOME_CARDS, "تحية زمنية ذكية", "رسالة هادئة تتغير بين الفجر والصباح والمساء والليل", true, true),
        FeatureItem("f22", 22, FeaturePack.HOME_CARDS, "شريط خلاصة يومك", "الصلوات المكتملة والتسبيح وزمن الشاشة في سطر واحد", true),
        FeatureItem("f23", 23, FeaturePack.HOME_CARDS, "صف المقترحة الآن", "أهم 4 تطبيقات بناءً على استخدامك الفعلي", true),
        FeatureItem("f24", 24, FeaturePack.HOME_CARDS, "شريط ملف الأداء السريع", "تبديل مباشر بين متوازن وتوفير OLED وتركيز", true, true),
        FeatureItem("f25", 25, FeaturePack.HOME_CARDS, "جدول المواقيت القابل للطي", "اضغط البطاقة العلوية لعرض جميع صلوات اليوم", true),
        FeatureItem("f26", 26, FeaturePack.HOME_CARDS, "مشغّل وسائط سياقي", "يظهر فقط عند تشغيل صوت أو إذاعة قرآن حقيقية", true),
        FeatureItem("f27", 27, FeaturePack.HOME_CARDS, "بطاقة الختمة المصغّرة", "عرض نسبة ختمة القرآن السريع في الشاشة الرئيسية", true, true),
        FeatureItem("f28", 28, FeaturePack.HOME_CARDS, "تصفية المشتتات أثناء التركيز", "إخفاء التطبيقات المشتتة بلمسة واحدة", true),
        FeatureItem("f29", 29, FeaturePack.HOME_CARDS, "مؤشر بطارية بالهيدر", "عرض نسبة البطارية السريع داخل شريط التحية", true, true),
        FeatureItem("f30", 30, FeaturePack.HOME_CARDS, "تبديل 4 أو 5 أعمدة", "التحكم في كثافة شبكة التطبيقات من الإعدادات", true, true),

        // ── Pack 4: الأيقونات والمجلدات المتقدمة (#31–#40) ──
        FeatureItem("f31", 31, FeaturePack.ICONS_FOLDERS, "أيقونات دائرية OLED", "إطار دائري أنيق حول أيقونات النظام الرسمية", true),
        FeatureItem("f32", 32, FeaturePack.ICONS_FOLDERS, "نمط مربّع ناعم (Squircle)", "شكل زجاجي عصري بحواف منحنية متوازنة", false, true),
        FeatureItem("f33", 33, FeaturePack.ICONS_FOLDERS, "عرض أسماء التطبيقات", "إظهار أو إخفاء التسميات لمظهر أكثر هدوءاً", true, true),
        FeatureItem("f34", 34, FeaturePack.ICONS_FOLDERS, "حلقات توهج للأيقونات", "توهج حدود خفيف حول الأيقونة بلون الثيم", false, true),
        FeatureItem("f35", 35, FeaturePack.ICONS_FOLDERS, "نقطة نشاط الاستخدام", "مؤشر صغير للتطبيقات الأكثر استخداماً اليوم", false, true),
        FeatureItem("f36", 36, FeaturePack.ICONS_FOLDERS, "معاينة 2×2 للمجلدات", "إظهار 4 أيقونات داخل كل بطاقة مجلد ذكي", true),
        FeatureItem("f37", 37, FeaturePack.ICONS_FOLDERS, "مجلدات مصنفة تلقائياً", "إنشاء وتعديل المجلدات حسب الفئة بسهولة", true),
        FeatureItem("f38", 38, FeaturePack.ICONS_FOLDERS, "أيقونات متجهة خفيفة", "وضع استهلاك منخفض جداً للذاكرة للأجهزة الضعيفة", true),
        FeatureItem("f39", 39, FeaturePack.ICONS_FOLDERS, "قائمة إجراءات مطوّلة", "اختصارات النظام والتثبيت في الدوك والإخفاء والقفل", true),
        FeatureItem("f40", 40, FeaturePack.ICONS_FOLDERS, "اختصار الخزينة بالدرج", "وصول سريع للتطبيقات المخفية من درج المجلدات", true),

        // ── Pack 5: وضع السكون وشاشة الهدوء (#41–#50) ──
        FeatureItem("f41", 41, FeaturePack.IDLE_SERENITY, "إزاحة بكسل لحماية OLED", "تحريك طفيف تلقائي لعناصر السكون لمنع الاحتراق", true, true),
        FeatureItem("f42", 42, FeaturePack.IDLE_SERENITY, "ساعة ليلية واسعة", "عرض وقت واضح وسهل القراءة من بعيد", true),
        FeatureItem("f43", 43, FeaturePack.IDLE_SERENITY, "العد التنازلي للصلاة بالسكون", "معرفة المتبقي للصلاة القادمة دون مغادرة الهدوء", true),
        FeatureItem("f44", 44, FeaturePack.IDLE_SERENITY, "تدوير الأذكار التلقائي", "عرض أذكار متجددة بفاصل زمني تختاره", true),
        FeatureItem("f45", 45, FeaturePack.IDLE_SERENITY, "تعتيم ليلي مرن", "ضبط شدة السواد والسطوع لشاشة السكون", true),
        FeatureItem("f46", 46, FeaturePack.IDLE_SERENITY, "تشغيل الإذاعة تلقائياً", "خيار بدء إذاعة القرآن عند الدخول لوضع السكون", true),
        FeatureItem("f47", 47, FeaturePack.IDLE_SERENITY, "سبحة سريعة داخل السكون", "تسبيح باللمس على كامل الشاشة بدون تشتيت", true),
        FeatureItem("f48", 48, FeaturePack.IDLE_SERENITY, "اختيار فئة الأذكار", "تخصيص صباح أو مساء أو استغفار أو الكل", true),
        FeatureItem("f49", 49, FeaturePack.IDLE_SERENITY, "مؤقت دخول تلقائي", "تفعيل السكون بعد خمول اختياري على الرئيسية", true),
        FeatureItem("f50", 50, FeaturePack.IDLE_SERENITY, "لمسة واحدة للعودة", "خروج سلس من وضع السكون نحو تطبيقاتك", true),

        // ── Pack 6: البحث والأدوات الفورية (#51–#60) ──
        FeatureItem("f51", 51, FeaturePack.SEARCH_TOOLS, "أوامر الاختصار (Slash)", "دعم /files و/mcp و/hub و/perf و/wifi و/root و/qibla", true, true),
        FeatureItem("f52", 52, FeaturePack.SEARCH_TOOLS, "مولّد كلمات مرور محلي (/pass)", "توليد كلمات مرور قوية عبر SecureRandom بدون إنترنت", true, true),
        FeatureItem("f53", 53, FeaturePack.SEARCH_TOOLS, "تحويل وحدات دقيق", "حرارة، طول، وزن، وحجم بيانات مباشرة في البحث", true),
        FeatureItem("f54", 54, FeaturePack.SEARCH_TOOLS, "تحويل عملات مرجعي محلي", "أسعار صرف تقديرية محلية مع توضيح صريح", true),
        FeatureItem("f55", 55, FeaturePack.SEARCH_TOOLS, "عدّاد كلمات وأحرف سريع", "حساب فوري عند كتابة /count مع أي نص", true, true),
        FeatureItem("f56", 56, FeaturePack.SEARCH_TOOLS, "آلة حاسبة آمنة فورية", "تقييم العمليات الحسابية مباشرة ونسخ الناتج", true),
        FeatureItem("f57", 57, FeaturePack.SEARCH_TOOLS, "سجل آخر 5 عمليات بحث", "اختصارات سريعة للعودة لآخر أوامر أو حسابات", true, true),
        FeatureItem("f58", 58, FeaturePack.SEARCH_TOOLS, "زر مسح ولصق سريع", "تنظيف البحث أو استخدامه فورياً بيد واحدة", true),
        FeatureItem("f59", 59, FeaturePack.SEARCH_TOOLS, "فرز متعدد للتطبيقات", "ذكي، الأكثر اليوم، أبجدياً، أو الأحدث تثبيتاً", true),
        FeatureItem("f60", 60, FeaturePack.SEARCH_TOOLS, "نسخ ومشاركة فورية", "نقل نتائج البحث والحسابات والتحويلات بلمسة", true),

        // ── Pack 7: البطارية والأداء والمراقبة (#61–#70) ──
        FeatureItem("f61", 61, FeaturePack.PERF_BATTERY, "ملف الأداء المتوازن", "توازن مثالي بين الجمال الزجاجي والسلاسة", true, true),
        FeatureItem("f62", 62, FeaturePack.PERF_BATTERY, "ملف توفير OLED", "إيقاف النبضات والثواني لتقليل استهلاك الشاشة", true, true),
        FeatureItem("f63", 63, FeaturePack.PERF_BATTERY, "ملف التركيز العميق", "صفاء بصري وإخفاء تلقائي للتطبيقات المشتتة", true, true),
        FeatureItem("f64", 64, FeaturePack.PERF_BATTERY, "مؤشر معدل التحديث (Hz)", "قراءة تردد الشاشة الحقيقي في شريط الحالة", true),
        FeatureItem("f65", 65, FeaturePack.PERF_BATTERY, "مؤشر حرارة البطارية", "عرض الحرارة الفعلية مع تنبيه بصري عند 40°C+", true),
        FeatureItem("f66", 66, FeaturePack.PERF_BATTERY, "مراقبة الذاكرة (RAM)", "إظهار المتاح من الذاكرة واستهلاك التطبيق", true),
        FeatureItem("f67", 67, FeaturePack.PERF_BATTERY, "قراءة التخزين الحر (StatFs)", "متابعة السعة المتبقية داخل الرئيسية ومدير الملفات", true),
        FeatureItem("f68", 68, FeaturePack.PERF_BATTERY, "تحديث ذكي عند العودة", "مزامنة البطارية والشبكة والاستخدام فور فتح اللانشر", true),
        FeatureItem("f69", 69, FeaturePack.PERF_BATTERY, "زمن الشاشة اليومي الحقيقي", "عرض الإحصاء الرسمي عند منح إذن UsageStats", true),
        FeatureItem("f70", 70, FeaturePack.PERF_BATTERY, "لوحة صحة النظام", "ملخص شامل للبطارية والشبكة والذاكرة في شاشة واحدة", true),

        // ── Pack 8: الخصوصية والروت البصري الآمن (#71–#80) ──
        FeatureItem("f71", 71, FeaturePack.PRIVACY_ROOT, "قفل تلقائي للخزينة", "طلب رمز PIN مجدداً بعد انتهاء مهلة الخمول", true, true),
        FeatureItem("f72", 72, FeaturePack.PRIVACY_ROOT, "تشفير PIN محلي مملّح", "حماية الخزينة والتطبيقات بـ Salted SHA-256", true),
        FeatureItem("f73", 73, FeaturePack.PRIVACY_ROOT, "دعم قفل الجهاز الرسمي", "التحقق بالبصمة أو رمز قفل أندرويد مباشرة", true),
        FeatureItem("f74", 74, FeaturePack.PRIVACY_ROOT, "نافذة تأكيد موحّدة", "معاينة الأمر الحقيقي ومستوى الخطر قبل التنفيذ", true),
        FeatureItem("f75", 75, FeaturePack.PRIVACY_ROOT, "فحص السلامة (Pre-Flight)", "التحقق من البطارية والنسخة الاحتياطية وuid=0", true),
        FeatureItem("f76", 76, FeaturePack.PRIVACY_ROOT, "سجل su حقيقي قابل للنسخ", "مخرجات exit code وstdout/stderr الفعلية بدون تمويه", true),
        FeatureItem("f77", 77, FeaturePack.PRIVACY_ROOT, "مؤقت أمان 15 ثانية", "تراجع تلقائي عند تعديل الكثافة أو حجم الخط", true),
        FeatureItem("f78", 78, FeaturePack.PRIVACY_ROOT, "زر التراجع الطارئ (Panic)", "استرجاع سريع لـ wm density reset والتراكبات", true),
        FeatureItem("f79", 79, FeaturePack.PRIVACY_ROOT, "مولّد وحدة Magisk 0.1.4", "تصدير ZIP آمن لثيم وإقلاع وصوت عبر SAF", true, true),
        FeatureItem("f80", 80, FeaturePack.PRIVACY_ROOT, "فاحص Overlays وSystemUI", "إدارة التراكبات المتوافقة وإعادة تشغيل آمن", true),

        // ── Pack 9: العبادة وختمة القرآن والسنن (#81–#90) ──
        FeatureItem("f81", 81, FeaturePack.WORSHIP_KHATMAH, "متتبع ختمة القرآن (604 ص)", "تتبع الأجزاء والصفحات مع أزرار زيادة سريعة", true, true),
        FeatureItem("f82", 82, FeaturePack.WORSHIP_KHATMAH, "حساب الوِرد اليومي التلقائي", "توزيع الصفحات المتبقية على هدف 15 أو 30 أو 60 يوماً", true, true),
        FeatureItem("f83", 83, FeaturePack.WORSHIP_KHATMAH, "عدّاد الختمات المكتملة", "تسجيل كل ختمة مكتملة وبدء دورة جديدة بسلاسة", true, true),
        FeatureItem("f84", 84, FeaturePack.WORSHIP_KHATMAH, "متتبع السنن الرواتب اليومية", "الفجر، الضحى، الظهر، المغرب، العشاء، الوتر والأذكار", true, true),
        FeatureItem("f85", 85, FeaturePack.WORSHIP_KHATMAH, "متتبع الصلوات الخمس والسلسلة", "مخطط أعمدة OLED لآخر 7 أيام مع سلسلة الإنجاز", true),
        FeatureItem("f86", 86, FeaturePack.WORSHIP_KHATMAH, "بوصلة القبلة الحقيقية", "قراءة مستشعرات الجهاز مع اهتزاز عند المحاذاة", true),
        FeatureItem("f87", 87, FeaturePack.WORSHIP_KHATMAH, "عدّاد رمضان والمناسبات الهجرية", "حساب فلكي للأعياد وعرفة وعاشوراء", true),
        FeatureItem("f88", 88, FeaturePack.WORSHIP_KHATMAH, "أذكار متكيّفة مع الوقت", "اقتراح تلقائي للصباح أو المساء أو النوم", true),
        FeatureItem("f89", 89, FeaturePack.WORSHIP_KHATMAH, "مؤقت راحة العين (20-20-20)", "تنبيه لطيف كل 20 دقيقة لراحة العين والذكر", true),
        FeatureItem("f90", 90, FeaturePack.WORSHIP_KHATMAH, "المسبحة الهزازة وتمرين التنفس", "حلقات تسبيح ملونة وتمرين 4-4-6 المهدّئ", true),

        // ── Pack 10: مدير الملفات وMCP والإنتاجية (#91–#100) ──
        FeatureItem("f91", 91, FeaturePack.FILES_MCP_PROD, "مدير الملفات المتطور (/files)", "مساحة خاصة آمنة + مجلدات الجهاز عبر SAF بدون أذونات واسعة", true, true),
        FeatureItem("f92", 92, FeaturePack.FILES_MCP_PROD, "ضغط وفك ضغط ZIP آمن", "أرشفة وفك ضغط محمي من مسارات الخروج والملفات الضخمة", true, true),
        FeatureItem("f93", 93, FeaturePack.FILES_MCP_PROD, "معاين النصوص والكود والصور", "فتح ملفات JSON وMD وTXT والصور داخل التطبيق", true, true),
        FeatureItem("f94", 94, FeaturePack.FILES_MCP_PROD, "عميل ربط MCP HTTPS (/mcp)", "اتصال JSON-RPC 2.0 مشفّر عبر HTTPS فقط مع إدارة الجلسة", true, true),
        FeatureItem("f95", 95, FeaturePack.FILES_MCP_PROD, "مستكشف أدوات MCP (Tools)", "استعراض وتشغيل الأدوات البعيدة مع تأكيد مسبق", true, true),
        FeatureItem("f96", 96, FeaturePack.FILES_MCP_PROD, "قارئ موارد MCP (Resources)", "قراءة الموارد البعيدة وعرضها بتنسيق مريح", true, true),
        FeatureItem("f97", 97, FeaturePack.FILES_MCP_PROD, "جسر الملفات ↔ MCP", "إرسال ملف نصي إلى MCP أو حفظ مخرجاته كملف محلي", true, true),
        FeatureItem("f98", 98, FeaturePack.FILES_MCP_PROD, "المذكرات السريعة المحلية", "حفظ وتعديل ومشاركة ملاحظاتك داخل Room", true),
        FeatureItem("f99", 99, FeaturePack.FILES_MCP_PROD, "مؤقت التركيز (Pomodoro)", "جلسات 15–60 دقيقة مرتبطة تلقائياً بوضع التركيز", true),
        FeatureItem("f100", 100, FeaturePack.FILES_MCP_PROD, "فهرس التحديثات 0.1.4", "عرض تفصيلي لكل المزايا الجديدة وحالتها", true, true)
    )

    val defaultEnabledIds: Set<String> = allFeatures.filter { it.defaultEnabled }.map { it.id }.toSet()
    val allIds: Set<String> = allFeatures.map { it.id }.toSet()
}
