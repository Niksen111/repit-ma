package ru.niksen111.repitma.alice.service

import io.github.oshai.kotlinlogging.KotlinLogging
import java.security.MessageDigest
import java.time.Clock
import java.time.LocalDateTime
import java.util.HexFormat
import org.springframework.stereotype.Service
import ru.niksen111.repitma.alice.config.AliceSettings
import ru.niksen111.repitma.alice.dto.AliceReply
import ru.niksen111.repitma.alice.dto.AliceResponse
import ru.niksen111.repitma.alice.dto.VoiceLesson
import ru.niksen111.repitma.alice.dto.say
import ru.niksen111.repitma.courses.dto.toResponse
import ru.niksen111.repitma.courses.mapper.LessonMapper
import ru.niksen111.repitma.courses.service.CourseService

private val logger = KotlinLogging.logger {}

@Service
class AliceWebhookService(
    private val settings: AliceSettings,
    private val links: AliceLinkService,
    private val courses: CourseService,
    private val lessons: LessonMapper,
    private val clock: Clock,
) {
    fun answer(user: String, utterance: String, previousDate: String, offset: Int): AliceReply {
        if (user.isBlank()) return say("Войдите в аккаунт Яндекса и снова запустите навык Расписание Маши.")
        val command = utterance.lowercase().trim(' ', '.', '?', '!')
        if (command in listOf("стоп", "выход", "хватит")) return AliceReply(AliceResponse("До встречи!", true))

        val hash = MessageDigest.getInstance("SHA-256").digest("${settings.skill}:$user".toByteArray())
        val identity = HexFormat.of().formatHex(hash)
        return try {
            val username = links.owner(identity) ?: return pairing(identity)
            val now = LocalDateTime.now(clock)
            AliceDialog(now).answer(command, previousDate, offset) { schedule(username, now) }
        } catch (exception: RuntimeException) {
            logger.error(exception) { "Не удалось получить расписание для Алисы" }
            say("Не удалось загрузить расписание. Попробуйте ещё раз позже.")
        }
    }

    private fun schedule(username: String, now: LocalDateTime): List<VoiceLesson> =
        courses.courses(username).flatMap { course ->
            val name = course.name?.trim().orEmpty().ifBlank { course.username }
            lessons.findByCourse(course.id).map { lesson ->
                VoiceLesson(LocalDateTime.parse(lesson.scheduledAt), lesson.toResponse(now).status, name)
            }
        }

    private fun pairing(identity: String): AliceReply {
        val digits = links.pairingCode(identity).toList().joinToString(", ")
        return say("В профиле администратора Репит Ма выберите преподавателя и введите код: $digits. " +
            "Чтобы услышать код ещё раз, скажите повтори.")
    }
}
