package ru.niksen111.repitma.alice.controller

import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import ru.niksen111.repitma.alice.dto.AliceLinkRequest
import ru.niksen111.repitma.alice.dto.AliceLinkResponse
import ru.niksen111.repitma.alice.service.AliceLinkService
import ru.niksen111.repitma.users.security.CurrentUsername

@RestController
@RequestMapping("/api/alice/link")
class AliceLinkController(
    private val links: AliceLinkService,
) {
    @GetMapping
    fun status(@CurrentUsername username: String): AliceLinkResponse = links.status(username)

    @PostMapping
    fun connect(
        @CurrentUsername username: String,
        @RequestBody request: AliceLinkRequest,
    ): AliceLinkResponse = links.connect(username, request.code)

    @DeleteMapping
    fun disconnect(@CurrentUsername username: String): AliceLinkResponse = links.disconnect(username)
}
