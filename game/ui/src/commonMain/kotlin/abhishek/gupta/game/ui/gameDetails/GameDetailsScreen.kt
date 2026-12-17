package abhishek.gupta.game.ui.gameDetails

import abhishek.gupta.game.domain.model.GameDetails
import abhishek.gupta.game.domain.model.Platform
import abhishek.gupta.game.domain.model.RatingBreakdown
import abhishek.gupta.game.domain.model.Store
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlin.math.round
import org.koin.compose.viewmodel.koinViewModel

private val HeroHeight = 380.dp
private val TopBarHeight = 64.dp
private val GoldStar = Color(0xFFFFC107)

// ---------------------------------------------------------------------------
// Entry point (same signature as before -> no change needed in GameNavGraph)
// ---------------------------------------------------------------------------
@Composable
fun GameDetailsScreen(
    modifier: Modifier = Modifier,
    id: String,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
) {
    val viewModel = koinViewModel<GameDetailsViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(id) {
        viewModel.getGameDetails(id = id.toInt())
    }

    GameDetailsScreenContent(
        modifier = modifier.fillMaxSize(),
        uiState = uiState,
        onBackClick = onBackClick,
        onToggleFavorite = viewModel::toggleFavorite,
        onRetry = { viewModel.getGameDetails(id = id.toInt()) }
    )
}

@Composable
fun GameDetailsScreenContent(
    modifier: Modifier = Modifier,
    uiState: GameDetailsScreen.UiState,
    onBackClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit
) {
    val listState = rememberLazyListState()

    // 0f = top of page (hero visible), 1f = scrolled -> top bar becomes solid + shows the title.
    val fadePx = with(LocalDensity.current) { (HeroHeight - 140.dp).toPx() }
    val progress by remember(fadePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / fadePx).coerceIn(0f, 1f)
        }
    }

    // Toast ("Added to favorites" / "Removed from favorites")
    val snackbarHostState = remember { SnackbarHostState() }
    var toast by remember { mutableStateOf<Pair<Int, String>?>(null) }
    LaunchedEffect(toast) {
        val message = toast?.second ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
    }

    val data = uiState.data
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier.background(MaterialTheme.colors.background)) {
        when {
            data != null -> DetailsList(
                data = data,
                listState = listState,
                bottomPadding = navBottom + 32.dp
            )

            uiState.error.isNotBlank() -> ErrorState(message = uiState.error, onRetry = onRetry)

            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        DetailsTopBar(
            progress = { progress },
            title = data?.name.orEmpty(),
            showFavorite = data != null,
            isFavorite = data?.isFavorite == true,
            onBackClick = onBackClick,
            onFavoriteClick = {
                if (data != null) {
                    val message =
                        if (data.isFavorite) "Removed from favorites" else "Added to favorites"
                    toast = ((toast?.first ?: 0) + 1) to message
                    onToggleFavorite()
                }
            }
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
// Top bar: transparent over the hero, solid + title after scrolling.
// Buttons are always dark circles with WHITE icons, so they are readable on any image.
// ---------------------------------------------------------------------------
@Composable
private fun DetailsTopBar(
    progress: () -> Float,
    title: String,
    showFavorite: Boolean,
    isFavorite: Boolean,
    onBackClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val page = MaterialTheme.colors.background
    val line = MaterialTheme.colors.onBackground
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val p = progress().coerceIn(0f, 1f)

                // Clear image in the middle/lower area when expanded.
                // Becomes fully solid only after collapsing.
                fun a(base: Float) = base + (1f - base) * p

                drawRect(
                    Brush.verticalGradient(
                        0f to page.copy(alpha = a(0.98f)),
                        0.25f to page.copy(alpha = a(0.82f)),
                        0.55f to page.copy(alpha = a(0.42f)),
                        0.78f to page.copy(alpha = a(0.12f)),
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
            .padding(top = statusTop)
            .height(TopBarHeight)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DarkRoundButton(
            icon = Icons.Default.ArrowBack,
            description = "Back",
            onClick = onBackClick
        )

        Text(
            text = title,
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .graphicsLayer { alpha = ((progress() - 0.6f) / 0.4f).coerceIn(0f, 1f) }
        )

        if (showFavorite) {
            HeartButton(isFavorite = isFavorite, onClick = onFavoriteClick)
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun DarkRoundButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = Color.White)
    }
}

// Liked  -> completely filled WHITE heart.   Not liked -> white outline heart.
@Composable
private fun HeartButton(isFavorite: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
            tint = Color.White,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Page content
// ---------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsList(
    data: GameDetails,
    listState: LazyListState,
    bottomPadding: Dp
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // No top padding: the hero draws behind the status bar (edge-to-edge).
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item { HeroHeader(data) }

        item { StatsRow(data) }

        if (data.genres.isNotEmpty()) {
            item {
                ChipRow(
                    items = data.genres,
                    highlight = true,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
                )
            }
        }

        if (data.description.isNotBlank()) {
            item {
                Section(title = "About") { ExpandableText(text = data.description) }
            }
        }

        if (data.ratingsCount > 0 && data.ratingBreakdown.isNotEmpty()) {
            item {
                Section(title = "Player ratings") {
                    Text(
                        text = "Based on ${data.ratingsCount} ratings",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.onBackground.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(12.dp))
                    data.ratingBreakdown.forEach { BreakdownRow(it) }
                }
            }
        }

        item { DetailsSection(data) }

        if (data.platforms.isNotEmpty()) {
            item {
                Section(title = "Platforms", padContent = false) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.platforms) { PlatformCard(it) }
                    }
                }
            }
        }

        if (data.stores.isNotEmpty()) {
            item {
                Section(title = "Where to buy") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        data.stores.forEach { StoreRow(it) }
                    }
                }
            }
        }

        if (data.tags.isNotEmpty()) {
            item {
                Section(title = "Tags") {
                    ChipRow(items = data.tags.map { it.name }.take(24))
                }
            }
        }
    }
}

