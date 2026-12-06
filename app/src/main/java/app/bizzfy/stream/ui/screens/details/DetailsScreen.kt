package app.bizzfy.stream.ui.screens.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.compose.foundation.BorderStroke
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.ui.theme.BizzfyColors
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DetailsScreen(
    item: MediaItem?,
    isSaved: Flow<Boolean>,
    onPlay: (MediaItem) -> Unit,
    onToggleMyList: (MediaItem) -> Unit,
    onBack: () -> Unit
) {
    val saved by isSaved.collectAsState(initial = false)
    val playFocus = remember { FocusRequester() }

    LaunchedEffect(item?.id) {
        if (item != null) {
            try { playFocus.requestFocus() } catch (_: Exception) {}
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BizzfyColors.Background)) {
        if (item == null) {
            Text("Item not found", modifier = Modifier.align(Alignment.Center), color = BizzfyColors.Muted)
            return@Box
        }

        if (item.backdrop.isNotBlank() || item.poster.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.backdrop.ifBlank { item.poster })
                    .size(1280, 720)
                    .crossfade(false)
                    .allowHardware(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    listOf(Color(0xF20A0A0A), Color(0xCC0A0A0A), Color(0x550A0A0A))
                )
            )
        )

        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 72.dp, bottom = 72.dp).width(700.dp)
        ) {
            val kicker = when (item.kind) {
                "live" -> "LIVE SPORTS"
                "replay" -> "REPLAY"
                "league" -> "LEAGUE"
                else -> item.kind.uppercase()
            }
            Text(
                text = kicker,
                color = if (item.kind == "live") BizzfyColors.Live else BizzfyColors.Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(item.title, fontSize = 46.sp, fontWeight = FontWeight.Black, color = BizzfyColors.Text, lineHeight = 48.sp)
            Spacer(Modifier.height(10.dp))
            val meta = buildList {
                if (item.kind == "live") {
                    if (item.channelName.isNotBlank()) add(item.channelName)
                    item.now?.title?.takeIf { it.isNotBlank() }?.let { add("Now: $it") }
                } else {
                    item.year?.let { add(it.toString()) }
                    if (item.rating.isNotBlank()) add(item.rating)
                    item.runtimeMin?.let { add("${it} min") }
                    if (item.genres.isNotEmpty()) add(item.genres.joinToString(" • "))
                }
            }.joinToString("  •  ")
            if (meta.isNotBlank()) Text(meta, color = BizzfyColors.Muted, fontSize = 14.sp)
            Spacer(Modifier.height(14.dp))
            if (item.description.isNotBlank()) {
                Text(
                    item.description,
                    color = Color(0xFFDCDCDC),
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val playLabel = when (item.kind) {
                    "live" -> "▶  Watch Live"
                    "replay" -> "▶  Play Replay"
                    "league" -> if (item.streams.isNotEmpty()) "▶  Play" else "▶  Open"
                    else -> "▶  Play"
                }
                ActionButton(
                    text = playLabel,
                    primary = true,
                    modifier = Modifier.focusRequester(playFocus),
                    onClick = { onPlay(item) }
                )
                ActionButton(
                    text = if (saved) "✓  In My Teams" else "+  My Teams",
                    primary = false,
                    onClick = { onToggleMyList(item) }
                )
                ActionButton(
                    text = "←  Back",
                    primary = false,
                    onClick = onBack
                )
            }

            if (item.seasons.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Episodes", color = BizzfyColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                item.seasons.flatMap { s -> s.episodes.map { s.number to it } }.take(8).forEach { (season, ep) ->
                    EpisodeRow(season = season, episode = ep, onPlay = { onPlay(ep) })
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActionButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) BizzfyColors.Text else Color(0x663A3A3A),
            focusedContainerColor = BizzfyColors.Text,
            contentColor = if (primary) Color.Black else BizzfyColors.Text,
            focusedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (primary) Color.Transparent else Color(0x55FFFFFF)), shape = RoundedCornerShape(4.dp)),
            focusedBorder = Border(BorderStroke(2.dp, BizzfyColors.Focus), shape = RoundedCornerShape(4.dp))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f)
    ) {
        Box(Modifier.padding(horizontal = 22.dp, vertical = 10.dp)) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeRow(season: Int, episode: MediaItem, onPlay: () -> Unit) {
    Surface(
        onClick = onPlay,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x33222222),
            focusedContainerColor = BizzfyColors.Text,
            contentColor = BizzfyColors.Text,
            focusedContentColor = Color.Black
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("S$season • ${episode.title}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}
