package ru.niksen111.repitma

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

@TestConfiguration
class AliceTestConfiguration {
    @Bean
    @Primary
    fun aliceClock(): Clock = Clock.fixed(Instant.parse("2026-12-16T21:00:00Z"), ZoneId.of("Europe/Moscow"))
}
