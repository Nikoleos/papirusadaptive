package io.github.nikoleos.papirusadaptive

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SOURCE_URL = "https://github.com/Nikoleos/papirusadaptive"

@Composable
fun PapirusTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = Color(0xFF8AB4F8))
        else -> lightColorScheme(primary = Color(0xFF3F51B5))
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/** [onPick] is set when a launcher asked for one icon: only the grid is shown then. */
@Composable
fun PapirusApp(pack: IconPack, onPick: ((String) -> Unit)?) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(R.string.tab_icons, R.string.tab_apply, R.string.tab_missing, R.string.tab_about)
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (onPick == null) {
                PrimaryTabRow(selectedTabIndex = tab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = tab == index,
                            onClick = { tab = index },
                            text = { Text(stringResource(title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
            when (if (onPick == null) tab else 0) {
                0 -> IconsScreen(pack, onPick)
                1 -> ApplyScreen()
                2 -> MissingScreen(pack)
                else -> AboutScreen()
            }
        }
    }
}

@Composable
private fun IconsScreen(pack: IconPack, onPick: ((String) -> Unit)?) {
    val categories by produceState(emptyList<Category>()) { value = withContext(Dispatchers.IO) { pack.categories() } }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var shown by rememberSaveable { mutableStateOf<String?>(null) }

    val all = remember(categories) { categories.filter { it.title != "New" }.flatMap { it.icons }.distinct() }
    val icons = remember(categories, query, selected) {
        val needle = query.trim().lowercase().replace(' ', '_')
        (categories.find { it.title == selected }?.icons ?: all).filter { needle in it }
    }

    if (onPick == null) HomeActions()
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.search_hint, all.size)) },
        trailingIcon = {
            if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text(stringResource(R.string.clear)) }
        },
        singleLine = true,
    )
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected == null, { selected = null }, { Text(stringResource(R.string.all)) }) }
        items(categories) { FilterChip(selected == it.title, { selected = it.title }, { Text(it.title) }) }
    }
    if (icons.isEmpty() && all.isNotEmpty()) {
        Text(stringResource(R.string.no_result), Modifier.padding(16.dp))
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(64.dp),
        // A new list starts at its top; the grid would otherwise follow the icon that was on screen.
        state = rememberSaveable(selected, query, saver = LazyGridState.Saver) { LazyGridState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
    ) {
        items(icons, key = { it }) { icon ->
            PackIcon(
                pack, icon, 144,
                Modifier.clickable { if (onPick != null) onPick(icon) else shown = icon }.padding(8.dp).aspectRatio(1f),
            )
        }
    }
    shown?.let { icon ->
        AlertDialog(
            onDismissRequest = { shown = null },
            confirmButton = { TextButton(onClick = { shown = null }) { Text(stringResource(R.string.close)) } },
            title = { Text(icon.replace('_', ' ')) },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PackIcon(pack, icon, 432, Modifier.size(144.dp))
                }
            },
        )
    }
}

/** Share, rate and support, on the first page as in the original app. */
@Composable
private fun HomeActions() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var supporting by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun action(icon: Int, label: Int, modifier: Modifier, onClick: () -> Unit) =
        FilledTonalButton(onClick, modifier, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
            Text(
                stringResource(label), Modifier.padding(start = 6.dp),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }

    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        action(R.drawable.ui_share, R.string.share, Modifier.weight(1f)) {
            val text = context.getString(R.string.share_text, SOURCE_URL)
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, null))
        }
        action(R.drawable.ui_rate, R.string.rate, Modifier.weight(1f)) { uriHandler.openUri(SOURCE_URL) }
        if (BuildConfig.DONATE_URL.isNotEmpty()) {
            action(R.drawable.ui_support, R.string.support, Modifier.weight(1f)) { supporting = true }
        }
    }
    if (supporting) {
        AlertDialog(
            onDismissRequest = { supporting = false },
            icon = { Icon(painterResource(R.drawable.ui_support), contentDescription = null) },
            title = { Text(stringResource(R.string.support_title)) },
            text = { Text(stringResource(R.string.support_text)) },
            dismissButton = { TextButton(onClick = { supporting = false }) { Text(stringResource(R.string.close)) } },
            confirmButton = {
                Button(onClick = {
                    supporting = false
                    uriHandler.openUri(BuildConfig.DONATE_URL)
                }) { Text(stringResource(R.string.donate)) }
            },
        )
    }
}

@Composable
private fun PackIcon(pack: IconPack, icon: String, pixels: Int, modifier: Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, icon) {
        value = withContext(Dispatchers.IO) { pack.bitmap(icon, pixels)?.asImageBitmap() }
    }
    Box(modifier) { bitmap?.let { Image(it, contentDescription = icon.replace('_', ' '), Modifier.fillMaxSize()) } }
}

@Composable
private fun ApplyScreen() {
    val context = LocalContext.current
    val launchers = remember { installedLaunchers(context) }
    fun start(intents: List<Intent>): Boolean = intents.any {
        try {
            context.startActivity(it)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                stringResource(R.string.apply_requirement),
                Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(if (launchers.isEmpty()) R.string.apply_none else R.string.apply_intro),
                Modifier.padding(16.dp),
            )
        }
        items(launchers, key = { it.packageName }) { launcher ->
            ListItem(
                supportingContent = { Text(launcher.packageName) },
                trailingContent = {
                    Button(onClick = {
                        val done = start(listOfNotNull(launcher.applyIntent)) ||
                            start(settingsIntent(launcher))
                        if (!done) Toast.makeText(context, R.string.apply_failed, Toast.LENGTH_LONG).show()
                    }) { Text(stringResource(if (launcher.applyIntent != null) R.string.apply else R.string.open)) }
                },
            ) { Text(launcher.label) }
        }
    }
}

@Composable
private fun MissingScreen(pack: IconPack) {
    val context = LocalContext.current
    val apps by produceState<List<App>?>(null) { value = withContext(Dispatchers.IO) { pack.missingApps() } }
    val missing = apps ?: return
    if (missing.isEmpty()) {
        Text(stringResource(R.string.missing_none), Modifier.padding(16.dp))
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.missing_intro, missing.size))
                Button(onClick = {
                    val list = missing.joinToString("\n") { "${it.label}: ${it.component.packageName}/${it.component.className}" }
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, list)
                    context.startActivity(Intent.createChooser(send, null))
                }) { Text(stringResource(R.string.missing_share)) }
            }
        }
        items(missing, key = { it.component.flattenToString() }) {
            ListItem(supportingContent = { Text(it.component.packageName) }) { Text(it.label) }
        }
    }
}

@Composable
private fun AboutScreen() {
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
        Text(stringResource(R.string.about_text))
        Button(onClick = { uriHandler.openUri(SOURCE_URL) }) { Text(stringResource(R.string.about_source)) }
        if (BuildConfig.DONATE_URL.isNotEmpty()) {
            Text(stringResource(R.string.support_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.support_text))
            Button(onClick = { uriHandler.openUri(BuildConfig.DONATE_URL) }) { Text(stringResource(R.string.donate)) }
        }
    }
}
