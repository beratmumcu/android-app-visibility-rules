package dev.samples.visibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppVisibilityRulesTest {
    private val rules = AppVisibilityRules("demo.own")
    private val hidden = setOf("demo.game", "demo.both", "demo.own")
    private val pinned = setOf("demo.video", "demo.both")

    private fun poll(
        now: Long,
        owner: String? = null,
        enabled: Boolean = true,
        access: Boolean = true
    ) = rules.poll(now, enabled, access, hidden, pinned) { _, _ ->
        Result.success(owner?.let { ForegroundResume(it, now - 1L) })
    }

    @Test
    fun hideAndPinSurviveLongSessionsUntilTheNextAppSwitch() {
        assertEquals(OverlayAction.HIDE, poll(1_000_000L, "demo.game").action)
        for (second in 1..301) {
            assertEquals(OverlayAction.HIDE, poll(1_000_000L + second * 1_000L).action)
        }
        assertEquals(OverlayAction.PIN_TO_CORNER, poll(1_302_000L, "demo.video").action)
        assertEquals(OverlayAction.PIN_TO_CORNER, poll(1_603_000L).action)
        assertEquals(OverlayAction.SHOW, poll(1_604_000L, "demo.home").action)
    }

    @Test
    fun permissionRevocationClearsThePreviousForeground() {
        assertEquals(OverlayAction.HIDE, poll(100L, "demo.game").action)
        assertEquals(OverlayAction.SHOW, poll(200L, access = false).action)
        assertNull(poll(300L).foregroundPackage)
    }

    @Test
    fun disabledRulesDoNotQueryUsageEvents() {
        val result = rules.poll(100L, false, true, hidden, pinned) { _, _ -> error("Unexpected query") }
        assertEquals(OverlayAction.SHOW, result.action)
        assertNull(result.foregroundPackage)
    }

    @Test
    fun hideWinsOverPinAndTheHostAppIsExempt() {
        assertEquals(OverlayAction.HIDE, poll(100L, "demo.both").action)
        assertEquals(OverlayAction.SHOW, poll(200L, "demo.own").action)
    }

    @Test
    fun transientFailureKeepsTheRuleAndRetriesTheMissedInterval() {
        assertEquals(OverlayAction.HIDE, poll(100_000L, "demo.game").action)
        assertEquals(OverlayAction.HIDE,
            rules.poll(111_000L, true, true, hidden, pinned) { _, _ -> Result.failure(SecurityException()) }.action)
        assertEquals(OverlayAction.PIN_TO_CORNER,
            rules.poll(112_000L, true, true, hidden, pinned) { start, _ ->
                assertEquals(95_000L, start)
                Result.success(ForegroundResume("demo.video", 102_000L))
            }.action)
    }
}
