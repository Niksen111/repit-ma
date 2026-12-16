package ru.niksen111.repitma.alice.service

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters.nextOrSame
import java.util.Locale
import ru.niksen111.repitma.alice.dto.AliceReply
import ru.niksen111.repitma.alice.dto.AliceResponse
import ru.niksen111.repitma.alice.dto.VoiceLesson
import ru.niksen111.repitma.alice.dto.say
import ru.niksen111.repitma.courses.entity.LessonStatus

internal class AliceDialog(now: LocalDateTime) {
    private companion object {
        val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
        val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))
        val WEEKDAYS = listOf("понедельник", "вторник", "среду", "четверг", "пятницу", "субботу", "воскресенье")
    }

    private val today = now.toLocalDate()

    fun answer(command: String, previousDate: String, offset: Int, load: () -> List<VoiceLesson>): AliceReply {
        if (command.isBlank() || command in listOf("помощь", "что ты умеешь")) {
            return say("Спросите, во сколько следующий урок или какие уроки завтра.")
        }
        val words = command.split(Regex("[^а-яё]+"))
        if (words.any { it in listOf("следующий", "следующее", "ближайший", "ближайшее") }) {
            return nextLesson(load())
        }
        return daySchedule(command, words, previousDate, offset, load)
    }

    private fun nextLesson(lessons: List<VoiceLesson>): AliceReply {
        val next = lessons.filter { it.status == LessonStatus.SCHEDULED }.minByOrNull { it.start }
            ?: return say("Ближайших уроков в расписании нет.")
        val date = next.start.toLocalDate()
        val label = when (date) {
            today -> "Сегодня"
            today.plusDays(1) -> "Завтра"
            else -> weekdayLabel(date)
        }
        return say("$label в ${next.start.format(TIME_FORMAT)} — ${next.name.take(100)}.")
    }

    private fun daySchedule(
        command: String,
        words: List<String>,
        previousDate: String,
        offset: Int,
        load: () -> List<VoiceLesson>,
    ): AliceReply {
        val more = command in listOf("дальше", "продолжай", "ещё", "еще")
        val weekday = WEEKDAYS.indexOfFirst { it in words }
        val date = when {
            more -> runCatching { LocalDate.parse(previousDate) }.getOrNull()
            "сегодня" in words -> today
            "завтра" in words -> today.plusDays(1)
            weekday >= 0 -> today.with(nextOrSame(DayOfWeek.of(weekday + 1)))
            else -> null
        } ?: return say("На какой день назвать уроки?")
        val label = when {
            more || weekday >= 0 -> weekdayLabel(date)
            date == today -> "Сегодня"
            else -> "Завтра"
        }
        val day = load().filter { it.status != LessonStatus.CANCELLED && it.start.toLocalDate() == date }
            .sortedBy { it.start }
        if (day.isEmpty()) return say("$label уроков нет.")
        val start = if (more) offset.coerceIn(0, day.size) else 0
        if (start == day.size) return say("На этот день больше уроков нет.")
        val end = minOf(start + 5, day.size)
        val intro = if (more) "" else "$label ${count(day.size)}. "
        val text = intro + day.subList(start, end).joinToString(" ") { "В ${it.start.format(TIME_FORMAT)} — ${it.name.take(100)}." }
        if (end == day.size) return say(text)
        return AliceReply(AliceResponse("$text Чтобы продолжить, скажите дальше."),
            mapOf("date" to date.toString(), "offset" to end))
    }

    private fun weekdayLabel(date: LocalDate): String {
        val prefix = if (date.dayOfWeek == DayOfWeek.TUESDAY) "Во" else "В"
        return "$prefix ${WEEKDAYS[date.dayOfWeek.ordinal]}, ${date.format(DATE_FORMAT)},"
    }

    private fun count(n: Int) = when {
        n % 100 in 11..14 -> "$n уроков"
        n % 10 == 1 -> "$n урок"
        n % 10 in 2..4 -> "$n урока"
        else -> "$n уроков"
    }
}
