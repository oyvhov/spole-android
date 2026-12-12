package app.reelstack

import android.content.res.Configuration
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import app.reelstack.data.model.Personalization
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.*
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class TvNavigationIntegrationTest {
    @get:Rule val rule = createComposeRule()
    @Test fun appStartsCollapsedExpandsOnlyOnLeftAndCollapsesAfterSelection() = checkNavigation(false)
    @Test fun hiddenSidebarOpensFromLeftEdgeWithoutMovingContent() = checkNavigation(true)

    @Test fun aStoredTopMenuOpensAsTheSideMenuWithSearchAndProfile() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        org.junit.Assume.assumeTrue(context.getSystemService(android.app.UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION)
        val container = AppContainer(context)
        val oldOptions = container.preferencesRepository.personalization
        val oldOnboarding = container.preferencesRepository.onboardingCompleted
        val store = ViewModelStore()
        try {
            ServiceKind.entries.forEach(container.connectionRepository::delete)
            container.preferencesRepository.onboardingCompleted = true
            container.preferencesRepository.personalization = Personalization(tvMenuStyle = app.reelstack.data.model.TvMenuStyle.TOP_BAR)
            lateinit var model: ReelstackViewModel
            instrumentation.runOnMainSync { model = ReelstackViewModel(container); store.put("side-navigation-legacy", model) }
            rule.setContent {
                val mode = androidx.compose.ui.platform.LocalInputModeManager.current
                androidx.compose.runtime.SideEffect { mode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                ReelstackTheme { androidx.compose.foundation.layout.Box { ReelstackApp(model) } }
            }
            rule.mainClock.advanceTimeBy(1000)
            // The menu line across the top is retired: a television that had chosen it gets the side menu.
            rule.onNodeWithTag("tv-top-bar").assertDoesNotExist()
            rule.onNodeWithTag("side-navigation").assertWidthIsEqualTo(80.dp)
            rule.runOnIdle { assertEquals(app.reelstack.data.model.TvMenuStyle.SIDEBAR, container.preferencesRepository.personalization.tvMenuStyle) }
            // The side menu carries the profile and the search, so Home shows neither in its own corner.
            rule.onNodeWithTag("home-account").assertDoesNotExist()
            // Settings stands fixed above the profile, outside the list that scrolls: with a season's shelf and two
            // pinned libraries it was the row that fell under the edge of a real television.
            rule.onNode(hasTestTag("wide-tab-SETTINGS") and hasAnyAncestor(hasTestTag("sidebar-destinations"))).assertDoesNotExist()
            val settings = rule.onNodeWithTag("wide-tab-SETTINGS").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(settings.bottom <= rule.onNodeWithTag("wide-profile").getUnclippedBoundsInRoot().top)
            assertTrue(settings.top >= rule.onNodeWithTag("sidebar-destinations").getUnclippedBoundsInRoot().bottom)
            rule.onNodeWithTag("wide-profile").performClick()
            rule.onNodeWithTag("profile-menu").assertIsDisplayed()
            rule.runOnIdle { model.closeSheet() }
            rule.onNodeWithTag("wide-search").performClick()
            rule.runOnIdle { assertTrue(model.uiState.value.globalSearchOpen) }
            rule.onNodeWithTag("resume-card-resume-severance").assertDoesNotExist()
            saveTvReview("side-menu-search", rule.onRoot().captureToImage())
        } finally {
            instrumentation.runOnMainSync { store.clear() }
            container.preferencesRepository.personalization = oldOptions
            container.preferencesRepository.onboardingCompleted = oldOnboarding
        }
    }

    @Test fun theCanvasTellsAboutTheCardTheRemoteStandsOn() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        org.junit.Assume.assumeTrue(context.getSystemService(android.app.UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION)
        val container = AppContainer(context)
        val oldOptions = container.preferencesRepository.personalization
        val oldOnboarding = container.preferencesRepository.onboardingCompleted
        val store = ViewModelStore()
        try {
            ServiceKind.entries.forEach(container.connectionRepository::delete)
            container.preferencesRepository.onboardingCompleted = true
            container.preferencesRepository.personalization = Personalization()
            lateinit var model: ReelstackViewModel
            instrumentation.runOnMainSync { model = ReelstackViewModel(container); store.put("canvas", model) }
            rule.setContent {
                val mode = androidx.compose.ui.platform.LocalInputModeManager.current
                androidx.compose.runtime.SideEffect { mode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                ReelstackTheme { ReelstackApp(model) }
            }
            rule.mainClock.advanceTimeBy(1000)
            rule.waitForIdle()
            // No featured title of its own: the words above the rows are the card's.
            rule.onNodeWithTag("canvas-hero").assertExists()
            rule.onNodeWithTag("tablet-library-feature").assertDoesNotExist()
            rule.onNodeWithTag("resume-card-resume-severance")
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus) { it() }
                .assertIsFocused()
            rule.onNodeWithTag("canvas-title", useUnmergedTree = true).assertTextEquals("Severance")
            rule.onNodeWithTag("resume-card-resume-severance").performKeyInput { pressKey(Key.DirectionRight) }
            rule.onNodeWithTag("resume-card-resume-odyssey").assertIsFocused()
            rule.onNodeWithTag("canvas-title", useUnmergedTree = true).assertTextEquals("The Odyssey")
            // The rows start under the words, and the first one is whole.
            val words = rule.onNodeWithTag("canvas-words", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val card = rule.onNodeWithTag("resume-card-resume-odyssey").fetchSemanticsNode().boundsInRoot
            assertTrue("the card starts ${card.top} px down, above the words' end at ${words.bottom} px", card.top >= words.bottom)
            saveTvReview("canvas-home", rule.onRoot().captureToImage())
        } finally {
            instrumentation.runOnMainSync { store.clear() }
            container.preferencesRepository.personalization = oldOptions
            container.preferencesRepository.onboardingCompleted = oldOnboarding
        }
    }

    private fun checkNavigation(hidden: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        org.junit.Assume.assumeTrue(context.getSystemService(android.app.UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION)
        val container = AppContainer(context)
        val oldOptions = container.preferencesRepository.personalization
        val oldOnboarding = container.preferencesRepository.onboardingCompleted
        val store = ViewModelStore()
        try {
            ServiceKind.entries.forEach(container.connectionRepository::delete)
            container.preferencesRepository.onboardingCompleted = true
            container.preferencesRepository.personalization = Personalization(tvMenuStyle = if (hidden)
                app.reelstack.data.model.TvMenuStyle.HIDDEN_SIDEBAR else app.reelstack.data.model.TvMenuStyle.SIDEBAR)
            lateinit var model: ReelstackViewModel
            instrumentation.runOnMainSync { model = ReelstackViewModel(container); store.put("navigation", model) }
            rule.setContent {
                val mode = androidx.compose.ui.platform.LocalInputModeManager.current
                androidx.compose.runtime.SideEffect { mode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                ReelstackTheme { ReelstackApp(model) }
            }
            // Finish the app's delayed initial focus hand-off before navigating a specific card.
            rule.mainClock.advanceTimeBy(1000)
            rule.waitForIdle()
            rule.onNodeWithTag("side-navigation").assertWidthIsEqualTo(80.dp)
            rule.onNodeWithTag("wide-tab-HOME").assertIsNotFocused()
            rule.onNodeWithTag("sidebar-slot").assertWidthIsEqualTo(if (hidden) 0.dp else 80.dp)
            val before = rule.onNodeWithTag("home-feed").getUnclippedBoundsInRoot()
            rule.onNodeWithTag("resume-card-resume-severance")
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus) { it() }
                .assertIsFocused()
                .performKeyInput { pressKey(Key.DirectionRight) }
            rule.onNodeWithTag("resume-card-resume-odyssey").assertIsFocused()
                .performKeyInput { pressKey(Key.DirectionLeft) }
            rule.onNodeWithTag("resume-card-resume-severance").assertIsFocused()
            rule.onNodeWithTag("side-navigation").assertWidthIsEqualTo(80.dp)
            val railTabs = hasTestTag("wide-tab-HOME") or hasTestTag("wide-tab-LIBRARY") or
                hasTestTag("wide-tab-DISCOVER") or hasTestTag("wide-tab-SETTINGS")
            repeat(5) {
                if (rule.onAllNodes(railTabs and isFocused()).fetchSemanticsNodes().isEmpty())
                    rule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
            }
            rule.onNodeWithTag("side-navigation").assertWidthIsEqualTo(200.dp)
            assertEquals(before, rule.onNodeWithTag("home-feed").getUnclippedBoundsInRoot())
            rule.onNode(railTabs and isFocused()).assertExists()
            repeat(5) {
                if (rule.onAllNodes(hasTestTag("wide-tab-SETTINGS") and isFocused()).fetchSemanticsNodes().isEmpty())
                    rule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
            }
            rule.onNodeWithTag("wide-tab-SETTINGS").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
            rule.onNodeWithTag("side-navigation").assertWidthIsEqualTo(80.dp)
            rule.onNodeWithTag("wide-tab-SETTINGS").assertIsSelected().assertIsNotFocused()
            rule.runOnIdle { assertEquals(AppTab.SETTINGS, model.uiState.value.selectedTab) }
            repeat(5) {
                if (rule.onAllNodes(railTabs and isFocused()).fetchSemanticsNodes().isEmpty())
                    rule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionLeft) }
            }
            rule.onNodeWithTag("wide-tab-SETTINGS").assertIsFocused()
        } finally {
            instrumentation.runOnMainSync { store.clear() }
            container.preferencesRepository.personalization = oldOptions
            container.preferencesRepository.onboardingCompleted = oldOnboarding
        }
    }
}
