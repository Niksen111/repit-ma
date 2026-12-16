package ru.niksen111.repitma.alice.dto

import java.time.LocalDateTime
import ru.niksen111.repitma.courses.entity.LessonStatus

internal data class VoiceLesson(
    val start: LocalDateTime,
    val status: LessonStatus,
    val name: String,
)
