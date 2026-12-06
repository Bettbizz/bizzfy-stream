package app.bizzfy.stream.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items
import androidx.tv.material3.Text
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.ui.components.MediaRow
import app.bizzfy.stream.ui.theme.BizzfyColors
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    onSearch: suspend (String) -> List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        scope.launch {
            results = onSearch(query)
            hasSearched = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BizzfyColors.Background)
            .padding(horizontal = 56.dp, vertical = 24.dp)
    ) {
        Text("Search Sports", color = BizzfyColors.Text, fontSize = 30.sp)
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = BizzfyColors.Text, fontSize = 20.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .background(Color(0xFF1E1E1E), RoundedCornerShape(6.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { inner ->
                if (query.isBlank()) Text("Search teams, leagues, or matches...", color = BizzfyColors.Muted, fontSize = 18.sp)
                inner()
            }
        )
        Spacer(Modifier.height(10.dp))
        Text("Press Enter/Search. Results come from your configured sports feed.", color = BizzfyColors.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        TvLazyColumn(modifier = Modifier.fillMaxSize()) {
            if (results.isNotEmpty()) {
                item {
                    MediaRow(
                        title = "Results",
                        items = results,
                        onItemFocused = {},
                        onItemClick = { item -> if (item.kind == "live" || item.streams.isNotEmpty()) onPlay(item) else onOpenDetails(item) }
                    )
                }
            } else if (hasSearched) {
                item { Text("No results for \"$query\".", color = BizzfyColors.Muted, fontSize = 16.sp) }
            }
        }
    }
}
