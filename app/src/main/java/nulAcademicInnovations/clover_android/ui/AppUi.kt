package nulAcademicInnovations.clover_android.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import nulAcademicInnovations.clover_android.data.AppAppearance
import nulAcademicInnovations.clover_android.data.CollectionData
import nulAcademicInnovations.clover_android.data.DEFAULT_MANIFEST_URL
import nulAcademicInnovations.clover_android.data.FacetSection
import nulAcademicInnovations.clover_android.data.ManifestData
import nulAcademicInnovations.clover_android.data.ROOT_COLLECTION_URL
import nulAcademicInnovations.clover_android.data.SearchResponse
import nulAcademicInnovations.clover_android.data.SearchResult
import kotlinx.coroutines.launch
import androidx.compose.ui.viewinterop.AndroidView
import nulAcademicInnovations.clover_android.data.IiifImageInfo
import nulAcademicInnovations.clover_android.data.IiifMediaInfo
import kotlin.math.floor
import kotlin.math.roundToInt

private const val ROUTE_VIEWER = "viewer"
private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_COLLECTION = "collection"

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
)

@Composable
fun CloverAndroidApp(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route.orEmpty()

    val tabs = listOf(
        BottomTab(ROUTE_VIEWER, "Viewer") { Icon(Icons.Outlined.Home, contentDescription = null) },
        BottomTab(ROUTE_EXPLORE, "Explore") { Icon(Icons.Outlined.Collections, contentDescription = null) },
        BottomTab(ROUTE_SEARCH, "Search") { Icon(Icons.Outlined.Search, contentDescription = null) },
        BottomTab(ROUTE_FAVORITES, "Favorites") { Icon(Icons.Outlined.Favorite, contentDescription = null) },
        BottomTab(ROUTE_SETTINGS, "Settings") { Icon(Icons.Outlined.Settings, contentDescription = null) },
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val selected = route.startsWith(tab.route)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = tab.icon,
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_VIEWER,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ROUTE_VIEWER) {
                ViewerScreen(viewModel = viewModel)
            }

            composable(ROUTE_EXPLORE) {
                CollectionScreen(
                    collectionUrl = ROOT_COLLECTION_URL,
                    fallbackTitle = "Explore",
                    canNavigateBack = false,
                    onNavigateBack = {},
                    onOpenCollection = { url, title ->
                        navController.navigate(
                            "$ROUTE_COLLECTION?url=${Uri.encode(url)}&title=${Uri.encode(title)}"
                        )
                    },
                    onSelectManifest = { url ->
                        viewModel.selectManifest(url)
                        navController.navigate(ROUTE_VIEWER)
                    },
                    viewModel = viewModel,
                )
            }

            composable(ROUTE_SEARCH) {
                SearchScreen(
                    onSelectManifest = { url ->
                        viewModel.selectManifest(url)
                        navController.navigate(ROUTE_VIEWER)
                    },
                    viewModel = viewModel,
                )
            }

            composable(ROUTE_FAVORITES) {
                FavoritesScreen(
                    viewModel = viewModel,
                    onSelectManifest = { url ->
                        viewModel.selectManifest(url)
                        navController.navigate(ROUTE_VIEWER)
                    },
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onLoadManifest = { url ->
                        viewModel.selectManifest(url)
                        navController.navigate(ROUTE_VIEWER)
                    }
                )
            }

            composable(
                route = "$ROUTE_COLLECTION?url={url}&title={title}",
                arguments = listOf(
                    navArgument("url") { type = NavType.StringType },
                    navArgument("title") {
                        type = NavType.StringType
                        defaultValue = "Collection"
                    }
                )
            ) { entry ->
                val url = Uri.decode(entry.arguments?.getString("url") ?: ROOT_COLLECTION_URL)
                val title = Uri.decode(entry.arguments?.getString("title") ?: "Collection")

                CollectionScreen(
                    collectionUrl = url,
                    fallbackTitle = title,
                    canNavigateBack = true,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenCollection = { childUrl, childTitle ->
                        navController.navigate(
                            "$ROUTE_COLLECTION?url=${Uri.encode(childUrl)}&title=${Uri.encode(childTitle)}"
                        )
                    },
                    onSelectManifest = { manifestUrl ->
                        viewModel.selectManifest(manifestUrl)
                        navController.navigate(ROUTE_VIEWER) {
                            popUpTo(navController.graph.startDestinationId)
                        }
                    },
                    viewModel = viewModel,
                )
            }
        }
    }
}

