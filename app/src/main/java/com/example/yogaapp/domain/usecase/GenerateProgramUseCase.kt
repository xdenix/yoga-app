package com.example.yogaapp.domain.usecase

import com.example.yogaapp.domain.model.DayPlanTemplates
import com.example.yogaapp.domain.model.PoseLibrary
import com.example.yogaapp.domain.model.YogaDay
import com.example.yogaapp.domain.model.YogaLevel
import com.example.yogaapp.domain.model.YogaPose
import com.example.yogaapp.domain.model.YogaProgram
import com.example.yogaapp.domain.model.YogaRules
import javax.inject.Inject

/**
 * Generates a 30-day yoga program for the chosen level.
 *
 * Each day is a fixed complex from [DayPlanTemplates]: the same level and the same
 * pose count always produce the same order. A smaller count is a prefix of the longer
 * day (plus savasana). Nothing is shuffled when settings change.
 * Bilateral asanas expand to right then left.
 */
class GenerateProgramUseCase @Inject constructor() {

    operator fun invoke(
        level: YogaLevel,
        posesPerDay: Int = YogaRules.DEFAULT_POSES_PER_DAY,
    ): YogaProgram {
        val eligible = PoseLibrary.forLevel(level)
        require(eligible.isNotEmpty()) {
            "Pose library must contain poses for level $level"
        }
        val count = posesPerDay.coerceIn(YogaRules.MIN_POSES_PER_DAY, YogaRules.MAX_POSES_PER_DAY)
        val byId = eligible.associateBy { it.id }
        val rest = byId["savasana"]

        val days = (1..YogaRules.PROGRAM_DAYS).map { dayNum ->
            val plan = DayPlanTemplates.planForDay(level, dayNum)
            val dailyPoses = buildDayFromPlan(plan, byId, rest, count, dayNum, level)
            YogaDay(
                id = "program-$dayNum",
                dayNumber = dayNum,
                title = "День $dayNum: ${plan.titleRu}",
                poses = YogaRules.toDayEntries(dailyPoses),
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

    /**
     * Walks the complex from the start and stops when the next pose would not fit.
     * Does not pull an unrelated pose from the library to fill the gap.
     */
    private fun buildDayFromPlan(
        plan: DayPlanTemplates.Plan,
        byId: Map<String, YogaPose>,
        rest: YogaPose?,
        slotLimit: Int,
        dayNum: Int,
        level: YogaLevel,
    ): List<YogaPose> {
        val phaseOk: (YogaPose) -> Boolean = when {
            dayNum <= 7 -> { p -> p.level == YogaLevel.Beginner }
            dayNum <= 15 && level != YogaLevel.Beginner -> { p -> p.level != YogaLevel.Advanced }
            level == YogaLevel.Advanced -> { _ -> true }
            else -> { p -> p.level != YogaLevel.Advanced }
        }
        val ordered = buildList {
            for (id in plan.poseIds) {
                if (id == rest?.id) continue
                val pose = byId[id] ?: continue
                if (!phaseOk(pose)) continue
                add(pose)
            }
        }
        val withRest = if (rest != null) ordered + rest else ordered
        return YogaRules.selectComplex(withRest, slotLimit)
    }
}
