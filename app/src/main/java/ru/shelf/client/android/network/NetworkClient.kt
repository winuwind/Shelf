package ru.shelf.client.android.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.shelf.client.android.network.catalog.CatalogServiceApi
import ru.shelf.client.android.network.collection.CollectionServiceApi
import ru.shelf.client.android.network.community.CommunityServiceApi
import ru.shelf.client.android.network.moderation.ModerationServiceApi
import ru.shelf.client.android.network.user.UserServiceApi
import java.util.concurrent.TimeUnit

object NetworkClient {

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .authenticator(TokenAuthenticator())
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val userServiceApi: UserServiceApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.userServiceBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UserServiceApi::class.java)
    }

    val moderationServiceApi: ModerationServiceApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.moderationServiceBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ModerationServiceApi::class.java)
    }

    val catalogServiceApi: CatalogServiceApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.catalogServiceBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CatalogServiceApi::class.java)
    }

    val collectionServiceApi: CollectionServiceApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.collectionServiceBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CollectionServiceApi::class.java)
    }

    val communityServiceApi: CommunityServiceApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.communityServiceBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CommunityServiceApi::class.java)
    }
}

fun String.asBearerToken(): String = if (startsWith("Bearer ")) this else "Bearer $this"
