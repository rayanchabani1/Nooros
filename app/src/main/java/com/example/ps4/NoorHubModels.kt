package com.example.ps4

import java.util.UUID

enum class NoorHubStackMode(val id: String, val arabicLabel: String, val shortTag: String) {
    AUTO_HYBRID("auto_hybrid", "هجين تلقائي", "HYBRID"),
    OPEN_SOURCE_STACK("open_source", "ps4-payload-dev المفتوح", "OPEN STACK"),
    GOLDHEN("goldhen", "GoldHEN", "GOLDHEN");

    companion object {
        fun fromId(id: String?): NoorHubStackMode =
            entries.firstOrNull { it.id == id } ?: AUTO_HYBRID
    }
}

enum class NoorHubConsoleModel(val id: String, val arabicLabel: String, val codeLabel: String) {
    FAT("fat", "PS4 Fat", "CUH-10xx/12xx"),
    SLIM("slim", "PS4 Slim", "CUH-20xx/22xx"),
    PRO("pro", "PS4 Pro", "CUH-70xx/72xx"),
    CUSTOM("custom", "مخصّص", "CUSTOM");

    companion object {
        fun fromId(id: String?): NoorHubConsoleModel =
            entries.firstOrNull { it.id == id } ?: SLIM
    }
}

enum class NoorHubSessionDuration(val id: String, val arabicLabel: String, val durationMs: Long) {
    ONE_HOUR("1h", "ساعة واحدة", 60L * 60L * 1000L),
    THREE_HOURS("3h", "3 ساعات", 3L * 60L * 60L * 1000L),
    MANUAL("manual", "حتى التنظيف اليدوي", 0L);

    companion object {
        fun fromId(id: String?): NoorHubSessionDuration =
            entries.firstOrNull { it.id == id } ?: ONE_HOUR
    }
}

data class NoorHubDeviceMeta(
    val profileId: String,
    val model: NoorHubConsoleModel = NoorHubConsoleModel.SLIM,
    val firmwareNote: String = "",
    val accentHex: String = "60A5FA",
    val preferredStack: NoorHubStackMode = NoorHubStackMode.AUTO_HYBRID,
    val webUiPort: Int = 8080,
    val companionPort: Int = 9095,
    val elfldrPort: Int = 9021,
    val sessionCount: Int = 0,
    val uploadedCount: Int = 0
)

data class NoorHubWebBookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val description: String = "",
    val isLocalOnly: Boolean = true
)

data class NoorHubSavedPayload(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val localPath: String,
    val sizeBytes: Long = 0L,
    val sha256Short: String = "",
    val targetPort: Int = 9090,
    val pinned: Boolean = false,
    val addedAtMs: Long = System.currentTimeMillis()
)

data class NoorHubTempSession(
    val profileId: String = "",
    val active: Boolean = false,
    val hostIp: String = "",
    val duration: NoorHubSessionDuration = NoorHubSessionDuration.ONE_HOUR,
    val startedAtMs: Long = 0L,
    val remoteDir: String = SAFE_REMOTE_DIR,
    val entryUrl: String = ""
) {
    val expiresAtMs: Long
        get() = if (duration.durationMs > 0L && startedAtMs > 0L) startedAtMs + duration.durationMs else 0L

    val isExpired: Boolean
        get() = active && expiresAtMs > 0L && System.currentTimeMillis() > expiresAtMs

    companion object {
        const val SAFE_REMOTE_DIR = "/data/noorhub"
        const val ENTRY_FILE = "index.html"
        const val CONFIG_FILE = "config.json"
    }
}

data class NoorHubPortStatus(
    val port: Int,
    val label: String,
    val stackTag: String,
    val open: Boolean,
    val avgMs: Long,
    val jitterMs: Long,
    val hint: String
)

data class NoorHubCapabilityReport(
    val hostIp: String,
    val checkedAtMs: Long = System.currentTimeMillis(),
    val ports: List<NoorHubPortStatus> = emptyList(),
    val detectedStack: NoorHubStackMode = NoorHubStackMode.AUTO_HYBRID,
    val companionJson: String? = null,
    val remoteSessionInstalled: Boolean? = null,
    val phoneIp: String? = null,
    val subnetMatches: Boolean? = null,
    val averageMs: Long = 0L,
    val jitterMs: Long = 0L
) {
    val openCount: Int get() = ports.count { it.open }
    val ftpOpen: Boolean get() = ports.any { it.port == 2121 && it.open }
    val binLoaderOpen: Boolean get() = ports.any { it.port == 9090 && it.open }
    val elfldrOpen: Boolean get() = ports.any { (it.port == 9021 || it.port == 9020) && it.open }
    val rpiOpen: Boolean get() = ports.any { it.port == 12800 && it.open }
    val webSrvOpen: Boolean get() = ports.any { it.port == 8080 && it.open }
    val companionOpen: Boolean get() = ports.any { it.port == 9095 && it.open }
}

data class NoorHubReadinessScore(
    val score: Int = 0,
    val gradeLabel: String = "غير مفحوص",
    val tips: List<String> = emptyList(),
    val isReadyForTransfer: Boolean = false,
    val isReadyForPayload: Boolean = false
)

