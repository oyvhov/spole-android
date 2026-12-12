package app.reelstack.data.network

import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.repository.LibraryFeedUpdate
import app.reelstack.data.repository.MediaSyncRepository
import java.time.LocalDate
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The release walk reads a whole film library page by page. On a slow server that took ten
 * seconds, and every row from that server waited for it. The rows must not.
 */
class FeedEarlyRowsTest {
    private val connection = ServiceConnection(ServiceKind.JELLYFIN, "Media", "https://media.example", "token", userId = "media-user")

    /** Holds every page of the release walk until [rowsDelivered] opens, or two seconds pass. */
    private class SlowWalk : JsonHttpTransport {
        val urls: MutableList<String> = Collections.synchronizedList(mutableListOf())
        val rowsDelivered = CountDownLatch(1)
        @Volatile var walkSawRows: Boolean? = null
        override val supportsConcurrentCalls: Boolean get() = true
        override fun get(url: String, headers: Map<String, String>): HttpResponse {
            urls += url
            if ("SortBy=DateCreated" in url && "Limit=100" in url) {
                if (walkSawRows == null) walkSawRows = rowsDelivered.await(2, TimeUnit.SECONDS)
                return HttpResponse(200, """{"Items":[]}""")
            }
            return HttpResponse(200, when {
                url.endsWith("Users/Me") || url.endsWith("Users/media-user") ->
                    """{"Id":"media-user","Name":"Person","Policy":{"IsAdministrator":false}}"""
                "/Views" in url || "/UserViews" in url -> """{"Items":[{"Id":"films","Name":"Filmar","CollectionType":"movies"}]}"""
                "Resume" in url -> """{"Items":[{"Id":"half","Name":"Halvveges","Type":"Movie","UserData":{"PlayedPercentage":40}}]}"""
                else -> """{"Items":[]}"""
            })
        }
        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse = error("Read-only test")
    }

    @Test fun rowsArriveBeforeTheReleaseWalkEnds() {
        val transport = SlowWalk()
        val early = mutableListOf<MediaServerFeed>()
        val feed = MediaServerClient(transport).feed(connection, app.reelstack.data.model.ViewerAccess(false, emptyMap()),
            onRows = { rows -> early += rows; transport.rowsDelivered.countDown() })
        assertEquals(true, transport.walkSawRows)
        assertEquals("half", early.single().resume.single().id)
        assertEquals("half", feed.resume.single().id)
    }

    @Test fun homeGetsTheLibraryRowsBeforeTheReleaseWalkEnds() = runBlocking {
        val transport = SlowWalk()
        val updates = Collections.synchronizedList(mutableListOf<LibraryFeedUpdate>())
        val repo = MediaSyncRepository(
            mediaServerClient = MediaServerClient(transport), calendarClient = PersonalCalendarClient(transport),
            seerrServiceClient = SeerrServiceClient(transport),
            recommendationsClient = RecommendationsClient(transport, "https://feed.example/items"),
            accountProfileClient = AccountProfileClient(transport = transport),
            seerrReleaseClient = SeerrReleaseClient(transport),
        )
        repo.refresh(listOf(connection), includeRecommendations = false,
            onLibraryReady = { update -> updates += update; transport.rowsDelivered.countDown() })
        assertEquals(true, transport.walkSawRows)
        assertEquals(1, updates.first().resume.size)
        assertEquals(1, updates.size)
    }

    /**
     * An administrator's Jellyfin rows waited for Seerr to confirm whose they are. Seerr was seldom
     * done when the fetch started, so those rows always waited for the whole refresh. It is decided
     * when the rows are in now, by the same rule.
     */
    @Test fun anAdministratorsRowsComeEarlyOnceSeerrHasAnsweredMeanwhile() = runBlocking {
        val rowsAsked = CountDownLatch(1)
        val seerrAnswered = CountDownLatch(1)
        val transport = object : JsonHttpTransport {
            val walk = SlowWalk()
            override val supportsConcurrentCalls: Boolean get() = true
            override fun get(url: String, headers: Map<String, String>): HttpResponse = when {
                "auth/me" in url -> {
                    rowsAsked.await(2, TimeUnit.SECONDS)
                    HttpResponse(200, """{"id":7,"displayName":"Person","jellyfinUserId":"media-user","permissions":2}""")
                        .also { seerrAnswered.countDown() }
                }
                url.endsWith("Users/Me") || url.endsWith("Users/media-user") ->
                    HttpResponse(200, """{"Id":"media-user","Name":"Person","Policy":{"IsAdministrator":true}}""")
                "Resume" in url -> {
                    rowsAsked.countDown()
                    seerrAnswered.await(2, TimeUnit.SECONDS); Thread.sleep(150)
                    walk.get(url, headers)
                }
                "Seerr" in url || "seerr.example" in url -> HttpResponse(200, """{"results":[]}""")
                else -> walk.get(url, headers)
            }
            override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse = error("Read-only test")
        }
        val updates = Collections.synchronizedList(mutableListOf<LibraryFeedUpdate>())
        val repo = MediaSyncRepository(
            mediaServerClient = MediaServerClient(transport), calendarClient = PersonalCalendarClient(transport),
            seerrServiceClient = SeerrServiceClient(transport),
            recommendationsClient = RecommendationsClient(transport, "https://feed.example/items"),
            accountProfileClient = AccountProfileClient(transport = transport),
            seerrReleaseClient = SeerrReleaseClient(transport),
        )
        repo.refresh(listOf(connection,
            ServiceConnection(ServiceKind.SEERR, "Seerr", "https://seerr.example", "key", userId = "7")),
            includeRecommendations = false,
            onLibraryReady = { update -> updates += update; transport.walk.rowsDelivered.countDown() })
        assertEquals(true, transport.walk.walkSawRows)
        assertEquals(1, updates.first().resume.size)
    }

    @Test fun theFilmWalkOnlyAsksForFilmsFromTheLastYearAndAHalf() {
        val transport = SlowWalk()
        transport.rowsDelivered.countDown()
        MediaServerClient(transport).feed(connection, app.reelstack.data.model.ViewerAccess(false, emptyMap()))
        val walk = transport.urls.filter { "SortBy=DateCreated" in it && "Limit=100" in it && "IncludeItemTypes=Movie" in it }
        assertTrue(transport.urls.toString(), walk.isNotEmpty())
        val floor = LocalDate.now().minusMonths(18)
        assertTrue(walk.toString(), walk.all { "MinPremiereDate=$floor" in it })
    }
}