@Composable
private fun HeroHeader(data: GameDetails) {
    val page = MaterialTheme.colors.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeroHeight)
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.08f))
    ) {
        AsyncImage(
            model = data.backgroundImage,
            contentDescription = data.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Fade into the page colour (page.copy(alpha = 0f) instead of Color.Transparent
        // so the gradient does not look grey in light mode).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.40f to page.copy(alpha = 0f),
                        0.80f to page.copy(alpha = 0.90f),
                        1f to page
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = data.name,
                style = MaterialTheme.typography.h4.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colors.onBackground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            MetaLine(data)
        }
    }
}

// ★ 4.4  •  14 Sep 2023  •  Mature
@Composable
private fun MetaLine(data: GameDetails) {
    val onPage = MaterialTheme.colors.onBackground
    val released = formatFullDate(data.released)
    val esrb = data.esrbRating
    val style = MaterialTheme.typography.body2

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (data.rating > 0.0) {
            Text(text = "★", color = GoldStar, fontSize = 14.sp)
            Spacer(Modifier.size(4.dp))
            Text(
                text = oneDecimal(data.rating),
                style = style.copy(fontWeight = FontWeight.Bold),
                color = onPage
            )
        } else {
            Text(text = "★", color = onPage.copy(alpha = 0.35f), fontSize = 14.sp)
            Spacer(Modifier.size(4.dp))
            Text(text = "Not rated", style = style, color = onPage.copy(alpha = 0.6f))
        }
        if (released != null) {
            Text(text = "  •  ", style = style, color = onPage.copy(alpha = 0.6f))
            Text(text = released, style = style, color = onPage.copy(alpha = 0.85f), maxLines = 1)
        }
        if (esrb != null) {
            Text(text = "  •  ", style = style, color = onPage.copy(alpha = 0.6f))
            Text(
                text = esrb,
                style = style,
                color = onPage.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

// Three quick-glance cards: rating, Metacritic, playtime
@Composable
private fun StatsRow(data: GameDetails) {
    val score = data.metacritic?.takeIf { it > 0 }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            value = if (data.rating > 0.0) "★ ${oneDecimal(data.rating)}" else "—",
            label = if (data.ratingsCount > 0) "${data.ratingsCount} ratings" else "No ratings",
            valueColor = if (data.rating > 0.0) GoldStar else MaterialTheme.colors.onBackground
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = score?.toString() ?: "—",
            label = "Metacritic",
            valueColor = if (score != null) metacriticColor(score) else MaterialTheme.colors.onBackground
        )
        StatCard(
            modifier = Modifier.weight(1f),
            value = if (data.playtime > 0) "${data.playtime}h" else "—",
            label = "Avg. playtime",
            valueColor = MaterialTheme.colors.onBackground
        )
    }
}

@Composable
private fun StatCard(modifier: Modifier, value: String, label: String, valueColor: Color) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.06f))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Section(
    title: String,
    padContent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colors.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = if (padContent) Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            else Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun ExpandableText(text: String) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.body1,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.85f),
            maxLines = if (expanded) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis
        )
        if (text.length > 280) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Show less" else "Read more")
            }
        }
    }
}

