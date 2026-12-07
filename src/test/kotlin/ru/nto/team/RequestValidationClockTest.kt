package ru.nto.team

import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RequestValidationClockTest {

    private val zone = ZoneId.of("Europe/Moscow")

    private data class Result(
        val from: LocalDateTime?,
        val to: LocalDateTime?,
        val errors: Map<String, String>
    )

    private fun fixedClock(now: LocalDateTime): Clock {
        return Clock.fixed(
            now.atZone(zone).toInstant(),
            zone
        )
    }

    private fun validate(
        now: LocalDateTime,
        from: String,
        to: String
    ): Result {
        val errors = mutableMapOf<String, String>()

        val (parsedFrom, parsedTo) =
            RequestValidation.validateDates(
                fromValue = from,
                toValue = to,
                clock = fixedClock(now),
                errors = errors
            )

        return Result(parsedFrom, parsedTo, errors)
    }

    @Test
    fun `validFrom equal to exact current time is allowed`() {
        val result = validate(
            now = LocalDateTime.of(2026, 12, 7, 10, 0, 0),
            from = "2026-12-07T10:00:00",
            to = "2026-12-07T11:00:00"
        )

        assertTrue(result.errors.isEmpty())
        assertEquals(
            LocalDateTime.parse("2026-12-07T10:00:00"),
            result.from
        )
    }

    @Test
    fun `validFrom at same second is rejected when clock has 500 milliseconds`() {
        val result = validate(
            now = LocalDateTime.of(
                2026, 12, 7, 10, 0, 0, 500_000_000
            ),
            from = "2026-12-07T10:00:00",
            to = "2026-12-07T11:00:00"
        )

        assertEquals(setOf("validFrom"), result.errors.keys)
        assertEquals(
            "Must not be in the past",
            result.errors["validFrom"]
        )
    }

    @Test
    fun `next full second is allowed when clock has 500 milliseconds`() {
        val result = validate(
            now = LocalDateTime.of(
                2026, 12, 7, 10, 0, 0, 500_000_000
            ),
            from = "2026-12-07T10:00:01",
            to = "2026-12-07T11:00:00"
        )

        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `validTo equal to validFrom is rejected`() {
        val result = validate(
            now = LocalDateTime.of(2026, 12, 7, 9, 0, 0),
            from = "2026-12-07T10:00:00",
            to = "2026-12-07T10:00:00"
        )

        assertEquals(setOf("validTo"), result.errors.keys)
        assertEquals(
            "Must be after validFrom",
            result.errors["validTo"]
        )
    }

    @Test
    fun `validTo before validFrom is rejected`() {
        val result = validate(
            now = LocalDateTime.of(2026, 12, 7, 9, 0, 0),
            from = "2026-12-07T11:00:00",
            to = "2026-12-07T10:00:00"
        )

        assertEquals(setOf("validTo"), result.errors.keys)
        assertEquals(
            "Must be after validFrom",
            result.errors["validTo"]
        )
    }

    @Test
    fun `validTo on another calendar day is rejected`() {
        val result = validate(
            now = LocalDateTime.of(2026, 12, 7, 9, 0, 0),
            from = "2026-12-07T23:00:00",
            to = "2026-12-08T01:00:00"
        )

        assertEquals(setOf("validTo"), result.errors.keys)
        assertEquals(
            "Must be on the same date as validFrom",
            result.errors["validTo"]
        )
    }

    @Test
    fun `date parser rejects fractional seconds`() {
        val result = RequestValidation.parseDate(
            "2026-12-07T10:00:00.500"
        )

        assertNull(result)
    }
}