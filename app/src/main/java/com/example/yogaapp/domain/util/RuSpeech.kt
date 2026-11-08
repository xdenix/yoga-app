package com.example.yogaapp.domain.util

/** Короткие русские фразы для озвучки сессии. Голос не выбирается здесь. */
object RuSpeech {

    fun restAnnouncement(pauseSec: Int, nextPoseName: String): String =
        "Отдых. ${seconds(pauseSec)}. Далее: $nextPoseName."

    fun seconds(n: Int): String {
        val mod100 = n % 100
        val mod10 = n % 10
        val word = when {
            mod100 in 11..14 -> "секунд"
            mod10 == 1 -> "секунду"
            mod10 in 2..4 -> "секунды"
            else -> "секунд"
        }
        return "$n $word"
    }
}
