package ru.shelf.client.android.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PublicationStatus(val label: String) {
    PUBLISHED("Опубликована"),
    PENDING("На проверке"),
    REJECTED("Отклонена"),
    DELETED("Удалена")
}

enum class PublicationReaction {
    NONE,
    LIKE,
    DISLIKE
}

data class PublicationItem(
    val id: String,
    val communityId: String = "1",
    val authorId: String = CURRENT_USER_ID,
    val date: String,
    val text: String,
    val likesCount: Int = 0,
    val dislikesCount: Int = 0,
    val commentsCount: Int = 0,
    val status: PublicationStatus = PublicationStatus.PUBLISHED,
    val isAnonymous: Boolean = false,
    val isPopular: Boolean = false,
    val imageUrls: List<String> = emptyList(),
    val catalogObjectIds: List<String> = emptyList(),
    val collectionIds: List<String> = emptyList(),
    val isEdited: Boolean = false,
    val rejectionReason: String? = null,
    val rejectionDate: String? = null
) {
    init {
        require(imageUrls.size <= MAX_IMAGES) {
            "Публикация может содержать не более $MAX_IMAGES изображений"
        }
        require(catalogObjectIds.size <= MAX_CATALOG_OBJECTS) {
            "Публикация может содержать не более $MAX_CATALOG_OBJECTS объектов каталога"
        }
        require(collectionIds.size <= MAX_COLLECTIONS) {
            "Публикация может содержать не более $MAX_COLLECTIONS коллекций"
        }
    }

    companion object {
        const val MAX_IMAGES = 10
        const val MAX_CATALOG_OBJECTS = 5
        const val MAX_COLLECTIONS = 3
    }
}

object PublicationsRepository {

