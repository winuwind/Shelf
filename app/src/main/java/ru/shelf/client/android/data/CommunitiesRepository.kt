package ru.shelf.client.android.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.ui.components.PublicationItem

enum class CommunityAccessType(val title: String, val subtitle: String) {
    OPEN("Открытое", "Любой пользователь может просматривать и вступать"),
    PRIVATE("Приватное", "Вступление только по заявкам")
}

enum class WhoCanPublishOption(val title: String) {
    OWNER_ONLY("Только владелец"),
    ALL_MEMBERS("Все участники")
}

enum class ProposalOption(val title: String) {
    ENABLED("Включено"),
    DISABLED("Выключено")
}

enum class AnonymousOption(val title: String) {
    ALLOWED("Разрешены"),
    DISALLOWED("Запрещены")
}

data class CommunityFull(
    val id: String,
    val title: String,
    val description: String,
    val isPrivate: Boolean,
    val whoCanPublish: WhoCanPublishOption = WhoCanPublishOption.ALL_MEMBERS,
    val allowProposals: Boolean = true,
    val allowAnonymous: Boolean = false,
    val catalogCategories: List<String> = emptyList(),
    val rulesText: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val ownerId: String = "other_owner",
    val isOwner: Boolean = false,
    val isMember: Boolean = false,
    val isJoinPending: Boolean = false,
    val membersCount: Int = 1,
    val members: List<Friend> = emptyList(),
    val joinRequests: List<Friend> = emptyList(),
    val publications: List<PublicationItem> = emptyList(),
    val myProposals: List<PublicationItem> = emptyList(),
    val proposedPublications: List<PublicationItem> = emptyList()
)

object CommunityValidation {
    const val MAX_OWNED_COMMUNITIES = 10
    private val disallowedCharsRegex = Regex("[<>{}|\\\\^~$]")

    fun containsDisallowedChars(text: String): Boolean {
        return text.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' } ||
            disallowedCharsRegex.containsMatchIn(text)
    }

    fun validateTitle(
        title: String,
        existingCommunities: List<CommunityFull>,
        excludeCommunityId: String? = null
    ): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Введите название сообщества"
            trimmed.length < 3 || trimmed.length > 64 -> "Название должно содержать от 3 до 64 символов"
            containsDisallowedChars(title) -> "Название содержит недопустимые символы"
            existingCommunities.any {
                it.id != excludeCommunityId && it.title.trim().equals(trimmed, ignoreCase = true)
            } -> "Сообщество с таким названием уже существует"
            else -> null
        }
    }

    fun validateDescription(description: String): String? {
        return when {
            description.length > 500 -> "Описание не должно превышать 500 символов"
            containsDisallowedChars(description) -> "Описание содержит недопустимые символы"
            else -> null
        }
    }

    fun validateRules(rules: String): String? {
        return when {
            rules.length > 5000 -> "Правила не должны превышать 5000 символов"
            containsDisallowedChars(rules) -> "Правила содержат недопустимые символы"
            else -> null
        }
    }

    fun validatePickedImage(context: Context, uri: Uri): String? {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.lowercase()
        val fileName = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        }.getOrNull()?.lowercase()

        val allowedMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
        val allowedExts = setOf("jpg", "jpeg", "png", "webp")
        val ext = fileName?.substringAfterLast('.', "")
        val isSupportedFormat = (mimeType != null && mimeType in allowedMimes) ||
            (mimeType == null && ext != null && ext in allowedExts)

        if (!isSupportedFormat) {
            return "Поддерживаются только изображения в форматах JPEG, PNG и WebP"
        }

        val maxSizeBytes = 5L * 1024L * 1024L
        val sizeBytes = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
                } else null
            } ?: resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull()

        if (sizeBytes != null && sizeBytes > maxSizeBytes) {
            return "Размер файла не должен превышать 5 МБ"
        }

        val isDecodable = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, options)
                options.outWidth > 0 && options.outHeight > 0
            } ?: false
        }.getOrDefault(false)

        if (!isDecodable) {
            return "Не удалось обработать изображение. Выберите другой файл"
        }

        return null
    }
}

