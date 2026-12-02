package ru.shelf.client.android.navigation

sealed class Routes(val route: String) {
    object Catalog : Routes("catalog")
    object Search : Routes("search")
    object Messages : Routes("messages")
    object Profile : Routes("profile")

    object SignIn : Routes("sign_in")
    object SignUp : Routes("sign_up")

    object Registration : Routes("registration")
    object EmailSentSuccess : Routes("email_sent_success")
    object EmailSentError : Routes("email_sent_error")
    object EmailVerifySuccess : Routes("email_verify_success")
    object EmailVerifyError : Routes("email_verify_error")

    object RestoreAccess : Routes("restore_access")
    object ChangePassword : Routes("change_password")
    object Faq : Routes("faq")
    object Friends : Routes("friends")
    object Communities : Routes("communities")
    object CreateCommunity : Routes("create_community")
    object Collections : Routes("collections")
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
}