    private val initialPublications = listOf(
        PublicationItem(
            id = "pub_1",
            communityId = "1",
            authorId = "user_anna_smirnova",
            date = "Сегодня в 14:20",
            text = "Всем привет! Завершила чтение нового романа «Пиранези». Потрясающая атмосфера бесконечных залов и загадочного сюжета! Подробный разбор можно найти на https://shelf.ru/reviews/piranesi",
            likesCount = 24,
            dislikesCount = 1,
            commentsCount = 5,
            status = PublicationStatus.PUBLISHED,
            isPopular = true,
            catalogObjectIds = listOf("1")
        ),
        PublicationItem(
            id = "pub_2",
            communityId = "1",
            authorId = "user_dmitry_kovalev",
            date = "Вчера в 18:05",
            text = "Рекомендую ознакомиться со списком классических антиутопий этого месяца. Кто уже перечитал «1984»?\n\nПервая книга из подборки задаёт планку всему жанру, а вторая раскрывает тему выбора и памяти.\nТакже собрал несколько заметок о том, как менялись переводы за последние десятилетия и какие издания сейчас лучше искать в книжных магазинах.\nДелитесь своими любимыми изданиями в комментариях!",
            likesCount = 18,
            dislikesCount = 2,
            commentsCount = 2,
            status = PublicationStatus.PUBLISHED,
            imageUrls = listOf(
                "https://picsum.photos/seed/shelf_book_1/800/500",
                "https://picsum.photos/seed/shelf_book_2/800/500",
                "https://picsum.photos/seed/shelf_book_3/800/500",
                "https://picsum.photos/seed/shelf_book_4/800/500"
            ),
            catalogObjectIds = listOf("1", "10"),
            collectionIds = listOf("col_4", "col_5")
        ),
        PublicationItem(
            id = "pub_2_1",
            communityId = "2",
            authorId = "user_ilya_gromov",
            date = "2 дня назад",
            text = "Пересмотрел «Интерстеллар» в IMAX — музыка Циммера всё ещё вызывает мурашки. Даже теги вроде <b>spoiler</b> не передадут масштаб сцены со стыковкой! Подробнее: https://shelf.ru/movies/interstellar",
            likesCount = 41,
            dislikesCount = 0,
            commentsCount = 9,
            status = PublicationStatus.PUBLISHED,
            isPopular = true,
            catalogObjectIds = listOf("12")
        ),
        PublicationItem(
            id = "pub_3_1",
            communityId = "3",
            authorId = "user_sofia_kim",
            date = "Вчера в 20:10",
            text = "Собрала всю серию в твёрдом переплёте — качество печати просто восторг!",
            likesCount = 32,
            dislikesCount = 1,
            commentsCount = 4,
            status = PublicationStatus.PUBLISHED,
            catalogObjectIds = listOf("3", "14")
        ),
        PublicationItem(
            id = "pub_3_2",
            communityId = "3",
            authorId = "user_dmitry_kovalev",
            date = "3 дня назад",
            text = "Анонимное признание: перечитал любимый том уже в пятый раз за год и всё равно нахожу новые детали в рисунке.",
            likesCount = 14,
            dislikesCount = 0,
            commentsCount = 3,
            status = PublicationStatus.PUBLISHED,
            isAnonymous = true
        ),
        PublicationItem(
            id = "pub_4_1",
            communityId = "4",
            authorId = "user_dmitry_kovalev",
            date = "3 дня назад",
            text = "Какой ваш любимый рассказ из сборника «Последнее желание»?",
            likesCount = 27,
            dislikesCount = 0,
            commentsCount = 11,
            status = PublicationStatus.PUBLISHED,
            catalogObjectIds = listOf("6", "missing_object_404"),
            collectionIds = listOf("col_private_hidden")
        ),
        PublicationItem(
            id = "pub_o1",
            communityId = "owner_1",
            authorId = CURRENT_USER_ID,
            date = "Сегодня в 12:00",
            text = "Добро пожаловать в сообщество! Делитесь своими главными открытиями этого месяца.",
            likesCount = 15,
            dislikesCount = 0,
            commentsCount = 3,
            status = PublicationStatus.PUBLISHED,
            collectionIds = listOf("col_1")
        ),
        PublicationItem(
            id = "mp_1",
            communityId = "1",
            authorId = CURRENT_USER_ID,
            date = "Сегодня в 10:15",
            text = "Подборка малоизвестных детективов с неожиданной развязкой — делюсь впечатлениями.",
            likesCount = 0,
            dislikesCount = 0,
            commentsCount = 0,
            status = PublicationStatus.PENDING,
            collectionIds = listOf("col_1")
        ),
        PublicationItem(
            id = "mp_2",
            communityId = "1",
            authorId = CURRENT_USER_ID,
            date = "Вчера в 15:10",
            text = "Сравнение двух переводов романа и список ссылок на внешние блоги.",
            likesCount = 0,
            dislikesCount = 0,
            commentsCount = 0,
            status = PublicationStatus.REJECTED,
            rejectionReason = "Публикация содержит ссылки на сторонние ресурсы без краткого описания.",
            rejectionDate = "Вчера в 18:40"
        ),
        PublicationItem(
            id = "prop_o1",
            communityId = "owner_1",
            authorId = "user_ivan_sokolov",
            date = "Сегодня в 11:30",
            text = "Предлагаю обсудить экранизации классических романов последних пяти лет — какая показалась вам самой удачной?",
            likesCount = 0,
            dislikesCount = 0,
            commentsCount = 0,
            status = PublicationStatus.PENDING,
            catalogObjectIds = listOf("1", "11")
        ),
        PublicationItem(
            id = "prop_o2",
            communityId = "owner_1",
            authorId = "user_maria_orlova",
            date = "Вчера в 19:45",
            text = "Небольшой отзыв на книгу, которую прочитала за выходные. Стоит ли добавлять в подборку?",
            likesCount = 0,
            dislikesCount = 0,
            commentsCount = 0,
            status = PublicationStatus.PENDING
        ),
        PublicationItem(
            id = "prop_o2_1",
            communityId = "owner_2",
            authorId = "user_alina_krylova",
            date = "Сегодня в 09:40",
            text = "Предлагаю на следующий просмотр выбрать один из фильмов Дени Вильнёва.",
            likesCount = 0,
            dislikesCount = 0,
            commentsCount = 0,
            status = PublicationStatus.PENDING,
            catalogObjectIds = listOf("11")
        )
    )

    private val _publications = MutableStateFlow(initialPublications)
    val publications: StateFlow<List<PublicationItem>> = _publications.asStateFlow()

    private val _userReactions = MutableStateFlow<Map<Pair<String, String>, PublicationReaction>>(
        mapOf((CURRENT_USER_ID to "pub_1") to PublicationReaction.LIKE)
    )
    val userReactions: StateFlow<Map<Pair<String, String>, PublicationReaction>> = _userReactions.asStateFlow()

    fun getById(publicationId: String): PublicationItem? =
        _publications.value.find { it.id == publicationId }

    fun getPublishedForCommunity(communityId: String): List<PublicationItem> =
        _publications.value.filter {
            it.communityId == communityId && it.status == PublicationStatus.PUBLISHED
        }

    fun getMyProposalsForCommunity(communityId: String, userId: String = CURRENT_USER_ID): List<PublicationItem> =
        _publications.value.filter {
            it.communityId == communityId &&
                it.authorId == userId &&
                (it.status == PublicationStatus.PENDING || it.status == PublicationStatus.REJECTED)
        }

