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
        title = "1. جديد الإصدار 0.0.8 (الملفات وMCP)",
        items = listOf(
            "مدير ملفات متطور وآمن (/files) مع مساحة خاصة + SAF بدون أذونات واسعة",
            "ضغط وفك ضغط ZIP محمي من مسارات الخروج ومعاينة نصوص وJSON وصور",
            "عميل ربط MCP مشفّر عبر HTTPS فقط (/mcp) مع إدارة الجلسات والأدوات والموارد",
            "جسر مباشر: إرسال أي ملف نصي إلى MCP أو حفظ مخرجات الأدوات محلياً",
            "إخفاء تلقائي للتوكنات في السجل ورفض أي تخفيض من HTTPS إلى HTTP"
        )
    ),
    IdeaGroup(
        title = "2. مركز الإضافات (100 فكرة) والزجاج الناعم",
        items = listOf(
            "100 فكرة منظمة في 10 حزم قابلة للتفعيل والإيقاف الفوري (/hub)",
            "تأثير زجاجي داكن ناعم مع توهج حدود يتبع الثيم وملف الأداء",
            "ثيمات جديدة: ياقوتي ليلي (Sapphire) وعنبري دافئ (Amber) بإجمالي 5 ثيمات",
            "3 ملفات أداء ذكية: متوازن، توفير OLED، وتركيز عميق (/perf)",
            "أشكال أيقونات (دائري/Squircle/حلقة متوهجة) وتبديل 4 أو 5 أعمدة"
        )
    ),
    IdeaGroup(
        title = "3. العبادة والختمة والأمان",
        items = listOf(
            "متتبع ختمة القرآن (604 صفحة) مع خطة 15/30/60 يوم وعداد الختمات",
            "متتبع السنن الرواتب اليومية (7 سنن وأذكار) مع شريط تقدم",
            "قفل تلقائي لخزينة الخصوصية بعد مهلة خمول ومولّد كلمات مرور (/pass)",
            "سجل آخر 5 عمليات بحث وبوصلة قبلة حقيقية وعدّاد مناسبات هجرية",
            "تحديث وحدة Magisk التصديرية وسجل الروت إلى الإصدار 0.0.8"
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
                        text = "الجديد في NoorOS 0.0.8",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "مدير ملفات · MCP HTTPS · 100 فكرة قابلة للتفعيل",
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
