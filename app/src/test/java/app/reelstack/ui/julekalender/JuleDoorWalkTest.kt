package app.reelstack.ui.julekalender

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The walk into a door: how it moves from frame to frame, on a 60 Hz screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class JuleDoorWalkTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun walkInHasNoJump() {
        val walk = DoorWalk()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LaunchedEffect(Unit) { walk.walkIn(7, Rect(100f, 100f, 200f, 250f), 0f, motion = true) }
        }
        val scales = ArrayList<Float>()
        val angles = ArrayList<Float>()
        repeat(80) {
            rule.mainClock.advanceTimeBy(16)
            scales += walk.sceneScale
            angles += walk.angle.value
        }
        for (i in 1 until scales.size) assertTrue("the scene never shrinks (frame $i)", scales[i] >= scales[i - 1])
        val growing = (1 until scales.size).count { scales[it] > scales[it - 1] }
        assertTrue("at least 20 frames of growth, got $growing", growing >= 20)
        val biggestStep = (1 until scales.size).maxOf { scales[it] - scales[it - 1] }
        assertTrue("no frame jumps: the biggest step is $biggestStep of ${ScenePush}", biggestStep < ScenePush * 0.12f)
        assertEquals(1f + ScenePush, scales.last(), 0.001f)
        // The leaf passes the fully open angle and settles: it swings, and does not jump either.
        assertTrue(angles.min() <= WideOpenDegrees + 0.5f)
    }

    @Test fun theWayBackStartsFullScreenAndShrinksIntoTheDoor() {
        val walk = DoorWalk()
        walk.door = 7
        walk.bounds = Rect(100f, 100f, 200f, 250f)
        walk.showing = true
        walk.zoom.set(1f)
        walk.angle.set(WideOpenDegrees)
        rule.mainClock.autoAdvance = false
        rule.setContent { LaunchedEffect(Unit) { walk.walkOut(true) } }
        // Before any frame has run: still the full-screen picture, not the settled page.
        assertEquals(1f, walk.zoom.value, 0f)
        assertTrue(walk.showing)
        val zooms = ArrayList<Float>()
        repeat(60) { rule.mainClock.advanceTimeBy(16); zooms += walk.zoom.value }
        for (i in 1 until zooms.size) assertTrue("the picture never grows on the way back (frame $i)", zooms[i] <= zooms[i - 1])
        assertTrue("at least 20 frames of shrinking", (1 until zooms.size).count { zooms[it] < zooms[it - 1] } >= 20)
        assertEquals(0f, zooms.last(), 0.001f)
        // The door swings shut and lets go: nothing is left ajar.
        assertEquals(0f, walk.angle.value, 0.001f)
        assertEquals(0, walk.door)
        assertTrue(!walk.showing && !walk.busy)
    }

    @Test fun walkInWithoutMotionMovesNothing() {
        val walk = DoorWalk()
        rule.setContent { LaunchedEffect(Unit) { walk.walkIn(7, Rect.Zero, 0f, motion = false) } }
        rule.waitForIdle()
        assertEquals(1f, walk.sceneScale, 0f)
        assertEquals(AjarDegrees, walk.angle.value, 0f)
    }

    @Test fun theCountryCodeIsNotPartOfTheName() {
        assertEquals("The Julekalender", app.reelstack.data.julekalender.stripCountryCode("The Julekalender (NO)"))
        assertEquals("Jul i Svingen", app.reelstack.data.julekalender.stripCountryCode("Jul i Svingen (SE) "))
        assertEquals("Julekongen (1999)", app.reelstack.data.julekalender.stripCountryCode("Julekongen (1999)"))
        assertEquals("Del 2 (IV)", app.reelstack.data.julekalender.stripCountryCode("Del 2 (IV)"))
        assertEquals("(NO)", app.reelstack.data.julekalender.stripCountryCode("(NO)"))
    }
}
