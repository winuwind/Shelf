package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.ui.viewModels.AttachedCatalogObjectUi
import ru.shelf.client.android.ui.viewModels.AttachedCollectionUi
import java.util.Locale

private fun formatCollectionObjectsCount(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    val word = when {
        mod100 in 11..14 -> "объектов"
        mod10 == 1 -> "объект"
        mod10 in 2..4 -> "объекта"
        else -> "объектов"
    }
    return "$count $word"
}

@Composable
internal fun RemainingCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xB8352A26))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$count",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
internal fun AttachedCatalogObjectCard(
    item: AttachedCatalogObjectUi,
    remainingCount: Int,
    onObjectClick: (String) -> Unit,
    onExpandClick: () -> Unit
) {
    when (item) {
        is AttachedCatalogObjectUi.Available -> {
            val obj = item.catalogObject
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (remainingCount > 0) onExpandClick() else onObjectClick(obj.id.toString())
                    }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFE8DA)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!obj.imageUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = obj.imageUrl,
                                contentDescription = obj.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.standard_object_cover),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.standard_object_cover),
                                contentDescription = obj.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_catalog_object),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Объект каталога · ${obj.category.name}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFA54E32),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = obj.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val subtitle = obj.rating?.let {
                            "★ ${String.format(Locale.US, "%.1f", it)}"
                        } ?: obj.category.name
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B)
                        )
                    }

                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.right_arrow),
                            contentDescription = null,
                            tint = Color(0xFFA54E32),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is AttachedCatalogObjectUi.Unavailable -> UnavailablePublicationAttachment(
            label = "Объект недоступен",
            remainingCount = remainingCount,
            onExpandClick = onExpandClick
        )
    }
}

@Composable
internal fun AttachedCollectionCard(
    item: AttachedCollectionUi,
    remainingCount: Int,
    onCollectionClick: (String) -> Unit,
    onExpandClick: () -> Unit,
    showVisibilityInsteadOfOwner: Boolean = false
) {
    when (item) {
        is AttachedCollectionUi.Available -> {
            val collection = item.collection
            val coverUrl = collection.coverUrl ?: collection.objects.firstOrNull()?.imageUrl
            val count = if (collection.countObject > 0) collection.countObject else collection.objects.size

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (remainingCount > 0) onExpandClick() else onCollectionClick(collection.id.toString())
                    }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFE8DA)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!coverUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = coverUrl,
                                contentDescription = collection.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.feed_collection),
                                        contentDescription = null,
                                        tint = Color(0xFFA6541F),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_collection),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_collection),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Коллекция",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFA54E32)
                            )
                        }

                        Text(
                            text = collection.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val collectionLabel = if (showVisibilityInsteadOfOwner) {
                            when (collection.visibility) {
                                CollectionVisibility.PUBLIC -> "Открытая коллекция"
                                CollectionVisibility.PRIVATE -> "Приватная коллекция"
                                CollectionVisibility.FRIENDS_ONLY -> "Коллекция для друзей"
                            }
                        } else {
                            item.ownerName
                        }
                        val subtitle = listOfNotNull(formatCollectionObjectsCount(count), collectionLabel)
                            .joinToString(" · ")
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.right_arrow),
                            contentDescription = null,
                            tint = Color(0xFFA54E32),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is AttachedCollectionUi.Unavailable -> UnavailablePublicationAttachment(
            label = "Коллекция недоступна",
            remainingCount = remainingCount,
            onExpandClick = onExpandClick
        )
    }
}

@Composable
private fun UnavailablePublicationAttachment(
    label: String,
    remainingCount: Int,
    onExpandClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val modifier = Modifier.fillMaxWidth()
    Surface(
        modifier = if (remainingCount > 0) {
            modifier.clip(shape).clickable(onClick = onExpandClick)
        } else {
            modifier
        },
        shape = shape,
        color = Color(0xFFFFF9F5),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = Color(0xFFA54E32),
                modifier = Modifier.size(18.dp)
            )
            Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = Color(0xFF84736B))
            if (remainingCount > 0) {
                RemainingCountBadge(count = remainingCount)
            }
        }
    }
}
