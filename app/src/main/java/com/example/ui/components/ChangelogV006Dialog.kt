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
        title = "1. المظهر والحركة (OLED حديثة)",
        items = listOf(
            "شريط عائم سفلي (Floating Glass Dock) بتوهج يتغير مع وقت الصلاة",
            "هالة ضوئية ديناميكية تتنفس حسب الفترة الزمنية في الهيدر",
            "إيماءة سحب لأسفل لتركيز البحث الفوري وفتح لوحة المفاتيح",
            "نقرة مزدوجة على البطاقة العلوية للدخول السريع لوضع السكون",
            "سحب لأعلى من الشريط السفلي لفتح درج المجلدات وخزينة الخصوصية"
        )
    ),
    IdeaGroup(
        title = "2. الإنتاجية والبحث الذكي",
        items = listOf(
            "محول وحدات دقيق ومحول عملات مرجعي محلي داخل شريط البحث",
            "اختصارات أوامر سريعة داخل البحث (/wifi /bt /dark /torch /root /qibla /lock)",
            "مشغل وسائط عائم ذكي يظهر فقط عند تشغيل صوت أو إذاعة حقيقية",
            "صف تطبيقات سياقي «مقترحة الآن» حسب الوقت والاستخدام الفعلي",
            "شريط «خلاصة يومك» المصغّر (الصلوات + التسبيح + زمن الشاشة الحقيقي)"
        )
    ),
    IdeaGroup(
        title = "3. العبادة والسكينة المتطورة",
        items = listOf(
            "بوصلة قبلة رقمية حقيقية عبر مستشعرات الجهاز مع اهتزاز عند المحاذاة",
            "بطاقة عد تنازلي لرمضان والأعياد والمناسبات الهجرية القادمة",
            "اقتراح أذكار تلقائي متكيّف مع الوقت (صباح / مساء / نوم)",
            "مخطط أعمدة OLED لآخر 7 أيام لمتابعة الالتزام بالصلوات",
            "مؤقت راحة العين والذكر السريع (20-20-20) مع تنبيه لطيف"
        )
    ),
    IdeaGroup(
        title = "4. الخصوصية والأداء والروت",
        items = listOf(
            "نافذة تأكيد أنيقة موحّدة قبل كل تعديل حساس للنظام أو الروت",
            "مؤشر معدل تحديث الشاشة الحقيقي (Hz) وحرارة البطارية في الشريط",
            "فحص سلامة مسبق (Pre-Flight): البطارية والنسخة الاحتياطية وuid=0",
            "إجراء «قفل الخصوصية السريع» للوصول الفوري للخزينة (/lock)",
            "تحديث الإصدار إلى 0.0.6 مع سجل التغييرات التفاعلي هذا"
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
                        text = "الجديد في NoorOS 0.0.6",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "20 فكرة ذكية وعصرية مدمجة بالكامل",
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
