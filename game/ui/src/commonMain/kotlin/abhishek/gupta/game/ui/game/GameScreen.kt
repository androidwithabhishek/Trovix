package abhishek.gupta.game.ui.game

import abhishek.gupta.common.domain.model.Game
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlin.math.round
import org.koin.compose.viewmodel.koinViewModel

private val HeroHeight = 440.dp
private val TopBarHeight = 64.dp
private val CardShape = RoundedCornerShape(20.dp)

// ---------------------------------------------------------------------------
// Entry point (same signature as before -> no change needed in GameNavGraph)
// ---------------------------------------------------------------------------
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    onFavoriteClick: () -> Unit,
    onSearchClick: () -> Unit,
    onGameClick: (Int) -> Unit
) {
    val viewModel = koinViewModel<GameViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    GameScreenContent(
        modifier = modifier.fillMaxSize(),
        uiState = uiState,
        onFavoriteClick = onFavoriteClick,
        onSearchClick = onSearchClick,
        onClick = onGameClick,
        onLoadMore = viewModel::getGames,
        onRetry = viewModel::getGames
    )
}

@Composable
fun GameScreenContent(
    modifier: Modifier = Modifier,
    uiState: GameScreen.UiState,
    onFavoriteClick: () -> Unit,
    onSearchClick: () -> Unit,
    onClick: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val listState = rememberLazyListState()

    // 0f = top of list (hero visible), 1f = scrolled -> top bar becomes solid.
    val fadePx = with(LocalDensity.current) { 260.dp.toPx() }
    val topBarProgress by remember(fadePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / fadePx).coerceIn(0f, 1f)
        }
    }

    // Infinite scroll: ask for the next page when the last 3 items are on screen.
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            last >= info.totalItemsCount - 3
        }
    }
    val canLoadMore = uiState.data != null && !uiState.isLoading && uiState.error.isBlank()
    LaunchedEffect(nearEnd, canLoadMore) {
        if (nearEnd && canLoadMore) onLoadMore()
    }

    val featured = uiState.data?.firstOrNull()
    val rows = remember(uiState.data) { uiState.data.orEmpty().drop(1).chunked(2) }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier.background(MaterialTheme.colors.background)) {
        when {
            featured == null && uiState.error.isNotBlank() ->
                CenteredMessage(message = uiState.error, onRetry = onRetry)

            featured == null -> LoadingSkeleton()

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                // No top padding: the hero draws behind the status bar (edge-to-edge).
                // Bottom padding keeps the last row clear of the navigation bar.
                contentPadding = PaddingValues(bottom = navBarBottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                item {
                    FeaturedHero(game = featured, onClick = { onClick(featured.id) })
                }

                item {
                    Text(
                        text = "Popular games",
                        style = MaterialTheme.typography.h5.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colors.onBackground,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 0.dp)
                    )
                }


                item {
                    Spacer(modifier = Modifier.height(5.dp))
                }


                items(rows) { row ->
                    GameRow(row = row, onClick = onClick)
                }

                if (uiState.isLoading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }

                if (uiState.error.isNotBlank()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Couldn't load more games",
                                style = MaterialTheme.typography.body2,
                                color = MaterialTheme.colors.onBackground.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRetry) { Text("Retry") }
                        }
                    }
                }
            }
        }

        // Always on top of the list. Reads scroll progress only while drawing.
        GameTopBar(
            progress = { topBarProgress },
            onSearchClick = onSearchClick,
            onFavoriteClick = onFavoriteClick
        )
    }
}

// ---------------------------------------------------------------------------
// Top bar: transparent over the hero, turns solid after you scroll.
// Uses the theme background colour so the system bar icons (dark in light mode,
// light in dark mode) always stay readable.
// ---------------------------------------------------------------------------
@Composable
private fun GameTopBar(
    progress: () -> Float,
    onSearchClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val page = MaterialTheme.colors.background
    val line = MaterialTheme.colors.onBackground
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val p = progress()
                fun a(base: Float) = base + (1f - base) * p
                drawRect(
                    Brush.verticalGradient(
                        0f to page.copy(alpha = a(0.96f)),
                        0.55f to page.copy(alpha = a(0.78f)),
                        1f to page.copy(alpha = a(0f))
                    )
                )
                drawLine(
                    color = line.copy(alpha = 0.10f * p),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(top = statusBarTop)
            .height(TopBarHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.h5.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colors.onBackground
            )
            Text(
                text = "Trending games",
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colors.onBackground.copy(alpha = 0.9f)
            )
        }
        RoundIconButton(Icons.Default.Search, "Search", onSearchClick)
        Spacer(Modifier.size(10.dp))
        RoundIconButton(
            Icons.Default.Bookmark,
            "Saved games",
            onFavoriteClick
        )
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.10f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colors.onBackground
        )
    }
}

