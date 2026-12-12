package app.reelstack.ui.julekalender

import coil3.network.httpHeaders
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderThemes
import app.reelstack.data.julekalender.LukeState
import app.reelstack.data.model.LibraryMedia
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The calendar page on a television: where focus starts, how the remote walks the doors, and what a press does. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class JulekalenderPageTvTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val played = mutableListOf<LibraryMedia>()

    private fun page(calendar: Julekalender = testCalendar(), kids: Boolean = false, motion: Boolean = false) {
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides motion) {
                    JulekalenderPage(calendar, TestDate, kids, onPlay = { played += it }, onBack = {})
                }
            }
        }
        if (motion) {
            repeat(20) { rule.mainClock.advanceTimeBy(50) }
        } else {
            rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("luke-7").assertIsFocused() }.isSuccess }
        }
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun longPress() {
        rule.onRoot().performKeyInput { keyDown(Key.DirectionCenter); advanceEventTime(1_000); keyUp(Key.DirectionCenter) }
        rule.waitForIdle()
    }

    @Test fun pageShowsLogoWhenThereIsOne() {
        page(testCalendar(logoUrl = "http://localhost/Items/s/Images/Logo"))
        rule.onNodeWithTag("julekalender-logo").assertExists()
    }

    @Test fun pageFallsBackToTitle() {
        page(testCalendar())
        rule.onNodeWithTag("julekalender-logo").assertDoesNotExist()
        rule.onNodeWithText("Jul i Test").assertExists()
    }

    @Test fun focusStartsOnTodaysDoor() {
        page()
        rule.onNodeWithTag("luke-7").assertIsFocused()
        rule.onNodeWithTag("julekalender-info").assertExists()
        rule.onNodeWithText("I DAG").assertExists()
        rule.onNodeWithText("Luke 7").assertExists()
    }

    @Test fun infoShowsTheEpisodesOwnTextNotItsNumber() {
        val plain = testCalendar()
        val doors = plain.doors.map { if (it.number == 7) it.copy(episode = it.episode!!.copy(title = "Snerk kjem", overview = "Snerk har samla ridderane.")) else it }
        page(plain.copy(doors = doors))
        rule.onNodeWithText("Snerk kjem").assertExists()
        rule.onNodeWithText("LUKE 7 · I DAG").assertExists()
        rule.onNodeWithText("Snerk har samla ridderane.").assertExists()
        // A title made from the number says nothing the door does not.
        assertTrue(isNumberTitle("Episode 7"))
        assertTrue(isNumberTitle("Luke 12"))
        assertTrue(!isNumberTitle("Snerk kjem"))
    }

    @Test fun aStartedDoorIsMarkedAndSaysWhatIsLeft() {
        page(testCalendar(halfWatched = 7))
        rule.onNodeWithTag("luke-started", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("I DAG").assertExists()
        rule.onNodeWithText("Luke 7").assertExists()
        rule.onNodeWithText("14 min att").assertExists()
    }

    @Test fun placeholderTitlesAndSummariesLeaveRoomForTheRunningTime() {
        val cal = testCalendar()
        val doors = cal.doors.map { door ->
            if (door.number == 7) door.copy(episode = door.episode!!.copy(title = " tBd ", overview = " TBA ")) else door
        }
        page(cal.copy(doors = doors))
        rule.onNodeWithText("Luke 7").assertIsDisplayed()
        rule.onNodeWithTag("julekalender-about").assertDoesNotExist()
        rule.onNodeWithText("24 min").assertIsDisplayed()
    }

    @Test fun waitingDoorsHaveAReadyCount() {
        page(testCalendar(opened = 3))
        rule.onNodeWithText("4 luker klare").assertIsDisplayed()
        press(Key.DirectionRight)
        rule.onNodeWithText("4 luker klare").assertIsDisplayed()
    }

    @Test fun caughtUpShowsTomorrowAndTodaysMarkStaysOnTheOpenedDoor() {
        page(testCalendar(opened = 7))
        rule.onNodeWithText("7 av 24 opna · Ny i morgon").assertIsDisplayed()
        press(Key.DirectionLeft)
        rule.onNodeWithTag("luke-6").assertIsFocused()
        rule.onNodeWithTag("luke-7").assert(hasStateDescription("I dag"))
        rule.onAllNodes(hasStateDescription("I dag")).assertCountEquals(1)
    }

    @Test fun aMissingTomorrowShowsJustHowManyDoorsWereOpened() {
        val cal = testCalendar(opened = 7)
        page(cal.copy(doors = cal.doors.map {
            if (it.number == 8) it.copy(episode = null, state = LukeState.MISSING) else it
        }))
        rule.onNodeWithText("7 av 24 opna").assertIsDisplayed()
        rule.onNodeWithText("Ny i morgon", substring = true).assertDoesNotExist()
    }

    @Test fun largeTypeShowsTheWholeCaughtUpStatus() {
        val calendar = testCalendar(opened = 7)
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f),
                    LocalMotionEnabled provides false) {
                    JulekalenderPage(calendar, TestDate, false, onPlay = {}, onBack = {})
                }
            }
        }
        val status = rule.onNodeWithText("7 av 24 opna · Ny i morgon")
        status.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        status.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertTrue("The whole status must fit at double text size", !layout.hasVisualOverflow)
        assertEquals(layout.layoutInput.text.length, layout.getLineEnd(layout.lineCount - 1))
    }

    @Test fun focusStartsOnTodayWhenThereIsOne() {
        // 7 December, nothing opened: the first door that is ready is 1, but today's is 7.
        page(testCalendar(opened = 0))
        rule.onNodeWithTag("luke-7").assertIsFocused()
        rule.onNodeWithText("I DAG").assertExists()
        rule.onNodeWithText("Luke 7").assertExists()
    }

    @Test fun startFocusAsksForTheTargetEvenWhenAnotherDoorHasFocus() = kotlinx.coroutines.test.runTest {
        // The system has put focus on door 1 and the first requests fail: every request must still be for 7.
        val asked = mutableListOf<Int>()
        var clock = 0L
        landStartFocus(7, { n -> asked += n; asked.size >= 4 }, { 1 }, { false }) { clock += 16_000_000L; clock }
        assertEquals(7, asked.first())
        assertTrue("asked for 7 only", asked.all { it == 7 })
        val moved = mutableListOf<Int>()
        landStartFocus(7, { n -> moved += n; false }, { 1 }, { true }) { clock += 16_000_000L; clock }
        assertTrue("a user who has moved is left alone", moved.isEmpty())
    }

    @Test fun startFocusTakesTheTargetBackFromALateJumpToDoorOne() = kotlinx.coroutines.test.runTest {
        // The request lands, then the window gains focus and the system focuses door 1: ask again.
        var focus = 7
        val asked = mutableListOf<Int>()
        var clock = 0L
        var frame = 0
        landStartFocus(7, { n -> asked += n; focus = n; true }, { focus }, { false }) {
            clock += 16_000_000L
            if (++frame == 5) focus = 1
            clock
        }
        assertEquals("asked again after the jump", 2, asked.size)
        assertEquals(7, focus)
    }

    @Test fun theStartTargetIsNeverTheDoorThatHappensToHaveFocus() {
        // Door 1 took focus in the first frame, so focusedNumber is 1; the target must still be today's door.
        assertEquals(7, startFocusTarget(returnDoor = 0, startNumber = 7))
        assertEquals(9, startFocusTarget(returnDoor = 9, startNumber = 7))
    }

    @Test fun dialogsDefaultFocusOnDoorOneInTheFirstFrameDoesNotBecomeTheTarget() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(opened = 0), TestDate, false, onPlay = {}, onBack = {})
                }
            }
        }
        // As in the dialog: door 1 has focus (and so focusedNumber = 1) before the start-focus effect runs.
        rule.onNodeWithTag("luke-1").requestFocus()
        fun today() = runCatching { rule.onNodeWithTag("luke-7").assertIsFocused() }.isSuccess
        var guard = 0
        while (!today() && guard++ < 100) rule.mainClock.advanceTimeBy(16)
        assertTrue("focus ends on today's door", today())
    }

    @Test fun focusReturnsToTodayAfterALateJumpToDoorOne() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(opened = 0), TestDate, false, onPlay = {}, onBack = {})
                }
            }
        }
        fun today() = runCatching { rule.onNodeWithTag("luke-7").assertIsFocused() }.isSuccess
        var guard = 0
        while (!today() && guard++ < 100) rule.mainClock.advanceTimeBy(16)
        assertTrue("focus lands on today's door", today())
        // The window gains focus a little later and the first door is focused: the page takes it back.
        rule.onNodeWithTag("luke-1").requestFocus()
        guard = 0
        while (!today() && guard++ < 20) rule.mainClock.advanceTimeBy(16)
        assertTrue("focus is back on today's door", today())
    }

    @Test fun theOkThatOpenedThePageDoesNotCancelTheStartFocus() {
        fun key(action: Int, code: Int) = androidx.compose.ui.input.key.KeyEvent(android.view.KeyEvent(action, code))
        assertTrue(key(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT).isDirectionKeyDown())
        assertTrue(!key(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_LEFT).isDirectionKeyDown())
        assertTrue(!key(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER).isDirectionKeyDown())
        assertTrue(!key(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BACK).isDirectionKeyDown())
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(opened = 0), TestDate, false, onPlay = {}, onBack = {})
                }
            }
        }
        // The key-up of the OK that opened the page arrives while the page is still starting.
        rule.onRoot().performKeyInput { keyDown(Key.DirectionCenter); keyUp(Key.DirectionCenter) }
        rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("luke-7").assertIsFocused() }.isSuccess }
    }

    @Test fun restingOnADoorPrefetchesButSteppingPastDoesNot() {
        val asked = mutableListOf<coil3.request.ImageRequest>()
        val before = walkImageEnqueue
        walkImageEnqueue = { _, request -> asked += request }
        try {
            val base = testCalendar(opened = 0)
            page(base.copy(doors = base.doors.map { it.copy(episode = it.episode?.copy(thumbnailUrl = "http://localhost/i/${it.number}")) }))
            rule.mainClock.autoAdvance = false
            val before = asked.size
            press(Key.DirectionLeft)
            press(Key.DirectionLeft)
            rule.mainClock.advanceTimeBy(WalkRestMs / 2)
            assertTrue("nothing is fetched while focus is moving", asked.size == before)
            rule.mainClock.advanceTimeBy(WalkRestMs)
            assertTrue(asked.drop(before).any { it.data.toString().endsWith("/5") })
            assertTrue("door 6 was only passed", asked.drop(before).none { it.data.toString().endsWith("/6") })
        } finally {
            walkImageEnqueue = before
        }
    }

    @Test fun todaysMarkStaysOnItsDoorWhenFocusMoves() {
        page()
        press(Key.DirectionLeft)
        rule.onNodeWithTag("luke-6").assertIsFocused()
        rule.onNodeWithTag("luke-7").assert(hasStateDescription("I dag"))
        rule.onAllNodes(hasStateDescription("I dag")).assertCountEquals(1)
    }

    @Test fun lockedPaperScreensTheBackdropAndItsNumberKeepsContrast() {
        val background = mutableStateOf(Color.Black)
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    Box(Modifier.width(80.dp).height(110.dp).background(background.value)) {
                        LukeDoor(testCalendar().doors[8], JulekalenderThemes.byKey("blafjell"), focused = false, today = false)
                    }
                }
            }
        }
        val bounds = rule.onNodeWithTag("luke-9").fetchSemanticsNode().boundsInRoot
        fun paperAndInk() = rule.runOnIdle {
            val image = app.reelstack.ui.drawnContent(rule.activity)
            fun pixel(x: Float, y: Float) = image.getPixel((bounds.left + x * bounds.width).toInt(), (bounds.top + y * bounds.height).toInt())
            val paper = pixel(0.20f, 0.5f)
            val darkest = (35..65).flatMap { x -> (35..65).map { y -> pixel(x / 100f, y / 100f) } }
                .minBy(ColorUtils::calculateLuminance)
            image.recycle()
            paper to darkest
        }
        val dark = paperAndInk()
        rule.runOnIdle { background.value = Color.White }
        val light = paperAndInk()
        assertTrue("The backdrop must not show through the paper by more than 10%",
            android.graphics.Color.red(light.first) - android.graphics.Color.red(dark.first) in 0..26)
        for ((paper, ink) in listOf(dark, light)) {
            assertTrue("The locked number must read on either backdrop", ColorUtils.calculateContrast(ink, paper) >= 4.5)
        }
    }

    @Test fun rightAndDownWalkInStrictOrder() {
        page()
        press(Key.DirectionRight)
        rule.onNodeWithTag("luke-8").assertIsFocused()
        press(Key.DirectionDown)
        rule.onNodeWithTag("luke-14").assertIsFocused()
        press(Key.DirectionLeft)
        rule.onNodeWithTag("luke-13").assertIsFocused()
        press(Key.DirectionLeft)
        rule.onNodeWithTag("luke-12").assertIsFocused()
        press(Key.DirectionUp)
        rule.onNodeWithTag("luke-6").assertIsFocused()
    }

    @Test fun lockedHeadlinesAreShortAndStayOnOneLine() {
        page()
        // 7 December: door 8 is tomorrow, door 12 in 5 days, door 24 in 17.
        press(Key.DirectionRight)
        rule.onNodeWithText("I MORGON").assertExists()
        repeat(4) { press(Key.DirectionRight) }
        rule.onNodeWithText("OM 5 DAGAR").assertExists()
        val oneLine = 28f * 1.2f * 2f * 1.5f // sp x line height x density (xhdpi) x some slack
        val height = rule.onNodeWithText("OM 5 DAGAR").fetchSemanticsNode().boundsInRoot.height
        assertTrue("one line, not two ($height px)", height < oneLine)
    }

    @Test fun lockedDoorShakesAndSaysWhen() {
        page()
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        rule.onNodeWithTag("luke-9").assertIsFocused()
        press(Key.DirectionCenter)
        rule.onNodeWithText("Luke 9 opnar seg om 2 dagar").assertExists()
        assertTrue(played.isEmpty())
    }

    @Test fun missingDoorSaysItIsNotThere() {
        val calendar = testCalendar().let { c ->
            c.copy(doors = c.doors.map { if (it.number == 6) it.copy(episode = null, state = LukeState.MISSING) else it })
        }
        page(calendar)
        press(Key.DirectionLeft)
        rule.onNodeWithTag("luke-6").assertIsFocused()
        press(Key.DirectionCenter)
        rule.onNodeWithTag("julekalender-message").assertExists()
        assertTrue(played.isEmpty())
    }

    @Test fun longPressOpensAnywayForAdults() {
        page()
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        longPress()
        // The door's menu, opened on release, offers to open it early.
        rule.onNodeWithTag("luke-menu-open").assertExists()
        rule.onNodeWithText("Opne likevel").performClick()
        rule.waitUntil(3_000) { played.isNotEmpty() }
        assertEquals("ep9", played.single().id)
    }

    @Test fun kidsNeverGetTheChoiceToOpenEarly() {
        page(kids = true)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        longPress()
        rule.onNodeWithText("Opne likevel").assertDoesNotExist()
        assertTrue(played.isEmpty())
    }

    @Test fun halfWatchedDoorResumes() {
        page(testCalendar(halfWatched = 7))
        press(Key.DirectionCenter)
        rule.waitUntil(3_000) { played.isNotEmpty() }
        val episode = played.single()
        assertEquals("ep7", episode.id)
        // The page hands the episode on as the server knows it, half watched. Asking the player to
        // start from the beginning is the caller's doing and is never done here.
        assertEquals(0.4f, episode.progress)
    }

    @Test fun theWalkIntoTheDoorEndsWithThePlayerAsked() {
        // The scene and today's door never stop moving, so the clock is driven by hand.
        rule.mainClock.autoAdvance = false
        page(motion = true)
        rule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.mainClock.advanceTimeBy(300)
        assertTrue("the player is not asked for before the picture fills the screen", played.isEmpty())
        rule.mainClock.advanceTimeBy(1_600)
        assertEquals("ep7", played.single().id)
    }

    @Test fun everyDoorStyleDraws() {
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    Column {
                        JulekalenderThemes.all.forEach { theme ->
                            Row {
                                LukeDoor(testCalendar().doors[3], theme, focused = false, today = false, modifier = Modifier.width(48.dp).height(48.dp))
                                LukeDoor(testCalendar().doors[10], theme, focused = true, today = true, modifier = Modifier.width(48.dp).height(48.dp))
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }
}
