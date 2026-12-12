package app.reelstack.data.julekalender

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JulekalenderThemesTest {
    @Test
    fun everyTmdbIdInTheSpecMapsToItsTheme() {
        val expected = mapOf(
            68969 to "blafjell", 20217 to "skomakergata", 96329 to "amalie", 96336 to "fantorangen",
            43049 to "svingen", 61817 to "manetoppen", 96339 to "julefergaa", 15848 to "the-julekalender",
            55611 to "julekongen", 90202 to "greveholm", 136249 to "bingen", 16014 to "laaven",
            68913 to "snofall", 96211 to "teodor", 96206 to "vazelina", 96209 to "gyldne-hale",
            239270 to "asbjorn", 302904 to "skjul", 262697 to "nissesvingen", 300750 to "rampenissen",
        )
        expected.forEach { (id, key) ->
            val season = if (id == 16014) 2001 else 1
            assertEquals("tmdb $id", key, JulekalenderThemes.forSeries(id, "Tittel", season).key)
            assertTrue(id in JulekalenderThemes.knownTmdbIds)
        }
    }

    @Test
    fun snofallSeasonTwoHasItsOwnTheme() {
        assertEquals("snofall-2", JulekalenderThemes.forSeries(68913, "Snøfall", 2).key)
    }

    @Test
    fun stjernestovMatchesByNameInAnySpelling() {
        listOf("Stjernestøv", "stjernestov", "STJERNESTØV ").forEach {
            assertEquals(it, "stjernestov", JulekalenderThemes.forSeries(null, it, 1).key)
        }
    }

    @Test
    fun unknownCalendarGetsSnow() {
        assertEquals("sno", JulekalenderThemes.forSeries(999, "Nissefar på tur", 1).key)
    }

    @Test
    fun everyThemeHasThreeToSixOrnamentsAndReadableText() {
        assertEquals(23, JulekalenderThemes.all.size)
        JulekalenderThemes.all.forEach {
            assertTrue("${it.key} ornaments", it.ornaments.size in 3..6)
            val c = contrast(it.palette.text, it.palette.night)
            assertTrue("${it.key} contrast $c", c >= 7.0)
            assertEquals(it, JulekalenderThemes.byKey(it.key))
        }
    }

    private fun luminance(argb: Long): Double {
        fun ch(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(16) + 0.7152 * ch(8) + 0.0722 * ch(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
