package io.github.nikoleos.papirusadaptive

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val pack = IconPack(applicationContext)
        val picking = intent?.action in PICK_ACTIONS
        setContent {
            PapirusTheme { PapirusApp(pack, onPick = if (picking) { icon -> returnIcon(pack, icon) } else null) }
        }
    }

    /** Answers a launcher that asked for a single icon. */
    private fun returnIcon(pack: IconPack, icon: String) {
        val result = Intent()
            .putExtra("icon", pack.bitmap(icon, 192))
            .putExtra(
                "android.intent.extra.shortcut.ICON_RESOURCE",
                Intent.ShortcutIconResource.fromContext(this, pack.resourceId(icon)),
            )
        setResult(Activity.RESULT_OK, result)
        finish()
    }

    private companion object {
        val PICK_ACTIONS = setOf(
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "net.oneplus.launcher.icons.ACTION_PICK_ICON",
            "com.novalauncher.THEME",
            "ch.deletescape.lawnchair.ICONPACK",
        )
    }
}
