package com.example.yogaapp.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.yogaapp.data.audio.PracticeMelody
import com.example.yogaapp.domain.model.YogaLevel
import com.example.yogaapp.domain.model.YogaRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Preferences DataStore for app-level settings.
 *
 * Persisted keys:
 *  - themeMode: System / Light / Dark / DustyRose (default: DustyRose)
 *  - dynamicColor: Material You colours on Android 12+ (default: false)
 *  - onboardingShown: flag set after the user picks a level on first launch
 *  - chosenLevel: Beginner / Intermediate / Advanced (drives program generation)
 *  - audioMode: Off / Male1 / Male2 / Male3 (default: Male1)
 *  - poseSpeechMode: name only vs name + description (default: NameAndDescription)
 *  - customMusicUri: content:// URI for [PracticeMelody.FromFile]
 *  - Block 1 (30-day program): posesPerDay + globalDurationSec
 *  - Block 2 (Weight-loss yoga): weightLossPosesCount + weightLossDurationSec
 *  - Block 3 (Strength block): strengthPosesCount + strengthDurationSec
 *  - pauseBetweenSec: rest seconds between poses in a session (default: 10)
 */
private val Context.yogaSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "yoga_app_settings",
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val store get() = context.yogaSettingsDataStore

    val themeMode: Flow<ThemeMode> = store.data.map { p ->
        when (p[KEY_THEME_MODE]) {
            ThemeMode.Light.name -> ThemeMode.Light
            ThemeMode.System.name -> ThemeMode.System
            ThemeMode.Dark.name -> ThemeMode.Dark
            ThemeMode.DustyRose.name -> ThemeMode.DustyRose
            else -> ThemeMode.DustyRose
        }
    }

    val dynamicColor: Flow<Boolean> = store.data.map { p -> p[KEY_DYNAMIC_COLOR] ?: false }

    val onboardingShown: Flow<Boolean> = store.data.map { p -> p[KEY_ONBOARDING_SHOWN] ?: false }

    val chosenLevel: Flow<YogaLevel?> = store.data.map { p ->
        p[KEY_LEVEL]?.let { runCatching { YogaLevel.valueOf(it) }.getOrNull() }
    }

    val audioMode: Flow<AudioMode> = store.data.map { p ->
        AudioMode.fromStored(p[KEY_AUDIO_MODE])
    }

    val poseSpeechMode: Flow<PoseSpeechMode> = store.data.map { p ->
        PoseSpeechMode.fromStored(p[KEY_POSE_SPEECH_MODE])
    }

    /** Block 1 (30-day plan): exercise duration in seconds. */
    val globalDurationSec: Flow<Int> = store.data.map { p ->
        (p[KEY_GLOBAL_DURATION] ?: DEFAULT_GLOBAL_DURATION).coerceIn(MIN_DURATION, MAX_DURATION)
    }

    /** Block 1 (30-day plan): exercises per day. */
    val posesPerDay: Flow<Int> = store.data.map { p ->
        (p[KEY_POSES_PER_DAY] ?: YogaRules.DEFAULT_POSES_PER_DAY)
            .coerceIn(YogaRules.MIN_POSES_PER_DAY, YogaRules.MAX_POSES_PER_DAY)
    }

    /** Block 2 (Weight-loss yoga): exercises count. */
    val weightLossPosesCount: Flow<Int> = store.data.map { p ->
        (p[KEY_WEIGHT_LOSS_POSES] ?: DEFAULT_WEIGHT_LOSS_POSES)
            .coerceIn(YogaRules.MIN_POSES_PER_DAY, YogaRules.MAX_POSES_PER_DAY)
    }

    /** Block 2 (Weight-loss yoga): exercise duration in seconds. */
    val weightLossDurationSec: Flow<Int> = store.data.map { p ->
        (p[KEY_WEIGHT_LOSS_DURATION] ?: DEFAULT_WEIGHT_LOSS_DURATION)
            .coerceIn(MIN_DURATION, MAX_DURATION)
    }

    /** Block 3 (Strength): exercises count. */
    val strengthPosesCount: Flow<Int> = store.data.map { p ->
        (p[KEY_STRENGTH_POSES] ?: DEFAULT_STRENGTH_POSES)
            .coerceIn(MIN_STRENGTH_PER_ROUND, MAX_STRENGTH_PER_ROUND)
    }

    /** Block 3 (Strength): exercise duration in seconds. */
    val strengthDurationSec: Flow<Int> = store.data.map { p ->
        (p[KEY_STRENGTH_DURATION] ?: DEFAULT_STRENGTH_DURATION)
            .coerceIn(MIN_DURATION, MAX_DURATION)
    }

    /** Block 3: rounds (2–3) of the exercise set. */
    val strengthRounds: Flow<Int> = store.data.map { p ->
        (p[KEY_STRENGTH_ROUNDS] ?: DEFAULT_STRENGTH_ROUNDS)
            .coerceIn(MIN_STRENGTH_ROUNDS, MAX_STRENGTH_ROUNDS)
    }

    /** Block 3: rest between rounds (seconds). */
    val strengthRoundRestSec: Flow<Int> = store.data.map { p ->
        (p[KEY_STRENGTH_ROUND_REST] ?: DEFAULT_STRENGTH_ROUND_REST_SEC)
            .coerceIn(MIN_STRENGTH_ROUND_REST_SEC, MAX_STRENGTH_ROUND_REST_SEC)
    }

    /** Block 3: rest between exercises in a round (seconds). */
    val strengthPauseBetweenSec: Flow<Int> = store.data.map { p ->
        (p[KEY_STRENGTH_PAUSE] ?: DEFAULT_STRENGTH_PAUSE_SEC)
            .coerceIn(MIN_STRENGTH_PAUSE_SEC, MAX_STRENGTH_PAUSE_SEC)
    }

    val pauseBetweenSec: Flow<Int> = store.data.map { p ->
        (p[KEY_PAUSE_BETWEEN] ?: YogaRules.DEFAULT_PAUSE_BETWEEN_SEC)
            .coerceIn(YogaRules.MIN_PAUSE_SEC, YogaRules.MAX_PAUSE_SEC)
    }

    val audioPackEnabled: Flow<Boolean> = store.data.map { p -> p[KEY_AUDIO_PACK_ENABLED] ?: false }

    val practiceMelody: Flow<PracticeMelody> = store.data.map { p ->
        PracticeMelody.fromStored(p[KEY_MELODY])
    }

    val customMusicUri: Flow<String?> = store.data.map { p ->
        p[KEY_CUSTOM_MUSIC_URI]?.takeIf { it.isNotBlank() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        store.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun markOnboardingShown() {
        store.edit { it[KEY_ONBOARDING_SHOWN] = true }
    }

    suspend fun setChosenLevel(level: YogaLevel) {
        store.edit { it[KEY_LEVEL] = level.name }
    }

    suspend fun setAudioMode(mode: AudioMode) {
        store.edit { it[KEY_AUDIO_MODE] = mode.name }
    }

    suspend fun setPoseSpeechMode(mode: PoseSpeechMode) {
        store.edit { it[KEY_POSE_SPEECH_MODE] = mode.name }
    }

    val exerciseOverridesCleared: Flow<Boolean> = store.data.map { p ->
        p[KEY_EXERCISE_OVERRIDES_CLEARED] ?: false
    }

    val planSequenceUpdated: Flow<Boolean> = store.data.map { p ->
        p[KEY_PLAN_SEQUENCE] ?: false
    }

    suspend fun setGlobalDuration(sec: Int) {
        store.edit { it[KEY_GLOBAL_DURATION] = sec.coerceIn(MIN_DURATION, MAX_DURATION) }
    }

    suspend fun setExerciseOverridesCleared() {
        store.edit { it[KEY_EXERCISE_OVERRIDES_CLEARED] = true }
    }

    suspend fun setPlanSequenceUpdated() {
        store.edit { it[KEY_PLAN_SEQUENCE] = true }
    }

    suspend fun setPosesPerDay(count: Int) {
        store.edit {
            it[KEY_POSES_PER_DAY] = count.coerceIn(
                YogaRules.MIN_POSES_PER_DAY,
                YogaRules.MAX_POSES_PER_DAY,
            )
        }
    }

    suspend fun setWeightLossPosesCount(count: Int) {
        store.edit {
            it[KEY_WEIGHT_LOSS_POSES] = count.coerceIn(
                YogaRules.MIN_POSES_PER_DAY,
                YogaRules.MAX_POSES_PER_DAY,
            )
        }
    }

    suspend fun setWeightLossDuration(sec: Int) {
        store.edit { it[KEY_WEIGHT_LOSS_DURATION] = sec.coerceIn(MIN_DURATION, MAX_DURATION) }
    }

    suspend fun setStrengthPosesCount(count: Int) {
        store.edit {
            it[KEY_STRENGTH_POSES] = count.coerceIn(MIN_STRENGTH_PER_ROUND, MAX_STRENGTH_PER_ROUND)
        }
    }

    suspend fun setStrengthDuration(sec: Int) {
        store.edit { it[KEY_STRENGTH_DURATION] = sec.coerceIn(MIN_DURATION, MAX_DURATION) }
    }

    suspend fun setStrengthRounds(rounds: Int) {
        store.edit {
            it[KEY_STRENGTH_ROUNDS] = rounds.coerceIn(MIN_STRENGTH_ROUNDS, MAX_STRENGTH_ROUNDS)
        }
    }

    suspend fun setStrengthRoundRest(sec: Int) {
        store.edit {
            it[KEY_STRENGTH_ROUND_REST] = sec.coerceIn(
                MIN_STRENGTH_ROUND_REST_SEC,
                MAX_STRENGTH_ROUND_REST_SEC,
            )
        }
    }

    suspend fun setStrengthPauseBetween(sec: Int) {
        store.edit {
            it[KEY_STRENGTH_PAUSE] = sec.coerceIn(MIN_STRENGTH_PAUSE_SEC, MAX_STRENGTH_PAUSE_SEC)
        }
    }

    suspend fun setPauseBetweenSec(sec: Int) {
        store.edit {
            it[KEY_PAUSE_BETWEEN] = sec.coerceIn(YogaRules.MIN_PAUSE_SEC, YogaRules.MAX_PAUSE_SEC)
        }
    }

    suspend fun setAudioPackEnabled(enabled: Boolean) {
        store.edit { it[KEY_AUDIO_PACK_ENABLED] = enabled }
    }

    suspend fun setPracticeMelody(melody: PracticeMelody) {
        store.edit { it[KEY_MELODY] = melody.name }
    }

    suspend fun setCustomMusicUri(uri: String?) {
        store.edit {
            if (uri.isNullOrBlank()) it.remove(KEY_CUSTOM_MUSIC_URI)
            else it[KEY_CUSTOM_MUSIC_URI] = uri
        }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_ONBOARDING_SHOWN = booleanPreferencesKey("onboarding_shown")
        private val KEY_LEVEL = stringPreferencesKey("level")
        private val KEY_AUDIO_MODE = stringPreferencesKey("audio_mode")
        private val KEY_POSE_SPEECH_MODE = stringPreferencesKey("pose_speech_mode")
        private val KEY_GLOBAL_DURATION = intPreferencesKey("global_duration")
        private val KEY_EXERCISE_OVERRIDES_CLEARED = booleanPreferencesKey("exercise_overrides_cleared_v2")
        private val KEY_PLAN_SEQUENCE = booleanPreferencesKey("plan_sequence_v3")
        private val KEY_POSES_PER_DAY = intPreferencesKey("poses_per_day")
        private val KEY_WEIGHT_LOSS_POSES = intPreferencesKey("weight_loss_poses_count")
        private val KEY_WEIGHT_LOSS_DURATION = intPreferencesKey("weight_loss_duration_sec")
        private val KEY_STRENGTH_POSES = intPreferencesKey("strength_poses_count")
        private val KEY_STRENGTH_DURATION = intPreferencesKey("strength_duration_sec")
        private val KEY_STRENGTH_ROUNDS = intPreferencesKey("strength_rounds")
        private val KEY_STRENGTH_ROUND_REST = intPreferencesKey("strength_round_rest_sec")
        private val KEY_STRENGTH_PAUSE = intPreferencesKey("strength_pause_between_sec")
        private val KEY_PAUSE_BETWEEN = intPreferencesKey("pause_between_sec")
        private val KEY_AUDIO_PACK_ENABLED = booleanPreferencesKey("audio_pack_enabled")
        private val KEY_MELODY = stringPreferencesKey("practice_melody")
        private val KEY_CUSTOM_MUSIC_URI = stringPreferencesKey("custom_music_uri")

        const val DEFAULT_GLOBAL_DURATION = 45
        const val DEFAULT_WEIGHT_LOSS_POSES = 15
        const val DEFAULT_WEIGHT_LOSS_DURATION = 45
        const val DEFAULT_STRENGTH_POSES = 6
        const val DEFAULT_STRENGTH_DURATION = 40
        const val DEFAULT_STRENGTH_ROUNDS = 2
        const val DEFAULT_STRENGTH_ROUND_REST_SEC = 90
        const val DEFAULT_STRENGTH_PAUSE_SEC = 45
        const val MIN_STRENGTH_PER_ROUND = 3
        const val MAX_STRENGTH_PER_ROUND = 6
        const val MIN_STRENGTH_ROUNDS = 2
        const val MAX_STRENGTH_ROUNDS = 3
        const val MIN_STRENGTH_ROUND_REST_SEC = 60
        const val MAX_STRENGTH_ROUND_REST_SEC = 120
        const val MIN_STRENGTH_PAUSE_SEC = 30
        const val MAX_STRENGTH_PAUSE_SEC = 60
        const val MIN_DURATION = 10
        const val MAX_DURATION = 300
    }
}

/**
 * Voice narration mode: Off or one of 3 distinct Russian male voice profiles.
 */
enum class AudioMode(
    /** Subfolder under `assets/voice_ru/` with pre-rendered neural clips. */
    val voiceAssetDir: String,
    val ttsPitch: Float,
    val ttsRate: Float,
) {
    Off("", 1.0f, 1.0f),
    /** Мужской 1 — спокойный нейросетевой баритон (Dmitry, по умолчанию). */
    Male1("male1", 0.88f, 0.94f),
    /** Мужской 2 — глубже и медленнее (наставник). */
    Male2("male2", 0.78f, 0.88f),
    /** Мужской 3 — бодрый тренер. */
    Male3("male3", 0.96f, 1.04f),
    ;

    companion object {
        val voiceVariants: List<AudioMode> = listOf(Male1, Male2, Male3)

        fun fromStored(raw: String?): AudioMode = when (raw) {
            Off.name -> Off
            Male2.name -> Male2
            Male3.name -> Male3
            // Migrate legacy Tts / Mp3Pack / null to default Male1
            else -> Male1
        }
    }
}
