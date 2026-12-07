package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.components.PublicationImageItem
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.UsersRepository

@Composable
fun CancelPublicationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "Отменить публикацию?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )

                Text(
                    text = "Введённые данные не сохранятся",
                    fontSize = 14.sp,
                    color = Color(0xFF84736B),
                    lineHeight = 20.sp
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFB44736))
                            .clickable { onConfirm() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Да, отменить",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFE8DA))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Нет, не отменять",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionSelectorCard(
    isOpen: Boolean,
    collections: List<Collection>,
    attachedCollections: List<Collection>,
    onToggleOpen: () -> Unit,
    onAttachCollection: (Collection) -> Unit,
    onRemoveCollection: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (isOpen) Color(0xFFFFD3C5) else Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleOpen() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Мои коллекции",
                    fontSize = 13.sp,
                    color = Color(0xFF352A26)
                )
                Icon(
                    painter = painterResource(id = if (isOpen) R.drawable.up_arrow else R.drawable.down_arrow),
                    contentDescription = null,
                    tint = Color(0xFFA54E32),
                    modifier = Modifier.size(16.dp)
                )
            }

            if (isOpen && collections.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    collections.forEach { col ->
                        val isSelected = attachedCollections.any { it.id == col.id }
                        val ownerName = UsersRepository.getById(col.ownerId)?.name ?: "Анна Лебедева"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) onRemoveCollection(col.id)
                                    else onAttachCollection(col)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) Color(0xFFA54E32) else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = Color(0xFFA54E32),
                                        shape = RoundedCornerShape(4.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Text(
                                        text = "✓",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = col.name,
                                    fontSize = 13.sp,
                                    color = Color(0xFF352A26)
                                )
                                Text(
                                    text = "Моя коллекция $ownerName",
                                    fontSize = 10.sp,
                                    color = Color(0xFF84736B)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnavailableCard(title: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F5)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.community_private),
                contentDescription = null,
                tint = Color(0xFF84736B),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                fontSize = 14.sp,
                color = Color(0xFF84736B),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun PublicationImageThumbnail(
    imageUrl: String,
    index: Int,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier.width(104.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFE8D5D5))
        ) {
            PublicationImageItem(imageUrl = imageUrl, modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.8f))
                    .clickable { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = index.toString(),
                fontSize = 11.sp,
                color = Color(0xFF84736B)
            )
            Text(
                text = "::: ",
                fontSize = 11.sp,
                color = Color(0xFF84736B),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AttachedCatalogObjectCard(
    catalogObject: CatalogObject,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F5)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE8D5D5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.standard_object_cover),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Объект каталога ${catalogObject.category.name}",
                    fontSize = 10.sp,
                    color = Color(0xFFA54E32)
                )
                Text(
                    text = catalogObject.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = catalogObject.description,
                    fontSize = 10.sp,
                    color = Color(0xFF84736B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onRemove) {
                Text(
                    text = "×",
                    fontSize = 22.sp,
                    color = Color(0xFF84736B)
                )
            }
        }
    }
}

@Composable
fun AttachedCollectionCard(
    collection: Collection,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E5)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE8D5D5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.standard_object_cover),
                    contentDescription = null,
                    tint = Color(0xFF84736B),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Коллекция",
                    fontSize = 10.sp,
                    color = Color(0xFFA54E32)
                )
                Text(
                    text = collection.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (collection.objects.isNotEmpty()) collection.objects.size else collection.countObject} объектов",
                    fontSize = 10.sp,
                    color = Color(0xFF84736B)
                )
            }

            IconButton(onClick = onRemove) {
                Text(
                    text = "×",
                    fontSize = 22.sp,
                    color = Color(0xFF84736B)
                )
            }
        }
    }
}
