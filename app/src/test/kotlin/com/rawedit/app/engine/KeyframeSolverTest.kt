package com.rawedit.app.engine

import com.rawedit.core.model.AnimationLane
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.BookmarkMarker
import com.rawedit.core.model.InterpolationType
import com.rawedit.core.model.Keyframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyframeSolverTest {
    @Test
    fun `interpolates linear and bezier keyframes accurately`() {
        val lane = AnimationLane(
            propertyKey = "transform.x",
            label = "Pos X",
            keyframes = listOf(
                Keyframe("1", 0L, 0f, InterpolationType.LINEAR, BezierHandles.LINEAR),
                Keyframe("2", 1000L, 100f, InterpolationType.HOLD, BezierHandles.LINEAR),
                Keyframe("3", 2000L, 200f, InterpolationType.LINEAR, BezierHandles.LINEAR)
            )
        )
        assertEquals(50f, KeyframeSolver.evaluateLane(lane, 500L, 0f), 0.1f)
        assertEquals(100f, KeyframeSolver.evaluateLane(lane, 1500L, 0f), 0.1f)
        assertEquals(200f, KeyframeSolver.evaluateLane(lane, 2500L, 0f), 0.1f)
    }

    @Test
    fun `evaluates wiggle and marker expressions`() {
        val wiggled = KeyframeSolver.evaluateExpression("wiggle(3, 25)", 100f, 333L)
        assertTrue(wiggled in 75f..125f)

        val mTime = KeyframeSolver.evaluateExpression(
            "marker.key(\"Beat Hit\")",
            0f,
            0L,
            listOf(BookmarkMarker("m1", 2400L, "Beat Hit"))
        )
        assertEquals(2.4f, mTime, 0.01f)
    }
}
