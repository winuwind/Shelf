package ru.shelf.client.android.network

import android.content.Context
import ru.shelf.client.android.R

object ApiConfig {

    private var overrideUserServiceBaseUrl: String? = null
    private var overrideModerationServiceBaseUrl: String? = null
    private var overrideCatalogServiceBaseUrl: String? = null
    private var overrideCollectionServiceBaseUrl: String? = null
    private var overrideCommunityServiceBaseUrl: String? = null
    private var overrideInternalServiceSecret: String? = null

    var userServiceBaseUrl: String
        get() = overrideUserServiceBaseUrl ?: "http://10.0.2.2:8080/"
        set(value) {
            overrideUserServiceBaseUrl = value
        }

    var moderationServiceBaseUrl: String
        get() = overrideModerationServiceBaseUrl ?: "http://10.0.2.2:8081/"
        set(value) {
            overrideModerationServiceBaseUrl = value
        }

    var catalogServiceBaseUrl: String
        get() = overrideCatalogServiceBaseUrl ?: "http://10.0.2.2:5000/"
        set(value) {
            overrideCatalogServiceBaseUrl = value
        }

    var collectionServiceBaseUrl: String
        get() = overrideCollectionServiceBaseUrl ?: "http://10.0.2.2:5001/"
        set(value) {
            overrideCollectionServiceBaseUrl = value
        }

    var communityServiceBaseUrl: String
        get() = overrideCommunityServiceBaseUrl ?: "http://10.0.2.2:8080/api/v1/"
        set(value) {
            overrideCommunityServiceBaseUrl = value
        }

    var internalServiceSecret: String
        get() = overrideInternalServiceSecret ?: "CATALOG_SERVICE_TOKEN"
        set(value) {
            overrideInternalServiceSecret = value
        }

    fun initFromResources(context: Context) {
        val resources = context.resources
        overrideUserServiceBaseUrl = resources.getString(R.string.user_service_base_url)
        overrideModerationServiceBaseUrl = resources.getString(R.string.moderation_service_base_url)
        overrideCatalogServiceBaseUrl = resources.getString(R.string.catalog_service_base_url)
        overrideCollectionServiceBaseUrl = resources.getString(R.string.collection_service_base_url)
        overrideCommunityServiceBaseUrl = resources.getString(R.string.community_service_base_url)
        overrideInternalServiceSecret = resources.getString(R.string.internal_service_secret)
    }
}
