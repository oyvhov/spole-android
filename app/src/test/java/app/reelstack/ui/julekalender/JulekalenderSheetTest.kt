package app.reelstack.ui.julekalender

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.ReelstackUiState
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The sheet around the page: it asks for the calendars, and says so when the one it wants is not there. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class JulekalenderSheetTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun aMissingCalendarOffersAnotherTry() {
        val loads = mutableListOf<Boolean>()
        rule.setContent {
            ReelstackTheme {
                JulekalenderSheetContent(ReelstackUiState(), "JELLYFIN:none:1", TestDate, { loads += it }, {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Fekk ikkje henta lukene").assertExists()
        rule.onNodeWithText("Prøv igjen").performClick()
        rule.waitForIdle()
        assertEquals(listOf(false, true), loads)
    }

    @Test fun aLoadingCalendarShowsNoErrorYet() {
        rule.setContent {
            ReelstackTheme {
                JulekalenderSheetContent(ReelstackUiState(julekalenderLoading = true), "JELLYFIN:none:1", TestDate, {}, {})
            }
        }
        rule.onNodeWithTag("julekalender-pending").assertExists()
        rule.onNodeWithText("Fekk ikkje henta lukene").assertDoesNotExist()
    }

    @Test fun aKnownCalendarShowsItsPage() {
        val calendar = testCalendar()
        val otherSeries = testCalendar(seriesId = "another-series")
        val otherServer = calendar.copy(key = calendar.key.copy(source = ServiceKind.EMBY, season = 2))
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderSheetContent(ReelstackUiState(julekalendrar = listOf(calendar, otherSeries, otherServer)),
                        calendar.key.id, TestDate, {}, {})
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("luke-7").assertExists()
        rule.onNodeWithText("Sesong", substring = true).assertDoesNotExist()
        rule.onNodeWithText("1999").assertIsDisplayed()
    }

    @Test fun headerIdentifiesTheSelectedSeasonOfAMultiSeasonCalendar() {
        val first = testCalendar(title = "Snøfall").copy(year = 2016)
        val second = first.copy(key = first.key.copy(season = 2), year = 2023)
        val selected = mutableStateOf(first.key)
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderSheetContent(ReelstackUiState(julekalendrar = listOf(second, first)),
                        selected.value.id, TestDate, {}, {})
                }
            }
        }
        rule.onNodeWithText("Sesong 1 av 2 · 2016").assertIsDisplayed()
        rule.runOnIdle { selected.value = second.key }
        rule.onNodeWithText("Sesong 2 av 2 · 2023").assertIsDisplayed()
    }

    @Test fun aLoneLaterSeasonShowsItsYearWhenAvailableAtLargeType() {
        val first = testCalendar(title = "Asbjørns julekalender")
        val year = mutableStateOf<Int?>(null)
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                    val second = first.copy(key = first.key.copy(season = 2), year = year.value)
                    JulekalenderSheetContent(ReelstackUiState(julekalendrar = listOf(second)), second.key.id, TestDate, {}, {})
                }
            }
        }
        rule.onNodeWithText("Sesong 2").assertIsDisplayed()
        rule.runOnIdle { year.value = 2024 }
        rule.onNodeWithText("Sesong 2 · 2024").assertIsDisplayed()
    }

    @Test fun yearNumberedSeasonsKeepTheirLibraryNumbers() {
        val calendar = testCalendar()
        val first = calendar.copy(key = calendar.key.copy(season = 2016), year = 2016)
        val second = calendar.copy(key = calendar.key.copy(season = 2023), year = 2023)
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderSheetContent(ReelstackUiState(isKidMode = true, julekalendrar = listOf(first, second)),
                        second.key.id, TestDate, {}, {})
                }
            }
        }
        rule.onNodeWithText("Sesong 2023").assertIsDisplayed()
    }

    @Test fun aKidSessionWithoutTheLinkedCalendarShowsNotFoundAndNoDoors() {
        val other = testCalendar()
        rule.setContent {
            ReelstackTheme {
                JulekalenderSheetContent(ReelstackUiState(isKidMode = true, julekalendrar = listOf(other)),
                    "JELLYFIN:hidden-from-kids:1", TestDate, {}, {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Fekk ikkje henta lukene").assertExists()
        rule.onNodeWithTag("luke-7").assertDoesNotExist()
    }
}
