package com.example.yogaapp.domain.usecase

import com.example.yogaapp.domain.model.DayPlanTemplates
import com.example.yogaapp.domain.model.PoseLibrary
import com.example.yogaapp.domain.model.YogaDay
import com.example.yogaapp.domain.model.YogaLevel
import com.example.yogaapp.domain.model.YogaProgram
import com.example.yogaapp.domain.model.YogaRules
import javax.inject.Inject

/**
 * Generates a 30-day yoga program for the chosen level.
 *
 * Each day is a fixed complex from [DayPlanTemplates]. The same level and the same
 * pose count always produce the same order. A shorter day keeps that order and still
 * includes plank, boat and savasana. Bilateral asanas expand to right then left
 * with the same duration.
 */
class GenerateProgramUseCase @Inject constructor() {

    operator fun invoke(
        level: YogaLevel,
        posesPerDay: Int = YogaRules.DEFAULT_POSES_PER_DAY,
    ): YogaProgram {
        require(PoseLibrary.forLevel(level).isNotEmpty()) {
            "Pose library must contain poses for level $level"
        }
        val count = posesPerDay.coerceIn(YogaRules.MIN_POSES_PER_DAY, YogaRules.MAX_POSES_PER_DAY)
        val cost: (String) -> Int = { id ->
            if (PoseLibrary.byId(id)?.bilateral == true) 2 else 1
        }

        val days = (1..YogaRules.PROGRAM_DAYS).map { dayNum ->
            val plan = DayPlanTemplates.planForDay(level, dayNum)
            val ids = DayPlanTemplates.fit(plan.steps, count, cost)
            val dailyPoses = ids.mapNotNull { PoseLibrary.byId(it) }
            val entries = YogaRules.toDayEntries(dailyPoses).map { entry ->
                when (entry.poseId) {
                    DayPlanTemplates.PLANK_ID -> entry.copy(durationOverrideSec = plan.plankSec)
                    DayPlanTemplates.BOAT_ID -> entry.copy(durationOverrideSec = plan.boatSec)
                    else -> entry
                }
            }
            YogaDay(
                id = "program-$dayNum",
                dayNumber = dayNum,
                title = "День $dayNum: ${plan.titleRu}",
                poses = entries,
                isCustom = false,
            )
        }
        return YogaProgram(
            id = "default-program-${level.name.lowercase()}",
            level = level,
            days = days,
            currentDay = 1,
        )
    }

}
