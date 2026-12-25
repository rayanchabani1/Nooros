package com.example.tools

import java.util.Calendar

data class DailyWisdom(
    val text: String,
    val source: String,
    val actionTip: String
)

object DailyWisdomProvider {
    private val items = listOf(
        DailyWisdom(
            text = "إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى.",
            source = "حديث شريف",
            actionTip = "جدّد نيتك قبل بداية مهامك اليوم."
        ),
        DailyWisdom(
            text = "أحب الأعمال إلى الله أدومها وإن قل.",
            source = "حديث شريف",
            actionTip = "اختر عادة صغيرة والتزم بها اليوم."
        ),
        DailyWisdom(
            text = "من سلك طريقاً يلتمس فيه علماً سهّل الله له به طريقاً إلى الجنة.",
            source = "حديث شريف",
            actionTip = "خصّص 15 دقيقة لتعلم مهارة جديدة."
        ),
        DailyWisdom(
            text = "لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه.",
            source = "حديث شريف",
            actionTip = "ابعث رسالة طيبة لشخص عزيز عليك."
        ),
        DailyWisdom(
            text = "المؤمن القوي خير وأحب إلى الله من المؤمن الضعيف، وفي كلٍّ خير.",
            source = "حديث شريف",
            actionTip = "ابدأ يومك بنشاط وتركيز عالٍ."
        ),
        DailyWisdom(
            text = "إن مع العسر يسراً.",
            source = "سورة الشرح",
            actionTip = "خذ نفساً هادئاً وتذكّر أن الصعوبات مؤقتة."
        ),
        DailyWisdom(
            text = "ألا بذكر الله تطمئن القلوب.",
            source = "سورة الرعد",
            actionTip = "جرّب جلسة تنفس وسكينة لدقيقة واحدة."
        ),
        DailyWisdom(
            text = "الوقت أنفاس لا تعود؛ احرس دقائقك كما تحرس مالك.",
            source = "حكمة",
            actionTip = "فعّل مؤقت التركيز 25 دقيقة لإنجاز أهم مهمة."
        ),
        DailyWisdom(
            text = "تبسمك في وجه أخيك صدقة.",
            source = "حديث شريف",
            actionTip = "قابل من حولك بابتسامة ولطف اليوم."
        ),
        DailyWisdom(
            text = "من حُسن إسلام المرء تركه ما لا يعنيه.",
            source = "حديث شريف",
            actionTip = "أخفِ التطبيقات المشتتة أثناء وقت التركيز."
        ),
        DailyWisdom(
            text = "فإذا فرغت فانصب، وإلى ربك فارغب.",
            source = "سورة الشرح",
            actionTip = "انتقل بهدوء من العمل إلى الراحة والعبادة."
        ),
        DailyWisdom(
            text = "قلِّل ما يشتت انتباهك، يكبُر ما تنجزه في يومك.",
            source = "تأمل يومي",
            actionTip = "نظّم تطبيقاتك الأساسية داخل مجلد ذكي."
        )
    )

    fun wisdomForToday(offset: Int = 0): DailyWisdom {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val index = Math.floorMod(day + offset, items.size)
        return items[index]
    }
}