private sealed interface ViewerLoadState {
    data object Loading : ViewerLoadState
    data class Error(val message: String) : ViewerLoadState
    data class Ready(val manifest: ManifestData) : ViewerLoadState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerScreen(viewModel: AppViewModel) {
    val manifestUrl = viewModel.manifestUrl

    var reloadToken by remember { mutableIntStateOf(0) }
    var currentPageIndex by rememberSaveable(manifestUrl) { mutableIntStateOf(0) }
    var showInfo by remember { mutableStateOf(false) }
    var loadState by remember(manifestUrl, reloadToken) {
        mutableStateOf<ViewerLoadState>(ViewerLoadState.Loading)
    }

    LaunchedEffect(manifestUrl, reloadToken) {
        loadState = ViewerLoadState.Loading
        loadState = runCatching {
            viewModel.repository.loadManifest(manifestUrl)
        }.fold(
            onSuccess = {
                currentPageIndex = 0
                ViewerLoadState.Ready(it)
            },
            onFailure = { ViewerLoadState.Error(it.message ?: "Failed to load manifest") }
        )
    }

    when (val state = loadState) {
        ViewerLoadState.Loading -> {
            CenteredStatus("Loading manifest...")
        }

        is ViewerLoadState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { reloadToken++ }) {
                    Text("Retry")
                }
            }
        }

        is ViewerLoadState.Ready -> {
            val manifest = state.manifest
            val pages = manifest.pages
            val safePageIndex = currentPageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            val page = pages.getOrNull(safePageIndex)
            val isRestrictedMediaPage = (page?.mediaInfo != null) && (page?.isRestricted == true)

            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    tonalElevation = 2.dp,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = manifest.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = if (pages.isEmpty()) "No pages" else "Page ${safePageIndex + 1} of ${pages.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isRestrictedMediaPage) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Restricted content",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        IconButton(onClick = { showInfo = true }) {
                            Icon(Icons.Filled.Info, contentDescription = "Viewer info")
                        }

                        IconButton(onClick = {
                            viewModel.toggleFavorite(manifestUrl, manifest.title)
                        }) {
                            val favorite = viewModel.isFavorite(manifestUrl)
                            Icon(
                                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (favorite) "Remove favorite" else "Add favorite",
                                tint = if (favorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        page == null -> {
                            Text("No renderable content")
                        }

                        page.imageInfo != null -> {
                            ZoomableImagePane(
                                imageInfo = page.imageInfo,
                                contentDescription = page.label,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                            )
                        }

                        page.mediaInfo != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MediaPlayerPane(mediaInfo = page.mediaInfo)
                                    if (page.isRestricted) {
                                        Card {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Restricted",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> Text("No renderable content")
                    }
                }

                if (pages.size > 1) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(pages) { index, item ->
                            val selected = index == safePageIndex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                    )
                                    .clickable { currentPageIndex = index }
                                    .padding(6.dp)
                            ) {
                                if (item.thumbnailUrl != null) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = item.label,
                                        modifier = Modifier
                                            .size(width = 58.dp, height = 74.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 58.dp, height = 74.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${index + 1}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (showInfo) {
                AlertDialog(
                    onDismissRequest = { showInfo = false },
                    confirmButton = {
                        Button(onClick = { showInfo = false }) {
                            Text("Close")
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { reloadToken++ }) {
                            Text("Reload")
                        }
                    },
                    title = { Text("Viewer Info") },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Manifest: ${manifest.title}")
                            Text("URL: $manifestUrl")
                            Text("Pages: ${manifest.pages.size}")
                            if (manifest.metadata.isNotEmpty()) {
                                Text("Metadata", fontWeight = FontWeight.SemiBold)
                                manifest.metadata.forEach { (label, value) ->
                                    Text("$label: $value", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ZoomableImagePane(
    imageInfo: IiifImageInfo,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    var scale by rememberSaveable(imageInfo.baseUrl) { mutableStateOf(1f) }
    var offsetX by rememberSaveable(imageInfo.baseUrl) { mutableStateOf(0f) }
    var offsetY by rememberSaveable(imageInfo.baseUrl) { mutableStateOf(0f) }

    val maxScale = 6f

    BoxWithConstraints(
        modifier = modifier.clip(RoundedCornerShape(8.dp))
    ) {
        val density = LocalDensity.current
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }

        val imageAspect = imageInfo.width.toFloat() / imageInfo.height.toFloat()
        val viewportAspect = viewportWidthPx / viewportHeightPx
        val baseWidthPx: Float
        val baseHeightPx: Float
        if (imageAspect > viewportAspect) {
            baseWidthPx = viewportWidthPx
            baseHeightPx = viewportWidthPx / imageAspect
        } else {
            baseHeightPx = viewportHeightPx
            baseWidthPx = viewportHeightPx * imageAspect
        }

        val dynamicMaxSize = (maxOf(baseWidthPx, baseHeightPx) * scale * 1.2f).toInt()
            .coerceIn(512, maxOf(imageInfo.width, imageInfo.height))
        val zoomAwareUrl = remember(imageInfo.baseUrl, dynamicMaxSize) {
            imageInfo.fullImageUrl(maxSize = dynamicMaxSize)
        }
        val effectiveScaleFactors = remember(imageInfo.scaleFactors) {
            imageInfo.scaleFactors.filter { it > 0 }.ifEmpty { listOf(1) }.sorted()
        }
        val pixelScale = ((baseWidthPx * scale) / imageInfo.width.toFloat()).coerceAtLeast(0.0001f)
        val selectedScaleFactor = remember(pixelScale, effectiveScaleFactors) {
            chooseScaleFactor(effectiveScaleFactors, pixelScale)
        }
        val tileRegionWidth = imageInfo.tileWidth * selectedScaleFactor
        val tileRegionHeight = imageInfo.tileHeight * selectedScaleFactor
        val visibleTiles = remember(
            imageInfo.baseUrl,
            imageInfo.width,
            imageInfo.height,
            viewportWidthPx,
            viewportHeightPx,
            offsetX,
            offsetY,
            pixelScale,
            tileRegionWidth,
            tileRegionHeight,
            selectedScaleFactor,
        ) {
            buildVisibleTiles(
                imageInfo = imageInfo,
                viewportWidthPx = viewportWidthPx,
                viewportHeightPx = viewportHeightPx,
                offsetX = offsetX,
                offsetY = offsetY,
                pixelScale = pixelScale,
                tileRegionWidth = tileRegionWidth,
                tileRegionHeight = tileRegionHeight,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(imageInfo.baseUrl) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, maxScale)

                        val tentativeX = offsetX + pan.x
                        val tentativeY = offsetY + pan.y

                        val maxOffsetX = ((baseWidthPx * nextScale) - viewportWidthPx).coerceAtLeast(0f) / 2f
                        val maxOffsetY = ((baseHeightPx * nextScale) - viewportHeightPx).coerceAtLeast(0f) / 2f

                        scale = nextScale
                        offsetX = tentativeX.coerceIn(-maxOffsetX, maxOffsetX)
                        offsetY = tentativeY.coerceIn(-maxOffsetY, maxOffsetY)

                        if (nextScale <= 1f) {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
        ) {
            AsyncImage(
                model = zoomAwareUrl,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                },
                contentScale = ContentScale.Fit
            )

            visibleTiles.forEach { tile ->
                AsyncImage(
                    model = tile.url,
                    contentDescription = null,
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(tile.leftPx.roundToInt(), tile.topPx.roundToInt()) }
                        .size(
                            width = with(density) { tile.widthPx.toDp() },
                            height = with(density) { tile.heightPx.toDp() },
                        ),
                    contentScale = ContentScale.FillBounds,
                )
            }
        }
    }
}

private data class VisibleTile(
    val url: String,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
)

private fun chooseScaleFactor(scaleFactors: List<Int>, pixelScale: Float): Int {
    val target = 1f / pixelScale.coerceAtLeast(0.0001f)
    return scaleFactors.filter { it <= target }.maxOrNull() ?: scaleFactors.first()
}

private fun buildVisibleTiles(
    imageInfo: IiifImageInfo,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    offsetX: Float,
    offsetY: Float,
    pixelScale: Float,
    tileRegionWidth: Int,
    tileRegionHeight: Int,
): List<VisibleTile> {
    val imageWidth = imageInfo.width.toFloat()
    val imageHeight = imageInfo.height.toFloat()

    val visibleMinX = ((((0f - (viewportWidthPx / 2f) - offsetX) / pixelScale) + (imageWidth / 2f)))
        .coerceIn(0f, imageWidth)
    val visibleMaxX = ((((viewportWidthPx - (viewportWidthPx / 2f) - offsetX) / pixelScale) + (imageWidth / 2f)))
        .coerceIn(0f, imageWidth)
    val visibleMinY = ((((0f - (viewportHeightPx / 2f) - offsetY) / pixelScale) + (imageHeight / 2f)))
        .coerceIn(0f, imageHeight)
    val visibleMaxY = ((((viewportHeightPx - (viewportHeightPx / 2f) - offsetY) / pixelScale) + (imageHeight / 2f)))
        .coerceIn(0f, imageHeight)

    if (visibleMaxX <= visibleMinX || visibleMaxY <= visibleMinY) return emptyList()

    val startTileX = floor(visibleMinX / tileRegionWidth).toInt().coerceAtLeast(0)
    val endTileX = floor((visibleMaxX - 1f) / tileRegionWidth).toInt().coerceAtLeast(startTileX)
    val startTileY = floor(visibleMinY / tileRegionHeight).toInt().coerceAtLeast(0)
    val endTileY = floor((visibleMaxY - 1f) / tileRegionHeight).toInt().coerceAtLeast(startTileY)

    val out = mutableListOf<VisibleTile>()
    for (tileY in startTileY..endTileY) {
        for (tileX in startTileX..endTileX) {
            val regionX = tileX * tileRegionWidth
            val regionY = tileY * tileRegionHeight
            if (regionX >= imageInfo.width || regionY >= imageInfo.height) continue

            val regionWidth = minOf(tileRegionWidth, imageInfo.width - regionX)
            val regionHeight = minOf(tileRegionHeight, imageInfo.height - regionY)

            val widthPx = regionWidth * pixelScale
            val heightPx = regionHeight * pixelScale
            if (widthPx < 0.5f || heightPx < 0.5f) continue

            val leftPx =
                (viewportWidthPx / 2f) + offsetX + ((regionX - imageInfo.width / 2f) * pixelScale)
            val topPx =
                (viewportHeightPx / 2f) + offsetY + ((regionY - imageInfo.height / 2f) * pixelScale)

            val outputWidth = widthPx.roundToInt().coerceAtLeast(1)
            val outputHeight = heightPx.roundToInt().coerceAtLeast(1)
            val url = imageInfo.tileUrl(
                regionX = regionX,
                regionY = regionY,
                regionWidth = regionWidth,
                regionHeight = regionHeight,
                outputWidth = outputWidth,
                outputHeight = outputHeight,
            )

            out.add(
                VisibleTile(
                    url = url,
                    leftPx = leftPx,
                    topPx = topPx,
                    widthPx = widthPx,
                    heightPx = heightPx,
                )
            )
        }
    }

    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionScreen(
    collectionUrl: String,
    fallbackTitle: String,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onOpenCollection: (String, String) -> Unit,
    onSelectManifest: (String) -> Unit,
    viewModel: AppViewModel,
) {
    var loadState by remember(collectionUrl) { mutableStateOf<CollectionLoadState>(CollectionLoadState.Loading) }

    LaunchedEffect(collectionUrl) {
        loadState = CollectionLoadState.Loading
        loadState = runCatching {
            viewModel.repository.loadCollection(collectionUrl)
        }.fold(
            onSuccess = { CollectionLoadState.Ready(it) },
            onFailure = { CollectionLoadState.Error(it.message ?: "Failed to load collection") }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val state = loadState) {
                            is CollectionLoadState.Ready -> state.collection.title
                            else -> fallbackTitle
                        }
                    )
                },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = onNavigateBack) {
                            Text("Back")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val state = loadState) {
            CollectionLoadState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is CollectionLoadState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.message)
                }
            }

            is CollectionLoadState.Ready -> {
                val collection = state.collection
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    item {
                        if (!collection.summary.isNullOrBlank()) {
                            Text(
                                text = collection.summary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(collection.items) { item ->
                        ListItem(
                            headlineContent = {
                                Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            },
                            supportingContent = {
                                if (!item.summary.isNullOrBlank()) {
                                    Text(item.summary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            },
                            leadingContent = {
                                if (item.thumbnailUrl != null) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Outlined.Collections, contentDescription = null)
                                }
                            },
                            trailingContent = {
                                if (item.id != null && item.id == viewModel.manifestUrl) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                }
                            },
                            modifier = Modifier.clickable {
                                val id = item.id ?: return@clickable
                                when {
                                    item.type.equals("Collection", ignoreCase = true) -> onOpenCollection(id, item.title)
                                    item.type.equals("Manifest", ignoreCase = true) -> onSelectManifest(id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private sealed interface CollectionLoadState {
    data object Loading : CollectionLoadState
    data class Error(val message: String) : CollectionLoadState
    data class Ready(val collection: CollectionData) : CollectionLoadState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchScreen(
    onSelectManifest: (String) -> Unit,
    viewModel: AppViewModel,
) {
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var initialLoaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var totalPages by remember { mutableStateOf<Int?>(null) }
    var results by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var facets by remember { mutableStateOf<List<FacetSection>>(emptyList()) }
    var selectedFacets by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }
    var draftFacets by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }
    var showFacets by remember { mutableStateOf(false) }

    fun runSearch(reset: Boolean, nextSubmitted: String = submitted) {
        scope.launch {
            loading = true
            error = null
            if (reset) page = 1

            val targetPage = page
            runCatching {
                viewModel.repository.searchWorks(
                    query = nextSubmitted,
                    page = targetPage,
                    selectedFacets = selectedFacets,
                )
            }.fold(
                onSuccess = { response: SearchResponse ->
                    totalPages = response.totalPages
                    results = if (reset) response.results else results + response.results
                    facets = response.facets
                },
                onFailure = {
                    error = it.message ?: "Search failed"
                }
            )

            initialLoaded = true
            loading = false
        }
    }
    val selectedFacetCount = remember(selectedFacets) {
        selectedFacets.values.sumOf { it.size }
    }

    LaunchedEffect(Unit) {
        if (!initialLoaded) {
            runSearch(reset = true, nextSubmitted = "")
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Search") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search works") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    submitted = query.trim()
                    runSearch(reset = true, nextSubmitted = submitted)
                }) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = {
                    draftFacets = selectedFacets
                    showFacets = true
                }) {
                    val label = if (selectedFacetCount > 0) {
                        "Facets ($selectedFacetCount)"
                    } else {
                        "Facets"
                    }
                    Text(label)
                }
                if (selectedFacetCount > 0 || submitted.isNotBlank()) {
                    OutlinedButton(onClick = {
                        query = ""
                        submitted = ""
                        selectedFacets = emptyMap()
                        runSearch(reset = true, nextSubmitted = "")
                    }) {
                        Text("Clear All")
                    }
                }
            }

            if (selectedFacetCount > 0 || submitted.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (submitted.isNotBlank()) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                submitted = ""
                                query = ""
                                runSearch(reset = true, nextSubmitted = "")
                            },
                            label = { Text("Query: $submitted") }
                        )
                    }
                    selectedFacets.forEach { (facetId, values) ->
                        values.forEach { value ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val updated = selectedFacets.toMutableMap()
                                    val facetValues = updated[facetId].orEmpty().toMutableSet()
                                    facetValues.remove(value)
                                    if (facetValues.isEmpty()) {
                                        updated.remove(facetId)
                                    } else {
                                        updated[facetId] = facetValues
                                    }
                                    selectedFacets = updated
                                    runSearch(reset = true, nextSubmitted = submitted)
                                },
                                label = { Text(value) }
                            )
                        }
                    }
                }
            }

            if (loading && results.isEmpty() && !initialLoaded) {
                CenteredStatus("Searching...")
                return@Column
            }

            if (error != null && results.isEmpty()) {
                CenteredStatus(error ?: "Search failed")
                return@Column
            }

            if (results.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Enter keywords or use facets to find works.")
                }
                return@Column
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(results) { result ->
                    ListItem(
                        headlineContent = {
                            Text(result.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        },
                        supportingContent = {
                            Text(
                                result.subtitle ?: (result.model ?: ""),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingContent = {
                            if (result.thumbnailUrl != null) {
                                AsyncImage(
                                    model = result.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                            }
                        },
                        trailingContent = {
                            if (result.manifestUrl == null) {
                                Text("No Manifest", style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        modifier = Modifier.clickable(enabled = result.manifestUrl != null) {
                            result.manifestUrl?.let(onSelectManifest)
                        }
                    )
                }

                item {
                    val hasMore = totalPages?.let { page < it } ?: false
                    if (hasMore) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedButton(
                                enabled = !loading,
                                onClick = {
                                    page += 1
                                    runSearch(reset = false, nextSubmitted = submitted)
                                }
                            ) {
                                Text(if (loading) "Loading..." else "Load More")
                            }
                        }
                    }
                }
            }
        }

        if (showFacets) {
            ModalBottomSheet(
                onDismissRequest = { showFacets = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Filters", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (facets.isEmpty()) {
                        Text(
                            text = "No facets available yet. Run a search.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            facets.forEach { section ->
                                item("header-${section.id}") {
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                items(section.buckets, key = { "${section.id}-${it.value}" }) { bucket ->
                                    val selected = draftFacets[section.id]?.contains(bucket.value) == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val updated = draftFacets.toMutableMap()
                                                val values = updated[section.id].orEmpty().toMutableSet()
                                                if (selected) {
                                                    values.remove(bucket.value)
                                                } else {
                                                    values.add(bucket.value)
                                                }
                                                if (values.isEmpty()) {
                                                    updated.remove(section.id)
                                                } else {
                                                    updated[section.id] = values
                                                }
                                                draftFacets = updated
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = selected,
                                            onCheckedChange = null
                                        )
                                        Text(
                                            text = bucket.value,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = bucket.count.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { draftFacets = emptyMap() }
                        ) {
                            Text("Reset")
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedFacets = draftFacets
                                showFacets = false
                                runSearch(reset = true, nextSubmitted = submitted)
                            }
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesScreen(
    viewModel: AppViewModel,
    onSelectManifest: (String) -> Unit,
) {
    val favorites = viewModel.favorites

    Scaffold(topBar = { TopAppBar(title = { Text("Favorites") }) }) { innerPadding ->
        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("No favorites yet")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(favorites, key = { it.id }) { favorite ->
                ListItem(
                    headlineContent = {
                        Text(favorite.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = {
                        Text(favorite.url, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = {
                        IconButton(onClick = { viewModel.removeFavorite(favorite.url) }) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Remove favorite")
                        }
                    },
                    modifier = Modifier.clickable {
                        onSelectManifest(favorite.url)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    viewModel: AppViewModel,
    onLoadManifest: (String) -> Unit,
) {
    var customManifest by rememberSaveable { mutableStateOf(DEFAULT_MANIFEST_URL) }
    val settings = viewModel.settings

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppAppearance.entries.forEach { appearance ->
                    FilterChip(
                        selected = settings.appAppearance == appearance,
                        onClick = {
                            viewModel.updateSettings { it.copy(appAppearance = appearance) }
                        },
                        label = { Text(appearance.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Debug Overlay")
                Button(onClick = {
                    viewModel.updateSettings {
                        it.copy(debugOverlayEnabled = !it.debugOverlayEnabled)
                    }
                }) {
                    Text(if (settings.debugOverlayEnabled) "On" else "Off")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Always Show Viewer Info")
                Button(onClick = {
                    viewModel.updateSettings {
                        it.copy(alwaysShowViewerInfo = !it.alwaysShowViewerInfo)
                    }
                }) {
                    Text(if (settings.alwaysShowViewerInfo) "On" else "Off")
                }
            }

            Text("Load Custom Manifest", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = customManifest,
                onValueChange = { customManifest = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Manifest URL") },
                maxLines = 3
            )
            Button(
                onClick = { onLoadManifest(customManifest) },
                enabled = customManifest.isNotBlank()
            ) {
                Text("Load in Viewer")
            }
        }
    }
}

@Composable
private fun CenteredStatus(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(10.dp))
            Text(text)
        }
    }
}

@Composable
private fun MediaPlayerPane(mediaInfo: IiifMediaInfo) {
    val context = LocalContext.current
    val streamUrl = remember(mediaInfo.streamUrl) { mediaInfo.streamUrl.trim() }
    var playbackError by remember(streamUrl) { mutableStateOf<String?>(null) }

    val playerInitResult = remember(streamUrl, mediaInfo.isHls, mediaInfo.format, mediaInfo.type) {
        runCatching {
            val mediaItemBuilder = MediaItem.Builder().setUri(streamUrl)
            if (mediaInfo.isHls) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            } else {
                mediaInfo.format
                    ?.trim()
                    ?.takeIf { it.contains("/") }
                    ?.let { mediaItemBuilder.setMimeType(it) }
            }

            ExoPlayer.Builder(context).build().apply {
                setMediaItem(mediaItemBuilder.build())
                prepare()
                playWhenReady = true
            }
        }
    }
    val player = playerInitResult.getOrNull()

    LaunchedEffect(streamUrl, playerInitResult.exceptionOrNull()) {
        playbackError = playerInitResult.exceptionOrNull()?.localizedMessage
    }

    DisposableEffect(player) {
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    playbackError = error.localizedMessage ?: "Playback failed."
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                player.release()
            }
        }
    }

    if (player == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Unable to initialize media playback.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!playbackError.isNullOrBlank()) {
                Text(
                    text = playbackError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                }
            },
            update = { view ->
                view.player = player
            }
        )
        if (!playbackError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playbackError ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}
