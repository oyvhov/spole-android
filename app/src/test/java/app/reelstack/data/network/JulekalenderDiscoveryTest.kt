package app.reelstack.data.network

import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Calendars come only from the Christmas library and calendar folders, never from the rest of the server. */
class JulekalenderDiscoveryTest {
    private val jellyfin = ServiceConnection(ServiceKind.JELLYFIN, "Test", "https://media.example", "token", userId = "me")

    private class Routed(val route: (String) -> HttpResponse) : JsonHttpTransport {
        val urls = mutableListOf<String>()
        override fun get(url: String, headers: Map<String, String>): HttpResponse { urls += url; return route(url) }
        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse = error("read only")
    }

    private fun items(vararg entries: String) = HttpResponse(200, """{"Items":[${entries.joinToString(",")}]}""")
    private fun series(id: String, name: String) = """{"Id":"$id","Name":"$name","Type":"Series"}"""
    private fun folder(id: String, name: String, children: Int) = """{"Id":"$id","Name":"$name","Type":"Folder","ChildCount":$children}"""
    private fun view(id: String, name: String, type: String? = null) =
        """{"Id":"$id","Name":"$name","Type":"CollectionFolder"${type?.let { ""","CollectionType":"$it"""" } ?: ""}}"""

    @Test
    fun theChristmasLibraryAndCalendarFoldersAreAllThatIsAsked() {
        val transport = Routed { url ->
            when {
                url.contains("Views") -> items(view("tv", "Serier", "tvshows"), view("jul", "Julesamling"))
                url.contains("ParentId=jul") -> items(series("a", "Blafjell"), series("m", "Man vs. Baby"))
                url.contains("SearchTerm=julekalend") -> items(folder("f1", "Julekalendere", 18))
                url.contains("ParentId=f1") -> items(series("c", "Stjernestov"), series("a", "Blafjell"))
                else -> items(series("svd", "Skal vi danse"))
            }
        }

        val found = MediaServerClient(transport).julekalenderSeries(jellyfin)

        assertEquals(listOf("a", "c", "m"), found.map { it.id }.sorted())
        // The TV library and the server as a whole are never searched, so «Skal vi danse» cannot come in.
        assertFalse(transport.urls.any { it.contains("ParentId=tv") })
        assertFalse(transport.urls.any { it.contains("AnyProviderIdEquals") })
        assertTrue(transport.urls.all { !it.contains("IncludeItemTypes=Series") || it.contains("ParentId=") })
    }

    @Test
    fun withoutAChristmasLibraryOrFolderThereAreNoCalendars() {
        val transport = Routed { url ->
            when {
                url.contains("Views") -> items(view("tv", "Serier", "tvshows"))
                url.contains("SearchTerm=julekalend") -> items()
                else -> items(series("svd", "Skal vi danse"))
            }
        }

        assertEquals(emptyList<String>(), MediaServerClient(transport).julekalenderSeries(jellyfin).map { it.id })
    }

    @Test
    fun oneFailingQueryDoesNotHideTheOthers() {
        val transport = Routed { url ->
            when {
                url.contains("Views") -> HttpResponse(500, "")
                url.contains("SearchTerm=julekalend") -> items(folder("f1", "Julekalendere", 18))
                url.contains("ParentId=f1") -> items(series("c", "Stjernestov"))
                else -> HttpResponse(500, "")
            }
        }

        assertEquals(listOf("c"), MediaServerClient(transport).julekalenderSeries(jellyfin).map { it.id })
    }

    @Test
    fun onlyTheBigFolderIsExpanded() {
        val transport = Routed { url ->
            when {
                url.contains("Views") -> items()
                url.contains("SearchTerm=julekalend") -> items(
                    folder("big", "Julekalendere", 18),
                    folder("r1", "Asbjoerns.Julekalender.2023.S02E01", 1),
                    folder("r2", "Asbjoerns.Julekalender.2023.S02E02", 1),
                    folder("r3", "Asbjoerns.Julekalender.2023.S02E03", 1),
                )
                url.contains("ParentId=big") -> items(series("c", "Stjernestov"))
                else -> items()
            }
        }

        val found = MediaServerClient(transport).julekalenderSeries(jellyfin)

        assertEquals(listOf("c"), found.map { it.id })
        assertFalse(transport.urls.any { it.contains("ParentId=r1") })
    }

    @Test
    fun christmasLibraryNames() {
        assertTrue(isChristmasLibrary("Julesamling"))
        assertTrue(isChristmasLibrary("Christmas"))
        assertFalse(isChristmasLibrary("Serier"))
        assertFalse(isChristmasLibrary("Filmer"))
    }
}
