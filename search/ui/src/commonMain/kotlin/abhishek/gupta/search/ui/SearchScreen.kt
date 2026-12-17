package abhishek.gupta.search.ui

import abhishek.gupta.common.domain.model.Game
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.round
import org.koin.compose.viewmodel.koinViewModel

// MEDIUM top bar: 40dp title area + 64dp search row = 104dp expanded, 64dp collapsed.
// TitleAreaMax controls how high the search box sits: smaller number = search box higher.
private val TitleAreaMax = 40.dp
private val BarHeight = 64.dp
private val CardShape = RoundedCornerShape(20.dp)

// Breathing room between the pinned header (search box) and the first results row.
// Kept as a single constant so it stays the same whether the header is expanded
// or fully collapsed -- it never visually tightens or loosens as you scroll.
private val HeaderToContentGap = 16.dp

// One pill split in two pieces:
// Back button = left half (round on the LEFT, flat on the right).
private val BackPillShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
// Search bar = right half (flat on the left, round on the RIGHT).
private val SearchPillShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)

// ---------------------------------------------------------------------------
// Entry point (same signature as before -> no change needed in SearchGraph)
// ---------------------------------------------------------------------------
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    onClick: (Int) -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel = koinViewModel<SearchViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val query = rememberSaveable { mutableStateOf("") }

    SearchScreenContent(
        modifier = modifier.fillMaxSize(),
        uiState = uiState,
        query = query.value,
        onQueryChange = {
            query.value = it
            viewModel.updateQuery(it)
        },
        onClick = onClick,
        onBackClick = onBackClick
    )
}

@Composable
fun SearchScreenContent(
    modifier: Modifier = Modifier,
    uiState: SearchScreen.UiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onClick: (Int) -> Unit,
    onBackClick: () -> Unit
) {
    val gridState = rememberLazyGridState()

    // 0f = fully expanded (title visible), 1f = collapsed (only the search row).
    val rangePx = with(LocalDensity.current) { TitleAreaMax.toPx() }
    val collapse by remember(rangePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier.background(MaterialTheme.colors.background)) {

        // Results scroll BEHIND the header and the system bars (edge-to-edge).
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Same fixed gap below the header at every scroll position -- see
                // HeaderToContentGap above.
                top = statusTop + BarHeight + TitleAreaMax + HeaderToContentGap,
                bottom = navBottom + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                // Blank query: ignore any old results.
                query.isBlank() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Message(
                        title = "Search for any game",
                        body = "Type a name in the box above to get started."
                    )
                }

                uiState.isLoading -> items(6) { SkeletonCard() }

                uiState.error.isNotBlank() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Message(
                        title = "Something went wrong",
                        body = uiState.error,
                        isError = true
                    )
                }

                uiState.data.isNullOrEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Message(
                        title = "No results found",
                        body = "Try a different name."
                    )
                }

                else -> items(uiState.data.orEmpty()) { game ->
                    ResultCard(game = game, onClick = { onClick(game.id) })
                }
            }
        }

        CollapsingSearchHeader(
            collapse = { collapse },
            query = query,
            onQueryChange = onQueryChange,
            onBackClick = onBackClick
        )
    }
}

