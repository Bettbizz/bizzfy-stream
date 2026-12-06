package app.bizzfy.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.bizzfy.stream.data.model.NavTab
import app.bizzfy.stream.ui.theme.BizzfyColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TopBar(
    selected: NavTab,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "BIZZFY",
            color = BizzfyColors.Accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.width(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(NavTab.SEARCH, NavTab.HOME, NavTab.LIVE, NavTab.REPLAYS, NavTab.LEAGUES, NavTab.MY_LIST).forEach { tab ->
                val label = when (tab) {
                    NavTab.SEARCH -> "⌕ Search"
                    NavTab.MY_LIST -> "My Teams"
                    else -> tab.label
                }
                TopBarItem(
                    label = label,
                    selected = tab == selected,
                    onClick = { onSelect(tab) }
                )
            }
        }
        Spacer(Modifier.weight(1f))
        TopBarItem(
            label = "Settings",
            selected = selected == NavTab.SETTINGS,
            onClick = { onSelect(NavTab.SETTINGS) }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopBarItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (selected) BizzfyColors.Text else BizzfyColors.Muted
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(6.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = BizzfyColors.Text,
            pressedContainerColor = BizzfyColors.Text,
            contentColor = contentColor,
            focusedContentColor = Color.Black,
            pressedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, BizzfyColors.Focus),
                shape = RoundedCornerShape(6.dp)
            )
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
