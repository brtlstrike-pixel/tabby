package mihon.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val MAX_TABS = 12

/** Browser-style tabs. Each tab id owns its own [Navigator] (back stack). */
@Stable
class TabsState internal constructor(ids: List<Int>, selected: Int, internal var nextId: Int) {
    val ids = mutableStateListOf<Int>().apply { addAll(ids) }
    var selectedId by mutableIntStateOf(selected)
        private set

    internal val navigators = HashMap<Int, Navigator>()

    fun select(id: Int) {
        if (id in ids) selectedId = id
    }

    fun add() {
        if (ids.size >= MAX_TABS) return
        val id = nextId++
        ids.add(id)
        selectedId = id
    }

    fun close(id: Int) {
        val index = ids.indexOf(id)
        if (index == -1 || ids.size == 1) return
        ids.removeAt(index)
        navigators.remove(id)
        if (selectedId == id) selectedId = ids[index.coerceAtMost(ids.lastIndex)]
    }

    companion object {
        val Saver = listSaver<TabsState, Int>(
            save = { listOf(it.selectedId, it.nextId) + it.ids },
            restore = { TabsState(it.drop(2), it[0], it[1]) },
        )
    }
}

@Composable
fun rememberTabsState(): TabsState = rememberSaveable(saver = TabsState.Saver) { TabsState(listOf(0), 0, 1) }

private fun labelFor(navigator: Navigator?, number: Int): String = when (val route = navigator?.current) {
    is MangaRoute -> "Manga"
    is BrowseSourceRoute -> "Source"
    is GlobalSearchRoute -> route.searchQuery.ifBlank { "Search" }
    is WebViewRoute -> route.initialTitle ?: "Web"
    else -> "Tab $number"
}

@Composable
fun TabStrip(state: TabsState, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(46.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val listState = rememberLazyListState()
            LaunchedEffect(state.selectedId) {
                val index = state.ids.indexOf(state.selectedId)
                if (index >= 0) listState.animateScrollToItem(index)
            }
            LazyRow(
                modifier = Modifier.weight(1f),
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(state.ids.toList(), key = { it }) { id ->
                    val selected = id == state.selectedId
                    val textColor = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            )
                            .clickable { state.select(id) }
                            .padding(start = 14.dp, end = if (state.ids.size > 1) 4.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = labelFor(state.navigators[id], state.ids.indexOf(id) + 1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                            color = textColor,
                            modifier = Modifier.widthIn(max = 110.dp),
                        )
                        if (state.ids.size > 1) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { state.close(id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("×", color = textColor, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { state.add() },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
