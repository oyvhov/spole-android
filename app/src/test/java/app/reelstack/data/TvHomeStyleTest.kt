package app.reelstack.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.Personalization
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.TvHomeStyle
import app.reelstack.data.repository.AppPreferencesRepository
import app.reelstack.ui.components.canvasPreview
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = app.reelstack.SheetTestApplication::class)
class TvHomeStyleTest {
    @Test fun theCanvasIsTheFrontPageUntilTheFeaturedTitleIsChosen() {
        assertEquals(TvHomeStyle.CANVAS, Personalization().tvHomeStyle)
        assertEquals(TvHomeStyle.CANVAS, TvHomeStyle.decode(null))
        assertEquals(TvHomeStyle.CANVAS, TvHomeStyle.decode("unknown"))
        assertEquals(TvHomeStyle.HERO, TvHomeStyle.decode("HERO"))
    }

    @Test fun theChoiceSurvivesRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("reelstack_preferences", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val repository = AppPreferencesRepository(context)
        assertEquals(TvHomeStyle.CANVAS, repository.personalization.tvHomeStyle)
        repository.personalization = repository.personalization.copy(tvHomeStyle = TvHomeStyle.HERO)
        assertEquals("HERO", prefs.getString("tv_home_style", null))
        assertEquals(TvHomeStyle.HERO, AppPreferencesRepository(context).personalization.tvHomeStyle)
    }

    @Test fun theCanvasTellsAnEpisodeByItsSeriesNumbersAndName() {
        val episode = LibraryMedia(id = "e", title = "Kystvakta", subtitle = "S2 - E4 · Stille vatn", artworkRes = 7,
            source = ServiceKind.JELLYFIN, overview = " Eit skip er borte. ", season = 2, episode = 4, mediaType = "Episode")
        val preview = episode.canvasPreview(action = "Hald fram", options = true)
        assertEquals("Kystvakta", preview.title)
        assertEquals("S2 - E4 · Stille vatn", preview.line)
        assertEquals("Eit skip er borte.", preview.overview)
        assertEquals(7, preview.artworkRes)
        assertSame(episode, preview.media)
        assertEquals("Hald fram", preview.action)
        assertTrue(preview.options)
    }

    @Test fun aFilmHasNoEpisodeLineOfItsOwnMaking() {
        val film = LibraryMedia(id = "f", title = "Nordlys", subtitle = "2025", artworkRes = 0, source = ServiceKind.EMBY,
            mediaType = "Movie", facts = listOf("2025", "1t 48m"))
        assertEquals("", film.canvasPreview(action = "Opne", options = false).line)
    }
}
