package app.bizzfy.stream.ui.screens.live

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
fun LiveTvScreen(
    items: List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    title: String = "Live Sports",
    emptyMessage: String = "No sports content configured yet. Add your sports API/streams in assets/config.default.json."
) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().background(BizzfyColors.Background).padding(56.dp)) {
            Text(emptyMessage, color = BizzfyColors.Muted)
        }
        return
    }
    TvLazyColumn(Modifier.fillMaxSize().background(BizzfyColors.Background).padding(top = 24.dp)) {
        item {
            MediaRow(
                title = title,
                items = items,
                onItemFocused = {},
                onItemClick = onPlay
            )
        }
    }
}
