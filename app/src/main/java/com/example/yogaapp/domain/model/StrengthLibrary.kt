package com.example.yogaapp.domain.model

/**
 * Силовой блок — 6 базовых упражнений + служебная пауза между кругами.
 * Фото: `assets/poses/{id}.jpg`.
 */
object StrengthLibrary {

    const val EXERCISES_PER_ROUND_MAX = 6
    const val ROUND_REST_ID = "str_round_rest"

    /** Упражнения одного круга (фиксированный порядок). */
    val workoutExercises: List<YogaPose> = listOf(
        strength(
            id = "str_squat",
            ru = "Приседания",
            en = "Bodyweight Squat",
            ruDesc = "Мышцы: ягодицы, квадрицепсы, задняя поверхность бедра, кор. " +
                "Стопы на ширине плеч, носки слегка наружу. Отводите таз назад, как на стул, " +
                "спина прямая. Колени по линии носков, пятки на полу.",
            enDesc = "Glutes, quads, hamstrings, core. Feet shoulder-width, toes slightly out. " +
                "Sit hips back, chest up, knees track toes, heels down.",
            duration = 40,
            spec = PoseSpec(0f, 0f, 20f, 70f, 0f, 0f),
        ),
        strength(
            id = "str_pushup",
            ru = "Отжимания",
            en = "Push-Up",
            ruDesc = "Мышцы: грудь, плечи, трицепсы. Упор лёжа, тело — прямая линия. " +
                "Локти сгибайте контролируемо, поясницу не прогибайте. " +
                "Если сложно — опора на стол или стену.",
            enDesc = "Chest, shoulders, triceps. Straight line from head to heels. " +
                "Control the elbows; incline on a table or wall if needed.",
            duration = 40,
            spec = PoseSpec(90f, 0f, 0f, 0f, 0f, 90f),
        ),
        strength(
            id = "str_glute_bridge",
            ru = "Ягодичный мостик",
            en = "Glute Bridge",
            ruDesc = "Мышцы: ягодицы, бицепс бедра. Лёжа на спине, ноги согнуты, стопы на полу. " +
                "Поднимайте таз усилием ягодиц — линия от плеч до колен. " +
                "Вверху не прогибайте поясницу, дышите ровно.",
            enDesc = "Glutes and hamstrings. Lift hips by squeezing glutes; " +
                "shoulders to knees in one line. Avoid arching the low back.",
            duration = 40,
            spec = PoseSpec(200f, 0f, 0f, 90f, 0f, 0f),
        ),
        strength(
            id = "str_lunge",
            ru = "Выпады назад",
            en = "Reverse Lunge",
            ruDesc = "Мышцы: ноги, ягодицы, стабилизаторы. Шаг назад, плавно опуститесь, " +
                "корпус прямой. Передняя стопа на полу, колено вдоль носка. Смените ногу.",
            enDesc = "Legs, glutes, stabilizers. Step back, lower with a tall torso; " +
                "front foot flat, knee over toes. Switch legs.",
            duration = 40,
            bilateral = true,
            spec = PoseSpec(0f, 15f, 10f, 80f, 0f, 0f),
        ),
        strength(
            id = "str_plank",
            ru = "Планка",
            en = "Plank Hold",
            ruDesc = "Мышцы: пресс, кор, спина. Упор лёжа, тело — прямая линия. " +
                "Не проваливайте поясницу, живот слегка подтяните. " +
                "Начните с 10–20 секунд, постепенно увеличивайте.",
            enDesc = "Core and back. Long spine in plank; brace the belly. " +
                "Start with 10–20 seconds and build up.",
            duration = 30,
            spec = PoseSpec(90f, 0f, 0f, 0f, 0f, 90f),
        ),
        strength(
            id = "str_crunch",
            ru = "Пресс",
            en = "Crunch",
            ruDesc = "Мышцы: прямой и косые мышцы живота. Лёжа на спине, стопы на полу. " +
                "Поднимайте лопатки, не тяните шею руками. Выдох на подъёме.",
            enDesc = "Abdominals. Feet on the floor; lift shoulder blades, don't pull the neck. Exhale on the crunch.",
            duration = 40,
            spec = PoseSpec(270f, 40f, 40f, 60f, 40f, 40f),
        ),
    )

    private val roundRest: YogaPose = strength(
        id = ROUND_REST_ID,
        ru = "Отдых между кругами",
        en = "Rest between rounds",
        ruDesc = "Восстановите дыхание, выпейте воды. Следующий круг через минуту–две.",
        enDesc = "Catch your breath. Next round in one to two minutes.",
        duration = 90,
        spec = PoseSpec(180f, 0f, 0f, 0f, 0f, 0f),
    )

    /** Полный каталог для Room / lookup (включая паузу между кругами). */
    val all: List<YogaPose> = workoutExercises + roundRest

    fun byId(id: String): YogaPose? = all.firstOrNull { it.id == id }

    private fun strength(
        id: String,
        ru: String,
        en: String,
        ruDesc: String,
        enDesc: String,
        duration: Int,
        spec: PoseSpec,
        bilateral: Boolean = false,
    ): YogaPose = YogaPose(
        id = id,
        sanskritName = en,
        ruName = ru,
        enName = en,
        ruDescription = ruDesc,
        enDescription = enDesc,
        level = YogaLevel.Beginner,
        focuses = listOf(BodyFocus.Core, BodyFocus.Standing),
        defaultDurationSec = duration,
        spec = spec,
        audioAssetName = null,
        bilateral = bilateral,
    )
}
