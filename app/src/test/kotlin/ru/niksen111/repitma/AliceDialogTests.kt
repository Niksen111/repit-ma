package ru.niksen111.repitma

import java.time.LocalDateTime
import org.junit.jupiter.api.Test
import ru.niksen111.repitma.alice.dto.VoiceLesson
import ru.niksen111.repitma.alice.service.AliceDialog
import ru.niksen111.repitma.courses.entity.LessonStatus
import kotlin.test.assertEquals

class AliceDialogTests {
    @Test
    fun fridayLooksAheadToMondayAndNextThursday() {
        val friday = LocalDateTime.parse("2026-12-18T21:00")
        val dialog = AliceDialog(friday)
        val lessons = listOf(
            VoiceLesson(friday.plusDays(6), LessonStatus.SCHEDULED, "Антон"),
            VoiceLesson(friday.plusDays(3), LessonStatus.SCHEDULED, "Маша"),
        )
        assertEquals("В четверг, 24 декабря, 1 урок. В 21:00 — Антон.",
            dialog.answer("в четверг", "", 0) { lessons }.response.text)
        assertEquals("В понедельник, 21 декабря, в 21:00 — Маша.",
            dialog.answer("следующий урок", "", 0) { lessons }.response.text)
    }
}