data class NoorHubFtpStorageSummary(
    val pkgDirExists: Boolean = false,
    val pkgFileCount: Int = 0,
    val pkgTotalBytes: Long = 0L,
    val sessionInstalled: Boolean = false,
    val localStagingBytes: Long = 0L,
    val checkedAtMs: Long = 0L,
    val error: String? = null
)

data class NoorHubCompanionMonitorState(
    val running: Boolean = false,
    val online: Boolean = false,
    val latestJson: String? = null,
    val lastOkMs: Long = 0L,
    val consecutiveFailures: Int = 0,
    val disconnectAlert: Boolean = false,
    val statusMessage: String = "متوقف"
)

data class NoorHubSessionHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String,
    val profileName: String,
    val hostIp: String,
    val model: NoorHubConsoleModel,
    val stack: NoorHubStackMode,
    val duration: NoorHubSessionDuration,
    val startedAtMs: Long,
    val entryUrl: String,
    val statusLabel: String = "نُشرت في /data/noorhub/"
)

data class NoorHubOpenComponent(
    val name: String,
    val repo: String,
    val defaultPort: String,
    val replacesRole: String,
    val summary: String
)

data class NoorHubFaqItem(
    val question: String,
    val answer: String
)

object NoorHubCatalog {
    val openSourceComponents: List<NoorHubOpenComponent> = listOf(
        NoorHubOpenComponent(
            name = "elfldr",
            repo = "ps4-payload-dev/elfldr",
            defaultPort = "TCP 9021 / 9020",
            replacesRole = "بديل BinLoader لعزل وتشغيل البايلود",
            summary = "محمّل ELF مفتوح المصدر يشغّل كل Payload في عملية مستقلة فلا يتوقف إذا انهار أحدها."
        ),
        NoorHubOpenComponent(
            name = "ftpsrv",
            repo = "ps4-payload-dev/ftpsrv",
            defaultPort = "TCP 2121",
            replacesRole = "بديل خادم FTP المدمج في GoldHEN",
            summary = "خادم FTP مفتوح المصدر يدعم تصفح ورفع الملفات إلى /data/pkg و/data/noorhub/."
        ),
        NoorHubOpenComponent(
            name = "websrv",
            repo = "ps4-payload-dev/websrv",
            defaultPort = "HTTP 8080",
            replacesRole = "واجهة ويب خفيفة للكونسول",
            summary = "خادم ويب مفتوح المصدر لتشغيل واجهات homebrew وصفحة جلسة NoorHub المؤقتة."
        ),
        NoorHubOpenComponent(
            name = "ps4-payload-sdk",
            repo = "ps4-payload-dev/sdk",
            defaultPort = "Build SDK",
            replacesRole = "عدة تطوير حزمة NoorOS Companion",
            summary = "SDK مفتوح المصدر (Clang/LLD) لبناء إضافات آمنة مثل فاحص الحالة على المنفذ 9095."
        )
    )

    val faqItems: List<NoorHubFaqItem> = listOf(
        NoorHubFaqItem(
            "لماذا لا يظهر NoorHub داخل قائمة Settings الأصلية في Sony؟",
            "حقن عنصر داخل إعدادات Sony الأصلية يتطلب ترقيع ذاكرة SceShellUI بـ offsets خاصة بكل إصدار نظام، وهو خطر وغير آمن من هاتف أندرويد. بدلاً من ذلك يرفع NoorHub قائمة كاملة بنمط إعدادات PS4 داخل /data/noorhub/ تُفتح مؤقتاً عبر متصفح PS4 أو websrv :8080 وتُحذف بلمسة واحدة."
        ),
        NoorHubFaqItem(
            "ما الفرق بين المنافذ 9090 و9021 و9020؟",
            "9090 هو GoldHEN BinLoader، بينما 9021 (وأحياناً 9020) هو elfldr المفتوح المصدر. جميعها مخصصة حصراً لملفات Payload الخام (.bin/.elf) ويمنع NoorHub إرسال PKG JSON إليها."
        ),
        NoorHubFaqItem(
            "متى أستخدم 12800 ومتى أستخدم FTP 2121؟",
            "إذا كان Remote PKG Installer (12800) مفتوحاً فهو الأسرع لأن PS4 يسحب الرابط بنفسه. عند إغلاقه يتحول NoorHub تلقائياً إلى FTP (2121) مع تنزيل مجزأ x4 وبفر متكيّف 128KB → 64KB."
        ),
        NoorHubFaqItem(
            "ما وظيفة المنفذ 8080 و9095؟",
            "8080 خاص بـ websrv لفتح واجهات الويب المحلية وصفحة NoorHub المؤقتة، أما 9095 فهو منفذ القراءة الآمن لحزمة NoorOS Companion لعرض حالة JSON الحية."
        ),
        NoorHubFaqItem(
            "هل NoorHub متوافق مع كل موديلات PS4 (Fat / Slim / Pro)؟",
            "نعم في طبقة التحكم والإدارة عبر الشبكة؛ لأنه يكشف قدرات المنافذ المتاحة فعلياً لكل جهاز دون أي افتراضات أو offsets خاصة بموديل معيّن."
        )
    )
}
