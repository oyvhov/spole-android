package app.reelstack.ui.julekalender

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.julekalender.JulekalenderTheme
import app.reelstack.data.julekalender.JulekalenderThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The drawn scenes behind the doors: every theme paints something, nothing crashes, nothing moves with motion off. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-mdpi", application = app.reelstack.SheetTestApplication::class)
class JuleSceneTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun offscreen(w: Int, h: Int, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit): ImageBitmap {
        val bmp = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp), Size(w.toFloat(), h.toFloat())) { draw() }
        return bmp
    }

    @Test fun onlySkySceneComposesTheBackdrop() {
        var theme: JulekalenderTheme by mutableStateOf(JulekalenderThemes.byKey("blafjell"))
        rule.setContent {
            Box(Modifier.requiredSize(960.dp, 540.dp)) {
                JuleSceneBackground(theme, Modifier.fillMaxSize(), animate = false, backdropUrl = "http://localhost/Items/s/Images/Backdrop")
            }
        }
        rule.onNodeWithTag("julekalender-backdrop").assertExists()
        rule.runOnIdle { theme = JulekalenderThemes.byKey("amalie") }
        rule.waitForIdle()
        rule.onNodeWithTag("julekalender-backdrop").assertDoesNotExist()
    }

    @Test fun skyLetsTheBackdropShowThroughAtTheTopOnly() {
        val theme = JulekalenderThemes.byKey("blafjell")
        val plain = offscreen(200, 200) { drawJuleScene(theme) }.toPixelMap()
        val over = offscreen(200, 200) { drawJuleScene(theme, overBackdrop = true) }.toPixelMap()
        assertTrue("top sky is translucent over a backdrop", over[100, 2].alpha < 0.75f)
        assertEquals("without a backdrop the sky is solid", 1f, plain[100, 2].alpha, 0.01f)
        assertEquals("ground stays solid", 1f, over[100, 195].alpha, 0.01f)
    }

    @Test fun everyThemeDrawsANonEmptySceneWithoutCrashing() {
        var theme: JulekalenderTheme by mutableStateOf(JulekalenderThemes.all.first())
        rule.setContent {
            Box(Modifier.requiredSize(960.dp, 540.dp).testTag("scene")) {
                JuleSceneBackground(theme, Modifier.fillMaxSize(), animate = false)
            }
        }
        val dump = System.getProperty("julekalender.dumpScenes") == "true"
        val dir = File(System.getProperty("julekalender.dumpDir") ?: "build/julekalender-scenes")
        if (dump) dir.mkdirs()
        for (t in JulekalenderThemes.all) {
            rule.runOnIdle { theme = t }
            rule.waitForIdle()
            // Robolectric's native renderer never answers PixelCopy, so captureToImage() times out: draw the view tree instead.
            val bounds = rule.onNodeWithTag("scene").fetchSemanticsNode().boundsInRoot
            val shot = rule.runOnIdle {
                val whole = app.reelstack.ui.drawnContent(rule.activity)
                android.graphics.Bitmap.createBitmap(whole, bounds.left.toInt(), bounds.top.toInt(), bounds.width.toInt(), bounds.height.toInt())
            }
            val px = shot.asImageBitmap().toPixelMap()
            val seen = HashSet<Color>()
            for (x in 0 until px.width step 24) for (y in 0 until px.height step 24) seen += px[x, y]
            assertTrue("${t.key}: only ${seen.size} colours", seen.size >= 3)
            val night = Color(t.palette.night)
            val centre = px[px.width / 2, px.height / 2]
            val allNight = (0 until px.width step 8).all { x -> (0 until px.height step 8).all { y -> px[x, y] == night } }
            assertTrue("${t.key}: centre is the bare night colour", centre != night && !allNight)
            if (dump) File(dir, "${t.key}.png").outputStream().use {
                shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    @Test fun everyOrnamentIdLeavesPixels() {
        val ids = JulekalenderThemes.all.flatMap { it.ornaments }.toSet()
        for (t in JulekalenderThemes.all) for (id in t.ornaments) {
            val bmp = offscreen(120, 120) { drawOrnament(id, Offset(60f, 60f), 100f, t.palette) }
            val px = bmp.toPixelMap()
            var painted = 0
            for (x in 0 until 120) for (y in 0 until 120) if (px[x, y].alpha > 0f) painted++
            assertTrue("$id (${t.key}) painted only $painted px", painted > 30)
        }
        assertTrue(ids.size > 60)
    }

    @Test fun ambientDrawsForEveryThemeAtSeveralTimesAndStaysPutOnTheSameClock() {
        for (t in JulekalenderThemes.all) {
            val a = offscreen(480, 270) { drawAmbient(t, 3_000L) }.toPixelMap()
            val a2 = offscreen(480, 270) { drawAmbient(t, 3_000L) }.toPixelMap()
            var changed = 0
            val b = offscreen(480, 270) { drawAmbient(t, 4_300L) }.toPixelMap()
            var painted = 0
            for (x in 0 until 480 step 3) for (y in 0 until 270 step 3) {
                assertTrue("${t.key}: same time must give the same pixels", a[x, y] == a2[x, y])
                if (a[x, y].alpha > 0f) painted++
                if (a[x, y] != b[x, y]) changed++
            }
            assertTrue("${t.key}: ambient paints nothing", painted > 0)
            assertTrue("${t.key}: ambient does not move", changed > 0)
        }
    }

    @Test fun ornamentsStayOutOfTheTitleColumnAndTheDoors() {
        for (count in 1..6) {
            val land = ornamentSlots(960f, 540f, count)
            assertEquals(count, land.size)
            for (r in land) {
                assertTrue("landscape $count: $r in left column", r.left >= 960f * 0.36f && r.right <= 960f * 0.98f)
                assertTrue("landscape $count: $r outside top/ground band", r.bottom <= 540f * 0.14f || r.top >= 540f * 0.80f)
                assertTrue(r.top >= 0f && r.bottom <= 540f)
            }
            val port = ornamentSlots(411f, 891f, count)
            for (r in port) {
                assertTrue("portrait $count: $r", r.top >= 891f * 0.86f && r.bottom <= 891f && r.left >= 411f * 0.05f && r.right <= 411f * 0.95f)
            }
            for (set in listOf(land, port)) for (i in set.indices) for (j in i + 1 until set.size)
                assertTrue("overlap $count", !set[i].overlaps(set[j]))
        }
    }

    @Test fun snowIsCappedForTelevision() {
        val bmp = offscreen(480, 270) { drawSnow(10_000, 2_000L, Color.White) }
        val px = bmp.toPixelMap()
        var painted = 0
        for (x in 0 until 480) for (y in 0 until 270) if (px[x, y].alpha > 0f) painted++
        assertTrue(painted in 1..(MaxFlakes * 60))
    }
}
