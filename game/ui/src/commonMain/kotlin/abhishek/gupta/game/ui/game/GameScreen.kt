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
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlin.math.round
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

private val HeroHeight = 460.dp
private val CardShape = RoundedCornerShape(20.dp)


@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    onFavoriteClick: () -> Unit,
    onSearchClick: () -> Unit,
    onGameClick: (Int) -> Unit,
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
    onRetry: () -> Unit,
) {
    val listState = rememberLazyListState()

    // 0f = top of list (hero visible), 1f = scrolled -> top bar becomes solid.
    val fadePx = with(LocalDensity.current) { 220.dp.toPx() }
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
                // No top padding: the hero draws behind the status bar, edge-to-edge,
                // with nothing else above it -- that's what keeps the top bar and the
                // hero visually fused instead of leaving a seam of page background.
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

@Composable
private fun GameTopBar(
    progress: () -> Float,
    onSearchClick: () -> Unit,
    onFavoriteClick: () -> Unit,
) {
    val page = MaterialTheme.colors.background
    val onPageSolid = MaterialTheme.colors.onBackground
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val expandedHeight = 70.dp
    val collapsedHeight = 60.dp
    val line = MaterialTheme.colors.onBackground

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val p = progress().coerceIn(0f, 1f)

                // Over the hero image the bar itself stays transparent -- the hero's own
                // top scrim (below) is what keeps the title/icons legible there, so the
                // two never look like two separate painted surfaces. Only once the hero
                // has scrolled away does this draw a solid page-colored bar underneath.
                if (p > 0f) {
                    drawRect(page.copy(alpha = p))
                    drawLine(
                        color = line.copy(alpha = 0.10f * p),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .padding(top = statusBarTop)
            .layout { measurable, constraints ->
                val height = lerp(
                    expandedHeight,
                    collapsedHeight,
                    progress().coerceIn(0f, 1f)
                ).roundToPx()

                val placeable = measurable.measure(
                    constraints.copy(minHeight = height, maxHeight = height)
                )

                layout(placeable.width, height) {
                    placeable.place(0, 0)
                }
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val collapse = progress().coerceIn(0f, 1f)
        // White while floating over the hero image, fading to the normal theme color
        // once the bar goes solid -- so contrast holds regardless of the photo underneath.
        val onPage = lerpColor(Color.White, onPageSolid, collapse)
        val titleShadow = Shadow(
            color = Color.Black.copy(alpha = 0.35f * (1f - collapse)),
            offset = Offset(0f, 2f),
            blurRadius = 6f
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    val titleScale = 1f - (0.12f * collapse)
                    scaleX = titleScale
                    scaleY = titleScale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
        ) {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.h6.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = titleShadow
                ),
                color = onPage
            )

            Text(
                text = "Trending games",
                style = MaterialTheme.typography.caption.copy(shadow = titleShadow),
                color = onPage.copy(alpha = 0.9f),
                modifier = Modifier.graphicsLayer {
                    alpha = (1f - collapse * 1.5f).coerceIn(0f, 1f)
                    translationY = (-4.dp.toPx() * collapse)
                }
            )
        }

        Row(
            modifier = Modifier.graphicsLayer {
                val iconScale = 1f - (0.09f * collapse)
                scaleX = iconScale
                scaleY = iconScale
                transformOrigin = TransformOrigin(1f, 0.5f)
            }
        ) {
            RoundIconButton(Icons.Default.Search, "Search", onSearchClick, tint = onPage, collapse = collapse)
            Spacer(Modifier.size(10.dp))
            RoundIconButton(Icons.Default.Bookmark, "Saved games", onFavoriteClick, tint = onPage, collapse = collapse)
        }
    }
}

@Composable
private fun FeaturedHero(game: Game, onClick: () -> Unit) {
    val page = MaterialTheme.colors.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Starts at y = 0, with nothing above it -- the image runs edge-to-edge
            // behind the status bar so there's no strip of plain background visible
            // before the photo, which is what used to break the seamless look.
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

        // Short dark scrim right at the top so the floating top-bar title and icons
        // stay readable over bright artwork, without needing a bar background of
        // their own -- this is what fuses the top bar into the hero.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopStart)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.38f),
                        1f to Color.Black.copy(alpha = 0f)
                    )
                )
        )

        // Long fade into the page color at the bottom, so the hero dissolves into
        // the list below instead of ending on a hard edge.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.40f to page.copy(alpha = 0f),
                        0.78f to page.copy(alpha = 0.88f),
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
                    backgroundColor = MaterialTheme.colors.onSurface.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colors.onSurface
                ),
                elevation = ButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 2.dp
                )
            ) {

                Spacer(Modifier.size(6.dp))
                Text("View Game")
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color,
    collapse: Float,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            // The pill behind each icon fades in with collapse too, so over the
            // hero it's an almost-invisible glass chip and only firms up once the
            // bar has gone solid.
            .background(tint.copy(alpha = lerp(0.14f, 0.10f, collapse)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint
        )
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float) = start + (stop - start) * fraction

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
    modifier: Modifier = Modifier,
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