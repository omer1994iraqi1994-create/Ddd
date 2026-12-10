package com.example.domain

enum class QuizDifficulty(val labelAr: String, val multiplier: Int) {
    EASY("سهل", 1),
    MEDIUM("متوسط", 2),
    HARD("صعب", 3)
}

data class QuizQuestion(
    val id: String,
    val difficulty: QuizDifficulty,
    val categoryAr: String,
    val questionAr: String,
    val options: List<String>,
    val correctIndex: Int
)

object GameContentBank {
    val quizQuestions: List<QuizQuestion> = listOf(
        // Easy
        QuizQuestion("q1", QuizDifficulty.EASY, "ثقافة عامة", "ما هي عاصمة المملكة العربية السعودية؟", listOf("جدة", "الرياض", "الدمام", "مكة المكرمة"), 1),
        QuizQuestion("q2", QuizDifficulty.EASY, "علوم", "كم عدد كواكب المجموعة الشمسية؟", listOf("7 كواكب", "8 كواكب", "9 كواكب", "10 كواكب"), 1),
        QuizQuestion("q3", QuizDifficulty.EASY, "لغة عربية", "ما جمع كلمة «دليل»؟", listOf("دلائل", "مدلولات", "أدلة", "كلاهما أدلة ودلائل"), 3),
        QuizQuestion("q4", QuizDifficulty.EASY, "جغرافيا", "أي محيط يُعد الأكبر مساحة في العالم؟", listOf("الأطلسي", "الهندي", "الهادئ", "المتجمد الشمالي"), 2),
        QuizQuestion("q5", QuizDifficulty.EASY, "تقنية", "ما الاختصار المستخدم للذكاء الاصطناعي باللغة الإنجليزية؟", listOf("AI", "UI", "OS", "DB"), 0),
        // Medium
        QuizQuestion("q6", QuizDifficulty.MEDIUM, "تاريخ", "من هو العالم المسلم مؤسس علم الجبر؟", listOf("ابن سينا", "الخوارزمي", "ابن الهيثم", "جابر بن حيان"), 1),
        QuizQuestion("q7", QuizDifficulty.MEDIUM, "علوم", "ما الغاز الأكثر وفرة في الغلاف الجوي للأرض؟", listOf("الأكسجين", "ثاني أكسيد الكربون", "النيتروجين", "الهيدروجين"), 2),
        QuizQuestion("q8", QuizDifficulty.MEDIUM, "جغرافيا", "ما أطول نهر في العالم؟", listOf("الأمازون", "النيل", "الفرات", "المسيسيبي"), 1),
        QuizQuestion("q9", QuizDifficulty.MEDIUM, "ثقافة عامة", "كم عدد ألوان قوس قزح؟", listOf("5 ألوان", "6 ألوان", "7 ألوان", "8 ألوان"), 2),
        QuizQuestion("q10", QuizDifficulty.MEDIUM, "رياضيات", "ما قيمة 15 × 12؟", listOf("160", "170", "180", "190"), 2),
        // Hard
        QuizQuestion("q11", QuizDifficulty.HARD, "علوم", "ما اسم العنصر الكيميائي الذي رمزه Au؟", listOf("الفضة", "الذهب", "الألمنيوم", "النحاس"), 1),
        QuizQuestion("q12", QuizDifficulty.HARD, "فلك", "كم تستغرق رحلة الضوء من الشمس إلى الأرض تقريباً؟", listOf("دقيقتين", "8 دقائق", "24 دقيقة", "ساعة واحدة"), 1),
        QuizQuestion("q13", QuizDifficulty.HARD, "تاريخ", "في أي مدينة بُنيت مكتبة بيت الحكمة الشهيرة؟", listOf("دمشق", "القاهرة", "بغداد", "قرطبة"), 2),
        QuizQuestion("q14", QuizDifficulty.HARD, "تقنية", "كم بت (Bit) في البايت الواحد (Byte)؟", listOf("4 بت", "8 بت", "16 بت", "32 بت"), 1),
        QuizQuestion("q15", QuizDifficulty.HARD, "ذكاء ومنطق", "إذا كان 3 عمال يبنون جداراً في 6 ساعات، فكم ساعة يحتاج 6 عمال؟", listOf("3 ساعات", "6 ساعات", "12 ساعة", "ساعتان"), 0)
    )

    val memorySymbols: List<String> = listOf(
        "💎", "🪙", "🏆", "🎯", "⚡", "🌙", "⭐", "🎲", "👑", "🎁"
    )

    data class SpeedColorPrompt(
        val wordAr: String,
        val inkColorName: String,
        val options: List<String>,
        val correctColorName: String
    )

    val speedColorNames = listOf("أخضر", "ذهبي", "أزرق", "أحمر")
}
