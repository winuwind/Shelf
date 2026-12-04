package ru.shelf.client.android.data

enum class UserRole {
    USER,
    ADMIN
}

enum class CollectionVisibility {
    PUBLIC,
    PRIVATE,
    FRIENDS_ONLY
}

enum class FriendRequestStatus {
    NONE,
    OUTGOING,
    INCOMING
}

data class UserSession(
    val id: String,
    val deviceName: String,
    val system: String,
    val date: String,
    val isCurrent: Boolean = false
)

data class Friend(
    val id: String = "",
    val name: String,
    val initial: String,
    val color: Long = 0xFFE8D5D5,
    val avatarUrl: String? = null
)

data class Community(
    val id: String = "",
    val name: String,
    val iconRes: Int = 0,
    val imageUrl: String? = null
)

data class Collection(
    val id: String = "",
    val name: String,
    val description: String = "",
    val dateCreate: String = "24 октября 2026",
    val isPrivate: Boolean = false,
    val visibility: CollectionVisibility = if (isPrivate) CollectionVisibility.PRIVATE else CollectionVisibility.PUBLIC,
    val objects: List<CatalogObject> = listOf(),
    val countObject: Int = 0,
    val ownerId: String = CURRENT_USER_ID,
    val coverUrl: String? = null
)

const val CURRENT_USER_ID = "current_user_id"

