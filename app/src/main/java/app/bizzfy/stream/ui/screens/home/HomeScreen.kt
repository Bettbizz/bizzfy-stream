package app.bizzfy.stream.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items
import androidx.tv.material3.Text
import app.bizzfy.stream.data.model.HomeRow
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.NavTab
import app.bizzfy.stream.ui.components.HeroBanner
import app.bizzfy.stream.ui.components.MediaRow
import app.bizzfy.stream.ui.components.TopBar
import app.bizzfy.stream.ui.theme.BizzfyColors

@Composable
fun HomeScreen(
    rows: List<HomeRow>,
    initialHero: MediaItem?,
    onPlay: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onToggleMyList: (MediaItem) -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var heroItem by remember { mutableStateOf<MediaItem?>(initialHero) }
    val firstRowFocus = remember { FocusRequester() }

    LaunchedEffect(initialHero?.id) {
        if (heroItem == null) heroItem = initialHero
    }
    LaunchedEffect(rows) {
        if (heroItem == null) {
            heroItem = rows.firstOrNull { it.items.isNotEmpty() }?.items?.firstOrNull()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BizzfyColors.Background)
    ) {
        TopBar(
            selected = selectedTab,
            onSelect = { tab ->
                selectedTab = tab
                onNavigateTab(tab)
            }
        )

        TvLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item(key = "hero") {
                HeroBanner(
                    item = heroItem,
                    onPlay = onPlay,
                    onMoreInfo = onOpenDetails,
                    onMyList = onToggleMyList,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            items(rows, key = { it.id }) { row ->
                val rowModifier = if (rows.firstOrNull()?.id == row.id) {
                    Modifier.focusRequester(firstRowFocus)
                } else Modifier
                MediaRow(
                    title = row.title,
                    items = row.items,
                    onItemFocused = { heroItem = it },
                    onItemClick = { item ->
                        // For live items go straight to play; for VOD go to details.
                        if (item.kind == "live") onPlay(item) else onOpenDetails(item)
                    },
                    modifier = rowModifier
                )
            }

            if (rows.isEmpty()) {
                item(key = "empty") {
                    Box(modifier = Modifier.fillMaxWidth().padding(56.dp)) {
                        Text("No content loaded. Check config.default.json.", color = BizzfyColors.Muted)
                    }
                }
            }
        }
    }
}
