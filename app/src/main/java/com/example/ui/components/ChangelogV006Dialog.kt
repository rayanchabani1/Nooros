package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class IdeaGroup(
    val title: String,
    val items: List<String>
)

private val v006IdeaGroups = listOf(
    IdeaGroup(
        title = "1. جديد الإصدار 0.1.5 (إضافة RayanHub)",
        items = listOf(
            "إضافة بطاقة RayanHub داخل واجهة NoorOS ورابط RayanHub داخل شريط XMB في NoorHub Web للوصول المباشر إلى مشروع GitHub Pages",
            "تحديث رقم الإصدار في التطبيق وموقع الويب وملف النشر إلى 0.1.5 (versionCode = 15) مع الحفاظ الكامل على كافة الميزات والروابط السابقة"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.1.4 (20 شكلاً OLED + NoorHub Web)",
        items = listOf(
            "إضافة 15 مظهراً جديداً نقياً (الإجمالي 20 شكلاً ومظهراً مختلفاً) في شبكة بصرية داخل الإعدادات بتبديل فوري وبدون خلفيات ثقيلة",
            "بناء موقع NoorHub Web 0.1.4 المستقل بـ HTML/CSS/JS نقي بدون مكتبات خارجية أو طلبات CORS للنشر على GitHub Pages",
            "مولّد QR مزدوج وبصمة SHA-256 محلية 100% بدون إنترنت، وحاسبة جاهزية الاتصال (0–100)، ومصفوفة توافق صريحة حتى 14.00",
            "مولّد أوامر Linux وWindows PowerShell، وفاحص أمان ثلاثي يمنع PKG JSON على 9090/9020/9021"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.1.3 (NoorHub الموحّد • 6 قدرات ذكية جديدة)",
        items = listOf(
            "فصل محرك الفحص (NoorHubProbe) وإدارة الجلسة (NoorHubSessionManager) مع توحيد StateFlow بين /noorhub و/ps4",
            "تقييم صحة الاتصال الذكي ودرجة الجاهزية (0–100) مع Triple TCP Ping وحساب jitter",
            "زر QR مزدوج (متصفح PS4 / الشبكة + websrv :8080) محلياً عبر ZXing بدون إذن كاميرا",
            "مراقب حي لـ JSON على المنفذ 9095 مع تنبيه انقطاع تلقائي وشريط مساحة FTP (/data/pkg) وتنظيف كاش ذكي",
            "سجل جلسات مؤقتة داخل /data/noorhub/ مع استرجاع آخر إعدادات آمنة، وتصدير تقرير تشخيصي JSON/TXT جاهز لـ GitHub Issues",
            "وضع XMB مدمج مع تبديل للبطاقات التفصيلية، وتحديث مسار CI لمستودع ps4-payload-companion بكشف SDK وفحص readelf وSHA-256"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.1.1 (مصادر PKG والتسريع الذكي)",
        items = listOf(
            "تبويب سادس «مصادر PKG» داخل /ps4 مع مصدر PSPKG Arabic الافتراضي القابل للتعديل والحذف ومتصفح مدمج آمن يلتقط روابط .pkg",
            "دعم JSON قياسي، روابط JSON عبر HTTPS، إدخال يدوي، لصق روابط متعددة، وتصدير/استيراد SAF بدون أسرار",
            "فحص روابط تلقائي (HEAD + كشف الصفحات غير المباشرة/الميتة وتتبع سلسلة التحويلات) وتقرير تشخيصي LTR قابل للنسخ",
            "تسريع HTTP ثابت بـ 4 أجزاء للملفات أكبر من 8MB مع ملف استئناف .parts.json، ورفع FTP ببفر 128KB يتراجع تلقائياً إلى 64KB عند 426",
            "كاش محلي 6 ساعات مع مؤشر العمر وتحديث يدوي، سجل بحث، مفضلة، تنبيه بيانات الهاتف، و20 فكرة ذكية جديدة"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.1.0 (محرك النقل الذكي لـ PS4)",
        items = listOf(
            "اختيار ذكي للمسار بين RPI (12800) وFTP الهجين (2121) عند إغلاق 12800 مع بطاقة إرشاد واضحة",
            "رفع FTP هجين: بث مباشر Ghost Stream أو تنزيل Range مجزأ (4 مسارات) إلى مساحة مؤقتة تُحذف تلقائياً بعد النقل",
            "عزل صارم للمنفذ 9090 حصراً لملفات Payload (.bin/.elf) ومنع إرسال JSON الخاص بـ PKG إليه",
            "طابور نقل دائم محفوظ محلياً مع إيقاف مؤقت/استئناف/إعادة محاولة، ورسم بياني حي للسرعة (MB/s) وETA",
            "20 فكرة ذكية جديدة: WakeLock، محدد سرعة، SHA-256، إشعارات تقدم، استخراج روابط متعددة، تصدير بروفايلات بدون كلمات سر",
            "تحسين تباين نصوص OLED الثانوية وإجبار اتجاه LTR لمسارات الروابط والأكواد والسجلات، مع بقاء MCP مقيداً بـ HTTPS"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.0.9 (جسر PS4 / GoldHEN)",
        items = listOf(
            "عميل FTP كامل عبر Apache Commons Net (2121) مع تصفح ورفع وتنزيل وحذف وإعادة تسمية وتشخيص الأداء",
            "فحص TCP سريع (ONLINE + ms)، ماسح شبكة محلية تلقائي، بروفايلات متعددة، وسجل أوامر وتاريخ روابط"
        )
    ),
    IdeaGroup(
        title = "3. الإصدار 0.0.8 (مدير الملفات وMCP HTTPS)",
        items = listOf(
            "مدير ملفات متطور وآمن (/files) مع مساحة خاصة + SAF وتنظيف ملفات PS4 المؤقتة",
            "ضغط وفك ضغط ZIP محمي ومعاينة نصوص وJSON وصور",
            "عميل ربط MCP مشفّر عبر HTTPS فقط (/mcp) مع إدارة الجلسات والأدوات والموارد"
        )
    ),
    IdeaGroup(
        title = "4. مركز الإضافات (100 فكرة) والعبادة",
        items = listOf(
            "100 فكرة منظمة في 10 حزم قابلة للتفعيل الفوري (/hub) و3 ملفات أداء ذكية",
            "تأثير زجاجي ناعم مع 5 ثيمات OLED عالية التباين وأشكال أيقونات متقدمة",
            "متتبع ختمة القرآن (604 صفحة) والسنن اليومية وبوصلة القبلة الحقيقية",
            "تحديث وحدة Magisk التصديرية وسجل الروت إلى الإصدار 0.1.1"
        )
    )
)

@Composable
fun ChangelogV006Dialog(onDismiss: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("changelog_v006_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "الجديد في NoorOS 0.1.5",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "RayanHub • 20 شكل OLED • NoorHub Web • 14.00",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                v006IdeaGroups.forEach { group ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = primary,
                                fontWeight = FontWeight.Bold
                            )
                            group.items.forEach { item ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text("•", color = primary, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("changelog_close_button")
            ) {
                Text("ممتاز")
            }
        }
    )
}
