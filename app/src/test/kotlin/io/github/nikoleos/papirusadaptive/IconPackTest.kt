package io.github.nikoleos.papirusadaptive

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.AdaptiveIconDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class IconPackTest {
    private val context = RuntimeEnvironment.getApplication()
    private val pack = IconPack(context)

    @Test
    fun everyListedIconIsAdaptiveAndLoads() {
        val icons = pack.categories().flatMap { it.icons }.distinct()
        assertTrue("only ${icons.size} icons", icons.size > 3000)
        val broken = icons.filter { context.getDrawable(pack.resourceId(it)) !is AdaptiveIconDrawable }
        assertEquals(emptyList<String>(), broken)
    }

    @Test
    fun bitmapsHavePixels() {
        val mpv = checkNotNull(pack.bitmap("mpv", 144))
        assertEquals("plate colour", 0xFF8D348E.toInt(), mpv.getPixel(72, 8))
        assertEquals("white glyph", 0xFFFFFFFF.toInt(), mpv.getPixel(72, 45))
    }

    @Test
    fun missingAppsAreTheUnthemedOnes() {
        val pm = shadowOf(context.packageManager)
        fun install(pkg: String, cls: String) {
            val name = ComponentName(pkg, cls)
            pm.addActivityIfNotPresent(name)
            pm.addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        install("is.xyz.mpv", "is.xyz.mpv.MainActivity")
        install("com.example.unknown", "com.example.unknown.Main")
        assertEquals(listOf("com.example.unknown"), pack.missingApps().map { it.component.packageName })
    }
}
