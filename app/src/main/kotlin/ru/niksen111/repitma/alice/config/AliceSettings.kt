package ru.niksen111.repitma.alice.config

import java.security.MessageDigest
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class AliceSettings(
    @Value("\${repitma.alice.secret}") private val secret: String,
    @Value("\${repitma.alice.skill-id}") val skill: String,
) {
    val enabled = secret.length >= 32 && skill.isNotBlank()

    fun accepts(key: String, skillId: String) = enabled && skill == skillId &&
        MessageDigest.isEqual(secret.toByteArray(), key.toByteArray())
}
