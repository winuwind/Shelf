package ru.shelf.client.android.network.catalog

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

data class CapabilitiesDto(
    @SerializedName("supportsStatus") val supportsStatus: Boolean = false,
    @SerializedName("allowedStatuses") val allowedStatuses: List<String> = emptyList()
)

data class CategoryDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("capabilities") val capabilities: CapabilitiesDto? = null
)

data class CategoriesResponseDto(
    @SerializedName("items") val items: List<CategoryDto> = emptyList()
)

data class RatingSummaryDto(
    @SerializedName("average") val average: Float? = null,
    @SerializedName("count") val count: Int = 0
)

data class CatalogObjectDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("categoryId") val categoryId: Long,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("ratingSummary") val ratingSummary: RatingSummaryDto? = null,
    @SerializedName("ratingSummaryStatus") val ratingSummaryStatus: String? = null
)

data class ObjectsResponseDto(
    @SerializedName("items") val items: List<CatalogObjectDto> = emptyList(),
    @SerializedName("nextCursor") val nextCursor: Long? = null
) : List<CatalogObjectDto> by items

data class CatalogObjectDetailDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("categoryId") val categoryId: Long,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("ratingSummary") val ratingSummary: RatingSummaryDto? = null,
    @SerializedName("ratingSummaryStatus") val ratingSummaryStatus: String? = null
)

data class CreateSubmissionResponseDto(
    @SerializedName("id") val id: Long,
    @SerializedName("status") val status: String = "pending",
    @SerializedName("createdAt") val createdAt: String
)

data class UserSubmissionItemDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("categoryId") val categoryId: Long? = null,
    @SerializedName("proposedCategoryName") val proposedCategoryName: String? = null,
    @SerializedName("status") val status: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("resultObjectId") val resultObjectId: Long? = null,
    @SerializedName("rejectionReason") val rejectionReason: String? = null
)

data class MySubmissionsResponseDto(
    @SerializedName("items") val items: List<UserSubmissionItemDto> = emptyList()
)

data class ResolveCatalogObjectsRequestDto(
    @SerializedName("objectIds") val objectIds: List<Long>
)

data class ResolvedCatalogObjectDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("categoryId") val categoryId: Long,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("capabilities") val capabilities: CapabilitiesDto? = null,
    @SerializedName("ratingSummary") val ratingSummary: RatingSummaryDto? = null
)

data class ResolveCatalogObjectsResponseDto(
    @SerializedName("items") val items: List<ResolvedCatalogObjectDto> = emptyList(),
    @SerializedName("notFoundIds") val notFoundIds: List<Long> = emptyList()
)

data class SubmissionDecisionDto(
    @SerializedName("operationId") val operationId: String,
    @SerializedName("action") val action: String, // "approve" or "reject"
    @SerializedName("resolvedCategoryId") val resolvedCategoryId: Long? = null,
    @SerializedName("resolvedCategoryName") val resolvedCategoryName: String? = null,
    @SerializedName("rejectionReason") val rejectionReason: String? = null
)

data class SubmissionDecisionResponseDto(
    @SerializedName("operationId") val operationId: String,
    @SerializedName("submissionId") val submissionId: Long,
    @SerializedName("action") val action: String,
    @SerializedName("resultObjectId") val resultObjectId: Long? = null,
    @SerializedName("resultCategoryId") val resultCategoryId: Long? = null,
    @SerializedName("createdAt") val createdAt: String
)

interface CatalogServiceApi {

    @GET("catalog/categories")
    suspend fun getCategories(): Response<CategoriesResponseDto>

    @GET("catalog/objects")
    suspend fun getCatalogObjects(
        @Query("q") query: String? = null,
        @Query("category_id") categoryId: Long? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null
    ): Response<ObjectsResponseDto>

    @GET("catalog/objects/{id}")
    suspend fun getCatalogObjectDetail(
        @Path("id") id: Long
    ): Response<CatalogObjectDetailDto>

    @POST("catalog/objects/films/import")
    suspend fun importFilms(): Response<Unit>

    @POST("catalog/objects/anime/import")
    suspend fun importAnime(): Response<Unit>

    @POST("catalog/objects/games/import")
    suspend fun importGames(): Response<Unit>

    @POST("catalog/objects/books/import")
    suspend fun importBooks(): Response<Unit>

    @Multipart
    @POST("catalog/submissions")
    suspend fun createSubmission(
        @Header("Authorization") userBearerHeader: String,
        @Part("title") title: RequestBody,
        @Part("category_id") categoryId: RequestBody? = null,
        @Part("proposed_category_name") proposedCategoryName: RequestBody? = null,
        @Part("description") description: RequestBody? = null,
        @Part image: MultipartBody.Part? = null
    ): Response<CreateSubmissionResponseDto>

    @GET("catalog/submissions/me")
    suspend fun getMySubmissions(
        @Header("Authorization") userBearerHeader: String
    ): Response<MySubmissionsResponseDto>

    @POST("internal/catalog/objects/resolve")
    suspend fun resolveObjects(
        @Header("Authorization") serviceTokenHeader: String,
        @Body body: ResolveCatalogObjectsRequestDto
    ): Response<ResolveCatalogObjectsResponseDto>

    @GET("internal/catalog/submissions")
    suspend fun getInternalSubmissions(
        @Header("Authorization") serviceTokenHeader: String
    ): Response<MySubmissionsResponseDto>

    @POST("internal/catalog/submissions/{id}/decision")
    suspend fun makeDecision(
        @Path("id") submissionId: Long,
        @Header("Authorization") serviceTokenHeader: String,
        @Body body: SubmissionDecisionDto
    ): Response<SubmissionDecisionResponseDto>

    @GET("internal/catalog/decision-operations/{operation_id}")
    suspend fun getDecisionOperation(
        @Path("operation_id") operationId: String,
        @Header("Authorization") serviceTokenHeader: String
    ): Response<SubmissionDecisionResponseDto>
}
