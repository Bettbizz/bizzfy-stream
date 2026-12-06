package app.bizzfy.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeroBanner(
    item: MediaItem?,
    onPlay: (MediaItem) -> Unit,
    onMoreInfo: (MediaItem) -> Unit,
    onMyList: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(420.dp)
            .background(BizzfyColors.Background)
    ) {
        if (item != null && (item.backdrop.isNotBlank() || item.poster.isNotBlank())) {
            val model = item.backdrop.ifBlank { item.poster }
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(model)
                    .size(1280, 720)
                    .crossfade(false)
                    .allowHardware(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Darken image for readability
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF20A0A0A),
                            Color(0xCC0A0A0A),
                            Color(0x660A0A0A),
                            Color(0x220A0A0A)
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, BizzfyColors.Background),
                        startY = 200f
                    )
                )
        )

        if (item != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 56.dp, bottom = 36.dp)
                    .width(620.dp)
            ) {
                val kicker = when (item.kind) {
                    "live" -> "LIVE SPORTS"
                    "replay" -> "REPLAY"
                    "league" -> "LEAGUE"
                    else -> "FEATURED"
                }
                Text(
                    text = kicker,
                    color = if (item.kind == "live") BizzfyColors.Live else BizzfyColors.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.title,
                    color = BizzfyColors.Text,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 46.sp
                )
                Spacer(Modifier.height(10.dp))
                val meta = buildList {
                    if (item.kind == "live") {
                        if (item.channelName.isNotBlank()) add(item.channelName)
                        item.now?.title?.takeIf { it.isNotBlank() }?.let { add("Now: $it") }
                        item.next?.title?.takeIf { it.isNotBlank() }?.let { add("Next: $it") }
                    } else {
                        item.year?.let { add(it.toString()) }
                        if (item.rating.isNotBlank()) add(item.rating)
                        item.runtimeMin?.let { add("${it}m") }
                        if (item.genres.isNotEmpty()) add(item.genres.take(3).joinToString(" • "))
                    }
                }.joinToString("  •  ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = BizzfyColors.Muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        color = Color(0xFFD8D8D8),
                        fontSize = 15.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 22.sp
                    )
                    Spacer(Modifier.height(18.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val playLabel = when (item.kind) {
                        "live" -> "▶  Watch Live"
                        "replay" -> "▶  Play Replay"
                        "league" -> "▶  Open League"
                        else -> "▶  Play"
                    }
                    HeroButton(
                        text = playLabel,
                        primary = true,
                        onClick = { onPlay(item) }
                    )
                    HeroButton(
                        text = "ℹ  Details",
                        primary = false,
                        onClick = { onMoreInfo(item) }
                    )
                    HeroButton(
                        text = "+  My Teams",
                        primary = false,
                        onClick = { onMyList(item) }
                    )
                }
            }
        } else {
            Text(
                text = "Loading Bizzfy Stream...",
                modifier = Modifier.align(Alignment.Center),
                color = BizzfyColors.Muted,
                fontSize = 20.sp
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeroButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) BizzfyColors.Text else Color(0x663A3A3A),
            focusedContainerColor = BizzfyColors.Text,
            pressedContainerColor = Color(0xFFDDDDDD),
            contentColor = if (primary) Color.Black else BizzfyColors.Text,
            focusedContentColor = Color.Black,
            pressedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (primary) Color.Transparent else Color(0x55FFFFFF)), shape = RoundedCornerShape(4.dp)),
            focusedBorder = Border(BorderStroke(2.dp, BizzfyColors.Focus), shape = RoundedCornerShape(4.dp))
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

