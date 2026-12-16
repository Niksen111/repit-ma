package ru.niksen111.repitma.alice.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class AliceReply(
    val response: AliceResponse,
    @get:JsonProperty("session_state") val sessionState: Map<String, Any> = emptyMap(),
    val version: String = "1.0",
)

internal fun say(text: String) = AliceReply(AliceResponse(text))
