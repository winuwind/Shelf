package ru.shelf.client.android.network.user

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.*

data class RegisterRequestDto(
    @SerializedName("email") val email: String,
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String
)

data class RegisterResponseDto(
    @SerializedName("user_id") val userId: String
)

data class LoginRequestDto(
    @SerializedName("identifier") val identifier: String,
    @SerializedName("password") val password: String
)

data class PrivacyDto(
    @SerializedName("profile_visibility") val profileVisibility: String = "public",
    @SerializedName("description_visibility") val descriptionVisibility: String = "public",
    @SerializedName("friends_visibility") val friendsVisibility: String = "public",
    @SerializedName("communities_visibility") val communitiesVisibility: String = "public"
)

data class OwnProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String,
    @SerializedName("username") val username: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("banner_url") val bannerUrl: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("friends_count") val friendsCount: Int = 0,
    @SerializedName("privacy") val privacy: PrivacyDto = PrivacyDto(),
    @SerializedName("role") val role: String = "user" // "user" | "platform_moderator"
)

data class LoginResponseDto(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long,
    @SerializedName("user") val user: OwnProfileDto
)

data class RefreshRequestDto(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshResponseDto(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long
)

data class PublicProfileCardDto(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class UserPageDto(
    @SerializedName("items") val items: List<PublicProfileCardDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class RelationshipDto(
    @SerializedName("is_friend") val isFriend: Boolean = false,
    @SerializedName("blocked_by_me") val blockedByMe: Boolean = false,
    @SerializedName("blocked_me") val blockedMe: Boolean = false,
    @SerializedName("friend_request_id") val friendRequestId: String? = null,
    @SerializedName("friend_request_direction") val friendRequestDirection: String? = null
)

data class PublicProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("banner_url") val bannerUrl: String? = null,
    @SerializedName("is_private") val isPrivate: Boolean = false,
    @SerializedName("description") val description: String? = null,
    @SerializedName("friends_count") val friendsCount: Int? = null,
    @SerializedName("relationship") val relationship: RelationshipDto? = null
)

data class FriendRequestDto(
    @SerializedName("id") val id: String,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String
)

data class FriendRequestItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("status") val status: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("user") val user: PublicProfileCardDto
)

data class FriendRequestPageDto(
    @SerializedName("items") val items: List<FriendRequestItemDto> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class AcceptedRequestDto(
    @SerializedName("status") val status: String = "accepted"
)

data class IntrospectRequestDto(
    @SerializedName("access_token") val accessToken: String? = null
)

data class IntrospectResponseDto(
    @SerializedName("active") val active: Boolean,
    @SerializedName("user_id") val userId: String? = null
)

data class PermissionCheckRequestDto(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("permission") val permission: String = "catalog_submissions.review"
)

data class PermissionCheckResponseDto(
    @SerializedName("allowed") val allowed: Boolean
)

data class AccessCheckItemDto(
    @SerializedName("owner_id") val ownerId: String,
    @SerializedName("section") val section: String,
    @SerializedName("visibility") val visibility: String? = null
)

data class AccessCheckRequestDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("checks") val checks: List<AccessCheckItemDto>
)

data class AccessCheckResultItemDto(
    @SerializedName("owner_id") val ownerId: String,
    @SerializedName("section") val section: String,
    @SerializedName("exists") val exists: Boolean,
    @SerializedName("allowed") val allowed: Boolean,
    @SerializedName("is_friend") val isFriend: Boolean = false,
    @SerializedName("is_blocked") val isBlocked: Boolean = false
)

data class AccessCheckResponseDto(
    @SerializedName("items") val items: List<AccessCheckResultItemDto> = emptyList()
)

data class UserPreviewsRequestDto(
    @SerializedName("user_ids") val userIds: List<String>
)

data class UserPreviewsResponseDto(
    @SerializedName("items") val items: List<PublicProfileCardDto> = emptyList(),
    @SerializedName("not_found_ids") val notFoundIds: List<String> = emptyList()
)

data class BlockedUserIdsResponseDto(
    @SerializedName("items") val items: List<String> = emptyList(),
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class HealthResponseDto(
    @SerializedName("status") val status: String
)

data class ReadyResponseDto(
    @SerializedName("status") val status: String
)

data class ErrorDetailDto(
    @SerializedName("code") val code: String,
    @SerializedName("message") val message: String,
    @SerializedName("fields") val fields: Map<String, String>? = null
)

data class ErrorEnvelopeDto(
    @SerializedName("error") val error: ErrorDetailDto,
    @SerializedName("request_id") val requestId: String? = null
)

interface UserServiceApi {

    @POST("auth/register")
    suspend fun register(
        @Body body: RegisterRequestDto
    ): Response<RegisterResponseDto>

    @POST("auth/login")
    suspend fun login(
        @Body body: LoginRequestDto
    ): Response<LoginResponseDto>

    @POST("auth/refresh")
    suspend fun refreshTokens(
        @Body body: RefreshRequestDto
    ): Response<RefreshResponseDto>

    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @GET("users/me")
    suspend fun getOwnProfile(
        @Header("Authorization") authHeader: String
    ): Response<OwnProfileDto>

    @GET("users")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null
    ): Response<UserPageDto>

    @GET("users/{id}")
    suspend fun getUserProfile(
        @Path("id") userId: String,
        @Header("Authorization") authHeader: String? = null
    ): Response<PublicProfileDto>

    @POST("users/{id}/friend-requests")
    suspend fun sendFriendRequest(
        @Path("id") userId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Header("Authorization") authHeader: String
    ): Response<FriendRequestDto>

    @GET("friend-requests")
    suspend fun listFriendRequests(
        @Query("direction") direction: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") authHeader: String
    ): Response<FriendRequestPageDto>

    @POST("friend-requests/{id}/accept")
    suspend fun acceptFriendRequest(
        @Path("id") requestId: String,
        @Header("Authorization") authHeader: String
    ): Response<AcceptedRequestDto>

    @DELETE("friend-requests/{id}")
    suspend fun declineOrCancelFriendRequest(
        @Path("id") requestId: String,
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @DELETE("users/me/friends/{user_id}")
    suspend fun removeFriend(
        @Path("user_id") friendUserId: String,
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @GET("users/{id}/friends")
    suspend fun getUserFriends(
        @Path("id") userId: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") authHeader: String? = null
    ): Response<UserPageDto>

    @PUT("users/me/blocks/{user_id}")
    suspend fun blockUser(
        @Path("user_id") targetUserId: String,
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @DELETE("users/me/blocks/{user_id}")
    suspend fun unblockUser(
        @Path("user_id") targetUserId: String,
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @GET("users/me/blocks")
    suspend fun getBlockedUsers(
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null,
        @Header("Authorization") authHeader: String
    ): Response<UserPageDto>

    @POST("internal/auth/introspect")
    suspend fun introspectToken(
        @Header("Authorization") serviceSecretHeader: String,
        @Body body: IntrospectRequestDto
    ): Response<IntrospectResponseDto>

    @POST("internal/auth/permission-check")
    suspend fun checkPermission(
        @Header("Authorization") serviceSecretHeader: String,
        @Body body: PermissionCheckRequestDto
    ): Response<PermissionCheckResponseDto>

    @POST("internal/users/access-check")
    suspend fun checkAccess(
        @Header("Authorization") serviceSecretHeader: String,
        @Body body: AccessCheckRequestDto
    ): Response<AccessCheckResponseDto>

    @POST("internal/users/previews")
    suspend fun getUsersPreviews(
        @Header("Authorization") serviceSecretHeader: String,
        @Body body: UserPreviewsRequestDto
    ): Response<UserPreviewsResponseDto>

    @GET("internal/users/{id}/blocked-user-ids")
    suspend fun getBlockedUserIds(
        @Path("id") userId: String,
        @Header("Authorization") serviceSecretHeader: String,
        @Header("X-User-Authorization") userAuthHeader: String,
        @Query("limit") limit: Int? = 20,
        @Query("cursor") cursor: String? = null
    ): Response<BlockedUserIdsResponseDto>

    @GET("health")
    suspend fun getHealth(): Response<HealthResponseDto>

    @GET("ready")
    suspend fun getReady(): Response<ReadyResponseDto>
}
