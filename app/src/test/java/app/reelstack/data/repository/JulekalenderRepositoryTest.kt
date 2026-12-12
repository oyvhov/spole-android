package app.reelstack.data.repository

import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.network.HttpResponse
import app.reelstack.data.network.JsonHttpTransport
import app.reelstack.data.network.MediaServerClient
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JulekalenderRepositoryTest {
    private val connection = ServiceConnection(ServiceKind.JELLYFIN, "Test", "https://media.example", "token", userId = "me")
    private val date = LocalDate.of(2026, 12, 5)
    private val zone = ZoneId.of("Europe/Oslo")

    private class Routed(val route: (String) -> HttpResponse) : JsonHttpTransport {
        override fun get(url: String, headers: Map<String, String>): HttpResponse = route(url)
        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse = error("read only")
    }

    private fun items(vararg e: String) = HttpResponse(200, """{"Items":[${e.joinToString(",")}]}""")
    private fun series(id: String, name: String, tmdb: Int? = null): String {
        val ids = tmdb?.let { ""","ProviderIds":{"Tmdb":"$it"}""" }.orEmpty()
        return """{"Id":"$id","Name":"$name","Type":"Series"$ids}"""
    }
    private fun season(id: String, index: Int, count: Int?): String {
        val c = count?.let { ""","ChildCount":$it""" }.orEmpty()
        return """{"Id":"$id","Name":"Sesong $index","Type":"Season","IndexNumber":$index$c}"""
    }
    private fun episodes(season: Int, count: Int) = items(*(1..count).map {
        """{"Id":"e$season-$it","Name":"Luke $it","Type":"Episode","ParentIndexNumber":$season,"IndexNumber":$it}"""
    }.toTypedArray())

    private fun repo(route: (String) -> HttpResponse) =
        MediaSyncRepository(mediaServerClient = MediaServerClient(Routed(route)))

    /** Answers the discovery queries (the Christmas library and a calendar folder); null means another URL. */
    private fun discovery(url: String, byId: List<String>, inFolder: List<String> = emptyList()): HttpResponse? = when {
        url.contains("Views") -> items("""{"Id":"jul","Name":"Julesamling","Type":"CollectionFolder"}""")
        url.contains("ParentId=jul") -> items(*byId.toTypedArray())
        url.contains("SearchTerm=julekalend") ->
            if (inFolder.isEmpty()) items() else items("""{"Id":"f1","Name":"Julekalendere","Type":"Folder","ChildCount":18}""")
        url.contains("ParentId=f1") -> items(*inFolder.toTypedArray())
        else -> null
    }

    @Test
    fun snofallBecomesTwoCalendars() {
        val r = repo { url ->
            discovery(url, listOf(series("s", "Snofall", 68913))) ?: when {
                url.contains("Shows/s/Seasons") -> items(season("s1", 1, 24), season("s2", 2, 24))
                url.contains("seasonId=s1") -> episodes(1, 24)
                url.contains("seasonId=s2") -> episodes(2, 24)
                else -> HttpResponse(500, "")
            }
        }

        val calendars = r.julekalendrar(connection, date, zone)

        assertEquals(listOf(1, 2), calendars.map { it.key.season }.sorted())
    }

    @Test fun productionYearsFromTheServerReachTheRightCalendarEvenWithoutPremiereDates() {
        for (source in listOf(ServiceKind.EMBY, ServiceKind.JELLYFIN)) {
            val r = repo { url ->
                val yearsIncluded = source == ServiceKind.JELLYFIN || ("ProductionYear" in url && "PremiereDate" in url)
                discovery(url, listOf(series("s", "Julekalender"))) ?: when {
                    "Shows/s/Seasons" in url -> items(
                        if (yearsIncluded) """{"Id":"s1","Name":"One","Type":"Season","IndexNumber":1,"ProductionYear":2016}"""
                        else season("s1", 1, 24),
                        season("s2", 2, 24),
                    )
                    "seasonId=s1" in url -> episodes(1, 24)
                    "seasonId=s2" in url -> items(*(1..24).map { day ->
                        val year = if (yearsIncluded && day == 2) ""","ProductionYear":2023""" else ""
                        """{"Id":"s2e$day","Name":"Luke $day","Type":"Episode","ParentIndexNumber":2,"IndexNumber":$day$year}"""
                    }.toTypedArray())
                    else -> HttpResponse(500, "")
                }
            }
            val calendars = r.julekalendrar(connection.copy(kind = source), date, zone)
            assertEquals(source.name, mapOf(1 to 2016, 2 to 2023), calendars.associate { it.key.season to it.year })
        }
    }

    @Test
    fun eachSeasonGetsItsOwnHomeArtworkInSpoleAndStova() {
        val shared = """{"Id":"s","Name":"Snøfall","Type":"Series","ProviderIds":{"Tmdb":"68913"},"ImageTags":{"Thumb":"printed-season-one"}}"""
        val r = repo { url ->
            discovery(url, listOf(shared)) ?: when {
                "Shows/s/Seasons" in url -> items(
                    """{"Id":"s1","Name":"One","Type":"Season","IndexNumber":1,"ImageTags":{"Thumb":"one"}}""",
                    season("s2", 2, 24),
                    """{"Id":"s3","Name":"Three","Type":"Season","IndexNumber":3,"BackdropImageTags":["three"]}""",
                    season("s4", 4, 24),
                )
                "seasonId=" in url -> {
                    val number = Regex("seasonId=s([1-4])").find(url)!!.groupValues[1].toInt()
                    items(*(1..24).map { day ->
                        val still = if (number == 2 && day == 1) ""","ImageTags":{"Primary":"noah"}""" else ""
                        """{"Id":"e$number-$day","Name":"Luke $day","Type":"Episode","SeriesId":"s","ParentThumbItemId":"s","ParentThumbImageTag":"printed-season-one","ParentIndexNumber":$number,"IndexNumber":$day$still}"""
                    }.toTypedArray())
                }
                else -> HttpResponse(500, "")
            }
        }
        for (kind in listOf(ServiceKind.JELLYFIN, ServiceKind.EMBY)) {
            val account = connection.copy(kind = kind)
            val calendars = r.julekalendrar(account, date, zone)
            val rows = app.reelstack.launcher.launcherCalendarItems(account, calendars, date, emptySet()).associateBy { it.season }
            assertEquals(setOf(1, 2, 3, 4), rows.keys)
            assertTrue(rows.getValue(1).wide.orEmpty().contains("/s1/Images/Thumb"))
            assertEquals(null, rows.getValue(2).wide)
            assertTrue(rows.getValue(2).backdrop.orEmpty().contains("/e2-1/Images/Primary"))
            assertTrue("The still must also fill a wide TV card", rows.getValue(2).backdrop.orEmpty().contains("maxWidth=1280"))
            assertTrue(rows.getValue(3).backdrop.orEmpty().contains("/s3/Images/Backdrop"))
            assertEquals(null, rows.getValue(4).wide)
            assertEquals(null, rows.getValue(4).backdrop)
            assertEquals(4, rows.getValue(1).calendar?.seasonCount)
        }
    }

    @Test
    fun embyReturnsThisYearsOpenedDoorOnBothEpisodeRoutes() {
        val firstOfDecember = LocalDate.of(2026, 12, 1)
        for (useFallback in listOf(false, true)) {
            val r = repo { url ->
                discovery(url, listOf(series("s", "Snøfall", 68913))) ?: when {
                    "Shows/s/Seasons" in url -> items(season("s2", 2, 24))
                    useFallback && "seasonId=s2" in url -> items()
                    "seasonId=s2" in url || "ParentId=s2" in url -> {
                        val timestamp = if ("UserDataLastPlayedDate" in url) ""","LastPlayedDate":"2026-12-01T07:30:00.0000000Z"""" else ""
                        items(*(1..24).map { n ->
                            val user = if (n == 1) ""","UserData":{"Played":true$timestamp}""" else ""
                            """{"Id":"ep$n","Name":"Luke $n","Type":"Episode","ParentIndexNumber":2,"IndexNumber":$n$user}"""
                        }.toTypedArray())
                    }
                    else -> HttpResponse(500, "")
                }
            }
            val calendar = r.julekalendrar(connection.copy(kind = ServiceKind.EMBY), firstOfDecember, zone).single()
            assertEquals(app.reelstack.data.julekalender.LukeState.OPENED, calendar.today(firstOfDecember)?.state)
            assertEquals(0, calendar.behind)
        }
    }

    @Test
    fun specialsAndShortSeasonsAreSkipped() {
        val r = repo { url ->
            discovery(url, listOf(series("s", "Snofall", 68913))) ?: when {
                url.contains("Shows/s/Seasons") -> items(season("s0", 0, 24), season("s1", 1, 4))
                url.contains("seasonId=") -> episodes(1, 4)
                else -> HttpResponse(500, "")
            }
        }

        assertTrue(r.julekalendrar(connection, date, zone).isEmpty())
    }

    // Elsewhere in the Christmas library a series needs a known id or a Christmas name to be a calendar.
    @Test
    fun aSeriesElsewhereInTheChristmasLibraryNeedsAChristmasWord() {
        val r = repo { url ->
            discovery(url, listOf(series("t", "Tracey McBean"), series("n", "Nissefar pa tur"))) ?: when {
                url.contains("Seasons") -> items(season("x1", 1, 24))
                url.contains("seasonId=") -> episodes(1, 24)
                else -> HttpResponse(500, "")
            }
        }

        val calendars = r.julekalendrar(connection, date, zone)

        assertEquals(listOf("Nissefar pa tur"), calendars.map { it.seriesTitle })
        assertEquals("sno", calendars.single().themeKey)
    }

    // The calendar folder holds calendars whatever they are called: «Stjernestov» has no Christmas word and no known id.
    @Test
    fun everySeriesInTheCalendarFolderIsACalendar() {
        val r = repo { url ->
            discovery(url, emptyList(), listOf(series("s", "Stjernestov"), series("t", "Tracey McBean"))) ?: when {
                url.contains("Seasons") -> items(season("x1", 1, 24))
                url.contains("seasonId=") -> episodes(1, 24)
                else -> HttpResponse(500, "")
            }
        }

        assertEquals(listOf("Stjernestov", "Tracey McBean"), r.julekalendrar(connection, date, zone).map { it.seriesTitle }.sorted())
    }

    private fun airing(season: Int, count: Int, dated: Boolean = true, year: Int = 2026) = items(*(1..count).map {
        val day = "%02d".format(it)
        val when_ = if (dated) ""","PremiereDate":"$year-12-${day}T17:00:00.0000000Z"""" else ""","DateCreated":"$year-12-${day}T19:00:00.0000000Z""""
        """{"Id":"k$season-$it","Name":"Episode $it","Type":"Episode","ParentIndexNumber":$season,"IndexNumber":$it$when_}"""
    }.toTypedArray())

    // «Skimmer», NRK's calendar for 2026, is on the air: five doors on 5 December and a name with no Christmas word.
    @Test fun aNewCalendarOnTheAirIsACalendarBeforeAllItsDoorsAreOut() {
        val r = repo { url ->
            discovery(url, listOf("""{"Id":"k","Name":"Skimmer","Type":"Series","PremiereDate":"2026-12-01T00:00:00.0000000Z"}""")) ?: when {
                "Shows/k/Seasons" in url -> items(season("k1", 1, 5))
                "seasonId=k1" in url -> airing(1, 5)
                else -> HttpResponse(500, "")
            }
        }
        val calendar = r.julekalendrar(connection, date, zone).single()
        assertEquals("Skimmer", calendar.seriesTitle)
        assertEquals(app.reelstack.data.julekalender.LukeState.TODAY, calendar.today(date)?.state)
        // The doors not yet on the server are locked, not missing.
        assertEquals(app.reelstack.data.julekalender.LukeState.LOCKED, calendar.doors[5].state)
        assertEquals(app.reelstack.data.julekalender.LukeState.LOCKED, calendar.doors[23].state)
    }

    @Test fun aCalendarOnTheAirWithoutAirDatesCountsByWhenItsEpisodesArrived() {
        val r = repo { url ->
            discovery(url, emptyList(), listOf(series("k", "Skimmer"))) ?: when {
                "Shows/k/Seasons" in url -> items(season("k1", 1, 5))
                "seasonId=k1" in url -> airing(1, 5, dated = false)
                else -> HttpResponse(500, "")
            }
        }
        assertEquals(listOf("Skimmer"), r.julekalendrar(connection, date, zone).map { it.seriesTitle })
    }

    @Test fun anOldShortSeriesOrOneAheadOfTheDateIsNoCalendarOnTheAir() {
        val r = repo { url ->
            discovery(url, listOf(
                """{"Id":"o","Name":"Nissene i skogen","Type":"Series","PremiereDate":"2010-12-01T00:00:00.0000000Z"}""",
                """{"Id":"n","Name":"Ny juleserie","Type":"Series","PremiereDate":"2026-11-20T00:00:00.0000000Z"}""",
            )) ?: when {
                "Shows/o/Seasons" in url -> items(season("o1", 1, 4))
                "seasonId=o1" in url -> airing(1, 4, year = 2010)
                // Eight episodes on 5 December: a mini-series released at once, not a door a day.
                "Shows/n/Seasons" in url -> items(season("n1", 1, 8))
                "seasonId=n1" in url -> airing(1, 8)
                else -> HttpResponse(500, "")
            }
        }
        assertTrue(r.julekalendrar(connection, date, zone).isEmpty())
    }
}
