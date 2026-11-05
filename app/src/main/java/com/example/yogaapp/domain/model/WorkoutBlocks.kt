package com.example.yogaapp.domain.model

import com.example.yogaapp.data.datastore.SettingsDataStore

/**
 * Отдельные блоки практики вне 30-дневного плана.
 * Открываются с главного экрана как обычные [YogaDay] (день → сессия).
 */
object WorkoutBlocks {

    const val WEIGHT_LOSS_ID = "block-weight-loss"
    const val STRENGTH_ID = "block-strength"

    /** Йога-последовательность с акцентом на жиросжигание / динамику. */
    private val weightLossPoseIds = listOf(
        "marjaryasana_bitilasana",
        "adho_mukha_svanasana",
        "utkatasana",
        "virabhadrasana_1",
        "virabhadrasana_2",
        "utthita_trikonasana",
        "anjaneyasana",
        "phalakasana",
        "chaturanga",
        "navasana",
        "vasisthasana",
        "setu_bandhasana",
        "ardha_matsyendrasana",
        "balasana",
        "savasana",
    )

    fun byId(
        id: String,
        weightLossCount: Int = SettingsDataStore.DEFAULT_WEIGHT_LOSS_POSES,
        strengthExercisesPerRound: Int = SettingsDataStore.DEFAULT_STRENGTH_POSES,
        strengthRounds: Int = SettingsDataStore.DEFAULT_STRENGTH_ROUNDS,
        strengthRoundRestSec: Int = SettingsDataStore.DEFAULT_STRENGTH_ROUND_REST_SEC,
    ): YogaDay? = when (id) {
        WEIGHT_LOSS_ID -> weightLossDay(weightLossCount)
        STRENGTH_ID -> strengthDay(
            exercisesPerRound = strengthExercisesPerRound,
            rounds = strengthRounds,
            roundRestSec = strengthRoundRestSec,
        )
        else -> null
    }

    fun weightLossDay(
        posesCount: Int = SettingsDataStore.DEFAULT_WEIGHT_LOSS_POSES,
    ): YogaDay {
        val base = weightLossPoseIds.mapNotNull { PoseLibrary.byId(it) }
        val allEntries = YogaRules.toDayEntries(base)
        val count = posesCount.coerceIn(YogaRules.MIN_POSES_PER_DAY, YogaRules.MAX_POSES_PER_DAY)
        val entries = sliceOrRepeatEntries(allEntries, count, keepLast = true)
        return YogaDay(
            id = WEIGHT_LOSS_ID,
            dayNumber = 0,
            title = "Похудение · йога",
            poses = entries,
            isCustom = true,
        )
    }

    /**
     * Силовой блок: [exercisesPerRound] упражнений × [rounds] круга.
     * Между кругами — слот [StrengthLibrary.ROUND_REST_ID] с длительностью [roundRestSec].
     */
    fun strengthDay(
        exercisesPerRound: Int = SettingsDataStore.DEFAULT_STRENGTH_POSES,
        rounds: Int = SettingsDataStore.DEFAULT_STRENGTH_ROUNDS,
        roundRestSec: Int = SettingsDataStore.DEFAULT_STRENGTH_ROUND_REST_SEC,
    ): YogaDay {
        val perRound = exercisesPerRound.coerceIn(
            SettingsDataStore.MIN_STRENGTH_PER_ROUND,
            StrengthLibrary.EXERCISES_PER_ROUND_MAX,
        )
        val roundCount = rounds.coerceIn(
            SettingsDataStore.MIN_STRENGTH_ROUNDS,
            SettingsDataStore.MAX_STRENGTH_ROUNDS,
        )
        val restSec = roundRestSec.coerceIn(
            SettingsDataStore.MIN_STRENGTH_ROUND_REST_SEC,
            SettingsDataStore.MAX_STRENGTH_ROUND_REST_SEC,
        )
        val roundTemplate = YogaRules.toDayEntries(
            StrengthLibrary.workoutExercises.take(perRound),
        )
        val built = buildList {
            repeat(roundCount) { roundIndex ->
                if (roundIndex > 0) {
                    add(
                        DayPoseEntry(
                            poseId = StrengthLibrary.ROUND_REST_ID,
                            orderIndex = 0,
                            durationOverrideSec = restSec,
                            side = PoseSide.None,
                        ),
                    )
                }
                addAll(roundTemplate)
            }
        }.mapIndexed { idx, e -> e.copy(orderIndex = idx) }
        return YogaDay(
            id = STRENGTH_ID,
            dayNumber = 0,
            title = "Силовой блок",
            poses = built,
            isCustom = true,
        )
    }

    private fun sliceOrRepeatEntries(
        source: List<DayPoseEntry>,
        targetCount: Int,
        keepLast: Boolean,
    ): List<DayPoseEntry> {
        if (source.isEmpty()) return emptyList()
        val picked = when {
            targetCount == source.size -> source
            targetCount < source.size -> {
                if (keepLast && targetCount >= 2) {
                    source.take(targetCount - 1) + source.last()
                } else {
                    source.take(targetCount)
                }
            }
            else -> {
                val pool = if (keepLast && source.size >= 2) source.dropLast(1) else source
                val bodyTarget = if (keepLast) targetCount - 1 else targetCount
                val list = ArrayList<DayPoseEntry>(targetCount)
                var i = 0
                while (list.size < bodyTarget) {
                    list.add(pool[i % pool.size])
                    i++
                }
                if (keepLast) list.add(source.last())
                list
            }
        }
        return picked.mapIndexed { idx, e -> e.copy(orderIndex = idx) }
    }

    fun allBlocks(): List<YogaDay> = listOf(weightLossDay(), strengthDay())
}