// ---------------------------------------------------------------------------
// Featured hero (first game). Fades into the page colour -> works in both modes.
// ---------------------------------------------------------------------------
@Composable
private fun FeaturedHero(game: Game, onClick: () -> Unit) {
    val page = MaterialTheme.colors.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeroHeight)
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = game.imageUrl,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom fade into the page colour (use page.copy(alpha = 0f), not Color.Transparent,
        // otherwise the gradient looks grey in light mode).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to page.copy(alpha = 0f),
                        0.75f to page.copy(alpha = 0.85f),
                        1f to page
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {

            Spacer(Modifier.height(10.dp))
            Text(
                text = game.name,
                style = MaterialTheme.typography.h4.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            GameMeta(
                game = game,
                textColor = MaterialTheme.colors.onBackground,
                textStyle = MaterialTheme.typography.body2
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = MaterialTheme.colors.onSurface.copy(alpha = 0.10f),
                    contentColor = MaterialTheme.colors.onSurface
                ),
                elevation = ButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 2.dp
                )
            ) {
                Text("View Game")


            }

        }



    }

}

// ---------------------------------------------------------------------------
// Grid rows (2 cards per row)
// ---------------------------------------------------------------------------
@Composable
private fun GameRow(row: List<Game>, onClick: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        row.forEach { game ->
            GameCard(
                game = game,
                modifier = Modifier.weight(1f),
                onClick = { onClick(game.id) }
            )
        }
        if (row.size == 1) Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun GameCard(game: Game, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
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
        // Image is always darkened at the bottom, so white text is readable in light + dark mode.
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

        val score = game.metacritic
        if (score != null && score > 0) {
            MetacriticBadge(
                score = score,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            )
        }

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
            GameMeta(
                game = game,
                textColor = Color.White,
                textStyle = MaterialTheme.typography.caption
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared bits: rating + release date row, Metacritic badge, date formatter
// ---------------------------------------------------------------------------
@Composable
private fun GameMeta(
    game: Game,
    textColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    val rating = game.rating?.takeIf { it > 0.0 }
    val released = formatReleased(game.released)

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (rating != null) {
            Text(text = "★", color = Color(0xFFFFC107), fontSize = 12.sp)
            Spacer(Modifier.size(4.dp))
            Text(
                text = (round(rating * 10) / 10.0).toString(),
                style = textStyle.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
        } else {
            // No rating from the API (0 or missing) -> dim placeholder so every card looks the same.
            Text(text = "★", color = textColor.copy(alpha = 0.35f), fontSize = 12.sp)
            Spacer(Modifier.size(4.dp))
            Text(
                text = "Not rated",
                style = textStyle,
                color = textColor.copy(alpha = 0.6f)
            )
        }
        if (released != null) {
            Text(
                text = "  •  ",
                style = textStyle,
                color = textColor.copy(alpha = 0.7f)
            )
        }
        if (released != null) {
            Text(
                text = released,
                style = textStyle,
                color = textColor.copy(alpha = 0.85f),
                maxLines = 1
            )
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
// Loading + error states
// ---------------------------------------------------------------------------
@Composable
private fun LoadingSkeleton() {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.06f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )

    val block = MaterialTheme.colors.onBackground.copy(alpha = pulse)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Big featured-game placeholder
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HeroHeight)
                    .background(block)
            )
        }

        // Popular games title placeholder
        item {
            Box(
                modifier = Modifier
                    .padding(start = 16.dp, top = 8.dp)
                    .fillMaxWidth(0.42f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(block)
            )
        }

        // Multiple game-card rows, so loading fills the screen naturally
        items(5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.75f)
                            .clip(CardShape)
                            .background(block)
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colors.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(50)) { Text("Try again") }
    }
}