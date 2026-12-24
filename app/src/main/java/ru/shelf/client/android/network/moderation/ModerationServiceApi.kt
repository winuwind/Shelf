package ru.shelf.client.android.network.moderation

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.*

data class SubmissionDto(
    @SerializedName("id") val numericId: Long,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category_id") val categoryId: Long? = null,
    @SerializedName("proposed_category_name") val proposedCategoryName: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("status") val status: String, // "pending" | "approved" | "rejected"
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("result_object_id") val resultObjectId: Long? = null,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("author_id") val authorId: String? = null
) {
    val id: String get() = numericId.toString()
}

data class QueueDto(
    @SerializedName("items") val items: List<SubmissionDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class DecisionRequestDto(
    @SerializedName("action") val action: String, // "approve" or "reject"
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("resolved_category_id") val resolvedCategoryId: Long? = null,
    @SerializedName("resolved_category_name") val resolvedCategoryName: String? = null
)

data class DecisionResultDto(
    @SerializedName("status") val status: String, // "approved" or "rejected"
    @SerializedName("result_object_id") val resultObjectId: Long? = null,
    @SerializedName("result_category_id") val resultCategoryId: Long? = null,
    @SerializedName("operation_id") val operationId: String? = null
)

data class ProcessingDto(
    @SerializedName("operation_id") val operationId: String,
    @SerializedName("status") val status: String = "processing"
)

data class InternalDecisionPayloadDto(
    @SerializedName("operation_id") val operationId: String,
    @SerializedName("moderator_id") val moderatorId: String,
    @SerializedName("action") val action: String,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("resolved_category_id") val resolvedCategoryId: Long? = null,
    @SerializedName("resolved_category_name") val resolvedCategoryName: String? = null
)

data class InternalDecisionResponseDto(
    @SerializedName("operation_id") val operationId: String,
    @SerializedName("submission_id") val submissionId: Long,
    @SerializedName("status") val status: String,
    @SerializedName("result_object_id") val resultObjectId: Long? = null,
    @SerializedName("result_category_id") val resultCategoryId: Long? = null
)

data class ModerationHealthDto(
    @SerializedName("status") val status: String
)

data class ModerationReadyDto(
    @SerializedName("status") val status: String
)

data class ModerationErrorDetailDto(
    @SerializedName("code") val code: String,
    @SerializedName("message") val message: String
)

data class ModerationErrorDto(
    @SerializedName("error") val error: ModerationErrorDetailDto,
    @SerializedName("request_id") val requestId: String? = null
)

interface ModerationServiceApi {

    @GET("moderation/catalog-submissions")
    suspend fun listCatalogSubmissions(
        @Query("status") status: String? = "pending",
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String
    ): Response<QueueDto>

    @GET("moderation/catalog-submissions/{id}")
    suspend fun getCatalogSubmissionDetail(
        @Path("id") submissionId: Any,
        @Header("Authorization") userBearerHeader: String
    ): Response<SubmissionDto>

    @POST("moderation/catalog-submissions/{id}/decision")
    suspend fun decideCatalogSubmission(
        @Path("id") submissionId: Any,
        @Body body: DecisionRequestDto,
        @Header("Authorization") userBearerHeader: String
    ): Response<DecisionResultDto>

    @GET("internal/catalog/submissions")
    suspend fun getInternalCatalogSubmissions(
        @Query("status") status: String? = "pending",
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") serviceTokenHeader: String
    ): Response<QueueDto>

    @POST("internal/catalog/submissions/{submission_id}/decision")
    suspend fun postInternalDecision(
        @Path("submission_id") submissionId: Any,
        @Body body: InternalDecisionPayloadDto,
        @Header("Authorization") serviceTokenHeader: String
    ): Response<InternalDecisionResponseDto>

    @GET("internal/catalog/decision-operations/{operation_id}")
    suspend fun getInternalDecisionOperation(
        @Path("operation_id") operationId: String,
        @Header("Authorization") serviceTokenHeader: String
    ): Response<InternalDecisionResponseDto>

    @GET("health")
    suspend fun getHealth(): Response<ModerationHealthDto>

    @GET("ready")
    suspend fun getReady(): Response<ModerationReadyDto>
}
