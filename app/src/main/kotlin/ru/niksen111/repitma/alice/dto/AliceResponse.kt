package ru.niksen111.repitma.alice.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class AliceResponse(
    val text: String,
    @get:JsonProperty("end_session") val endSession: Boolean = false,
)
