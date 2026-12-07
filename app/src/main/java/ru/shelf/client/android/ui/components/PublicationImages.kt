package ru.shelf.client.android.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.shelf.client.android.R

@Composable
internal fun PublicationImageItem(
    imageUrl: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    SubcomposeAsyncImage(
        model = imageUrl,
        contentDescription = "Изображение публикации",
        contentScale = contentScale,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFF0E5)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.standard_object_cover),
                    contentDescription = null,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        error = {
            Image(
                painter = painterResource(id = R.drawable.standard_object_cover),
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
internal fun FullscreenPublicationImageDialog(
    images: List<String>,
    initialIndex: Int,
    communityTitle: String,
    authorAndDate: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
        FullscreenPublicationImageContent(
            images = images,
            initialIndex = initialIndex,
            onDismiss = onDismiss,
            communityTitle = communityTitle,
            authorAndDate = authorAndDate
        )
    }
}

@Composable
internal fun FullscreenPublicationImageContent(
    images: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    communityTitle: String,
    authorAndDate: String
) {
    if (images.isEmpty()) return

    val safeInitialIndex = initialIndex.coerceIn(images.indices)
    val pagerState = rememberPagerState(initialPage = safeInitialIndex, pageCount = { images.size })
    val thumbnailState = rememberLazyListState()
    val currentPage = pagerState.currentPage
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val mutedText = Color(0xFFCBBAB0)

    fun goToPage(page: Int) {
        if (page in images.indices) scope.launch { pagerState.animateScrollToPage(page) }
    }

    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        val visibleThumbnails = snapshotFlow { thumbnailState.layoutInfo.visibleItemsInfo }.first { it.isNotEmpty() }
        if (visibleThumbnails.none { it.index == page }) thumbnailState.animateScrollToItem(page)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF201A16)).systemBarsPadding()
    ) {
        val compact = maxHeight < 500.dp
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(if (compact) 48.dp else 64.dp)) {
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть просмотр фотографий", tint = Color.White)
                }
                Text(
                    text = "${currentPage + 1} / ${images.size}",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White,
                    fontSize = 15.sp
                )
                Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)) {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "Действия с фотографией", tint = Color.White)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Поделиться фотографией") },
                            onClick = {
                                showMenu = false
                                sharePublicationImage(context, images[currentPage])
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    SubcomposeAsyncImage(
                        model = images[page],
                        contentDescription = "Фото ${page + 1} из ${images.size}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                        loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFFF0AF79))
                        } },
                        error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(
                                painterResource(R.drawable.standard_object_cover),
                                contentDescription = "Не удалось загрузить изображение",
                                modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } }
                    )
                }
                if (images.size > 1) {
                    GalleryArrow(
                        icon = R.drawable.feed_previous_photograph,
                        label = "Предыдущее фото",
                        enabled = currentPage > 0,
                        onClick = { goToPage(currentPage - 1) },
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                    )
                    GalleryArrow(
                        icon = R.drawable.feed_next_photograph,
                        label = "Следующее фото",
                        enabled = currentPage < images.lastIndex,
                        onClick = { goToPage(currentPage + 1) },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = if (compact) 6.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(communityTitle, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(authorAndDate, color = mutedText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (images.size > 1) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        state = thumbnailState,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        itemsIndexed(images) { index, url ->
                            val selected = index == currentPage
                            val shape = RoundedCornerShape(10.dp)
                            AsyncImage(
                                model = url,
                                placeholder = painterResource(R.drawable.standard_object_cover),
                                error = painterResource(R.drawable.standard_object_cover),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(if (compact) 48.dp else 70.dp)
                                    .clip(shape)
                                    .border(BorderStroke(2.dp, if (selected) Color(0xFFF0AF79) else Color.Transparent), shape)
                                    .selectable(selected = selected, role = Role.Button, onClick = { goToPage(index) })
                                    .semantics { contentDescription = "Показать фото ${index + 1} из ${images.size}" }
                            )
                        }
                    }
                    if (!compact) {
                        Text(
                            "Листайте фотографии или выберите миниатюру",
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp, vertical = 16.dp),
                            color = mutedText,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            }
        }
    }
}

@Composable
private fun GalleryArrow(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            modifier = Modifier.size(width = 36.dp, height = 44.dp),
            alpha = if (enabled) 1f else 0.35f
        )
    }
}

private fun sharePublicationImage(context: Context, imageUrl: String) {
    val uri = Uri.parse(imageUrl)
    val intent = Intent(Intent.ACTION_SEND).apply {
        if (uri.scheme == "content") {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "Фотография публикации", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, imageUrl)
        }
    }
    context.startActivity(Intent.createChooser(intent, null))
}
