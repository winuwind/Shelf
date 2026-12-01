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
}
