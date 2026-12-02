package app.atc.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.atc.player.PlayerViewModel
import app.atc.player.data.Airport
import app.atc.player.data.Station
import kotlinx.coroutines.delay

private enum class Tab(val label: String) { Home("Listen"), Browse("Airports"), Settings("More") }

@Composable
fun AtcApp(vm: PlayerViewModel) {
    var tab by remember { mutableStateOf(Tab.Home) }
    var airport by remember { mutableStateOf<Airport?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    val current by vm.current.collectAsStateWithLifecycle()

    BackHandler(enabled = showPlayer) { showPlayer = false }
    BackHandler(enabled = !showPlayer && airport != null) { airport = null }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        Scaffold(
            containerColor = Palette.Bg,
            bottomBar = {
                Column {
                    AnimatedVisibility(current != null) { MiniPlayer(vm) { showPlayer = true } }
                    NavigationBar(containerColor = Palette.Surface) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t, onClick = { tab = t; airport = null },
                                icon = {
                                    Icon(
                                        when (t) { Tab.Home -> Icons.Filled.Headphones; Tab.Browse -> Icons.Filled.FlightTakeoff; Tab.Settings -> Icons.Filled.Tune },
                                        t.label,
                                    )
                                },
                                label = { Text(t.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color0, indicatorColor = Palette.Amber,
                                    unselectedIconColor = Palette.Muted, selectedTextColor = Palette.Amber, unselectedTextColor = Palette.Muted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                val a = airport
                when {
                    a != null -> AirportScreen(vm, a) { airport = null }
                    tab == Tab.Home -> HomeScreen(vm)
                    tab == Tab.Browse -> BrowseScreen(vm) { airport = it }
                    else -> MoreScreen(vm)
                }
            }
        }
        AnimatedVisibility(
            showPlayer && current != null,
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) { NowPlaying(vm) { showPlayer = false } }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color(0xFF1A1200)

@Composable
private fun MiniPlayer(vm: PlayerViewModel, onOpen: () -> Unit) {
    val s by vm.current.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val station = s ?: return
    Row(
        Modifier.fillMaxWidth().background(Palette.SurfaceHi).clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActivityBars(playing, Modifier.width(44.dp), bars = 6, height = 28.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(station.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(station.subtitle, color = Palette.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(vm::toggle) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", tint = Palette.Amber) }
        IconButton(vm::stop) { Icon(Icons.Filled.Close, "Stop", tint = Palette.Muted) }
    }
}

@Composable
private fun HomeScreen(vm: PlayerViewModel) {
    val favs by vm.favorites.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(20.dp, 24.dp, 20.dp, 8.dp)) {
                Text("ATC", style = MaterialTheme.typography.headlineMedium, color = Palette.Amber)
                Text("Live air traffic control, anywhere.", color = Palette.Muted)
            }
        }
        item { SectionLabel("Favorites") }
        if (favs.isEmpty()) item {
            EmptyState(Icons.Outlined.FavoriteBorder, "No favorites yet", "Tap the heart on any feed to pin it here.")
        }
        items(favs, key = { "f" + it.url }) { s ->
            StationRow(s, current?.url == s.url, true, { vm.play(s) }, { vm.toggleFavorite(s) })
        }
        if (recents.isNotEmpty()) {
            item { SectionLabel("Recently played") }
            items(recents, key = { "r" + it.url }) { s ->
                StationRow(s, current?.url == s.url, vm.isFavorite(s), { vm.play(s) }, { vm.toggleFavorite(s) })
            }
        }
    }
}

@Composable
private fun BrowseScreen(vm: PlayerViewModel, onOpen: (Airport) -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = remember(q) { vm.airports.filter { it.matches(q) } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Airports", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp, 24.dp, 20.dp, 8.dp))
        OutlinedTextField(
            q, { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = { Text("ICAO, IATA, city or country") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Filled.Close, "Clear") } },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Palette.Amber, unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = Palette.Surface, unfocusedContainerColor = Palette.Surface,
            ),
        )
        Spacer(Modifier.height(8.dp))
        if (vm.airports.isEmpty()) EmptyState(Icons.Filled.FlightTakeoff, "Catalog is empty", "Add your own streams under More.")
        else if (list.isEmpty()) EmptyState(Icons.Filled.SearchOff, "No match", "Try an ICAO code like KJFK or EGLL.")
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            items(list, key = { it.icao }) { a ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(a) }.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(a.icao, Modifier.width(66.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${a.city}, ${a.country}", color = Palette.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${a.feeds.size}", color = Palette.Muted)
                    Icon(Icons.Filled.ChevronRight, null, tint = Palette.Muted)
                }
            }
        }
    }
}

@Composable
private fun AirportScreen(vm: PlayerViewModel, a: Airport, onBack: () -> Unit) {
    val favs by vm.favorites.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item {
            Column(Modifier.padding(8.dp, 8.dp, 20.dp, 12.dp)) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column(Modifier.padding(start = 12.dp)) {
                    Badge(buildString { append(a.icao); if (a.iata.isNotBlank()) append(" · ${a.iata}") })
                    Spacer(Modifier.height(10.dp))
                    Text(a.name, style = MaterialTheme.typography.headlineMedium)
                    Text("${a.city}, ${a.country}", color = Palette.Muted)
                }
            }
        }
        item { SectionLabel("Frequencies") }
        items(a.feeds, key = { it.url }) { f ->
            val s = a.station(f)
            StationRow(s, current?.url == s.url, favs.any { it.url == s.url }, { vm.play(s) }, { vm.toggleFavorite(s) })
        }
    }
}

