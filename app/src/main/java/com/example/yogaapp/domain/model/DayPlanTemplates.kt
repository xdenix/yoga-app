package com.example.yogaapp.domain.model

/**
 * 30-дневные комплексы в педагогическом порядке.
 *
 * Опора — схема «30 Days of Yoga» (Darebee) и обычный порядок хатха-класса:
 * разминка → пик (стоя / солнце / пол / кор) → шавасана.
 * Неделя 1 — только базовые асаны. Со 2-й недели средний и продвинутый уровни
 * добавляют позы в тот же порядок, а не в случайный набор.
 * Короткий день — всегда начало того же комплекса, что и длинный.
 */
object DayPlanTemplates {

    data class Plan(
        val titleRu: String,
        val poseIds: List<String>,
    )

    private enum class Kind(val titleRu: String) {
        Standing("Утренние основы"),
        Floor("Пол и позвоночник"),
        Sun("Приветствие солнцу"),
        Restore("Восстановление"),
        Core("Корпус и устойчивость"),
        Warriors("Воины и баланс"),
        Soft("Мягкое восстановление"),
    }

    /** Фиксированный порядок базовых асан: разминка, стоячие, пол, расслабление. */
    private val beginnerSyllabus = listOf(
        "tadasana",
        "marjaryasana_bitilasana",
        "balasana",
        "adho_mukha_svanasana",
        "bhujangasana",
        "urdhva_mukha_svanasana",
        "sphinx",
        "setu_bandhasana",
        "vajrasana",
        "sukhasana",
        "virabhadrasana_1",
        "virabhadrasana_2",
        "utthita_trikonasana",
        "anjaneyasana",
        "vrksasana",
    )

    private val intermediateSyllabus = listOf(
        "utkatasana",
        "phalakasana",
        "navasana",
        "paschimottanasana",
        "ardha_matsyendrasana",
        "janu_sirsasana",
        "baddha_konasana",
        "viparita_karani",
        "ustrasana",
        "salabhasana",
        "dhanurasana",
        "virabhadrasana_3",
        "ardha_chandrasana",
        "vasisthasana",
        "prasarita_padottanasana",
        "marichyasana",
    )

    private val advancedSyllabus = listOf(
        "chaturanga",
        "bakasana",
        "urdhva_dhanurasana",
        "halasana",
        "sarvangasana",
        "sirsasana",
        "pincha_mayurasana",
        "kapotasana",
        "eka_pada_rajakapotasana",
        "mayurasana",
    )

    /** Первые 4 позы каждого комплекса — симметричная разминка (по 1 слоту). */
    private val themes: Map<Kind, List<String>> = mapOf(
        Kind.Standing to listOf(
            "tadasana",
            "marjaryasana_bitilasana",
            "adho_mukha_svanasana",
            "bhujangasana",
            "virabhadrasana_2",
            "utthita_trikonasana",
            "balasana",
            "vrksasana",
            "anjaneyasana",
            "setu_bandhasana",
            "sukhasana",
        ),
        Kind.Floor to listOf(
            "vajrasana",
            "marjaryasana_bitilasana",
            "balasana",
            "sphinx",
            "bhujangasana",
            "setu_bandhasana",
            "sukhasana",
            "urdhva_mukha_svanasana",
            "tadasana",
            "adho_mukha_svanasana",
        ),
        Kind.Sun to listOf(
            "tadasana",
            "adho_mukha_svanasana",
            "bhujangasana",
            "urdhva_mukha_svanasana",
            "balasana",
            "anjaneyasana",
            "virabhadrasana_1",
            "virabhadrasana_2",
            "setu_bandhasana",
            "marjaryasana_bitilasana",
        ),
        Kind.Restore to listOf(
            "sukhasana",
            "balasana",
            "marjaryasana_bitilasana",
            "sphinx",
            "setu_bandhasana",
            "vajrasana",
            "bhujangasana",
            "tadasana",
            "urdhva_mukha_svanasana",
            "adho_mukha_svanasana",
        ),
        Kind.Core to listOf(
            "tadasana",
            "setu_bandhasana",
            "bhujangasana",
            "balasana",
            "marjaryasana_bitilasana",
            "adho_mukha_svanasana",
            "sphinx",
            "vajrasana",
            "sukhasana",
            "urdhva_mukha_svanasana",
        ),
        Kind.Warriors to listOf(
            "tadasana",
            "balasana",
            "setu_bandhasana",
            "bhujangasana",
            "virabhadrasana_1",
            "virabhadrasana_2",
            "utthita_trikonasana",
            "vrksasana",
            "anjaneyasana",
            "sukhasana",
        ),
        Kind.Soft to listOf(
            "balasana",
            "sukhasana",
            "sphinx",
            "setu_bandhasana",
            "vajrasana",
            "marjaryasana_bitilasana",
            "bhujangasana",
            "tadasana",
            "adho_mukha_svanasana",
            "urdhva_mukha_svanasana",
        ),
    )

