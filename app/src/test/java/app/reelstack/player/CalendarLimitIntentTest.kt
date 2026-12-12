package app.reelstack.player

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = app.reelstack.SheetTestApplication::class)
class CalendarLimitIntentTest {
    private fun opened(lockedDoors: Map<String, Int>): Intent {
        var sent: Intent? = null
        val context = object : ContextWrapper(ApplicationProvider.getApplicationContext<Context>()) {
            override fun startActivity(intent: Intent, options: Bundle?) { sent = intent }
        }
        JellyfinPlayerActivity.open(context, "1364185", calendarSeriesId = "1651", calendarSeason = 2,
            calendarMaxEpisode = 5, calendarTheme = "sno", calendarLockedDoors = lockedDoors)
        return requireNotNull(sent)
    }

    @Test fun theLockedDoorsReachThePlayer() {
        val limit = JellyfinPlayerActivity.calendarLimitOf(opened(mapOf("1364186" to 6, "1364187" to 7)))
        assertEquals(CalendarLimit("1651", 2, 5, "sno", mapOf("1364186" to 6, "1364187" to 7)), limit)
    }

    @Test fun withoutLockedDoorsTheNumbersStillLimit() {
        assertEquals(CalendarLimit("1651", 2, 5, "sno"), JellyfinPlayerActivity.calendarLimitOf(opened(emptyMap())))
    }
}
