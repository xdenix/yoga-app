package com.example.yogaapp.domain.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RuSpeechTest {

    @Test
    fun `rest announcement names the pause and the next pose`() {
        assertEquals(
            "Отдых. 10 секунд. Далее: Поза горы.",
            RuSpeech.restAnnouncement(10, "Поза горы"),
        )
        assertEquals("1 секунду", RuSpeech.seconds(1))
        assertEquals("2 секунды", RuSpeech.seconds(2))
        assertEquals("5 секунд", RuSpeech.seconds(5))
        assertEquals("11 секунд", RuSpeech.seconds(11))
        assertEquals("21 секунду", RuSpeech.seconds(21))
    }
}
