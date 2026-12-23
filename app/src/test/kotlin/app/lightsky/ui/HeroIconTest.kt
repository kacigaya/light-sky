package app.lightsky.ui

import app.lightsky.domain.skyCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class heroIconTest {
    @Test
    fun EveryConditionHasADrawing() {
        skyCondition.entries.forEach { condition ->
            listOf(true, false).forEach { isDay ->
                assertTrue("$condition $isDay", HeroIcons.getValue(HeroName(condition, isDay)).isNotEmpty())
            }
        }
    }

    @Test
    fun MotionIsStillAtRest() {
        listOf("spin", "fall", "drop", "twinkle", "bolt", "drift").forEach { assertEquals(heroMotion(), HeroMotion(it, -0.47f, 0f)) }
    }

    @Test
    fun RaysTurnOnceInFortySeconds() {
        assertEquals(90f, HeroMotion("spin", 0f, 10f).degrees, 0.01f)
        assertEquals(90f, HeroMotion("spin", 0f, 50f).degrees, 0.01f)
    }

    @Test
    fun FallingRainFadesInAndOut() {
        assertEquals(0f, HeroMotion("fall", -1.4f, 1.4f).alpha, 0.01f)
        assertEquals(1f, HeroMotion("fall", 0f, 0.7f).alpha, 0.01f)
        assertEquals(0.5f, HeroMotion("fall", 0f, 0.7f).dy, 0.01f)
    }

    @Test
    fun ScrubMapsPositionToStep() {
        assertEquals(0, StepAt(-5f, 300f, 60))
        assertEquals(30, StepAt(150f, 300f, 60))
        assertEquals(60, StepAt(400f, 300f, 60))
    }

    @Test
    fun ScrubPicksTheBarUnderTheFinger() {
        for (bar in 0..23) for (part in listOf(1f, 6f, 11f)) assertEquals(bar, StepAt(bar * 12f + part, 288f, 23, bars = true))
        assertEquals(0, StepAt(-5f, 288f, 23, bars = true))
        assertEquals(23, StepAt(288f, 288f, 23, bars = true))
    }
}