fun formatMembersCount(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    val word = when {
        mod100 in 11..14 -> "участников"
        mod10 == 1 -> "участник"
        mod10 in 2..4 -> "участника"
        else -> "участников"
    }
    return "$count $word"
}

object CommunitiesRepository {

    private val defaultMembers = listOf(
        Friend("m1", "Анна Смирнова", "А", 0xFFE5D5D0),
        Friend("m2", "Илья Громов", "И", 0xFFD8E5DC),
        Friend("m3", "София Ким", "С", 0xFFE8DAD0),
        Friend("m4", "Дмитрий Ковалёв", "Д", 0xFFD8E0E8)
    )

    private val initialCommunities = listOf(
        CommunityFull(
            id = "1",
            title = "Мир книгоманов",
            description = "Клуб любителей художественной литературы и редких изданий. Обсуждаем новинки, делимся отзывами и впечатлениями.",
            isPrivate = false,
            whoCanPublish = WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = true,
            allowAnonymous = false,
            catalogCategories = listOf("Книги", "Манга"),
            rulesText = "1. Будьте вежливы с участниками сообщества.\n2. Публикуйте только тематический контент.\n3. Спам и прямая реклама запрещены.\n4. Используйте спойлер-предупреждения при обсуждении концовок.",
            ownerId = "user_anna_123",
            isOwner = false,
            isMember = false,
            isJoinPending = false,
            membersCount = 1240,
            members = defaultMembers,
            publications = listOf(
                PublicationItem(
                    id = "pub_1",
                    authorName = "Анна Смирнова",
                    date = "Сегодня в 14:20",
                    text = "Всем привет! Завершила чтение нового романа «Пиранези». Потрясающая атмосфера бесконечных залов и загадочного сюжета!",
                    categoryTag = "Книги",
                    likesCount = 24,
                    commentsCount = 5
                ),
                PublicationItem(
                    id = "pub_2",
                    authorName = "Дмитрий Ковалёв",
                    date = "Вчера в 18:05",
                    text = "Рекомендую ознакомиться со списком классических антиутопий этого месяца. Кто уже перечитал «1984»?",
                    categoryTag = "Книги",
                    likesCount = 18,
                    commentsCount = 2
                )
            ),
            myProposals = listOf(
                PublicationItem(
                    id = "mp_1",
                    authorName = "Вы",
                    date = "Сегодня в 10:15",
                    text = "Подборка малоизвестных детективов с неожиданной развязкой — делюсь впечатлениями.",
                    categoryTag = "Книги",
                    statusText = "На модерации"
                )
            )
        ),
        CommunityFull(
            id = "2",
            title = "Фильмы Нолана",
            description = "Закрытое сообщество ценителей кинематографа Кристофера Нолана: разборы сценариев, саундтреков и визуальных эффектов.",
            isPrivate = true,
            whoCanPublish = WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = true,
            allowAnonymous = false,
            catalogCategories = listOf("Фильмы"),
            rulesText = "1. Уважайте мнение собеседников.\n2. Без несогласованной рекламы.\n3. Оформляйте разборы фильмов аккуратно.",
            ownerId = "user_maksim_456",
            isOwner = false,
            isMember = false,
            isJoinPending = false,
            membersCount = 860,
            members = defaultMembers,
            publications = listOf(
                PublicationItem(
                    id = "pub_2_1",
                    authorName = "Илья Громов",
                    date = "2 дня назад",
                    text = "Пересмотрел «Интерстеллар» в IMAX — музыка Циммера всё ещё вызывает мурашки.",
                    categoryTag = "Фильмы",
                    likesCount = 41,
                    commentsCount = 9
                )
            )
        ),
        CommunityFull(
            id = "3",
            title = "Клуб любителей манги",
            description = "Обсуждаем свежие главы, коллекционные издания и культовые серии манги.",
            isPrivate = false,
            whoCanPublish = WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = true,
            allowAnonymous = true,
            catalogCategories = listOf("Манга", "Аниме"),
            rulesText = "1. Указывайте номер главы перед спойлерами.\n2. Уважайте вкусы других участников.",
            ownerId = "user_3",
            isOwner = false,
            isMember = true,
            isJoinPending = false,
            membersCount = 542,
            members = defaultMembers,
            publications = listOf(
                PublicationItem(
                    id = "pub_3_1",
                    authorName = "София Ким",
                    date = "Вчера в 20:10",
                    text = "Собрала всю серию в твёрдом переплёте — качество печати просто восторг!",
                    categoryTag = "Манга",
                    likesCount = 32,
                    commentsCount = 4
                )
            )
        ),
        CommunityFull(
            id = "4",
            title = "Вселенная Ведьмака",
            description = "Книги Сапковского, игры CDPR, сериал и лор Континента.",
            isPrivate = true,
            whoCanPublish = WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = true,
            allowAnonymous = false,
            catalogCategories = listOf("Книги", "Видеоигры", "Сериалы"),
            rulesText = "1. Уважение к участникам.\n2. Только тематические посты по вселенной.",
            ownerId = "user_4",
            isOwner = false,
            isMember = true,
            isJoinPending = false,
            membersCount = 319,
            members = defaultMembers,
            publications = listOf(
                PublicationItem(
                    id = "pub_4_1",
                    authorName = "Дмитрий Ковалёв",
                    date = "3 дня назад",
                    text = "Какой ваш любимый рассказ из сборника «Последнее желание»?",
                    categoryTag = "Книги",
                    likesCount = 27,
                    commentsCount = 11
                )
            )
        ),
        CommunityFull(
            id = "owner_1",
            title = "Моё личное сообщество",
            description = "Уютное пространство для обсуждения прочитанных книг и просмотренных фильмов.",
            isPrivate = false,
            whoCanPublish = WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = true,
            allowAnonymous = false,
            catalogCategories = listOf("Книги", "Фильмы"),
            rulesText = "1. Доброжелательное общение.\n2. Делитесь честными впечатлениями.",
            ownerId = CURRENT_USER_ID,
            isOwner = true,
            isMember = true,
            isJoinPending = false,
            membersCount = 48,
            members = listOf(Friend(CURRENT_USER_ID, "Вы", "В", 0xFFE5D5D0)) + defaultMembers,
            publications = listOf(
                PublicationItem(
                    id = "pub_o1",
                    authorName = "Вы",
                    date = "Сегодня в 12:00",
                    text = "Добро пожаловать в сообщество! Делитесь своими главными открытиями этого месяца.",
                    categoryTag = "Книги",
                    likesCount = 15,
                    commentsCount = 3
                )
            ),
            proposedPublications = listOf(
                PublicationItem(
                    id = "prop_o1",
                    authorName = "Иван Соколов",
                    date = "Сегодня в 11:30",
                    text = "Предлагаю обсудить экранизации классических романов последних пяти лет — какая показалась вам самой удачной?",
                    categoryTag = "Фильмы",
                    statusText = "На рассмотрении"
                ),
                PublicationItem(
                    id = "prop_o2",
                    authorName = "Мария Орлова",
                    date = "Вчера в 19:45",
                    text = "Небольшой отзыв на книгу, которую прочитала за выходные. Стоит ли добавлять в подборку?",
                    categoryTag = "Книги",
                    statusText = "На рассмотрении"
                )
            )
        ),
        CommunityFull(
            id = "owner_2",
            title = "Закрытый киноклуб",
            description = "Еженедельные совместные просмотры и обсуждения авторского кино.",
            isPrivate = true,
            whoCanPublish = WhoCanPublishOption.OWNER_ONLY,
            allowProposals = true,
            allowAnonymous = false,
            catalogCategories = listOf("Фильмы", "Сериалы"),
            rulesText = "1. Активное участие в обсуждениях.\n2. Спойлеры только под специальной отметкой.",
            ownerId = CURRENT_USER_ID,
            isOwner = true,
            isMember = true,
            isJoinPending = false,
            membersCount = 15,
            members = listOf(Friend(CURRENT_USER_ID, "Вы", "В", 0xFFE5D5D0)) + defaultMembers.take(2),
            joinRequests = listOf(
                Friend("req_1", "Екатерина Морозова", "Е", 0xFFDAE2D6),
                Friend("req_2", "Артём Васильев", "А", 0xFFE8D6C8)
            ),
            publications = emptyList(),
            proposedPublications = listOf(
                PublicationItem(
                    id = "prop_o2_1",
                    authorName = "Алина Крылова",
                    date = "Сегодня в 09:40",
                    text = "Предлагаю на следующий просмотр выбрать один из фильмов Дени Вильнёва.",
                    categoryTag = "Фильмы",
                    statusText = "На рассмотрении"
                )
            )
        )
    )

