package app.reelstack.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assert
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.R
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The end of a calendar door: tomorrow's door in the calendar's colours instead of «Season complete». */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class CalendarDoorCardTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun ended(stop: CalendarStop?) = rule.setContent { ReelstackTheme {
        PlayerScreen(PlayerScreenState(busy = false, ended = true, positionMs = 1_200_000, durationMs = 1_200_000,
            season = 1, episode = 1, nextEpisodeResolved = true, calendarStop = stop),
            null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, isTelevision = true)
    } }

    @Test fun aLockedNextDoorSaysWhenItOpens() {
        ended(CalendarStop(2, 1, "blafjell"))
        rule.onNodeWithTag("player-calendar-next-door").assertIsDisplayed()
        rule.onNodeWithTag("player-series-finished").assertDoesNotExist()
        rule.onNodeWithTag("player-calendar-next-door").assert(hasAnyDescendant(hasText(rule.activity.getString(R.string.player_calendar_door_tomorrow, 2))))
        rule.onNodeWithTag("player-calendar-close").assert(hasText(rule.activity.getString(R.string.player_return_to_calendar)))
    }

    @Test fun aDoorFurtherAwayCountsTheDays() {
        ended(CalendarStop(10, 3, "sno"))
        rule.onNodeWithTag("player-calendar-next-door").assert(hasAnyDescendant(hasText(
            rule.activity.resources.getQuantityString(R.plurals.player_calendar_door_in_days, 3, 10, 3))))
    }

    @Test fun theLastDoorWishesAMerryChristmas() {
        ended(CalendarStop(null, 0, "blafjell"))
        rule.onNodeWithTag("player-calendar-end").assert(hasAnyDescendant(hasText(rule.activity.getString(R.string.player_calendar_merry_christmas))))
    }

    @Test fun withoutACalendarTheSeasonEndsAsBefore() {
        ended(null)
        rule.onNodeWithTag("player-series-finished").assertIsDisplayed()
    }
}
