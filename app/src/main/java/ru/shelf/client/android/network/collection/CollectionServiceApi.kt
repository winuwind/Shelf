package ru.shelf.client.android.network.collection

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.*
import ru.shelf.client.android.network.catalog.CapabilitiesDto
import ru.shelf.client.android.network.catalog.RatingSummaryDto

data class CreateCollectionDto(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("visibility") val visibility: String = "private" // "public" | "friends" | "private"
)

data class CollectionDetailDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("visibility") val visibility: String = "private",
    @SerializedName("ownerId") val ownerId: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

data class CollectionPreviewDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("visibility") val visibility: String = "private",
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("itemsCount") val itemsCount: Int = 0
)

data class GetUserCollectionsResponseDto(
    @SerializedName("items") val items: List<CollectionPreviewDto> = emptyList(),
    @SerializedName("nextCursor") val nextCursor: Long? = null
) : List<CollectionPreviewDto> by items

data class CollectionCatalogItemDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("categoryId") val categoryId: Long,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("capabilities") val capabilities: CapabilitiesDto? = null,
    @SerializedName("ratingSummary") val ratingSummary: RatingSummaryDto? = null
)

data class CollectionItemDto(
    @SerializedName("id") val id: Long,
    @SerializedName("object") val objectData: CollectionCatalogItemDto? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("rating") val rating: Int? = null
) {
    val title: String get() = objectData?.title ?: ""
    val categoryId: Long get() = objectData?.categoryId ?: 0L
    val imageUrl: String? get() = objectData?.imageUrl
    val ratingSummary: RatingSummaryDto? get() = objectData?.ratingSummary
}

typealias CollectionItemResponseDto = CollectionItemDto

data class CollectionItemsResponseDto(
    @SerializedName("items") val items: List<CollectionItemDto> = emptyList(),
    @SerializedName("nextCursor") val nextCursor: Long? = null
) : List<CollectionItemDto> by items

data class CollectionDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("visibility") val visibility: String = "private",
    @SerializedName("ownerId") val ownerId: String? = null,
    @SerializedName("items") val itemsContainer: CollectionItemsResponseDto? = null
) {
    val items: CollectionItemsResponseDto get() = itemsContainer ?: CollectionItemsResponseDto()
}

data class CreateCollectionItemDto(
    @SerializedName("objectId") val objectId: Long
)

data class UpdateCollectionDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("visibility") val visibility: String? = null
)

data class UserObjectInteractionDto(
    @SerializedName("objectId") val objectId: Long,
    @SerializedName("status") val status: String? = null,
    @SerializedName("rating") val rating: Int? = null
)

data class UpdateObjectStatusDto(
    @SerializedName("status") val status: String
)

data class UpdateObjectRatingDto(
    @SerializedName("rating") val rating: Int
)

data class GetRatingSummariesRequestDto(
    @SerializedName("objectIds") val objectIds: List<Long>
)

data class ObjectRatingSummaryItemDto(
    @SerializedName("objectId") val objectId: Long,
    @SerializedName("ratingSummary") val ratingSummary: RatingSummaryDto? = null
)

data class GetRatingSummariesResponseDto(
    @SerializedName("items") val items: List<ObjectRatingSummaryItemDto> = emptyList()
)

interface CollectionServiceApi {

    @POST("collections")
    suspend fun createCollection(
        @Header("Authorization") userBearerHeader: String,
        @Body body: CreateCollectionDto
    ): Response<CollectionDetailDto>

    @GET("users/{id}/collections")
    suspend fun getUserCollections(
        @Path("id") userId: String,
        @Header("Authorization") userBearerHeader: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null
    ): Response<GetUserCollectionsResponseDto>

    @GET("collections/{id}")
    suspend fun getCollectionDetail(
        @Path("id") collectionId: Long,
        @Header("Authorization") userBearerHeader: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null,
        @Query("q") q: String? = null
    ): Response<CollectionDto>

    @POST("collections/{id}/items")
    suspend fun addCollectionItem(
        @Path("id") collectionId: Long,
        @Header("Authorization") userBearerHeader: String,
        @Body body: CreateCollectionItemDto
    ): Response<CollectionItemDto>

    @PATCH("collections/{id}")
    suspend fun updateCollection(
        @Path("id") collectionId: Long,
        @Header("Authorization") userBearerHeader: String,
        @Body body: UpdateCollectionDto
    ): Response<CollectionDto>

    suspend fun updateCollection(
        collectionId: Long,
        userBearerHeader: String,
        name: String? = null,
        description: String? = null,
        visibility: String? = null
    ): Response<CollectionDto> = updateCollection(
        collectionId = collectionId,
        userBearerHeader = userBearerHeader,
        body = UpdateCollectionDto(name = name, description = description, visibility = visibility)
    )

    @DELETE("collections/{id}")
    suspend fun deleteCollection(
        @Path("id") collectionId: Long,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @DELETE("collections/{id}/items/{item_id}")
    suspend fun deleteCollectionItem(
        @Path("id") collectionId: Long,
        @Path("item_id") itemId: Long,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @GET("users/me/objects/{object_id}")
    suspend fun getUserObjectInteraction(
        @Path("object_id") objectId: Long,
        @Header("Authorization") userBearerHeader: String
    ): Response<UserObjectInteractionDto>

    @PUT("users/me/objects/{object_id}/status")
    suspend fun updateObjectStatus(
        @Path("object_id") objectId: Long,
        @Header("Authorization") userBearerHeader: String,
        @Body body: UpdateObjectStatusDto
    ): Response<UserObjectInteractionDto>

    @DELETE("users/me/objects/{object_id}/status")
    suspend fun deleteObjectStatus(
        @Path("object_id") objectId: Long,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @PUT("users/me/objects/{object_id}/rating")
    suspend fun updateObjectRating(
        @Path("object_id") objectId: Long,
        @Header("Authorization") userBearerHeader: String,
        @Body body: UpdateObjectRatingDto
    ): Response<UserObjectInteractionDto>

    @DELETE("users/me/objects/{object_id}/rating")
    suspend fun deleteObjectRating(
        @Path("object_id") objectId: Long,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @POST("internal/objects/rating-summaries")
    suspend fun getRatingSummaries(
        @Header("Authorization") serviceTokenHeader: String,
        @Body body: GetRatingSummariesRequestDto
    ): Response<GetRatingSummariesResponseDto>
}
