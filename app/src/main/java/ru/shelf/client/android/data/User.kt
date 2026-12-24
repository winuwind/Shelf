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
    val avatarUrl: String? = null,
    val requestId: String? = null
)

data class UserListItem(
    val id: String,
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
    val id: Long,
    val name: String,
    val description: String = "",
    val dateCreate: String = "",
    val isPrivate: Boolean = false,
    val visibility: CollectionVisibility = if (isPrivate) CollectionVisibility.PRIVATE else CollectionVisibility.PUBLIC,
    val objects: List<CatalogObject> = listOf(),
    val countObject: Int = 0,
    val ownerId: String = "",
    val coverUrl: String? = null
)

data class ProfilePrivacySettings(
    val profile: CollectionVisibility = CollectionVisibility.PUBLIC,
    val description: CollectionVisibility = CollectionVisibility.PUBLIC,
    val friends: CollectionVisibility = CollectionVisibility.PUBLIC,
    val communities: CollectionVisibility = CollectionVisibility.PUBLIC
)

var CURRENT_USER_ID = "current_user_id"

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