    fun getPendingProposalsForCommunity(communityId: String): List<PublicationItem> =
        _publications.value.filter {
            it.communityId == communityId && it.status == PublicationStatus.PENDING
        }

    fun getUserReaction(publicationId: String, userId: String?): PublicationReaction {
        if (userId.isNullOrBlank()) return PublicationReaction.NONE
        return _userReactions.value[userId to publicationId] ?: PublicationReaction.NONE
    }

    fun toggleLike(publicationId: String, userId: String?): Result<PublicationReaction> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Для оценки публикации необходимо авторизоваться"))
        }
        val currentPub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        if (currentPub.status != PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Нельзя оценить неопубликованную запись"))
        }

        val key = userId to publicationId
        val prevReaction = _userReactions.value[key] ?: PublicationReaction.NONE
        val nextReaction = if (prevReaction == PublicationReaction.LIKE) {
            PublicationReaction.NONE
        } else {
            PublicationReaction.LIKE
        }

        _userReactions.update { map ->
            if (nextReaction == PublicationReaction.NONE) map - key else map + (key to nextReaction)
        }

        _publications.update { list ->
            list.map { pub ->
                if (pub.id != publicationId) pub
                else {
                    val nextLikes = when {
                        prevReaction == PublicationReaction.LIKE -> (pub.likesCount - 1).coerceAtLeast(0)
                        else -> pub.likesCount + 1
                    }
                    val nextDislikes = if (prevReaction == PublicationReaction.DISLIKE) {
                        (pub.dislikesCount - 1).coerceAtLeast(0)
                    } else pub.dislikesCount
                    pub.copy(likesCount = nextLikes, dislikesCount = nextDislikes)
                }
            }
        }
        return Result.success(nextReaction)
    }

    fun toggleDislike(publicationId: String, userId: String?): Result<PublicationReaction> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Для оценки публикации необходимо авторизоваться"))
        }
        val currentPub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        if (currentPub.status != PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Нельзя оценить неопубликованную запись"))
        }

        val key = userId to publicationId
        val prevReaction = _userReactions.value[key] ?: PublicationReaction.NONE
        val nextReaction = if (prevReaction == PublicationReaction.DISLIKE) {
            PublicationReaction.NONE
        } else {
            PublicationReaction.DISLIKE
        }

        _userReactions.update { map ->
            if (nextReaction == PublicationReaction.NONE) map - key else map + (key to nextReaction)
        }

        _publications.update { list ->
            list.map { pub ->
                if (pub.id != publicationId) pub
                else {
                    val nextDislikes = when {
                        prevReaction == PublicationReaction.DISLIKE -> (pub.dislikesCount - 1).coerceAtLeast(0)
                        else -> pub.dislikesCount + 1
                    }
                    val nextLikes = if (prevReaction == PublicationReaction.LIKE) {
                        (pub.likesCount - 1).coerceAtLeast(0)
                    } else pub.likesCount
                    pub.copy(likesCount = nextLikes, dislikesCount = nextDislikes)
                }
            }
        }
        return Result.success(nextReaction)
    }

    fun withdrawPublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Требуется авторизация"))
        }
        val pub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        if (pub.authorId != userId) {
            return Result.failure(IllegalStateException("Отозвать публикацию может только автор"))
        }
        if (pub.status == PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Нельзя отозвать уже опубликованную запись"))
        }
        _publications.update { list -> list.filterNot { it.id == publicationId } }
        return Result.success(Unit)
    }

    fun deletePublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Требуется авторизация"))
        }
        val pub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        val community = CommunitiesRepository.getById(pub.communityId)
        val isOwner = community?.ownerId == userId || community?.isOwner == true
        if (!isOwner || pub.status != PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Удаление недоступно"))
        }
        _publications.update { list ->
            list.map { item ->
                if (item.id == publicationId) item.copy(status = PublicationStatus.DELETED) else item
            }
        }
        return Result.success(Unit)
    }

    fun approveProposal(publicationId: String): Result<Unit> {
        getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        _publications.update { list ->
            list.map { item ->
                if (item.id == publicationId) {
                    item.copy(
                        status = PublicationStatus.PUBLISHED,
                        date = "Только что",
                        rejectionReason = null,
                        rejectionDate = null
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }

    fun rejectProposal(publicationId: String, reason: String? = null): Result<Unit> {
        getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        _publications.update { list ->
            list.map { item ->
                if (item.id == publicationId) {
                    item.copy(
                        status = PublicationStatus.REJECTED,
                        rejectionReason = reason?.trim()?.takeIf { it.isNotEmpty() },
                        rejectionDate = "Только что"
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }
}
