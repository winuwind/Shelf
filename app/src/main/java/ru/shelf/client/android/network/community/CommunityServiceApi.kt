package ru.shelf.client.android.network.community

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

data class CreateCommunityRequestDto(
    @SerializedName("name") val name: String,
    @SerializedName("posting_policy") val postingPolicy: String = "all_members", // "all_members" | "owner_only"
    @SerializedName("rules") val rules: String? = null
)

data class UpdateCommunityRequestDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("posting_policy") val postingPolicy: String? = null,
    @SerializedName("rules") val rules: String? = null
)

data class CommunityResponseDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("owner_id") val ownerId: String,
    @SerializedName("visibility") val visibility: String = "public",
    @SerializedName("posting_policy") val postingPolicy: String = "all_members",
    @SerializedName("rules") val rules: String? = null,
    @SerializedName("member_count") val memberCount: Int = 0,
    @SerializedName("my_membership") val myMembership: String? = null // "owner" | "member" | null
)

data class CommunityListItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("member_count") val memberCount: Int = 0,
    @SerializedName("visibility") val visibility: String = "public",
    @SerializedName("my_membership") val myMembership: String? = null
)

data class CommunityPageDto(
    @SerializedName("items") val items: List<CommunityListItemDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class JoinCommunityResponseDto(
    @SerializedName("joined") val joined: Boolean = true
)

data class CommunityMemberResponseDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("role") val role: String,
    @SerializedName("joined_at") val joinedAt: String
)

data class PostRatingSummaryDto(
    @SerializedName("average") val average: Float? = null,
    @SerializedName("count") val count: Long = 0
)

data class PostCatalogObjectDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("category_id") val categoryId: Long,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("rating_summary") val ratingSummary: PostRatingSummaryDto? = null
)

data class PostAuthorDto(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class PostResponseDto(
    @SerializedName("id") val id: String,
    @SerializedName("community_id") val communityId: String,
    @SerializedName("author_id") val authorId: String,
    @SerializedName("author") val author: PostAuthorDto? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("catalog_object") val catalogObject: PostCatalogObjectDto? = null,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("comment_count") val commentCount: Int = 0
)

data class PostPageDto(
    @SerializedName("items") val items: List<PostResponseDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class CreateCommentRequestDto(
    @SerializedName("text") val text: String
)

data class CommentResponseDto(
    @SerializedName("id") val id: String,
    @SerializedName("post_id") val postId: String,
    @SerializedName("author_id") val authorId: String,
    @SerializedName("text") val text: String,
    @SerializedName("created_at") val createdAt: String
)

data class CommentPageDto(
    @SerializedName("items") val items: List<CommentResponseDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class CommunityErrorDetailDto(
    @SerializedName("code") val code: String,
    @SerializedName("message") val message: String
)

data class CommunityErrorDto(
    @SerializedName("error") val error: CommunityErrorDetailDto,
    @SerializedName("request_id") val requestId: String? = null
)

interface CommunityServiceApi {
    @POST("communities")
    suspend fun createCommunity(
        @Header("Authorization") userBearerHeader: String,
        @Body body: CreateCommunityRequestDto
    ): Response<CommunityResponseDto>

    @GET("communities")
    suspend fun getCommunities(
        @Query("q") query: String? = null,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<CommunityPageDto>

    @GET("communities/{id}")
    suspend fun getCommunityDetail(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<CommunityResponseDto>

    @PATCH("communities/{id}")
    suspend fun updateCommunity(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String,
        @Body body: UpdateCommunityRequestDto
    ): Response<CommunityResponseDto>

    @DELETE("communities/{id}")
    suspend fun deleteCommunity(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @POST("communities/{id}/join")
    suspend fun joinCommunity(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String
    ): Response<JoinCommunityResponseDto>

    @DELETE("communities/{id}/membership")
    suspend fun leaveCommunity(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @GET("communities/{id}/members")
    suspend fun getCommunityMembers(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<List<CommunityMemberResponseDto>>

    @GET("users/{id}/communities")
    suspend fun getUserCommunities(
        @Path("id") userId: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<CommunityPageDto>

    @Multipart
    @POST("communities/{id}/posts")
    suspend fun createPost(
        @Path("id") communityId: String,
        @Header("Authorization") userBearerHeader: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Query("text") text: String? = null,
        @Query("catalog_object_id") catalogObjectId: String? = null,
        @Part image: MultipartBody.Part? = null
    ): Response<PostResponseDto>

    @GET("communities/{id}/posts")
    suspend fun getCommunityPosts(
        @Path("id") communityId: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<PostPageDto>

    @GET("posts/{id}")
    suspend fun getPostDetail(
        @Path("id") postId: String,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<PostResponseDto>

    @DELETE("posts/{id}")
    suspend fun deletePost(
        @Path("id") postId: String,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>

    @GET("feed")
    suspend fun getFeed(
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<PostPageDto>

    @POST("posts/{id}/comments")
    suspend fun createComment(
        @Path("id") postId: String,
        @Header("Authorization") userBearerHeader: String,
        @Body body: CreateCommentRequestDto
    ): Response<CommentResponseDto>

    @GET("posts/{id}/comments")
    suspend fun getPostComments(
        @Path("id") postId: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") userBearerHeader: String? = null
    ): Response<CommentPageDto>

    @DELETE("comments/{id}")
    suspend fun deleteComment(
        @Path("id") commentId: String,
        @Header("Authorization") userBearerHeader: String
    ): Response<Unit>
}
