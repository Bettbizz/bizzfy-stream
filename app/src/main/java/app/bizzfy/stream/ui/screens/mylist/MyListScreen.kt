package app.bizzfy.stream.ui.screens.mylist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.Text
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.ui.components.MediaRow
import app.bizzfy.stream.ui.theme.BizzfyColors

@Composable
fun MyListScreen(
    items: List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit
) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().background(BizzfyColors.Background).padding(56.dp)) {
            Text("My Teams is empty. Add matches, leagues, or replays from details.", color = BizzfyColors.Muted)
        }
        return
    }
    TvLazyColumn(Modifier.fillMaxSize().background(BizzfyColors.Background).padding(top = 24.dp)) {
        item {
            MediaRow(
                title = "My Teams & Games",
                items = items,
                onItemFocused = {},
                onItemClick = { item -> if (item.kind == "live" || item.streams.isNotEmpty()) onPlay(item) else onOpenDetails(item) }
            )
        }
    }
}
