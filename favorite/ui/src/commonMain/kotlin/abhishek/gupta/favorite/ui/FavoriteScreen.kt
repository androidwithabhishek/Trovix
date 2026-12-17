package abhishek.gupta.favorite.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

// Big title area (title + "12 liked games") that collapses while scrolling.
private val TitleAreaMax = 64.dp
// Pinned bar: back button + (collapsed) title + count chip.
private val BarHeight = 64.dp
private val CardShape = RoundedCornerShape(20.dp)

// ---------------------------------------------------------------------------
// Entry point (same signature as before -> no change needed in FavoriteGraph)
// ---------------------------------------------------------------------------
@Composable
fun FavoriteScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onDetails: (Int) -> Unit,
    isDeleteShown: Boolean = false
) {
    val viewModel = koinViewModel<FavoriteViewModel>()
    val games by viewModel.game.collectAsStateWithLifecycle()

    FavoriteScreenContent(
        modifier = modifier.fillMaxSize(),
        games = games,
        onBackClick = onBackClick,
        onDetails = onDetails,
        onDelete = { viewModel.delete(it) },
        onRestore = { viewModel.restore(it) },
        isDeleteShown = isDeleteShown
    )
}

@Composable
fun FavoriteScreenContent(
    modifier: Modifier = Modifier,
    // null = still loading from the database
    games: List<Game>?,
    onBackClick: () -> Unit,
    onDetails: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onRestore: (Game) -> Unit,
    isDeleteShown: Boolean
) {
    val gridState = rememberLazyGridState()

    // 0f = fully expanded (big title visible), 1f = collapsed (only the pinned bar).
    val rangePx = with(LocalDensity.current) { TitleAreaMax.toPx() }
    val collapse by remember(rangePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // "Removed from favorites  [UNDO]"
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removeWithUndo: (Game) -> Unit = { game ->
        onDelete(game.id)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Removed from favorites",
                actionLabel = "UNDO",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onRestore(game)
        }
    }

    val count = games?.size ?: 0
    val subtitle = when {
        games == null -> ""
        count == 0 -> "Games you like will show up here"
        count == 1 -> "1 liked game"
        else -> "$count liked games"
    }

    Box(modifier.background(MaterialTheme.colors.background)) {

        // Cards scroll BEHIND the header and the system bars (edge-to-edge).
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + BarHeight + TitleAreaMax + 8.dp,
                bottom = navBottom + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                games == null -> items(6) { SkeletonCard() }

                games.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(onBrowse = onBackClick)
                }

                else -> items(games, key = { it.id }) { game ->
                    FavoriteCard(
                        game = game,
                        showRemove = isDeleteShown,
                        onClick = { onDetails(game.id) },
                        onRemove = { removeWithUndo(game) }
                    )
                }
            }
        }

        FavoriteHeader(
            collapse = { collapse },
            subtitle = subtitle,
            count = count,
            onBackClick = onBackClick
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 16.dp)
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Collapsing header
//   expanded : [ back ]                       [ ♥ 12 ]
//              Favorites
//              12 liked games
//   collapsed: [ back ]  Favorites            [ ♥ 12 ]   (big title gone)
// It paints the page colour behind the status bar, so system icons stay readable
// in both light and dark mode.
// ---------------------------------------------------------------------------
@Composable
private fun FavoriteHeader(
    collapse: () -> Float,
    subtitle: String,
    count: Int,
    onBackClick: () -> Unit
) {
    val page = MaterialTheme.colors.background
    val onPage = MaterialTheme.colors.onBackground
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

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
        // Pinned row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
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

            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Favorites22",
                style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                color = onPage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
                    .graphicsLayer { alpha = ((collapse() - 0.6f) / 0.4f).coerceIn(0f, 1f) }
            )

            if (count > 0) {
                CountChip(count = count)
            }
        }

        // Big title: shrinks to 0 height and fades out while scrolling.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TitleAreaMax * (1f - collapse()))
                .clipToBounds()
                .graphicsLayer { alpha = (1f - collapse() * 1.5f).coerceIn(0f, 1f) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .padding(start = 20.dp, end = 20.dp, bottom = 6.dp)
            ) {

                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.h5.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 30.sp
                    ),
                    color = onPage
                )

                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.body2,
                        color = onPage.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountChip(count: Int) {
    val onPage = MaterialTheme.colors.onBackground

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(onPage.copy(alpha = 0.08f))
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            tint = onPage.copy(alpha = 0.70f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.size(7.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.body1.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = onPage
        )
    }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------
@Composable
private fun FavoriteCard(
    game: Game,
    showRemove: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(CardShape)
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = game.imageUrl,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // dark fade at the bottom so the white name is readable on any image
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(130.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0f),
                        1f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        Text(
            text = game.name,
            style = MaterialTheme.typography.subtitle1.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        )

        if (showRemove) {
            // same look as the Details screen: dark circle + completely white heart
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove from favorites",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    val transition = rememberInfiniteTransition()
    val alpha by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(CardShape)
            .background(MaterialTheme.colors.onBackground.copy(alpha = alpha))
    )
}

@Composable
private fun EmptyState(onBrowse: () -> Unit) {
    val onPage = MaterialTheme.colors.onBackground

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 72.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(onPage.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FavoriteBorder,
                contentDescription = null,
                tint = onPage.copy(alpha = 0.55f),
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "No favorites yet",
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = onPage
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap the heart on any game to save it here.",
            style = MaterialTheme.typography.body2,
            color = onPage.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBrowse, shape = RoundedCornerShape(50)) {
            Text("Browse games")
        }
    }
}