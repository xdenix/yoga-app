package com.example.yogaapp.data.datastore

/**
 * Что произносится при старте упражнения (кроме отсчёта 5…1).
 */
enum class PoseSpeechMode {
    /** Только [com.example.yogaapp.domain.model.YogaPose.ruName]. */
    NameOnly,

    /** Название и [com.example.yogaapp.domain.model.YogaPose.ruDescription]. */
    NameAndDescription,
    ;

    companion object {
        fun fromStored(raw: String?): PoseSpeechMode = when (raw) {
            NameOnly.name -> NameOnly
            else -> NameAndDescription
        }
    }
}
