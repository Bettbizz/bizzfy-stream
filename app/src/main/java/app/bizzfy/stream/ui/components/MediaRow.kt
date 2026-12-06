package app.bizzfy.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.StandardCardLayout
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.ui.theme.BizzfyColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MediaRow(
    title: String,
    items: List<MediaItem>,
    onItemFocused: (MediaItem) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val listState = rememberTvLazyListState()
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Text(
            text = title,
            color = BizzfyColors.Text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 56.dp, bottom = 10.dp)
        )
        TvLazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { _, item -> "${title}_${item.id}" }) { _, item ->
                MediaCard(
                    item = item,
                    onFocused = { onItemFocused(item) },
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MediaCard(
    item: MediaItem,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val image = item.poster.ifBlank { item.backdrop }
    StandardCardLayout(
        modifier = modifier
            .width(if (item.kind == "live") 300.dp else 220.dp)
            .onFocusChanged { if (it.isFocused) onFocused() },
        imageCard = {
            Card(
                onClick = onClick,
                shape = CardDefaults.shape(shape = RoundedCornerShape(6.dp)),
                colors = CardDefaults.colors(containerColor = BizzfyColors.Surface2),
                border = CardDefaults.border(
                    focusedBorder = Border(
                        border = androidx.tv.material3.BorderStroke(3.dp, BizzfyColors.Focus),
                        shape = RoundedCornerShape(6.dp)
                    )
                ),
                scale = CardDefaults.scale(focusedScale = 1.08f),
            ) {
                Box(
                    modifier = Modifier
                        .width(if (item.kind == "live") 300.dp else 220.dp)
                        .height(if (item.kind == "live") 168.dp else 124.dp)
                ) {
                    if (image.isNotBlank()) {
                        AsyncImage(
                            model = image,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF2A2A2A), Color(0xFF141414))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.title.take(1).uppercase(),
                                color = BizzfyColors.Muted,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xAA000000)),
                                    startY = 60f
                                )
                            )
                    )

                    if (item.kind == "live") {
                        Box(
                            modifier = Modifier
                                .padding(10.dp)
                                .background(BizzfyColors.Live, RoundedCornerShape(3.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (item.kind == "live" && item.channelName.isNotBlank()) item.channelName else item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            item.kind == "live" -> item.now?.title?.takeIf { it.isNotBlank() } ?: item.description
                            item.description.startsWith("Resume ") -> item.description
                            else -> listOfNotNull(item.year?.toString(), item.rating.takeIf { it.isNotBlank() }).joinToString(" • ")
                        }
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                color = Color(0xFFD0D0D0),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        title = {}
    )
}
