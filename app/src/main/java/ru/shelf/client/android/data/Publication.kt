package ru.shelf.client.android.data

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
    val communityId: String,
    val authorId: String,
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
    val rejectionDate: String? = null,
    val rejectedAtMillis: Long? = null,
    val comments: List<PublicationComment> = emptyList(),
    val createdAtMillis: Long? = null,
    val publishedAtMillis: Long? = null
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
