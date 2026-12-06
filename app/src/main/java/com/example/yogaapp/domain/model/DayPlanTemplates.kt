package com.example.yogaapp.domain.model

/**
 * 30-дневная программа для начинающего.
 *
 * 12 строк практики: разминка → стоячие → связка → планка → связка → лодка →
 * скрутка (в полный день) → связка → пол → шавасана.
 * Правая и левая стороны одной асаны — одна строка, в сессии два слота с одной дозировкой.
 * Полный день — пн, ср, пт, вс; облегчённый — вт, чт; восстановление — сб.
 * День 29 повторяет полный день 4-й недели, день 30 закрывает цикл восстановлением.
 * Планка и лодка есть в каждый день; их секунды растут по неделям не больше чем на 15%.
 */
object DayPlanTemplates {

    const val PLANK_ID = "phalakasana"
    const val BOAT_ID = "navasana"

    /** Длительности, которые нельзя сбрасывать вместе с общей настройкой блока. */
    val timedCoreIds = setOf(PLANK_ID, BOAT_ID)

    data class Step(val poseId: String, val keep: Int)

    data class Plan(
        val titleRu: String,
        val steps: List<Step>,
        val plankSec: Int,
        val boatSec: Int,
    )

    enum class Load { Full, Light, Recovery }

    @Suppress("UNUSED_PARAMETER")
    fun planForDay(level: YogaLevel, dayNum: Int): Plan {
        val safeDay = dayNum.coerceIn(1, YogaRules.PROGRAM_DAYS)
        val load = loadOf(safeDay)
        val week = weekIndex(safeDay)
        val title = when (safeDay) {
            29 -> "Полная практика"
            30 -> "Закрытие"
            else -> {
                val name = when (load) {
                    Load.Full -> "Полный день"
                    Load.Light -> "Облегчённый день"
                    Load.Recovery -> "Восстановление"
                }
                "$name · неделя ${week + 1}"
            }
        }
        return Plan(
            titleRu = title,
            steps = steps(safeDay, load),
            plankSec = seconds(PLANK_SECONDS, load, week),
            boatSec = seconds(BOAT_SECONDS, load, week),
        )
    }

    /**
     * Укладывает день в [slotLimit] слотов после раскрытия правой и левой сторон.
     * Сначала убираются необязательные позы с конца, затем связки.
     * Планка, лодка и шавасана остаются, пока хватает слотов.
     */
    fun fit(steps: List<Step>, slotLimit: Int, cost: (String) -> Int): List<String> {
        if (slotLimit <= 0 || steps.isEmpty()) return emptyList()
        val selected = steps.toMutableList()
        fun total() = selected.sumOf { cost(it.poseId) }
        while (total() > slotLimit) {
            if (removeLast(selected) { it.keep == 0 }) continue
            if (removeFirst(selected) { it.keep == 1 }) continue
            if (removeLast(selected) { it.poseId == "savasana" }) continue
            break
        }
        return selected.map { it.poseId }
    }

    fun loadOf(dayNum: Int): Load = when {
        dayNum == 30 -> Load.Recovery
        else -> when ((dayNum - 1) % 7) {
            1, 3 -> Load.Light
            5 -> Load.Recovery
            else -> Load.Full
        }
    }

    /** 0..3. Дни 29–30 остаются на дозе четвёртой недели. */
    fun weekIndex(dayNum: Int) = ((dayNum - 1) / 7).coerceIn(0, 3)

    private fun steps(dayNum: Int, load: Load): List<Step> = buildList {
        add(Step("marjaryasana_bitilasana", 0))
        if (load == Load.Recovery) {
            add(Step("balasana", 0))
        } else {
            add(Step("tadasana", 0))
            standing(dayNum, load).forEach { add(Step(it, 0)) }
        }
        add(Step("adho_mukha_svanasana", 1))
        add(Step(PLANK_ID, 2))
        add(Step("balasana", 1))
        add(Step(BOAT_ID, 2))
        if (load == Load.Full) add(Step("ardha_matsyendrasana", 0))
        add(Step("balasana", 1))
        add(Step("setu_bandhasana", 0))
        add(Step("savasana", 2))
    }

    private fun standing(dayNum: Int, load: Load): List<String> {
        val full = load == Load.Full
        return when ((dayNum - 1) % 7) {
            0 -> listOf("virabhadrasana_2") + if (full) listOf("utthita_trikonasana") else emptyList()
            1 -> listOf("anjaneyasana")
            2 -> listOf("virabhadrasana_1") + if (full) listOf("anjaneyasana") else emptyList()
            3 -> listOf("vrksasana")
            4 -> listOf("virabhadrasana_2") + if (full) listOf("vrksasana") else emptyList()
            6 -> listOf("virabhadrasana_1") + if (full) listOf("utthita_trikonasana") else emptyList()
            else -> emptyList()
        }
    }

    private fun seconds(table: Map<Load, IntArray>, load: Load, week: Int): Int =
        table.getValue(load)[week]

    private fun removeLast(steps: MutableList<Step>, predicate: (Step) -> Boolean): Boolean {
        val index = steps.indexOfLast(predicate)
        if (index < 0) return false
        steps.removeAt(index)
        return true
    }

    private fun removeFirst(steps: MutableList<Step>, predicate: (Step) -> Boolean): Boolean {
        val index = steps.indexOfFirst(predicate)
        if (index < 0) return false
        steps.removeAt(index)
        return true
    }

    private val PLANK_SECONDS = mapOf(
        Load.Full to intArrayOf(20, 23, 26, 29),
        Load.Light to intArrayOf(15, 17, 19, 21),
        Load.Recovery to intArrayOf(12, 13, 14, 16),
    )

    private val BOAT_SECONDS = mapOf(
        Load.Full to intArrayOf(15, 17, 19, 21),
        Load.Light to intArrayOf(12, 13, 14, 16),
        Load.Recovery to intArrayOf(10, 11, 12, 13),
    )
}