// ---------------------------------------------------------------------------
// Medium collapsing top bar
//   expanded : [ title ]
//              [ back | search field ]   <- one pill split in two pieces
//   collapsed:                           (title gone, search row stays pinned)
// It paints the page colour behind the status bar, so system icons stay readable
// in both light and dark mode.
// ---------------------------------------------------------------------------
@Composable
private fun CollapsingSearchHeader(
    collapse: () -> Float,
    query: String,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val page = MaterialTheme.colors.background
    val onPage = MaterialTheme.colors.onBackground
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val titleHeight = TitleAreaMax * (1f - collapse())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(page)
                // thin divider appears once the bar is collapsed
                drawLine(
                    color = onPage.copy(alpha = 0.10f * collapse()),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(top = statusTop)
    ) {
        // Title: shrinks to 0 height and fades out while scrolling.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(titleHeight)
                .clipToBounds()
                .graphicsLayer { alpha = (1f - collapse() * 1.5f).coerceIn(0f, 1f) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .padding(start = 20.dp, end = 20.dp, bottom = 4.dp)
            ) {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.h5.copy(fontWeight = FontWeight.Bold),
                    color = onPage
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(56.dp)
                    .clip(BackPillShape)
                    .background(onPage.copy(alpha = 0.10f))
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = onPage
                )
            }

            // thin gap so the two halves of the pill are visible as separate pieces
            Spacer(Modifier.size(2.dp))

            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val onPage = MaterialTheme.colors.onBackground

    // 0f = empty box (search icon), 1f = user is typing (cross icon)
    val typing = query.isNotEmpty()
    val t by animateFloatAsState(
        targetValue = if (typing) 1f else 0f,
        animationSpec = tween(180)
    )

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.height(56.dp),
        placeholder = {
            Text(
                text = "Search games…",
                color = onPage.copy(alpha = 0.5f),
                fontSize = 16.sp
            )
        },
        // Icon on the RIGHT: search icon turns into a cross while typing; tap the cross to clear.
        trailingIcon = {
            IconButton(
                onClick = { onQueryChange("") },
                enabled = typing
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = onPage.copy(alpha = 0.6f),
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - t
                            rotationZ = -90f * t
                        }
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (typing) "Clear" else null,
                        tint = onPage.copy(alpha = 0.8f),
                        modifier = Modifier.graphicsLayer {
                            alpha = t
                            rotationZ = 90f * (1f - t)
                        }
                    )
                }
            }
        },
        singleLine = true,
        shape = SearchPillShape,
        textStyle = MaterialTheme.typography.body1.copy(fontSize = 17.sp),
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = onPage.copy(alpha = 0.08f),
            textColor = onPage,
            cursorColor = MaterialTheme.colors.primary,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        )
    )
}

// ---------------------------------------------------------------------------
// Result card (image + name + rating + release date + metacritic badge)
// ---------------------------------------------------------------------------
@Composable
private fun ResultCard(game: Game, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(CardShape)
            .background(MaterialTheme.colors.onSurface.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = game.imageUrl,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Dark fade at the bottom -> white text readable in light + dark mode.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(130.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0f), Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Metacritic score badge (only if the game has one)
        val score = game.metacritic
        if (score != null && score > 0) {
            MetacriticBadge(
                score = score,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            )
        }

        val rating = game.rating?.takeIf { it > 0.0 }
        val released = formatReleased(game.released)

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = game.name,
                style = MaterialTheme.typography.subtitle1,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rating != null) {
                    Text(text = "★", color = Color(0xFFFFC107), fontSize = 12.sp)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = (round(rating * 10) / 10.0).toString(),
                        style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                } else {
                    // No rating from the API (0 or missing) -> dim placeholder so every card looks the same.
                    Text(text = "★", color = Color.White.copy(alpha = 0.35f), fontSize = 12.sp)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = "Not rated",
                        style = MaterialTheme.typography.caption,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
                if (released != null) {
                    Text(
                        text = "  •  ",
                        style = MaterialTheme.typography.caption,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Text(
                        text = released,
                        style = MaterialTheme.typography.caption,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MetacriticBadge(score: Int, modifier: Modifier = Modifier) {
    val badge = when {
        score >= 75 -> Color(0xFF4CAF50) // green
        score >= 50 -> Color(0xFFFFC107) // yellow
        else -> Color(0xFFF44336)        // red
    }
    Text(
        text = score.toString(),
        style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
        color = if (score in 50..74) Color.Black else Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(badge)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

private val MonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

// "2023-09-14" -> "Sep 2023", "2023" -> "2023", null/invalid -> null
private fun formatReleased(raw: String?): String? {
    val parts = raw?.split("-") ?: return null
    val year = parts.getOrNull(0)?.takeIf { it.length == 4 } ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull()?.let { MonthNames.getOrNull(it - 1) }
    return if (month != null) "$month $year" else year
}

// ---------------------------------------------------------------------------
// Skeleton and message states
// ---------------------------------------------------------------------------
@Composable
private fun SkeletonCard() {
    val pulse by rememberInfiniteTransition().animateFloat(
        initialValue = 0.06f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse)
    )
    val base = MaterialTheme.colors.onBackground
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(CardShape)
            .drawBehind { drawRect(base.copy(alpha = pulse)) }
    )
}

@Composable
private fun Message(title: String, body: String, isError: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = if (isError) MaterialTheme.colors.error else MaterialTheme.colors.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}