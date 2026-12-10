package io.github.slopcommunistcooperative.meowmos.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.geometry.Rect
import io.github.slopcommunistcooperative.meowmos.ui.util.BackgroundMotion
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundDefaults
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalSharedTransitionApi::class)
class SharedBackgroundMotionTest {
    @Test fun searchOpensQuicklyAndSlowsDownAlongAStraightLine() {
        val travel = searchTravel(BackgroundMotion.Open)
        assertTrue(travel[2] - travel[0] > travel[4] - travel[2])
        assertTrue(travel.zipWithNext().all { (from, to) -> from < to })
    }

    @Test fun searchReturnsWithSpringOvershootOnTheSameStraightLine() {
        val travel = searchTravel(BackgroundMotion.Return)
        assertTrue(travel.any { it > 1f })
        assertEquals(1f, travel.last(), 0f)
    }

    @Test fun returnColorStartsImmediatelyAndFinishesWithTheBounds() {
        val motion = BackgroundMotion.Return
        for (spec in listOf(SharedBackgroundDefaults.NewMemoSpec, SharedBackgroundDefaults.TopBarSpec)) {
            val animation = colorAnimation(motion, spec)
            assertEquals(motion.durationMillis(spec) * 1_000_000L, animation.durationNanos)
            assertTrue(animation.getValueFromNanos(16_000_000) > 0f)
            assertTrue(animation.getValueFromNanos(animation.durationNanos * 4 / 5) < 1f)
            assertEquals(1f, animation.getValueFromNanos(animation.durationNanos), 0f)
        }
    }

    @Test fun fabReturnRetainsVisibleColorChangeThroughTheLastQuarter() {
        val animation = colorAnimation(BackgroundMotion.Return, SharedBackgroundDefaults.NewMemoSpec)
        assertTrue(animation.getValueFromNanos(animation.durationNanos * 3 / 4) < 0.92f)
    }

    @Test fun searchReturnMakesColorChangeVisibleInTheFirstTenth() {
        val animation = colorAnimation(BackgroundMotion.Return, SharedBackgroundDefaults.TopBarSpec)
        assertTrue(animation.getValueFromNanos(animation.durationNanos / 10) > 0.25f)
    }

    @Test fun openColorStillFinishesInTheFirstFortyPercent() {
        val motion = BackgroundMotion.Open
        val animation = colorAnimation(motion)
        val end = motion.durationMillis() * 400_000L
        assertTrue(animation.getValueFromNanos(end / 2) in 0f..<1f)
        assertEquals(1f, animation.getValueFromNanos(end), 0f)
    }

    private fun colorAnimation(motion: BackgroundMotion, spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec) =
        TargetBasedAnimation(motion.colorTweenSpec(spec), Float.VectorConverter, 0f, 1f)

    private fun searchTravel(motion: BackgroundMotion): List<Float> {
        val start = Rect(10f, 20f, 50f, 60f)
        val end = Rect(100f, 140f, 240f, 200f)
        val spec = SharedBackgroundDefaults.TopBarSpec
        val animation = TargetBasedAnimation(
            motion.boundsTransform(spec).createAnimationSpec(start, end),
            Rect.VectorConverter,
            start,
            end,
        )
        val delta = end.center - start.center
        return (0..4).map { quarter ->
            val center = animation.getValueFromNanos(animation.durationNanos * quarter / 4).center
            val x = (center.x - start.center.x) / delta.x
            val y = (center.y - start.center.y) / delta.y
            assertEquals(x, y, 0.001f)
            x
        }
    }
}