    private val _communities = MutableStateFlow(initialCommunities)
    val communities: StateFlow<List<CommunityFull>> = _communities.asStateFlow()

    fun getById(id: String): CommunityFull? = _communities.value.find { it.id == id }

    fun getUserCommunities(userId: String): List<Community> {
        return if (userId == CURRENT_USER_ID || userId == mockUserMe.id) {
            _communities.value
                .filter { it.isOwner || it.isMember }
                .map { Community(id = it.id, name = it.title, imageUrl = it.avatarUrl) }
        } else {
            val base = when (userId) {
                mockUserAnna.id -> mockUserAnna.communitiesPreview
                else -> mockUserAnna.communitiesPreview
            }
            base.map { preview ->
                val full = getById(preview.id)
                if (full != null) preview.copy(name = full.title, imageUrl = full.avatarUrl) else preview
            }
        }
    }

    fun getSearchCommunities(query: String): List<Community> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        return _communities.value
            .filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.description.contains(trimmed, ignoreCase = true)
            }
            .map { Community(id = it.id, name = it.title, imageUrl = it.avatarUrl) }
    }

    fun countOwnedByCurrentUser(): Int = _communities.value.count { it.isOwner }

    fun createCommunity(
        title: String,
        description: String,
        isPrivate: Boolean,
        whoCanPublish: WhoCanPublishOption,
        allowProposals: Boolean,
        allowAnonymous: Boolean,
        catalogCategories: List<String>,
        rulesText: String,
        avatarUrl: String?,
        bannerUrl: String?
    ): Result<CommunityFull> {
        if (countOwnedByCurrentUser() >= CommunityValidation.MAX_OWNED_COMMUNITIES) {
            return Result.failure(IllegalStateException("Нельзя создать больше 10 сообществ"))
        }
        val titleErr = CommunityValidation.validateTitle(title, _communities.value)
        if (titleErr != null) {
            return Result.failure(IllegalArgumentException(titleErr))
        }
        val newId = "comm_${System.currentTimeMillis()}"
        val newCommunity = CommunityFull(
            id = newId,
            title = title.trim(),
            description = description.trim(),
            isPrivate = isPrivate,
            whoCanPublish = whoCanPublish,
            allowProposals = allowProposals,
            allowAnonymous = allowAnonymous,
            catalogCategories = catalogCategories,
            rulesText = rulesText.trim().ifEmpty { "1. Будьте вежливы с участниками сообщества." },
            avatarUrl = avatarUrl,
            bannerUrl = bannerUrl,
            ownerId = CURRENT_USER_ID,
            isOwner = true,
            isMember = true,
            isJoinPending = false,
            membersCount = 1,
            members = listOf(Friend(CURRENT_USER_ID, "Вы", "В", 0xFFE5D5D0))
        )
        _communities.update { listOf(newCommunity) + it }
        return Result.success(newCommunity)
    }

    fun joinOrRequest(communityId: String): CommunityFull? {
        var updatedItem: CommunityFull? = null
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val next = if (c.isPrivate) {
                        c.copy(isJoinPending = true)
                    } else {
                        val meMember = Friend(CURRENT_USER_ID, "Вы", "В", 0xFFE5D5D0)
                        val updatedMembers = if (c.members.any { it.id == CURRENT_USER_ID }) c.members else listOf(meMember) + c.members
                        c.copy(
                            isMember = true,
                            isJoinPending = false,
                            membersCount = c.membersCount + 1,
                            members = updatedMembers
                        )
                    }
                    updatedItem = next
                    next
                }
            }
        }
        return updatedItem
    }

    fun cancelJoinRequest(communityId: String): CommunityFull? {
        var updatedItem: CommunityFull? = null
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val next = c.copy(isJoinPending = false)
                    updatedItem = next
                    next
                }
            }
        }
        return updatedItem
    }

    fun unsubscribe(communityId: String): CommunityFull? {
        var updatedItem: CommunityFull? = null
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val next = c.copy(
                        isMember = false,
                        membersCount = (c.membersCount - 1).coerceAtLeast(0),
                        members = c.members.filterNot { it.id == CURRENT_USER_ID }
                    )
                    updatedItem = next
                    next
                }
            }
        }
        return updatedItem
    }

    fun updateSettings(
        communityId: String,
        title: String,
        description: String,
        isPrivate: Boolean,
        whoCanPublish: WhoCanPublishOption,
        allowProposals: Boolean,
        allowAnonymous: Boolean,
        catalogCategories: List<String>,
        rulesText: String,
        avatarUrl: String?,
        bannerUrl: String?
    ): Result<Pair<CommunityFull, Int>> {
        val titleErr = CommunityValidation.validateTitle(title, _communities.value, excludeCommunityId = communityId)
        if (titleErr != null) {
            return Result.failure(IllegalArgumentException(titleErr))
        }
        var resultCommunity: CommunityFull? = null
        var autoApprovedCount = 0
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val becameOpen = c.isPrivate && !isPrivate
                    autoApprovedCount = if (becameOpen) c.joinRequests.size else 0
                    val updatedMembers = if (becameOpen && c.joinRequests.isNotEmpty()) {
                        c.members + c.joinRequests
                    } else c.members
                    val next = c.copy(
                        title = title.trim(),
                        description = description.trim(),
                        isPrivate = isPrivate,
                        whoCanPublish = whoCanPublish,
                        allowProposals = allowProposals,
                        allowAnonymous = allowAnonymous,
                        catalogCategories = catalogCategories,
                        rulesText = rulesText.trim(),
                        avatarUrl = avatarUrl,
                        bannerUrl = bannerUrl,
                        joinRequests = if (becameOpen) emptyList() else c.joinRequests,
                        members = updatedMembers,
                        membersCount = c.membersCount + autoApprovedCount
                    )
                    resultCommunity = next
                    next
                }
            }
        }
        val finalCommunity = resultCommunity
            ?: return Result.failure(IllegalStateException("Сообщество не найдено"))
        return Result.success(finalCommunity to autoApprovedCount)
    }

    fun acceptJoinRequest(communityId: String, requestId: String) {
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val req = c.joinRequests.find { it.id == requestId }
                    c.copy(
                        joinRequests = c.joinRequests.filterNot { it.id == requestId },
                        members = if (req != null) c.members + req else c.members,
                        membersCount = if (req != null) c.membersCount + 1 else c.membersCount
                    )
                }
            }
        }
    }

    fun declineJoinRequest(communityId: String, requestId: String) {
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c else c.copy(
                    joinRequests = c.joinRequests.filterNot { it.id == requestId }
                )
            }
        }
    }

    fun approveProposal(communityId: String, proposalId: String) {
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else {
                    val prop = c.proposedPublications.find { it.id == proposalId }
                    val newPub = prop?.copy(statusText = null, date = "Только что")
                    c.copy(
                        proposedPublications = c.proposedPublications.filterNot { it.id == proposalId },
                        publications = if (newPub != null) listOf(newPub) + c.publications else c.publications
                    )
                }
            }
        }
    }

    fun rejectProposal(communityId: String, proposalId: String) {
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c else c.copy(
                    proposedPublications = c.proposedPublications.filterNot { it.id == proposalId }
                )
            }
        }
    }

    fun deleteCommunity(communityId: String) {
        _communities.update { list -> list.filterNot { it.id == communityId } }
    }

    fun toggleLikePublication(communityId: String, pubId: String) {
        _communities.update { list ->
            list.map { c ->
                if (c.id != communityId) c
                else c.copy(
                    publications = c.publications.map { p ->
                        if (p.id == pubId) {
                            val nextLiked = !p.isLiked
                            p.copy(
                                isLiked = nextLiked,
                                likesCount = if (nextLiked) p.likesCount + 1 else (p.likesCount - 1).coerceAtLeast(0)
                            )
                        } else p
                    }
                )
            }
        }
    }
}
