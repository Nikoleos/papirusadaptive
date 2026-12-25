package io.github.nikoleos.papirusadaptive

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class Launcher(val label: String, val packageName: String, val applyIntent: Intent?)

/** Home apps installed here, with the "apply this pack" intent for those that document one. */
fun installedLaunchers(context: Context): List<Launcher> {
    val pm = context.packageManager
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return pm.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != "com.android.settings" } // FallbackHome
        .map {
            val name = it.activityInfo.packageName
            Launcher(it.activityInfo.applicationInfo.loadLabel(pm).toString(), name, applyIntent(name, context.packageName))
        }
        .sortedBy { it.label.lowercase() }
}

private fun applyIntent(launcher: String, pack: String): Intent? = when {
    launcher == "com.teslacoilsw.launcher" -> Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME")
        .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO")
        .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", pack)

    launcher.startsWith("app.lawnchair") -> Intent("app.lawnchair.APPLY_ICONS")
        .putExtra("packageName", pack)

    launcher.startsWith("ch.deletescape.lawnchair") -> Intent("ch.deletescape.lawnchair.APPLY_ICONS")
        .putExtra("packageName", pack)

    launcher.startsWith("ginlemon.flower") -> Intent("ginlemon.smartlauncher.setGSLTHEME")
        .putExtra("package", pack)

    launcher == "org.adw.launcher" || launcher == "org.adwfreak.launcher" -> Intent("org.adw.launcher.SET_THEME")
        .putExtra("org.adw.launcher.theme.NAME", pack)

    else -> null
}?.setPackage(launcher)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** Opens the launcher's own settings, or failing that the launcher itself. */
fun settingsIntent(launcher: Launcher): List<Intent> = listOf(
    Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(launcher.packageName),
    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(launcher.packageName),
).onEach { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
