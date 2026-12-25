package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.domain.time.LocalizedDateTimeFormat
import dev.runleaf.mobile.ui.text.english
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class RunleafMessageTimeRevealTest {
    private val utc: ZoneId = ZoneOffset.UTC

    /** Thursday 2026-10-29 15:00 UTC. */
    private val now = at(2026, 10, 29, 15, 0)

    private fun at(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): Long = ZonedDateTime.of(year, month, day, hour, minute, 0, 0, utc).toInstant().toEpochMilli()

    private fun time(
        sentAt: Long,
        is24Hour: Boolean = false,
    ) = RunleafMessageTime.of(
        sentAt,
        nowEpochMs = now,
        // en-US patterns as Android's CLDR data gives them for "hm" and "Hm".
        formats = LocalizedDateTimeFormat(Locale.US, utc, timePattern = if (is24Hour) "HH:mm" else "h:mm a"),
        yesterday = YESTERDAY,
    )

    @Test
    fun todayShowsOnlyTheTime() {
        val label = time(at(2026, 10, 29, 9, 5))
        assertEquals("9:05 AM", label.time)
        assertNull(label.day)
    }

    @Test
    fun timeFollowsThe24HourSetting() {
        assertEquals("21:05", time(at(2026, 10, 29, 21, 5), is24Hour = true).time)
        assertEquals("9:05 PM", time(at(2026, 10, 29, 21, 5)).time)
    }

    @Test
    fun yesterdayShowsYesterday() {
        assertEquals("Yesterday", time(at(2026, 10, 28, 23, 59)).day)
    }

    @Test
    fun thisWeekShowsTheWeekday() {
        assertEquals("Tuesday", time(at(2026, 10, 27, 10, 0)).day)
        assertEquals("Friday", time(at(2026, 10, 23, 10, 0)).day)
    }

    @Test
    fun olderShowsAShortDate() {
        assertEquals("Oct 22", time(at(2026, 10, 22, 10, 0)).day)
        assertEquals("Dec 31, 2025", time(at(2025, 12, 31, 10, 0)).day)
    }

    @Test
    fun olderShortDateFollowsTheLocalesPattern() {
        assertEquals("22. Okt.", german(at(2026, 10, 22, 10, 0)).day)
        assertEquals("10:00", german(at(2026, 10, 22, 10, 0)).time)
        assertEquals("Dienstag", german(at(2026, 10, 27, 10, 0)).day)
        assertEquals("Gestern", german(at(2026, 10, 28, 21, 5)).day)
    }

    @Test
    fun timeFollowsTheLocalesPattern() {
        // Korean puts the day period first ("a h:mm" for the "hm" skeleton).
        val korean =
            RunleafMessageTime.of(
                at(2026, 10, 29, 21, 5),
                nowEpochMs = now,
                formats = LocalizedDateTimeFormat(Locale.KOREA, utc, timePattern = "a h:mm"),
                yesterday = YESTERDAY,
            )
        assertEquals("오후 9:05", korean.time)
    }

    @Test
    fun yesterdayIsTheKeyedString() {
        assertEquals("Yesterday", UiText.resource(R.string.component_message_time_yesterday).english())
    }

    private fun german(sentAt: Long) =
        RunleafMessageTime.of(
            sentAt,
            nowEpochMs = now,
            formats = LocalizedDateTimeFormat(Locale.GERMANY, utc, monthDayPattern = "d. MMM", timePattern = "HH:mm"),
            yesterday = "Gestern",
        )

    private companion object {
        const val YESTERDAY = "Yesterday"
    }

    @Test
    fun futureTimesCountAsToday() {
        assertNull(time(at(2026, 10, 30, 1, 0)).day)
    }

    @Test
    fun dragFollowsTheFingerThenRubberBandsToTheCap() {
        assertEquals(18f, RunleafTimeRevealDrag.offset(-20f), 0.001f)
        assertEquals(36f, RunleafTimeRevealDrag.offset(-40f), 0.001f)
        val past = RunleafTimeRevealDrag.offset(-100f)
        assertTrue(past > 52f && past < 72f)
        assertTrue(RunleafTimeRevealDrag.offset(-100f) < RunleafTimeRevealDrag.offset(-200f))
        assertTrue(RunleafTimeRevealDrag.offset(-2000f) <= RunleafTimeRevealDrag.CAP)
        assertTrue(RunleafTimeRevealDrag.offset(-2000f) > 71.9f)
    }

    @Test
    fun dragRightStaysAtZero() {
        assertEquals(0f, RunleafTimeRevealDrag.offset(0f), 0f)
        assertEquals(0f, RunleafTimeRevealDrag.offset(50f), 0f)
    }

    @Test
    fun timeFadesInWithTheOffset() {
        assertEquals(0f, RunleafTimeRevealDrag.opacity(0f), 0f)
        assertEquals(0f, RunleafTimeRevealDrag.opacity(12f), 0f)
        assertEquals(0.5f, RunleafTimeRevealDrag.opacity(32f), 0.001f)
        assertEquals(1f, RunleafTimeRevealDrag.opacity(52f), 0f)
        assertEquals(1f, RunleafTimeRevealDrag.opacity(72f), 0f)
    }

    @Test
    fun directionLocksAfterTheSlop() {
        assertNull(RunleafTimeRevealDrag.direction(-5f, 0f))
        assertEquals(RunleafTimeRevealDrag.Direction.Reveal, RunleafTimeRevealDrag.direction(-12f, 3f))
        assertEquals(RunleafTimeRevealDrag.Direction.Other, RunleafTimeRevealDrag.direction(12f, 0f))
        assertEquals(RunleafTimeRevealDrag.Direction.Other, RunleafTimeRevealDrag.direction(-10f, 10f))
        assertEquals(RunleafTimeRevealDrag.Direction.Other, RunleafTimeRevealDrag.direction(0f, -20f))
    }

    @Test
    fun accessibilityValueKeepsAgentModelAndTime() {
        assertEquals(
            "Build · DeepSeek V4 Flash · 9:05 PM",
            outgoingMessageAccessibilityValue("Build · DeepSeek V4 Flash", time(at(2026, 10, 29, 21, 5))),
        )
        val yesterday = time(at(2026, 10, 28, 21, 5))
        assertEquals("Yesterday, Build · 9:05 PM", outgoingMessageAccessibilityValue("Build", yesterday))
        assertEquals("Yesterday, 9:05 PM", outgoingMessageAccessibilityValue("", yesterday))
        assertEquals("Build", outgoingMessageAccessibilityValue("Build", null))
    }
}
