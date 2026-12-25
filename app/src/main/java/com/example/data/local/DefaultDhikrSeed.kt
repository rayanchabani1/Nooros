package com.example.data.local

enum class DhikrCategory(val id: String, val arabicLabel: String) {
    ALL("all", "الكل"),
    MORNING("morning", "أذكار الصباح"),
    EVENING("evening", "أذكار المساء"),
    TASBIH("tasbih", "تسبيح واستغفار"),
    QURANIC("quranic", "أدعية قرآنية"),
    SLEEP("sleep", "أذكار النوم");

    companion object {
        fun fromId(id: String?): DhikrCategory =
            entries.firstOrNull { it.id == id } ?: ALL
    }
}

object DefaultDhikrSeed {
    fun items(): List<DhikrEntity> = listOf(
        DhikrEntity(
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            category = DhikrCategory.TASBIH.id,
            targetCount = 33,
            reference = "متفق عليه"
        ),
        DhikrEntity(
            text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            category = DhikrCategory.MORNING.id,
            targetCount = 10,
            reference = "أذكار الصباح"
        ),
        DhikrEntity(
            text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
            category = DhikrCategory.TASBIH.id,
            targetCount = 100,
            reference = "استغفار"
        ),
        DhikrEntity(
            text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ",
            category = DhikrCategory.MORNING.id,
            targetCount = 1,
            reference = "سيد الاستغفار"
        ),
        DhikrEntity(
            text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            category = DhikrCategory.EVENING.id,
            targetCount = 3,
            reference = "أذكار الصباح والمساء"
        ),
        DhikrEntity(
            text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
            category = DhikrCategory.EVENING.id,
            targetCount = 1,
            reference = "أذكار المساء"
        ),
        DhikrEntity(
            text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            category = DhikrCategory.QURANIC.id,
            targetCount = 3,
            reference = "سورة البقرة · ٢٠١"
        ),
        DhikrEntity(
            text = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ",
            category = DhikrCategory.QURANIC.id,
            targetCount = 1,
            reference = "سورة آل عمران · ٨"
        ),
        DhikrEntity(
            text = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            category = DhikrCategory.TASBIH.id,
            targetCount = 10,
            reference = "الصلاة على النبي ﷺ"
        ),
        DhikrEntity(
            text = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
            category = DhikrCategory.TASBIH.id,
            targetCount = 33,
            reference = "كنز من كنوز الجنة"
        ),
        DhikrEntity(
            text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
            category = DhikrCategory.MORNING.id,
            targetCount = 1,
            reference = "أذكار الصباح والمساء"
        ),
        DhikrEntity(
            text = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            category = DhikrCategory.SLEEP.id,
            targetCount = 1,
            reference = "أذكار النوم"
        ),
        DhikrEntity(
            text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
            category = DhikrCategory.SLEEP.id,
            targetCount = 3,
            reference = "أذكار النوم"
        ),
        DhikrEntity(
            text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            category = DhikrCategory.EVENING.id,
            targetCount = 7,
            reference = "أذكار المساء"
        )
    )
}