data class User(
    val id: String,
    val name: String,
    val email: String = "",
    val bio: String,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val role: UserRole = UserRole.USER,
    val isCurrentUser: Boolean = (id == CURRENT_USER_ID),
    val isFriend: Boolean = false,
    val friendRequestStatus: FriendRequestStatus = FriendRequestStatus.NONE,
    val isBlockedByMe: Boolean = false,
    val isBlockedMe: Boolean = false,
    val isPrivate: Boolean = false,
    val isBannedOrDeleted: Boolean = false,
    val isBioPrivate: Boolean = false,
    val isFriendsPrivate: Boolean = false,
    val isCommunitiesPrivate: Boolean = false,
    val isCollectionsPrivate: Boolean = false,
    val friendsCount: Int = 0,
    val friendsPreview: List<Friend> = emptyList(),
    val communitiesCount: Int = 0,
    val communitiesPreview: List<Community> = emptyList(),
    val collectionsCount: Int = 0,
    val collectionsPreview: List<Collection> = emptyList()
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

val mockUserAnna = User(
    id = "user_anna_123",
    name = "Anna",
    email = "anna@example.com",
    bio = "Не всё интересное можно рассказать словами.",
    avatarUrl = null,
    coverUrl = null,
    isCurrentUser = false,
    isFriend = false,
    isBlockedByMe = false,
    isBlockedMe = false,
    isPrivate = false,
    friendsCount = 5,
    friendsPreview = listOf(
        Friend("1", "Маша", "М", 0xFFE5D5D0),
        Friend("2", "Илья", "И", 0xFFD8E5DC),
        Friend("3", "Соня", "С", 0xFFE8DAD0),
        Friend("4", "Дима", "Д", 0xFFD8E0E8),
        Friend("5", "Алиса", "А", 0xFFE5D5E8)
    ),
    communitiesCount = 2,
    communitiesPreview = listOf(
        Community("1", "Мир книгоманов"),
        Community("2", "Фильмы Нолана")
    ),
    collectionsCount = 1,
    collectionsPreview = listOf(
        Collection("1", "Книги", visibility = CollectionVisibility.PUBLIC)
    )
)

val mockUserMe = mockUserAnna.copy(
    id = CURRENT_USER_ID,
    isCurrentUser = true,
    collectionsCount = 3,
    collectionsPreview = listOf(
        Collection("1", "Книги", visibility = CollectionVisibility.PUBLIC),
        Collection("2", "Фильмы", visibility = CollectionVisibility.PRIVATE),
        Collection("3", "Новые сериалы", visibility = CollectionVisibility.PUBLIC)
    )
)

val mockUserAnnaFriend = mockUserAnna.copy(
    isFriend = true,
    collectionsCount = 2,
    collectionsPreview = listOf(
        Collection("1", "Книги", visibility = CollectionVisibility.PUBLIC),
        Collection("2", "Сериалы", visibility = CollectionVisibility.PUBLIC)
    )
)

val mockUserMaksimOutgoing = mockUserAnna.copy(
    id = "user_maksim_456",
    name = "Maksim",
    bio = "Ищу красоту в мелочах и истории в случайных встречах.",
    friendRequestStatus = FriendRequestStatus.OUTGOING
)

val mockUserMaksimIncoming = mockUserMaksimOutgoing.copy(
    friendRequestStatus = FriendRequestStatus.INCOMING
)

val mockUserAnnaBlocked = mockUserAnna.copy(
    isBlockedByMe = true,
    isFriend = true,
    collectionsCount = 1,
    collectionsPreview = listOf(
        Collection("1", "Книги", visibility = CollectionVisibility.PUBLIC)
    )
)

val mockUserAnnaPrivate = mockUserAnna.copy(
    isPrivate = true
)

val mockUserAnnaYouAreBlocked = mockUserAnna.copy(
    isBlockedMe = true
)

val mockUserDeleted = mockUserAnna.copy(
    isBannedOrDeleted = true,
    name = "Удаленный аккаунт",
    bio = ""
)

val mockSessions = listOf(
    UserSession(
        id = "1",
        deviceName = "Телефон",
        system = "Android",
        date = "20.10.2026 14:52",
        isCurrent = true
    ),
    UserSession(
        id = "2",
        deviceName = "Телефон",
        system = "iOS",
        date = "20.10.2026 12:38"
    )
)

val mockUserAdmin = User(
    id = "admin_user_id",
    name = "Администратор",
    email = "admin@shelf.ru",
    bio = "Администратор платформы «Полка»",
    role = UserRole.ADMIN,
    isCurrentUser = true
)

val mockBlockedUsers = listOf(
    Friend("blocked_1", "Максим", "М", 0xFFDAE2D6),
    Friend("blocked_2", "Вадим", "В", 0xFFE8D6C8),
    Friend("blocked_3", "Арина", "А", 0xFFE7DCEB)
)

object UsersRepository {
    private val usersMap: Map<String, User> = listOf(
        mockUserMe,
        mockUserAnna,
        mockUserMaksimOutgoing,
        mockUserAdmin,
        User(
            id = "user_anna_smirnova",
            name = "Анна Смирнова",
            email = "anna.smirnova@example.com",
            bio = "Читаю современную прозу и фантастику.",
            isFriend = true,
            friendsCount = 12,
            communitiesCount = 3,
            collectionsCount = 2
        ),
        User(
            id = "user_dmitry_kovalev",
            name = "Дмитрий Ковалёв",
            email = "dmitry.k@example.com",
            bio = "Любитель антиутопий, фэнтези и видеоигр.",
            friendsCount = 8,
            communitiesCount = 2,
            collectionsCount = 2
        ),
        User(
            id = "user_ilya_gromov",
            name = "Илья Громов",
            email = "ilya.g@example.com",
            bio = "Кино, саундтреки и визуальное искусство.",
            friendsCount = 15,
            communitiesCount = 2,
            collectionsCount = 1
        ),
        User(
            id = "user_sofia_kim",
            name = "София Ким",
            email = "sofia.kim@example.com",
            bio = "Коллекционирую мангу и артбуки.",
            friendsCount = 19,
            communitiesCount = 1,
            collectionsCount = 3
        ),
        User(
            id = "user_ivan_sokolov",
            name = "Иван Соколов",
            email = "ivan.s@example.com",
            bio = "Экранизации классики и авторское кино."
        ),
        User(
            id = "user_maria_orlova",
            name = "Мария Орлова",
            email = "maria.o@example.com",
            bio = "Делюсь впечатлениями о прочитанных книгах."
        ),
        User(
            id = "user_alina_krylova",
            name = "Алина Крылова",
            email = "alina.k@example.com",
            bio = "Люблю кино и долгие обсуждения сюжетов."
        )
    ).associateBy { it.id }

    fun getById(userId: String): User? = usersMap[userId]
}

object CollectionsRepository {
    private val collectionsMap: Map<String, Collection> = listOf(
        Collection(
            id = "col_1",
            name = "Книги",
            description = "Подборка любимых книг.",
            visibility = CollectionVisibility.PUBLIC,
            objects = listOf(mockCatalogObjects[0], mockCatalogObjects[5], mockCatalogObjects[6]),
            countObject = 3,
            ownerId = CURRENT_USER_ID
        ),
        Collection(
            id = "col_2",
            name = "Фильмы",
            description = "Любимые фильмы.",
            isPrivate = true,
            visibility = CollectionVisibility.PRIVATE,
            objects = listOf(mockCatalogObjects[1], mockCatalogObjects[11]),
            countObject = 2,
            ownerId = CURRENT_USER_ID
        ),
        Collection(
            id = "col_3",
            name = "Новые сериалы",
            description = "Сериалы, которые интересно посмотреть.",
            visibility = CollectionVisibility.PUBLIC,
            objects = listOf(mockCatalogObjects[3]),
            countObject = 4,
            ownerId = CURRENT_USER_ID
        ),
        Collection(
            id = "col_4",
            name = "Антиутопии и классика",
            description = "Любимые жанры книг.",
            visibility = CollectionVisibility.PUBLIC,
            objects = listOf(mockCatalogObjects[0], mockCatalogObjects[8], mockCatalogObjects[9]),
            countObject = 12,
            ownerId = "user_anna_smirnova"
        ),
        Collection(
            id = "col_5",
            name = "Лучшая фантастика",
            description = "Лучшие произведения своего жанра.",
            visibility = CollectionVisibility.PUBLIC,
            objects = listOf(mockCatalogObjects[9], mockCatalogObjects[11]),
            countObject = 8,
            ownerId = "user_dmitry_kovalev"
        ),
        Collection(
            id = "col_private_hidden",
            name = "Секретная подборка",
            description = "То, что больше всего нравится.",
            isPrivate = true,
            visibility = CollectionVisibility.PRIVATE,
            objects = listOf(mockCatalogObjects[2]),
            countObject = 5,
            ownerId = "user_ilya_gromov"
        )
    ).associateBy { it.id }

    fun getById(collectionId: String): Collection? = collectionsMap[collectionId]

    fun canView(collection: Collection, viewerUserId: String?): Boolean {
        if (collection.ownerId == viewerUserId) return true
        return when (collection.visibility) {
            CollectionVisibility.PUBLIC -> true
            CollectionVisibility.PRIVATE -> false
            CollectionVisibility.FRIENDS_ONLY -> {
                if (viewerUserId == null) false
                else UsersRepository.getById(collection.ownerId)?.isFriend == true
            }
        }
    }
}