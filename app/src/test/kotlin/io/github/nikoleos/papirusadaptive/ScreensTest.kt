package io.github.nikoleos.papirusadaptive

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class ScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun searchShowsTheIcon() {
        compose.onNode(hasSetTextAction()).performTextInput("mpv")
        compose.waitUntil(10_000) { compose.onAllNodes(hasContentDescription("mpv")).fetchSemanticsNodes().size == 1 }
        val image = compose.onNodeWithContentDescription("mpv").captureToImage().asAndroidBitmap()
        // The cell has an 8 dp margin; just inside it is the plate.
        assertEquals(0xFF8D348E.toInt(), image.getPixel(image.width / 2, image.height / 6))
    }

    @Test
    fun everyTabOpens() {
        compose.waitUntil(20_000) { compose.onAllNodes(isIcon).fetchSemanticsNodes().size >= 60 }
        shot("icons")
        for ((tab, name) in listOf("Appliquer" to "apply", "Absentes" to "missing", "À propos" to "about")) {
            compose.onNodeWithText(tab).performClick()
            shot(name)
        }
        compose.onNodeWithText("Code source").assertExists()
    }

    @Test
    @Config(qualifiers = "+en")
    fun otherLanguagesGetEnglish() {
        compose.waitUntil(20_000) { compose.onAllNodes(isIcon).fetchSemanticsNodes().size >= 60 }
        compose.onNodeWithText("Share").assertExists()
        shot("icons-en")
        compose.onNodeWithText("Apply").performClick()
        compose.onNodeWithText("To use the icon pack", substring = true).assertIsDisplayed()
        shot("apply-en")
    }

    @Test
    fun newCategoryShowsRecentIcons() {
        compose.waitUntil(20_000) { compose.onAllNodes(isIcon).fetchSemanticsNodes().size >= 60 }
        compose.onNodeWithText("New").performClick()
        val first = IconPack(compose.activity).categories().first { it.title == "New" }.icons.first().replace('_', ' ')
        compose.waitUntil(20_000) {
            compose.onAllNodes(hasContentDescription(first)).fetchSemanticsNodes().size == 1 &&
                compose.onAllNodes(isIcon).fetchSemanticsNodes().size >= 60
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription(first).assertIsDisplayed()
        shot("new")
    }

    @Test
    fun homeActionsOpenTheRightPlace() {
        val started = shadowOf(compose.activity)
        compose.onNodeWithText("Partager").performClick()
        val chooser = started.nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        compose.onNodeWithText("Noter").performClick()
        assertEquals("https://github.com/Nikoleos/papirusadaptive", started.nextStartedActivity.dataString)

        if (BuildConfig.DONATE_URL.isEmpty()) {
            compose.onNodeWithText("Soutenir").assertDoesNotExist()
        } else {
            compose.onNodeWithText("Soutenir").performClick()
            compose.waitForIdle()
            save("support", compose.onNode(isDialog()).captureToImage().asAndroidBitmap())
            compose.onNodeWithText("Faire un don").performClick()
            assertEquals(BuildConfig.DONATE_URL, started.nextStartedActivity.dataString)
        }
    }

    private val isIcon = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun shot(name: String) {
        compose.waitForIdle()
        save(name, compose.onRoot().captureToImage().asAndroidBitmap())
    }

    private fun save(name: String, image: Bitmap) {
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
