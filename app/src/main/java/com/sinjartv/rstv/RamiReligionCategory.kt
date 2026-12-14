package com.sinjartv.rstv

/**
 * Splits religious channels into their own categories (Islamic, Christian, Jewish).
 * Classification uses the channel name and group title only. It is a keyword heuristic,
 * so an unusual channel name can be missed; such channels remain in their normal group.
 */
internal object RamiReligionCategory {
    const val ISLAMIC = "القنوات الإسلامية"
    const val CHRISTIAN = "القنوات المسيحية"
    const val JEWISH = "القنوات اليهودية"

    val ALL = listOf(ISLAMIC, CHRISTIAN, JEWISH)

    private val islamicKeywords = listOf(
        "quran", "qur'an", "koran", "islam", "iqraa", "iqra", "sunna", "makkah", "mecca", "madinah", "medina", "al-aqsa", "aqsa",
        "قرآن", "قران", "إسلام", "اسلام", "إقرأ", "اقرأ", "السنة", "مكة", "المدينة المنورة", "الأقصى", "الاقصى", "المسجد"
    )
    private val christianKeywords = listOf(
        "church", "christian", "christ", "bible", "gospel", "catholic", "orthodox",
        "مسيح", "مسيحي", "كنيسة", "كنائس", "انجيل", "إنجيل", "الكتاب المقدس", "الكاثوليك", "الأرثوذكس"
    )
    private val jewishKeywords = listOf(
        "jewish", "judaism", "torah", "synagogue",
        "يهود", "يهودي", "التوراة", "كنيس"
    )

    /** Returns the religion category for a channel, or null when it is not religious. */
    fun of(name: String?, group: String?): String? {
        val text = "${name.orEmpty()} ${group.orEmpty()}".lowercase()
        return when {
            islamicKeywords.any { text.contains(it.lowercase()) } -> ISLAMIC
            christianKeywords.any { text.contains(it.lowercase()) } -> CHRISTIAN
            jewishKeywords.any { text.contains(it.lowercase()) } -> JEWISH
            else -> null
        }
    }
}
