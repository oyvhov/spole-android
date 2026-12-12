package app.reelstack.data.network
import app.reelstack.localization.LocalizedText
import app.reelstack.R
import org.junit.Assert.assertNull

import app.reelstack.data.model.IncomingState
import app.reelstack.data.model.ServiceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ServicePayloadParserTest {
    @Test fun detailFactsExcludeStudiosAndStatusAndKeepRealCriticRating() {
        val details = ServicePayloadParser.libraryDetails("""{"Name":"Film","Type":"Movie","ProductionYear":2024,
            "Studios":[{"Name":"Studio name"}],"Status":"Ended","CommunityRating":7.5,"CriticRating":90}""")
        assertFalse(details.facts.any { it.literal?.contains("Studio") == true || it.resId == R.string.production_ended })
        assertEquals(90, details.criticRating)
        assertTrue(details.facts.any { it.literal == "2024" })
    }

    @Test fun missingOrInvalidCriticRatingsAreNotInvented() {
        listOf("{}", """{"CriticRating":-1}""", """{"CriticRating":101}""", """{"CriticRating":"N/A"}""").forEach {
            assertNull(ServicePayloadParser.libraryDetails(it).criticRating)
        }
        assertEquals(0, ServicePayloadParser.libraryDetails("""{"CriticRating":0}""").criticRating)
    }

    @Test fun keepsNamedExternalRatingsAndStableSubtitleTrackIdentity() {
        val details = ServicePayloadParser.libraryDetails("""{"Name":"Film","Type":"Movie","CriticRating":91,"CommunityRating":7.6,"MdbListRating":8.1,"MediaStreams":[{"Index":4,"Type":"Subtitle","Codec":"ass","Language":"nb","DisplayTitle":"Norsk (ASS)","IsForced":false}]}""")
        assertEquals(91, details.criticRating)
        assertEquals(76f, details.tmdbRating)
        assertEquals(81f, details.mdblistRating)
        assertEquals("ass", details.subtitleTracks.single().codec)
    }
    @Test
    fun castsUseServiceCreditsAndSkipBlankNamesAndNonActors() {
        val seerr = ServicePayloadParser.mediaDetails("""{"title":"Film","credits":{"cast":[
            {"name":"Ada Example","character":"Kapteinen","profilePath":"/ada.jpg"},
            {"name":"Ada Example","character":"Kapteinen"},{"name":" "},
            {"name":"Bo Example","profilePath":"https://untrusted.example/image.jpg"}
        ]}}""")
        assertEquals(listOf("Ada Example", "Bo Example"), seerr.cast.map { it.name })
        assertEquals("Kapteinen", seerr.cast.first().role)
        assertTrue(seerr.cast.first().portraitUrl!!.startsWith("https://image.tmdb.org/"))
        assertEquals(null, seerr.cast.last().portraitUrl)
        val library = ServicePayloadParser.libraryDetails("""{"Name":"Film","People":[
            {"Name":"Ada Example","Type":"Actor","Role":"Kapteinen"},
            {"Name":"Regissøren","Type":"Director"},{"Type":"Actor"}
        ]}""")
        assertEquals(1, library.cast.size)
        assertEquals("Ada Example", library.cast.single().name)
        assertEquals("Kapteinen", library.cast.single().role)
        assertTrue(ServicePayloadParser.mediaDetails("""{"title":"Utan credits"}""").cast.isEmpty())
    }

    @Test
    fun preservesExactSeerrStatusInListsAndDetails() {
        (1..7).forEach { status ->
            val item = ServicePayloadParser.discover("""{"results":[{"id":12,"title":"Film","mediaType":"movie","mediaInfo":{"status":$status}}]}""").single()
            assertEquals(status, item.seerrStatus)
            val details = ServicePayloadParser.mediaDetails("""{"id":12,"title":"Film","mediaInfo":{"status":$status}}""")
            assertEquals(status, details.seerrStatus)
        }
        assertEquals(null, ServicePayloadParser.mediaDetails("""{"title":"Film"}""").seerrStatus)
    }

    @Test
    fun parsesGithubRecommendationsWithoutTurningThemIntoDiscoverResults() {
        val items = ServicePayloadParser.recommendations("""
            {"version":1,"items":[
              {"tmdbId":95396,"mediaType":"tv","title":"Severance","year":2022,
               "posterPath":"/poster.jpg","genres":["Thriller"]},
              {"tmdbId":9,"mediaType":"person","title":"Not a title"}
            ]}
        """.trimIndent())

        assertEquals(1, items.size)
        assertEquals("github-recommendation-tv-95396", items.single().id)
        assertEquals("2022", items.single().metadata)
        assertEquals("https://image.tmdb.org/t/p/w500/poster.jpg", items.single().artworkUrl)
    }

    @Test
    fun parsesJellyfinPlaybackSession() {
        val payload = """
            [{
              "Id": "session-1",
              "UserId": "user-9",
              "UserName": "Maya",
              "DeviceName": "Living room TV",
              "PlayState": {"PositionTicks": 18000000000, "IsPaused": false, "PlayMethod": "DirectPlay"},
              "NowPlayingItem": {
                "Id": "episode-4",
                "SeriesId": "series-1",
                "Name": "Woe's Hollow",
                "SeriesName": "Severance",
                "ParentIndexNumber": 2,
                "IndexNumber": 4,
                "RunTimeTicks": 36000000000,
                "Width": 3840
              }
            }]
        """.trimIndent()

        val session = ServicePayloadParser.playbackSessions(payload).single()

        assertEquals("Severance", session.title)
        assertEquals("session-1", session.sessionId)
        assertEquals("user-9", session.userId)
        assertEquals("S02 E04 · Woe's Hollow", session.subtitle)
        // The numbers travel as numbers as well. The card on Home writes "Sesong 2 - Ep 4" like
        // every shelf does; the flat subtitle stays for the places that have no room to.
        assertEquals(2, session.season)
        assertEquals(4, session.episode)
        assertEquals("series-1", session.artworkItemId)
        assertEquals(0.5f, session.progress, 0.001f)
        assertEquals("4K", session.quality)
        assertFalse(session.paused)
    }

    @Test
    fun parsesContinueWatchingProgressAndEpisodeLabel() {
        val payload = """
            {"Items":[{
              "Id":"episode-4","Name":"Woe's Hollow","SeriesName":"Severance",
              "ParentIndexNumber":2,"IndexNumber":4,"RunTimeTicks":36000000000,
              "UserData":{"PlaybackPositionTicks":18000000000}
            }]}
        """.trimIndent()

        val item = ServicePayloadParser.libraryItems(payload).single()

        assertEquals("episode-4", item.id)
        assertEquals("Severance", item.title)
        assertEquals("S02 E04 · Woe's Hollow", item.subtitle)
        assertEquals("episode-4", item.artworkItemId)
        assertEquals(0.5f, item.progress ?: 0f, 0.001f)
    }

    @Test
    fun carriesExternalRatingsIntoLibraryHeroItems() {
        val item = ServicePayloadParser.libraryItems("""
            {"Items":[{"Id":"film-1","Name":"The Film","Type":"Movie",
              "ProductionYear":2025,"RunTimeTicks":59400000000,
              "CriticRating":86,"CommunityRating":7.4,"MdbListRating":7.1}]}
        """).single()

        assertEquals(86, item.criticRating)
        assertEquals(74f, item.tmdbRating)
        assertEquals(71f, item.mdblistRating)
    }

    @Test
    fun prefersWideThumbForRecentEpisode() {
        val payload = """
            {"Items":[{
              "Id":"episode-8","Name":"The Signal","SeriesName":"Foundation","Type":"Episode",
              "ParentIndexNumber":3,"IndexNumber":8,"ImageTags":{"Primary":"p","Thumb":"t"}
            }]}
        """.trimIndent()

        val item = ServicePayloadParser.libraryItems(payload).single()

        assertEquals("Foundation", item.title)
        assertEquals("S03 E08 · The Signal", item.subtitle)
        assertEquals("episode-8", item.artworkItemId)
        assertEquals("Thumb", item.artworkImageType)
    }

    @Test
    fun continueWatchingUsesSeriesThumbWhileEpisodeRowsKeepTheirOwnStill() {
        val payload = """
            {"Items":[{
              "Id":"episode-8","Name":"The Signal","SeriesName":"Foundation","SeriesId":"series-1",
              "Type":"Episode","ParentIndexNumber":3,"IndexNumber":8,
              "ImageTags":{"Primary":"episode-still"},
              "ParentThumbItemId":"series-1","ParentThumbImageTag":"series-thumb"
            }]}
        """.trimIndent()

        val resume = ServicePayloadParser.libraryItems(payload, preferEpisodeStill = false).single()
        val nextUp = ServicePayloadParser.libraryItems(payload, preferEpisodeStill = true).single()

        assertEquals("series-1", resume.artworkItemId)
        assertEquals("Thumb", resume.artworkImageType)
        assertEquals("episode-8", nextUp.artworkItemId)
        assertEquals("Primary", nextUp.artworkImageType)
    }

    @Test
    fun readsCurrentMediaServerUserId() {
        assertEquals("user-9", ServicePayloadParser.currentUserId("""{"Id":"user-9"}"""))
    }

    @Test
    fun prefersAdministratorMediaProfileAndSkipsDisabledUsers() {
        val users = ServicePayloadParser.availableUserIds(
            """[
                {"Id":"child-user","Policy":{"IsDisabled":false,"EnableAllFolders":false}},
                {"Id":"full-user","Policy":{"IsDisabled":false,"EnableAllFolders":true}},
                {"Id":"admin-user","Policy":{"IsDisabled":false,"IsAdministrator":true}},
                {"Id":"disabled-user","Policy":{"IsDisabled":true}}
            ]""",
        )

        assertEquals(listOf("admin-user", "full-user", "child-user"), users)
    }

    @Test
    fun readsMovieAndSeriesLibraryViews() {
        val views = ServicePayloadParser.libraryViews(
            """{"Items":[
                {"Id":"movies-main","Name":"Filmar","CollectionType":"movies","IsFolder":true},
                {"Id":"series-main","Name":"Seriar","CollectionType":"tvshows","IsFolder":true},
                {"Id":"not-a-view","Name":"A film","Type":"Movie","IsFolder":false}
            ]}""",
        )

        assertEquals(listOf("movies-main", "series-main"), views.map { it.id })
        assertEquals(listOf("movies", "tvshows"), views.map { it.collectionType })
    }

    @Test
    fun aSessionBringsItsTitlesWidePicture() {
        fun session(item: String) = ServicePayloadParser.playbackSessions(
            """[{"Id": "s", "PlayState": {}, "NowPlayingItem": $item}]""").single()

        // An episode's backdrop is its series'.
        assertEquals("Items/series-1/Images/Backdrop/0?maxWidth=1920&quality=90&tag=wide",
            session("""{"Id": "e", "SeriesId": "series-1", "Name": "N", "SeriesName": "S",
                "ParentBackdropItemId": "series-1", "ParentBackdropImageTags": ["wide"]}""").backdropPath)
        assertEquals("Items/film-1/Images/Backdrop/0?maxWidth=1920&quality=90&tag=own",
            session("""{"Id": "film-1", "Name": "Film", "BackdropImageTags": ["own"]}""").backdropPath)
        // Without one the page has a tone to draw; an address that answers 404 would leave it blank.
        assertNull(session("""{"Id": "film-2", "Name": "Film"}""").backdropPath)
    }

    @Test
    fun ignoresMediaServerSessionsWithoutPlayback() {
        val sessions = ServicePayloadParser.playbackSessions("""[{"Id":"idle-session","UserName":"Maya"}]""")

        assertTrue(sessions.isEmpty())
    }

    @Test
    fun mapsSeerrAvailabilityAndPosterUrl() {
        val payload = """
            {"results":[
              {"id":101,"mediaType":"movie","title":"The Horizon","releaseDate":"2026-04-18","posterPath":"/horizon.jpg","mediaInfo":{"status":5}},
              {"id":202,"mediaType":"tv","name":"Signal","firstAirDate":"2025-01-02","posterPath":"/signal.jpg","mediaInfo":{"status":2}}
            ]}
        """.trimIndent()

        val items = ServicePayloadParser.discover(payload)

        assertTrue(items[0].inLibrary)
        assertEquals("2026", items[0].metadata)
        assertEquals("https://image.tmdb.org/t/p/w500/horizon.jpg", items[0].artworkUrl)
        assertTrue(items[1].requested)
        assertEquals("2025", items[1].metadata)
    }

    @Test
    fun ignoresPeopleInMixedSeerrTrendingResults() {
        val payload = """{"results":[{"id":9,"mediaType":"person","name":"An Actor","profilePath":"/actor.jpg"}]}"""

        assertTrue(ServicePayloadParser.discover(payload).isEmpty())
    }

    @Test
    fun parsesSeerrRequestActorAndStatus() {
        val payload = """
            {"results":[{"id":44,"status":2,"createdAt":"2026-09-03T20:30:00Z",
              "media":{"tmdbId":101,"mediaType":"movie"},
              "requestedBy":{"displayName":"Maya"}}]}
        """.trimIndent()

        val request = ServicePayloadParser.requests(payload).single()

        assertEquals(44, request.id)
        assertEquals(101, request.remoteId)
        assertEquals(2, request.status)
        assertEquals("Maya", request.requestedBy)
    }

    @Test
    fun parsesSeerrMediaDetailsArtwork() {
        val details = ServicePayloadParser.mediaDetails(
            """{"title":"The Odyssey","posterPath":"/odyssey.jpg","overview":"Ei lang reise.","releaseDate":"2026-07-17","runtime":149,"voteAverage":8.4,"genres":[{"name":"Eventyr"}]}""",
        )

        assertEquals("The Odyssey", details.title)
        assertEquals("https://image.tmdb.org/t/p/w500/odyssey.jpg", details.artworkUrl)
        assertEquals("Ei lang reise.", details.overview)
        // A year and a rating came from TMDB and read the same everywhere; the runtime is ours
        // to write, so it travels as a number.
        assertEquals(
            listOf(
                LocalizedText.raw("2026"),
                LocalizedText(app.reelstack.R.string.media_minutes, 149),
                LocalizedText.raw("★ 8.4"),
            ),
            details.facts,
        )
        assertEquals(listOf("Eventyr"), details.genres)
    }

    @Test
    fun libraryHeroArtworkPrefersThumbOverBackdropForMovieAndEpisode() {
        val moviePayload = """
            [{"Id":"movie-1","Name":"Toy Story 5","Type":"Movie",
              "ImageTags":{"Primary":"prim1","Thumb":"thumb1"},
              "BackdropImageTags":["backdrop1"]}]
        """.trimIndent()
        val movie = ServicePayloadParser.libraryItems(moviePayload).single()
        assertTrue(movie.heroImagePath!!.contains("/Images/Thumb?"))
        assertTrue(movie.heroImagePath.contains("tag=thumb1"))
        assertTrue(movie.backdropImagePath!!.contains("Items/movie-1/Images/Backdrop/0?"))
        assertTrue(movie.backdropImagePath.contains("tag=backdrop1"))

        val episodePayload = """
            [{"Id":"ep-1","Name":"Villmark","Type":"Episode","SeriesId":"series-1",
              "ParentThumbItemId":"series-1","SeriesThumbImageTag":"seriestag1",
              "ImageTags":{"Primary":"epprim1"},
              "ParentBackdropItemId":"series-1","ParentBackdropImageTags":["seriesbackdrop1"]}]
        """.trimIndent()
        val episode = ServicePayloadParser.libraryItems(episodePayload).single()
        assertTrue(episode.heroImagePath!!.contains("Items/series-1/Images/Thumb?"))
        assertTrue(episode.heroImagePath.contains("tag=seriestag1"))
        assertTrue(episode.backdropImagePath!!.contains("Items/series-1/Images/Backdrop/0?"))
        assertTrue(episode.backdropImagePath.contains("tag=seriesbackdrop1"))

        val fallbackPayload = """
            [{"Id":"movie-2","Name":"No Thumb","Type":"Movie",
              "ImageTags":{"Primary":"prim2"},
              "BackdropImageTags":["backdrop2"]}]
        """.trimIndent()
        val fallback = ServicePayloadParser.libraryItems(fallbackPayload).single()
        assertTrue(fallback.heroImagePath!!.contains("/Images/Backdrop/0?"))
    }

    @Test fun mobileBackdropHandlesEmbyCapitalisationAndNeverUsesAnEpisodeStill() {
        val episode = ServicePayloadParser.libraryItems("""[{"id":"episode","name":"Episode","type":"Episode",
            "seriesId":"series","imageTags":{"Primary":"still","Thumb":"lettered"},
            "backdropImageTags":["episode-scene"],"parentBackdropImageTags":["series-scene"]}]""").single()
        assertTrue(episode.backdropImagePath!!.contains("Items/series/Images/Backdrop/0?"))
        assertTrue(episode.backdropImagePath.contains("tag=series-scene"))
        val noBackdrop = ServicePayloadParser.libraryItems("""[{"Id":"film","Name":"Film","Type":"Movie",
            "ImageTags":{"Primary":"poster","Thumb":"lettered"}}]""").single()
        assertNull(noBackdrop.backdropImagePath)
    }
}