@Composable
private fun MoreScreen(vm: PlayerViewModel) {
    val custom by vm.custom.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text("More", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp, 24.dp, 20.dp, 8.dp)) }
        item { SectionLabel("Custom streams") }
        items(custom, key = { "c" + it.url }) { s ->
            StationRow(s, current?.url == s.url, vm.isFavorite(s), { vm.play(s) }, { vm.toggleFavorite(s) }, { vm.removeCustom(s) })
        }
        item {
            FilledTonalButton(
                { adding = true }, Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Palette.SurfaceHi),
            ) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Add streams") }
        }
        item { SectionLabel("History") }
        item {
            TextButton({ vm.clearRecents() }, Modifier.padding(horizontal = 12.dp)) { Text("Clear recently played", color = Palette.Muted) }
        }
        item { SectionLabel("About") }
        item {
            Text(
                "ATC streams live air traffic control radio. Audio belongs to the volunteers and " +
                    "services that provide it; this app only plays public streams.\n\nVersion 1.0.0",
                color = Palette.Muted, modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
    if (adding) AddStreamDialog({ adding = false }, vm::importCustom)
}

@Composable
private fun AddStreamDialog(onDismiss: () -> Unit, onImport: (String) -> Int) {
    var text by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Palette.Surface,
        title = { Text("Add streams") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("One per line: a stream URL or a mount name like kjfk_twr. Optional name: JFK Tower | kjfk_twr", color = Palette.Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(text, { text = it; result = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp), isError = result == 0)
                if (result == 0) Text("Nothing recognised.", color = Palette.Danger, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton({ val n = onImport(text); result = n; if (n > 0) onDismiss() }, enabled = text.isNotBlank()) {
                Text("Add", color = if (text.isNotBlank()) Palette.Amber else Palette.Muted)
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Palette.Muted) } },
    )
}

@Composable
private fun NowPlaying(vm: PlayerViewModel, onClose: () -> Unit) {
    val s by vm.current.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val buffering by vm.buffering.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val favs by vm.favorites.collectAsStateWithLifecycle()
    val sleepEnd by vm.sleepEnd.collectAsStateWithLifecycle()
    val station = s ?: return
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepEnd) { while (sleepEnd > 0) { now = System.currentTimeMillis(); delay(1000) } }
    val fav = favs.any { it.url == station.url }

    Column(
        Modifier.fillMaxSize().background(Palette.Bg).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.Filled.KeyboardArrowDown, "Close", modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.weight(1f))
            val (label, color) = when {
                error -> "RECONNECTING" to Palette.Danger
                buffering -> "BUFFERING" to Palette.Amber
                playing -> "LIVE" to Palette.Live
                else -> "PAUSED" to Palette.Muted
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            }
            Spacer(Modifier.width(8.dp))
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Palette.Surface).padding(vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) { ActivityBars(playing && !buffering, height = 110.dp) }
        Spacer(Modifier.height(32.dp))
        Text(station.title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(station.subtitle, color = Palette.Muted, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ vm.toggleFavorite(station) }, Modifier.size(52.dp)) {
                Icon(if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorite", tint = if (fav) Palette.Amber else Palette.Muted, modifier = Modifier.size(28.dp))
            }
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(Palette.Amber).clickable(onClick = vm::toggle),
                contentAlignment = Alignment.Center,
            ) {
                if (buffering) CircularProgressIndicator(color = Color0, modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                else Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", tint = Color0, modifier = Modifier.size(44.dp))
            }
            IconButton({ vm.stop(); onClose() }, Modifier.size(52.dp)) {
                Icon(Icons.Filled.Stop, "Stop", tint = Palette.Muted, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        val remaining = if (sleepEnd > 0) ((sleepEnd - now) / 1000).coerceAtLeast(0) else 0
        Text(
            if (sleepEnd > 0) "SLEEP IN %d:%02d".format(remaining / 60, remaining % 60) else "SLEEP TIMER",
            style = MaterialTheme.typography.labelSmall, color = if (sleepEnd > 0) Palette.Amber else Palette.Muted,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "1h", 90 to "90m").forEach { (m, label) ->
                val selected = (m == 0 && sleepEnd == 0L)
                FilterChip(
                    selected, { vm.setSleep(m) }, { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Palette.Surface, labelColor = Palette.Text,
                        selectedContainerColor = Palette.Amber, selectedLabelColor = Color0,
                    ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
