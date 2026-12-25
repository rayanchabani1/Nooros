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
        title = "1. جديد الإصدار 0.0.9 (جسر PS4 / GoldHEN)",
        items = listOf(
            "عميل FTP كامل عبر Apache Commons Net (المنفذ 2121) مع تصفح ورفع وتنزيل وحذف وإعادة تسمية وتشخيص الأداء",
            "مثبّت Remote PKG متعدد المنافذ (12800 و9090 أو مخصص) لتحميل الرابط مباشرة على PS4 بدون استهلاك مساحة الهاتف",
            "فحص رابط PKG (HEAD) مع تنبيه فوري لعناوين localhost/127.0.0.1 غير القابلة للوصول من الشبكة",
            "إرسال Payload بصيغة .bin/.elf عبر BinLoader (TCP 9090) وربط مباشر من مدير الملفات",
            "فحص TCP سريع (ONLINE + ms)، ماسح شبكة محلية تلقائي، بروفايلات متعددة للأجهزة، وسجل أوامر وتاريخ روابط",
            "تبقى اتصالات MCP مقيدة بـ HTTPS فقط مع السماح بـ HTTP/FTP لـ GoldHEN وروابط PKG"
        )
    ),
    IdeaGroup(
        title = "2. الإصدار 0.0.8 (مدير الملفات وMCP HTTPS)",
        items = listOf(
            "مدير ملفات متطور وآمن (/files) مع مساحة خاصة + SAF بدون أذونات واسعة",
            "ضغط وفك ضغط ZIP محمي ومعاينة نصوص وJSON وصور",
            "عميل ربط MCP مشفّر عبر HTTPS فقط (/mcp) مع إدارة الجلسات والأدوات والموارد",
            "إخفاء تلقائي للتوكنات في السجل ورفض أي تخفيض من HTTPS إلى HTTP"
        )
    ),
    IdeaGroup(
        title = "3. مركز الإضافات (100 فكرة) والعبادة",
        items = listOf(
            "100 فكرة منظمة في 10 حزم قابلة للتفعيل الفوري (/hub) و3 ملفات أداء ذكية",
            "تأثير زجاجي ناعم مع 5 ثيمات OLED وأشكال أيقونات متقدمة",
            "متتبع ختمة القرآن (604 صفحة) والسنن اليومية وبوصلة القبلة الحقيقية",
            "تحديث وحدة Magisk التصديرية وسجل الروت إلى الإصدار 0.0.9"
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
                        text = "الجديد في NoorOS 0.0.9",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "جسر PS4 / GoldHEN · FTP · PKG مباشر · Payload",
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
