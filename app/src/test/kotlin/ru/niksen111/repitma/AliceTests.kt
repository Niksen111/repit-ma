package ru.niksen111.repitma

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import ru.niksen111.repitma.alice.mapper.AliceLinkMapper
import ru.niksen111.repitma.courses.entity.Lesson
import ru.niksen111.repitma.courses.entity.LessonOutcome
import ru.niksen111.repitma.courses.mapper.LessonMapper
import tools.jackson.databind.ObjectMapper
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val KEY = "local-test-secret-for-alice-only"

@SpringBootTest(properties = [
    "spring.datasource.url=jdbc:sqlite:file:alice-tests?mode=memory&cache=shared",
    "repitma.recurring-lessons.enabled=false",
    "repitma.alice.secret=$KEY",
    "repitma.alice.skill-id=test",
])
@AutoConfigureMockMvc
@Import(AliceTestConfiguration::class)
@Sql("/alice.sql")
class AliceTests(
    @Autowired private val mvc: MockMvc,
    @Autowired private val lessons: LessonMapper,
    @Autowired private val links: AliceLinkMapper,
    @Autowired private val json: ObjectMapper,
) {
    private var lastState = "{}"

    private fun ask(command: String = "", id: String = "alice", state: String = "{}"): String {
        val body = """{"session":{"skill_id":"test","user":{"user_id":"$id"}},
            "request":{"command":"$command"},"state":{"session":$state},"version":"1.0"}"""
        val response = mvc.perform(post("/api/alice/webhook/$KEY").contentType(APPLICATION_JSON).content(body))
            .andExpect(status().isOk).andReturn().response
        val reply = json.readTree(response.contentAsByteArray)
        lastState = reply["session_state"].toString()
        assertEquals("1.0", reply["version"].asString())
        return reply["response"]["text"].asString()
    }

    private fun pair(teacherId: Long, code: String, expected: Int = 200) {
        mvc.perform(post("/api/alice/link?teacherId=$teacherId").with(user("admin").roles("ADMIN"))
            .contentType(APPLICATION_JSON).content("""{"code":"$code"}"""))
            .andExpect(status().`is`(expected))
    }

    @Test
    fun onlyAdminCanManageTeacherLinks() {
        val url = "/api/alice/link?teacherId=10"
        val code = ask().filter(Char::isDigit)
        for (role in listOf("TEACHER", "STUDENT")) {
            val caller = user(if (role == "TEACHER") "first" else "Дима77").roles(role)
            mvc.perform(get(url).with(caller)).andExpect(status().isForbidden)
            mvc.perform(post(url).with(caller).contentType(APPLICATION_JSON).content("""{"code":"$code"}"""))
                .andExpect(status().isForbidden)
            mvc.perform(delete(url).with(caller)).andExpect(status().isForbidden)
        }
        val admin = user("admin").roles("ADMIN")
        mvc.perform(get("/api/alice/link").with(admin)).andExpect(status().isBadRequest)
        pair(12, code, 404)
        pair(999, code, 404)
        pair(10, code)
        val response = mvc.perform(get(url).with(admin)).andExpect(status().isOk).andReturn().response
        assertEquals(true, json.readTree(response.contentAsByteArray)["linked"].asBoolean())
        assertFalse(links.isLinked(11))
    }

    @Test
    fun isolationAndDisconnect() {
        val code = ask().filter(Char::isDigit)
        assertEquals(8, code.length)
        pair(10, code)
        pair(11, code, 400)
        pair(11, ask(id = "other").filter(Char::isDigit))
        assertEquals("Завтра в 19:30 — Маша.", ask("когда следующее занятие", "other"))
        assertEquals("Завтра уроков нет.", ask("с кем завтра уроки"))
        assertEquals("В четверг, 17 декабря, 1 урок. В 00:00 — Дима77.", ask("какие уроки в четверг"))
        assertEquals("В понедельник, 21 декабря, в 17:00 — Дима77.", ask("во сколько следующий урок"))
        val lesson = requireNotNull(lessons.findAt(10, "2026-12-21T17:00"))
        lessons.update(lesson.copy(scheduledAt = "2026-12-18T15:00"))
        assertContains(ask("а в пятницу"), "15:00 — Дима77")
        lessons.updateTracking(lesson.copy(outcome = LessonOutcome.CANCELLED))
        assertEquals("Ближайших уроков в расписании нет.", ask("следующий урок"))
        mvc.perform(delete("/api/alice/link?teacherId=10").with(user("admin").roles("ADMIN"))).andExpect(status().isOk)
        assertContains(ask("сегодня"), "введите код")
        assertEquals("Завтра в 19:30 — Маша.", ask("следующий урок", "other"))
    }

    @Test
    fun rejectInvalidCredentialsAndExpiredCode() {
        mvc.perform(post("/api/alice/webhook/wrong").contentType(APPLICATION_JSON).content("{}"))
            .andExpect(status().isNotFound)
        mvc.perform(get("/api/alice/link").with(user("Дима77").roles("STUDENT"))).andExpect(status().isForbidden)
        assertContains(ask(id = ""), "Войдите")
        val code = "12345678"
        links.insertCode("expired", code, 0)
        pair(10, code, 400)
    }

    @Test
    fun pagesAndFailure() {
        pair(10, ask().filter(Char::isDigit))
        for (hour in 10..15) {
            lessons.insert(Lesson(courseId = 10, title = "test", description = null, scheduledAt = "2026-12-18T$hour:00"))
        }
        val page = ask("какие уроки завтра")
        assertContains(page, "6 уроков")
        assertContains(page, "дальше")
        assertFalse(page.contains("15:00"))
        assertEquals("В 15:00 — Дима77.", ask("дальше", state = lastState))
        val lesson = requireNotNull(lessons.findAt(10, "2026-12-21T17:00"))
        lessons.update(lesson.copy(scheduledAt = "bad date"))
        assertContains(ask("завтра"), "Не удалось загрузить")
    }
}
