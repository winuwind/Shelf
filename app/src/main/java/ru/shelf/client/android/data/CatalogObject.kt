package ru.shelf.client.android.data

data class Category(
    val id: String,
    val name: String,
    val listAvailableStatus: List<String> = emptyList(),
    val isProgressAvailable: Boolean = false,
    val unitProgress: String? = null
)

data class CatalogObject(
    val id: String,
    val category: Category,
    val title: String,
    val description: String = "",
    val imageUrl: String? = null,
    val rating: Float? = null,
    val ratingsCount: Int = 0,
    val reviewsCount: Int = 0,
    var myRating: Int? = null,
    var status: String? = null,
    var progress: Int? = null,
    val limitProgress: Int? = null
)

data class Rating(
    val rating: Double,
    val platformName: String
)

data class Review(
    val id: String,
    val authorName: String,
    val dateCreated: String,
    val dateChanged: String? = null,
    val text: String
)
