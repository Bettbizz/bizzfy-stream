package app.bizzfy.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.NavTab
import app.bizzfy.stream.data.model.PlaybackInfo
import app.bizzfy.stream.ui.screens.details.DetailsScreen
import app.bizzfy.stream.ui.screens.home.HomeScreen
import app.bizzfy.stream.ui.screens.live.LiveTvScreen
import app.bizzfy.stream.ui.screens.mylist.MyListScreen
import app.bizzfy.stream.ui.screens.player.PlayerScreen
import app.bizzfy.stream.ui.screens.search.SearchScreen
import app.bizzfy.stream.ui.theme.BizzfyColors
import app.bizzfy.stream.ui.theme.BizzfyTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as BizzfyStreamApp).repository
        setContent {
            BizzfyTheme {
                Box(Modifier.fillMaxSize().background(BizzfyColors.Background)) {
                    AppNav(repo = repo)
                }
            }
        }
    }
}

@Composable
private fun AppNav(repo: app.bizzfy.stream.data.repo.ContentRepository) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val homeRows by repo.observeHomeRows().collectAsState(initial = emptyList())
    val myList = remember(homeRows) { homeRows.firstOrNull { it.id == "my_list" }?.items.orEmpty() }
    val liveItems = remember(homeRows) { homeRows.firstOrNull { it.id == "live_now" }?.items.orEmpty() }
    val hero = remember(homeRows) {
        homeRows.firstOrNull { it.id == repo.configHeroRowId() }?.items?.firstOrNull()
            ?: homeRows.firstOrNull { it.items.isNotEmpty() }?.items?.firstOrNull()
    }

    fun goTab(tab: NavTab) {
        when (tab) {
            NavTab.HOME -> nav.navigate("home") { launchSingleTop = true; popUpTo("home") { inclusive = false } }
            NavTab.SEARCH -> nav.navigate("search") { launchSingleTop = true }
            NavTab.LIVE -> nav.navigate("live") { launchSingleTop = true }
            NavTab.REPLAYS -> nav.navigate("catalog/replay") { launchSingleTop = true }
            NavTab.LEAGUES -> nav.navigate("catalog/league") { launchSingleTop = true }
            NavTab.MY_LIST -> nav.navigate("mylist") { launchSingleTop = true }
            NavTab.SETTINGS -> { /* M1: settings screen not implemented yet */ }
        }
    }

    fun openDetails(item: MediaItem) {
        nav.navigate("details/${item.id}")
    }

    fun playItem(item: MediaItem) {
        if (item.streams.isEmpty() && item.seasons.isNotEmpty()) {
            openDetails(item)
            return
        }
        if (item.streams.isEmpty()) {
            // No direct streams (e.g. series container) - open details.
            openDetails(item)
            return
        }
        nav.navigate("player/${item.id}")
    }

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                rows = homeRows,
                initialHero = hero,
                onPlay = { playItem(it) },
                onOpenDetails = { openDetails(it) },
                onToggleMyList = { item -> scope.launch { repo.toggleMyList(item) } },
                onNavigateTab = { goTab(it) }
            )
        }
        composable("search") {
            SearchScreen(
                onSearch = { q -> repo.search(q) },
                onPlay = { playItem(it) },
                onOpenDetails = { openDetails(it) }
            )
        }
        composable("live") {
            LiveTvScreen(items = liveItems, onPlay = { playItem(it) }, title = "Live Now")
        }
        composable("mylist") {
            MyListScreen(
                items = myList,
                onPlay = { playItem(it) },
                onOpenDetails = { openDetails(it) }
            )
        }
        composable(
            "catalog/{kind}",
            arguments = listOf(navArgument("kind") { type = NavType.StringType })
        ) { backStack ->
            val kind = backStack.arguments?.getString("kind").orEmpty()
            val rowId = when (kind) {
                "replay" -> "replays"
                "league" -> "leagues"
                else -> kind
            }
            val items = remember(homeRows, rowId) {
                homeRows.firstOrNull { it.id == rowId }?.items.orEmpty()
            }
            val title = when (kind) {
                "replay" -> "Replays & Highlights"
                "league" -> "Leagues"
                else -> kind.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            LiveTvScreen(
                items = items,
                onPlay = { item -> if (item.streams.isNotEmpty()) playItem(item) else openDetails(item) },
                title = title,
                emptyMessage = "No $title available yet. Add items in config.default.json."
            )
        }
        composable(
            "details/{itemId}",
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStack ->
            val itemId = backStack.arguments?.getString("itemId").orEmpty()
            var item by remember(itemId) { mutableStateOf<MediaItem?>(null) }
            LaunchedEffect(itemId) { item = repo.getItem(itemId) }
            DetailsScreen(
                item = item,
                isSaved = repo.observeIsSaved(itemId),
                onPlay = { playItem(it) },
                onToggleMyList = { target -> scope.launch { repo.toggleMyList(target) } },
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            "player/{itemId}",
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStack ->
            val itemId = backStack.arguments?.getString("itemId").orEmpty()
            var playback by remember(itemId) { mutableStateOf<PlaybackInfo?>(null) }
            var notFound by remember(itemId) { mutableStateOf(false) }
            LaunchedEffect(itemId) {
                playback = repo.getPlayback(itemId)
                notFound = playback == null
            }
            val p = playback
            if (p != null) {
                PlayerScreen(
                    item = p.item,
                    stream = p.stream,
                    startPositionMs = p.startPositionMs,
                    onProgress = { pos, dur -> scope.launch { repo.saveProgress(p.item, pos, dur) } },
                    onBack = { nav.popBackStack() }
                )
            } else if (notFound) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            }
        }
    }
}
