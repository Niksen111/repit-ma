package ru.niksen111.repitma.alice.service

import java.security.SecureRandom
import java.time.Clock
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.niksen111.repitma.alice.config.AliceSettings
import ru.niksen111.repitma.alice.dto.AliceLinkResponse
import ru.niksen111.repitma.alice.mapper.AliceLinkMapper

@Service
class AliceLinkService(
    private val links: AliceLinkMapper,
    private val settings: AliceSettings,
    private val clock: Clock,
) {
    private companion object {
        const val CODE_LIFETIME_SECONDS = 300L
        val CODE_PATTERN = Regex("[0-9]{8}")
    }

    private val random = SecureRandom()

    @Transactional
    fun pairingCode(identity: String): String {
        val now = clock.instant().epochSecond
        links.deleteExpired(now)
        links.deleteIneligible(identity)
        links.findCode(identity)?.let { return it }

        repeat(5) {
            val code = random.nextInt(10_000_000, 100_000_000).toString()
            if (links.insertCode(identity, code, now + CODE_LIFETIME_SECONDS) == 1) return code
        }
        error("Cannot issue pairing code")
    }

    fun owner(identity: String): String? = links.findOwner(identity)

    private fun requireTeacher(teacherId: Long) {
        if (!links.isTeacher(teacherId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Преподаватель не найден")
        }
    }

    fun status(teacherId: Long): AliceLinkResponse {
        requireTeacher(teacherId)
        return AliceLinkResponse(settings.enabled, links.isLinked(teacherId))
    }

    @Transactional
    fun connect(teacherId: Long, code: String): AliceLinkResponse {
        requireTeacher(teacherId)
        if (!settings.enabled || !CODE_PATTERN.matches(code) || links.connect(teacherId, code, clock.instant().epochSecond) != 1) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Проверьте код и срок его действия")
        }
        return AliceLinkResponse(settings.enabled, true)
    }

    @Transactional
    fun disconnect(teacherId: Long): AliceLinkResponse {
        requireTeacher(teacherId)
        links.disconnect(teacherId)
        return AliceLinkResponse(settings.enabled, false)
    }
}