    private val weekRhythm = listOf(
        Kind.Standing,
        Kind.Floor,
        Kind.Sun,
        Kind.Restore,
        Kind.Core,
        Kind.Warriors,
        Kind.Soft,
    )

    fun planForDay(level: YogaLevel, dayNum: Int): Plan {
        val safeDay = dayNum.coerceIn(1, YogaRules.PROGRAM_DAYS)
        val kind = when (safeDay) {
            29 -> Kind.Standing
            30 -> Kind.Soft
            else -> weekRhythm[(safeDay - 1) % weekRhythm.size]
        }
        val week = (safeDay - 1) / weekRhythm.size
        val title = when (safeDay) {
            1 -> "Утренние основы"
            29 -> "Полная практика"
            30 -> "Закрытие"
            else -> if (week == 0) kind.titleRu else "${kind.titleRu} · неделя ${week + 1}"
        }
        return Plan(titleRu = title, poseIds = poseIds(kind, week, level, safeDay))
    }

    private fun poseIds(kind: Kind, week: Int, level: YogaLevel, dayNum: Int): List<String> {
        val theme = themes.getValue(kind)
        val head = theme.take(WARMUP_POSES)
        val tail = rotate(theme.drop(WARMUP_POSES), week)
        val peak = buildList {
            if (dayNum > 7 && level != YogaLevel.Beginner) add(intermediatePeak(kind))
            if (dayNum > 15 && level == YogaLevel.Advanced) add(advancedPeak(kind))
        }
        val ordered = LinkedHashSet<String>()
        ordered += head
        ordered += peak
        ordered += tail
        ordered += beginnerSyllabus
        if (dayNum > 7 && level != YogaLevel.Beginner) ordered += intermediateSyllabus
        if (dayNum > 15 && level == YogaLevel.Advanced) ordered += advancedSyllabus
        ordered -= "savasana"
        return ordered.toList()
    }

    /** Одна новая поза недели — в середину класса, после разминки. */
    private fun intermediatePeak(kind: Kind): String = when (kind) {
        Kind.Standing, Kind.Warriors, Kind.Sun -> "utkatasana"
        Kind.Floor, Kind.Soft -> "paschimottanasana"
        Kind.Core -> "navasana"
        Kind.Restore -> "viparita_karani"
    }

    private fun advancedPeak(kind: Kind): String = when (kind) {
        Kind.Standing, Kind.Warriors, Kind.Sun -> "chaturanga"
        Kind.Floor -> "urdhva_dhanurasana"
        Kind.Core -> "bakasana"
        Kind.Restore, Kind.Soft -> "halasana"
    }

    private fun rotate(ids: List<String>, week: Int): List<String> {
        if (ids.isEmpty()) return ids
        val shift = week.mod(ids.size)
        if (shift == 0) return ids
        return ids.drop(shift) + ids.take(shift)
    }

    private const val WARMUP_POSES = 4
}