@Composable
private fun BreakdownRow(item: RatingBreakdown) {
    val color = ratingColor(item.title)
    val fraction = (item.percent / 100.0).toFloat().coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.title.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onBackground,
            modifier = Modifier.width(100.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colors.onBackground.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
        Text(
            text = "${round(item.percent).toInt()}%",
            style = MaterialTheme.typography.caption,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp)
        )
    }
}

// Key / value facts + website button
@Composable
private fun DetailsSection(data: GameDetails) {
    val uriHandler = LocalUriHandler.current
    val released = formatFullDate(data.released) ?: "TBA"
    val esrb = data.esrbRating

    Section(title = "Details") {
        InfoRow("Released", released)
        if (data.developers.isNotEmpty()) {
            InfoRow(
                if (data.developers.size > 1) "Developers" else "Developer",
                data.developers.joinToString { it.name }
            )
        }
        if (data.publishers.isNotEmpty()) {
            InfoRow(
                if (data.publishers.size > 1) "Publishers" else "Publisher",
                data.publishers.joinToString()
            )
        }
        if (data.genres.isNotEmpty()) InfoRow("Genres", data.genres.joinToString())
        if (esrb != null) InfoRow("Age rating", esrb)
        if (data.playtime > 0) InfoRow("Playtime", "About ${data.playtime} hours")
        if (data.alternativeNames.isNotEmpty()) {
            InfoRow("Also known as", data.alternativeNames.joinToString())
        }

        if (data.website.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { uriHandler.openUri(data.website) },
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
                Text("Visit website")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.colors.onBackground,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlatformCard(platform: Platform) {
    Column(modifier = Modifier.width(130.dp)) {
        AsyncImage(
            model = platform.image,
            contentDescription = platform.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colors.onBackground.copy(alpha = 0.08f))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = platform.name,
            style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colors.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StoreRow(store: Store) {
    val uriHandler = LocalUriHandler.current
    val url = if (store.domain.startsWith("http")) store.domain else "https://${store.domain}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colors.onBackground.copy(alpha = 0.06f))
            .clickable { uriHandler.openUri(url) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = store.image,
            contentDescription = store.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colors.onBackground.copy(alpha = 0.08f))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = store.name,
                style = MaterialTheme.typography.subtitle1.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = store.domain,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colors.primary,
                textDecoration = TextDecoration.Underline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(
    items: List<String>,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val bg = if (highlight) MaterialTheme.colors.primary.copy(alpha = 0.16f)
    else MaterialTheme.colors.onBackground.copy(alpha = 0.08f)
    val fg = if (highlight) MaterialTheme.colors.primary else MaterialTheme.colors.onBackground

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.body2.copy(fontWeight = FontWeight.Medium),
                color = fg,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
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

// ---------------------------------------------------------------------------
// Small helpers
// ---------------------------------------------------------------------------
private fun oneDecimal(value: Double): String = (round(value * 10) / 10.0).toString()

private fun metacriticColor(score: Int): Color = when {
    score >= 75 -> Color(0xFF4CAF50) // green
    score >= 50 -> Color(0xFFFFC107) // yellow
    else -> Color(0xFFF44336)        // red
}

private fun ratingColor(title: String): Color = when (title.lowercase()) {
    "exceptional" -> Color(0xFF4CAF50)
    "recommended" -> Color(0xFF2196F3)
    "meh" -> Color(0xFFFFC107)
    else -> Color(0xFFF44336)
}

private val MonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

// "2023-09-14" -> "14 Sep 2023", null/invalid -> null
private fun formatFullDate(raw: String?): String? {
    val parts = raw?.split("-") ?: return null
    val year = parts.getOrNull(0)?.takeIf { it.length == 4 } ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull()?.let { MonthNames.getOrNull(it - 1) }
        ?: return year
    val day = parts.getOrNull(2)?.toIntOrNull() ?: return "$month $year"
    return "$day $month $year"
}