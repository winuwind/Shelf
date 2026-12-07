package ru.shelf.client.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.mockCategory
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.AttachedCatalogObjectUi
import ru.shelf.client.android.ui.viewModels.AttachedCollectionUi
import ru.shelf.client.android.ui.viewModels.PublicationCardUiState

private val previewSampleObject1 = CatalogObject(
    id = "1",
    category = mockCategory[0],
    title = "1984",
    rating = 8.9f
)

private val previewSampleObject2 = CatalogObject(
    id = "10",
    category = mockCategory[0],
    title = "Дюна",
    rating = 8.9f
)

private val previewSampleCollection1 = Collection(
    id = "col_4",
    name = "Антиутопии и классика",
    visibility = CollectionVisibility.PUBLIC,
    countObject = 12
)

private val previewSampleCollection2 = Collection(
    id = "col_5",
    name = "Лучшая фантастика",
    visibility = CollectionVisibility.PUBLIC,
    countObject = 8
)

@Preview(name = "1. Обычная + Популярная + Ссылка", showBackground = true)
@Composable
private fun Preview_PublicationCard_PopularWithLink() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_1",
                        communityId = "1",
                        authorId = "user_anna_smirnova",
                        date = "Сегодня в 14:20",
                        text = "Всем привет! Завершила чтение романа «Пиранези». Подробный разбор: https://shelf.ru/reviews/piranesi и немного тегов <b>для проверки</b>, <i>курсива</i> и <u>подчёркивания</u>.",
                        likesCount = 24,
                        dislikesCount = 1,
                        commentsCount = 5,
                        status = PublicationStatus.PUBLISHED,
                        isPopular = true
                    ),
                    communityTitle = "Мир книгоманов",
                    communityIsPrivate = false,
                    authorName = "Анна Смирнова",
                    userReaction = PublicationReaction.LIKE,
                    attachedObjects = listOf(AttachedCatalogObjectUi.Available(previewSampleObject1))
                )
            )
        }
    }
}

@Preview(name = "2. Свёрнутая (+N и Показать полностью)", showBackground = true, heightDp = 820)
@Composable
private fun Preview_PublicationCard_CollapsedMulti() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_2",
                        communityId = "1",
                        authorId = "user_dmitry_kovalev",
                        date = "Вчера в 18:05",
                        text = "Большой обзор классических антиутопий этого месяца.\nСтрока 2: подробности о стиле и структуре повествования.\nСтрока 3: сравнение нескольких переводов.\nСтрока 4: заметки о редких изданиях.\nСтрока 5: рекомендации для первого чтения.\nСтрока 6: скрытая часть текста.",
                        likesCount = 18,
                        dislikesCount = 2,
                        commentsCount = 4,
                        status = PublicationStatus.PUBLISHED,
                        imageUrls = listOf("img1", "img2", "img3", "img4")
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Дмитрий Ковалёв",
                    attachedObjects = listOf(
                        AttachedCatalogObjectUi.Available(previewSampleObject1),
                        AttachedCatalogObjectUi.Available(previewSampleObject2)
                    ),
                    attachedCollections = listOf(
                        AttachedCollectionUi.Available(previewSampleCollection1, "Анна Смирнова"),
                        AttachedCollectionUi.Available(previewSampleCollection2, "Дмитрий Ковалёв")
                    )
                ),
                initialExpanded = false
            )
        }
    }
}

@Preview(name = "3. Развёрнутая (сетка фото + все вложения)", showBackground = true, heightDp = 1150)
@Composable
private fun Preview_PublicationCard_ExpandedMulti() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_2",
                        communityId = "1",
                        authorId = "user_dmitry_kovalev",
                        date = "Вчера в 18:05",
                        text = "Большой обзор классических антиутопий этого месяца.\nСтрока 2: подробности о стиле и структуре повествования.\nСтрока 3: сравнение нескольких переводов.\nСтрока 4: заметки о редких изданиях.\nСтрока 5: рекомендации для первого чтения.\nСтрока 6: теперь видна полностью!",
                        likesCount = 18,
                        dislikesCount = 2,
                        commentsCount = 4,
                        status = PublicationStatus.PUBLISHED,
                        imageUrls = listOf("img1", "img2", "img3")
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Дмитрий Ковалёв",
                    attachedObjects = listOf(
                        AttachedCatalogObjectUi.Available(previewSampleObject1),
                        AttachedCatalogObjectUi.Available(previewSampleObject2)
                    ),
                    attachedCollections = listOf(
                        AttachedCollectionUi.Available(previewSampleCollection1, "Анна Смирнова"),
                        AttachedCollectionUi.Available(previewSampleCollection2, "Дмитрий Ковалёв")
                    )
                ),
                initialExpanded = true
            )
        }
    }
}

