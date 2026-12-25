package io.github.nikoleos.papirusadaptive

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser

data class Category(val title: String, val icons: List<String>)

data class App(val label: String, val component: ComponentName)

/** Reads what the pack contains, and what it lacks for the apps installed here. */
class IconPack(private val context: Context) {
    private val resources = context.resources
    private val bitmaps = LruCache<String, Bitmap>(400)

    fun categories(): List<Category> {
        val found = mutableListOf<Pair<String, MutableList<String>>>()
        forEachTag(R.xml.drawable) { parser ->
            when (parser.name) {
                "category" -> found += parser.getAttributeValue(null, "title") to mutableListOf()
                "item" -> found.lastOrNull()?.second?.add(parser.getAttributeValue(null, "drawable"))
            }
        }
        return found.map { (title, icons) -> Category(title, icons.distinct()) }
    }

    @SuppressLint("DiscouragedApi") // icon packs are addressed by name
    fun resourceId(icon: String): Int = resources.getIdentifier(icon, "drawable", context.packageName)

    fun bitmap(icon: String, size: Int): Bitmap? {
        val key = "$icon@$size"
        bitmaps[key]?.let { return it }
        val id = resourceId(icon).takeIf { it != 0 } ?: return null
        return context.getDrawable(id)?.toBitmap(size, size)?.also { bitmaps.put(key, it) }
    }

    fun missingApps(): List<App> {
        val themed = HashSet<ComponentName>()
        forEachTag(R.xml.appfilter) { parser ->
            if (parser.name == "item" || parser.name == "calendar") {
                parser.getAttributeValue(null, "component")
                    ?.removeSurrounding("ComponentInfo{", "}")
                    ?.let(ComponentName::unflattenFromString)
                    ?.let(themed::add)
            }
        }
        val pm = context.packageManager
        val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launchable, 0)
            .map { App(it.loadLabel(pm).toString(), ComponentName(it.activityInfo.packageName, it.activityInfo.name)) }
            .filter { it.component !in themed && it.component.packageName != context.packageName }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
    }

    private inline fun forEachTag(xml: Int, action: (XmlPullParser) -> Unit) {
        resources.getXml(xml).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) action(parser)
            }
        }
    }
}
