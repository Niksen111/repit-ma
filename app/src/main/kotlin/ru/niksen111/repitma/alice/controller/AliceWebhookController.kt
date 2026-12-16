package ru.niksen111.repitma.alice.controller

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import ru.niksen111.repitma.alice.config.AliceSettings
import ru.niksen111.repitma.alice.dto.AliceReply
import ru.niksen111.repitma.alice.service.AliceWebhookService
import tools.jackson.databind.JsonNode

@RestController
class AliceWebhookController(
    private val settings: AliceSettings,
    private val webhook: AliceWebhookService,
) {
    @PostMapping("/api/alice/webhook/{key}")
    fun answer(@PathVariable key: String, @RequestBody body: JsonNode): AliceReply {
        val session = body.path("session")
        if (!settings.accepts(key, session.path("skill_id").asString(""))) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND)
        }
        val state = body.path("state").path("session")
        return webhook.answer(
            user = session.path("user").path("user_id").asString(""),
            utterance = body.path("request").path("command").asString(""),
            previousDate = state.path("date").asString(""),
            offset = state.path("offset").asInt(0),
        )
    }
}