@Preview(name = "4. Аноним + недоступные вложения", showBackground = true)
@Composable
private fun Preview_PublicationCard_AnonymousAndUnavailable() {
    AnonymousPublicationPreview(isAuthor = false)
}

@Preview(name = "Анонимная публикация глазами автора", showBackground = true)
@Composable
private fun Preview_PublicationCard_AnonymousAuthor() {
    AnonymousPublicationPreview(isAuthor = true)
}

@Composable
private fun AnonymousPublicationPreview(isAuthor: Boolean) {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_anon",
                        communityId = "3",
                        authorId = "user_dmitry_kovalev",
                        date = "3 дня назад",
                        text = "Анонимная запись с недоступным объектом и скрытой коллекцией.",
                        likesCount = 14,
                        commentsCount = 3,
                        isAnonymous = true
                    ),
                    communityTitle = "Клуб любителей манги",
                    communityIsPrivate = true,
                    authorName = "Дмитрий Ковалёв",
                    isAuthor = isAuthor,
                    attachedObjects = listOf(AttachedCatalogObjectUi.Unavailable("missing")),
                    attachedCollections = listOf(AttachedCollectionUi.Unavailable("col_private"))
                )
            )
        }
    }
}

@Preview(name = "5. На проверке / Отклонена / Удалена", showBackground = true, heightDp = 960)
@Composable
private fun Preview_PublicationCard_Statuses() {
    ShelfTheme {
        Column(
            modifier = Modifier
                .background(Color(0xFFFFF9F5))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_1",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "Сегодня в 10:15",
                        text = "Подборка малоизвестных детективов с неожиданной развязкой.",
                        status = PublicationStatus.PENDING
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы",
                    isAuthor = true
                )
            )

            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_2",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "Вчера в 15:10",
                        text = "Сравнение двух переводов романа.",
                        status = PublicationStatus.REJECTED,
                        rejectionReason = "Публикация не соответствует тематике сообщества.",
                        rejectionDate = "Вчера в 18:40"
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы",
                    isAuthor = true
                )
            )

            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_3",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "2 дня назад",
                        text = "Запись удалена владельцем сообщества.",
                        status = PublicationStatus.DELETED
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы"
                )
            )
        }
    }
}

@Preview(name = "6. Модерация (Одобрить / Отклонить)", showBackground = true)
@Composable
private fun Preview_PublicationCard_Moderation() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "prop_1",
                        communityId = "owner_1",
                        authorId = "user_ivan_sokolov",
                        date = "Сегодня в 11:30",
                        text = "Предлагаю обсудить экранизации классических романов последних пяти лет.",
                        status = PublicationStatus.PENDING
                    ),
                    communityTitle = "Моё личное сообщество",
                    authorName = "Иван Соколов",
                    attachedObjects = listOf(AttachedCatalogObjectUi.Available(previewSampleObject1))
                ),
                showCommunityHeader = false,
                onApproveClick = {},
                onRejectClick = {}
            )
        }
    }
}

@Preview(name = "7. Полноэкранный просмотр (среднее фото)", showBackground = true, device = "id:pixel_5")
@Composable
private fun Preview_PublicationCard_FullscreenViewerMiddle() {
    ShelfTheme {
        FullscreenPublicationImageContent(
            images = listOf("img1", "img2", "img3"),
            initialIndex = 1,
            onDismiss = {},
            communityTitle = "Кофейная лаборатория",
            authorAndDate = "Анна Лебедева · 24.10.2026 16:15"
        )
    }
}

@Preview(name = "8. Полноэкранный просмотр (первое фото)", showBackground = true, device = "id:pixel_5")
@Composable
private fun Preview_PublicationCard_FullscreenViewerFirst() {
    ShelfTheme {
        FullscreenPublicationImageContent(
            images = listOf("img1", "img2", "img3"),
            initialIndex = 0,
            onDismiss = {},
            communityTitle = "Кофейная лаборатория",
            authorAndDate = "Анна Лебедева · 24.10.2026 16:15"
        )
    }
}
