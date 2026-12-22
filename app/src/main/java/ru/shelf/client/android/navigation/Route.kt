package ru.shelf.client.android.navigation

sealed class Routes(val route: String) {
    object Feed : Routes("feed")
    object Catalog : Routes("catalog")
    object Search : Routes("search")
    object Messages : Routes("messages")
    object Profile : Routes("profile/{profileId}") {
        fun createRoute(profileId: String) = "profile/$profileId"
    }
    object ProfileNotFound : Routes("profileNotFound")

    object SignIn : Routes("sign_in")

    object Registration : Routes("registration")
    object EmailSentSuccess : Routes("email_sent_success")
    object EmailSentError : Routes("email_sent_error")
    object EmailVerifySuccess : Routes("email_verify_success")
    object EmailVerifyError : Routes("email_verify_error")

    object RestoreAccess : Routes("restore_access")
    object ChangePassword : Routes("change_password")
    object Faq : Routes("faq")
    object Friends : Routes("friends/{profileId}") {
        fun createRoute(profileId: String) = "friends/$profileId"
    }
    object Communities : Routes("communities/{profileId}") {
        fun createRoute(profileId: String) = "communities/$profileId"
    }
    object CreateCommunity : Routes("create_community")
    object Collections : Routes("collections/{profileId}") {
        fun createRoute(profileId: String) = "collections/$profileId"
    }
    object SuggestObject : Routes("suggest_object")
    object CategorySelection : Routes("category_selection")
    object MyApplications : Routes("my_applications")
    object SuggestObjectSuccess : Routes("suggest_object_success/{applicationId}") {
        fun createRoute(applicationId: String) = "suggest_object_success/$applicationId"
    }
    object ApplicationDetail : Routes("application_detail/{applicationId}") {
        fun createRoute(applicationId: String) = "application_detail/$applicationId"
    }
    object ObjectDetail : Routes("object_detail/{objectId}") {
        fun createRoute(objectId: String) = "object_detail/$objectId"
    }
    object AdminProfile : Routes("admin_profile")
    object AdminModeration : Routes("admin_moderation")
    object AdminApplicationDetail : Routes("admin_application_detail/{applicationId}") {
        fun createRoute(applicationId: String) = "admin_application_detail/$applicationId"
    }
    object AdminAccessDenied : Routes("admin_access_denied")
    object CommunityDetail : Routes("community_detail/{communityId}") {
        fun createRoute(communityId: String) = "community_detail/$communityId"
    }
    object CommunityManagement : Routes("community_management/{communityId}") {
        fun createRoute(communityId: String) = "community_management/$communityId"
    }
    object CreatePublication : Routes("create_publication/{communityId}") {
        fun createRoute(communityId: String) = "create_publication/$communityId"
    }
    object SuggestPublication : Routes("suggest_publication/{communityId}") {
        fun createRoute(communityId: String) = "suggest_publication/$communityId"
    }
    object DetailPublication : Routes("detail_publication/{publicationId}") {
        fun createRoute(publicationId: String) = "detail_publication/$publicationId"
    }
    object CollectionDetail : Routes("collection_detail/{collectionId}") {
        fun createRoute(collectionId: String) = "collection_detail/$collectionId"
    }
    object CreateCollection : Routes("create_collection")
    object EditCollection : Routes("edit_collection/{collectionId}") {
        fun createRoute(collectionId: String) = "edit_collection/$collectionId"
    }
    object EditCollectionAccess : Routes("edit_collection_access/{collectionId}") {
        fun createRoute(collectionId: String) = "edit_collection_access/$collectionId"
    }
    object AddObjectToCollection : Routes("add_object_to_collection/{collectionId}") {
        fun createRoute(collectionId: String) = "add_object_to_collection/$collectionId"
    }
    object AccountSettings : Routes("account_settings")
    object ProfileSettings : Routes("profile_settings")
    object SecuritySettings : Routes("security_settings")
    object SettingsChangeEmail : Routes("settings_change_email")
    object SettingsChangePassword : Routes("settings_change_password")
    object BlockedUsers : Routes("blocked_users")
}