package ru.niksen111.repitma.alice.controller

import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.niksen111.repitma.alice.dto.AliceLinkRequest
import ru.niksen111.repitma.alice.dto.AliceLinkResponse
import ru.niksen111.repitma.alice.service.AliceLinkService

@RestController
@RequestMapping("/api/alice/link")
class AliceLinkController(
    private val links: AliceLinkService,
) {
    @GetMapping
    fun status(@RequestParam teacherId: Long): AliceLinkResponse = links.status(teacherId)

    @PostMapping
    fun connect(
        @RequestParam teacherId: Long,
        @RequestBody request: AliceLinkRequest,
    ): AliceLinkResponse = links.connect(teacherId, request.code)

    @DeleteMapping
    fun disconnect(@RequestParam teacherId: Long): AliceLinkResponse = links.disconnect(teacherId)
}
