package ru.shelf.client.android.ui.viewModels

import androidx.compose.runtime.currentComposer
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Rating
import ru.shelf.client.android.data.Review
import ru.shelf.client.android.data.mockCatalogObjects
import ru.shelf.client.android.ui.components.BannerType

data class UserCollectionSelection(
    val id: String,
    val name: String,
    val isSelected: Boolean = false
)

data class ObjectDetailUiState(
    val catalogObject: CatalogObject = mockCatalogObjects.first(),
    val isAuthorized: Boolean = true,
    val userStatus: String? = null,
    val userProgress: Int? = null,
    val userRating: Int? = null,
    val reviewCount: Int = 0,
    val reviews: MutableList<Review> = mutableListOf(
        Review("1", "Анна Смирнова", rating = 9, dateCreated = "24 октября 2026", dateChanged = null, text = "Великолепное произведение! Захватывает с первых страниц и держит в напряжении до самого конца.", likesCount = 14),
        Review("2", "Максим Петров", rating = 8, dateCreated = "20 октября 2026", dateChanged = "30 октября 2026", text = "Очень глубокий смысл, заставляет задуматься о многом. Рекомендую к прочтению каждому.", likesCount = 8)
    ),
    val ratings: List<Rating> = listOf(
        Rating(rating = 8.8, "Кинопоиск"),
        Rating(rating = 6.1, "IMDb")
    ),
    val isAddCollectionDialogShown: Boolean = false,
    val isRateDialogShown: Boolean = false,
    val isAddReviewDialogShown: Boolean = false,
    val isEditReviewDialogShown: Boolean = false,
    val isStatusChangeShown: Boolean = false,
    val isProgressChangeShown: Boolean = false,
    val isStatusRemoveDialogShown: Boolean = false,
    val isRatingRemoveDialogShown: Boolean = false,
    val isRatingRemoveReviewShown: Boolean = false,
    val bannerNotification: String? = null,
    val bannerType: BannerType? = null,
    val selectedRatingInDialog: Int = 8,
    val draftReviewText: String = "",
    val userCollections: List<UserCollectionSelection> = listOf(
        UserCollectionSelection("1", "Избранное", isSelected = true),
        UserCollectionSelection("2", "Любимые книги", isSelected = false),
        UserCollectionSelection("3", "Хочу посмотреть", isSelected = false)
    ),
    val myReviewExist: Boolean = false
)

class ObjectViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ObjectDetailUiState())
    val uiState: StateFlow<ObjectDetailUiState> = _uiState.asStateFlow()

    fun loadObject(objectId: String) {
        val found = mockCatalogObjects.find { it.id == objectId } ?: mockCatalogObjects.first() //TODO: получение userRating, reviews, ratings,
        _uiState.update { currentState ->
            var flag = false
            currentState.reviews.forEach { review ->
                flag = flag || review.id == CURRENT_USER_ID
            }
            currentState.copy(
                catalogObject = found,
                userStatus = found.status,
                userProgress = found.progress,
                userRating = found.myRating,
                myReviewExist = flag
            )
        }
    }

    fun setAuthorized(authorized: Boolean) {
        _uiState.update { it.copy(isAuthorized = authorized) }
    }

    fun onUpdateUserStatus(){
        _uiState.update { it.copy(isStatusChangeShown = true) }
    }

    fun onUpdateUserStatusDismiss(){
        _uiState.update { currentState ->

            currentState.copy(isStatusChangeShown = false, userStatus = currentState.catalogObject.status)
        }
    }

    fun toggleUserStatus(status: String) {
        _uiState.update { currentState ->
            var newStatus = status ?: null

            if(!currentState.catalogObject.category.listAvailableStatus.contains(status)){
                newStatus = currentState.userStatus
            }
            currentState.catalogObject.status = newStatus
            currentState.copy(userStatus = newStatus, isStatusRemoveDialogShown = false)
        }//TODO: сохранение прогресса на сервер
    }

    fun onSetStatus(status: String?){
        _uiState.update { currentState ->
            var bannerMsg = status?.let { "Статус объекта изменен" } ?: "Статус удалён"
            var progress = currentState.userProgress
            var newStatus = status
            var bannerType = BannerType.Success
            if(currentState.catalogObject.category.listAvailableStatus.contains(status)){
                if(currentState.catalogObject.category.listAvailableStatus.first() == status){
                    progress = 0
                }
                else if (currentState.catalogObject.category.listAvailableStatus.last() == status){
                    progress = currentState.catalogObject.limitProgress
                }
            }
            else if(newStatus != null){
                newStatus = currentState.userStatus
                bannerMsg = "Недопустимый статус для данного типа объекта"
                bannerType = BannerType.Failed
            }
            currentState.catalogObject.status = newStatus
            currentState.catalogObject.progress = progress
            currentState.copy(userStatus = newStatus, bannerNotification = bannerMsg, bannerType = bannerType, isStatusChangeShown = false, userProgress = progress, isStatusRemoveDialogShown = false)
        }
    }

    fun onRemoveStatusDialog(){
        _uiState.update { it.copy(isStatusRemoveDialogShown = true) }
    }

    fun onDismissRemoveStatusDialog(){
        _uiState.update { it.copy(isStatusRemoveDialogShown = false) }
    }

    fun onUpdateProgress(){
        _uiState.update { it.copy(isProgressChangeShown = true) }
    }

    fun onUpdateProgressDismiss(){
        _uiState.update { it.copy(isProgressChangeShown = false) }
    }

    fun setUserProgress(progress: Int) {
        _uiState.update { currentState ->
            var status = currentState.userStatus
            if(progress == 0 && status != null){
                status = currentState.catalogObject.category.listAvailableStatus.first()
            }
            else if(progress == currentState.catalogObject.limitProgress && status != null){
                status = currentState.catalogObject.category.listAvailableStatus.last()
            }
            currentState.catalogObject.status = status
            currentState.catalogObject.progress = progress
            currentState.copy(userProgress = progress, userStatus = status, bannerNotification = "Прогресс сохранён", bannerType = BannerType.Success, isProgressChangeShown = false)
        } //TODO: сохранение прогресса на сервер
    }

    fun openRateDialog() {
        _uiState.update { currentState ->
            currentState.copy(
                selectedRatingInDialog = currentState.userRating ?: 8,
                isRateDialogShown = true
            )
        }
    }

    fun resetRating() {
        _uiState.update { currentState ->
            currentState.catalogObject.myRating = null
            currentState.copy(
                userRating = null,
                bannerNotification = "Оценка удалена",
                bannerType = BannerType.Success,
                isRatingRemoveDialogShown = false
            )
        }
    }

    fun removeRating() {
        _uiState.update { it.copy(isRatingRemoveDialogShown = true)
        }
    }

    fun dismissRatingRemove(){
        _uiState.update { it.copy(isRatingRemoveDialogShown = false) }
    }

    fun closeRateDialog() {
        _uiState.update { it.copy(isRateDialogShown = false) }
    }

    fun selectRatingInDialog(rating: Int) {
        _uiState.update { it.copy(selectedRatingInDialog = rating) }
    }

    fun confirmRating() {
        _uiState.update { currentState ->
            val rating = currentState.selectedRatingInDialog
            currentState.catalogObject.myRating = rating
            currentState.copy(
                userRating = rating,
                isRateDialogShown = false,
                bannerNotification = "Оценка сохранена",
                bannerType = BannerType.Success
            )
        }
    }

    fun onRemoveReviewDialog() {
        _uiState.update { it.copy(isRatingRemoveReviewShown = true) }
    }

    fun onDismissRemoveReviewDialog() {
        _uiState.update { it.copy(isRatingRemoveReviewShown = false) }
    }

    fun openAddReviewDialog() {
        _uiState.update { it.copy(isAddReviewDialogShown = true, draftReviewText = "") }
    }

    fun openEditReviewDialog() {
        _uiState.update { currentState ->
            var text = ""
            if (currentState.myReviewExist){
                text = currentState.reviews.find{ it.id == CURRENT_USER_ID }?.text ?: ""
            }
            currentState.copy(isEditReviewDialogShown = true, draftReviewText = text)
        }
    }

    fun closeAddReviewDialog() {
        _uiState.update { it.copy(isAddReviewDialogShown = false) }
    }

    fun closeEditReviewDialog() {
        _uiState.update { it.copy(isEditReviewDialogShown = false) }
    }

    fun onDraftReviewTextChange(text: String) {
        _uiState.update { it.copy(draftReviewText = text) }
    }

    fun confirmAddReview() {
        val currentState = _uiState.value
        val text = currentState.draftReviewText.ifBlank { "Отличное произведение!" }
        val newReview = Review(
            id = CURRENT_USER_ID,
            authorName = "Вы",
            dateCreated = "Сегодня",
            dateChanged = null,
            text = text,
            rating = currentState.userRating
        )
        _uiState.update { state ->
            state.copy(
                reviews = (mutableListOf(newReview) + state.reviews).toMutableList(),
                isAddReviewDialogShown = false,
                draftReviewText = "",
                bannerNotification = "Отзыв успешно добавлен",
                bannerType = BannerType.Success,
                myReviewExist = true
            )
        }
    }

    fun confirmEditReview() {
        val currentState = _uiState.value
        val text = currentState.draftReviewText.ifBlank { "Отличное произведение!" }

        val reviews = currentState.reviews.toMutableList()
        reviews.removeIf { review -> review.id == CURRENT_USER_ID }

        val newReview = Review(
            id = CURRENT_USER_ID,
            authorName = "Вы",
            dateCreated = "Сегодня",
            dateChanged = null,
            text = text,
            rating = currentState.userRating
        )
        _uiState.update { state ->
            state.copy(
                reviews = (mutableListOf(newReview) + reviews).toMutableList(),
                isEditReviewDialogShown = false,
                draftReviewText = "",
                bannerNotification = "Отзыв успешно добавлен",
                bannerType = BannerType.Success,
                myReviewExist = true
            )
        }
    }

    fun removeReview() {
        val currentState = _uiState.value
        val reviews = currentState.reviews.toMutableList()
        reviews.removeIf { review -> review.id == CURRENT_USER_ID }

        _uiState.update { it.copy( myReviewExist = false, reviews = reviews, isRatingRemoveReviewShown = false ) }
    }

    fun openCollectionDialog() {
        _uiState.update { it.copy(isAddCollectionDialogShown = true) }
    }

    fun closeCollectionDialog() {
        _uiState.update { it.copy(isAddCollectionDialogShown = false) }
    }

    fun toggleCollectionSelection(collectionId: String) {
        _uiState.update { currentState ->
            val updated = currentState.userCollections.map { col ->
                if (col.id == collectionId) col.copy(isSelected = !col.isSelected) else col
            }
            currentState.copy(userCollections = updated)
        }
    }

    fun confirmCollectionSelection() {
        _uiState.update { currentState ->
            currentState.copy(
                isAddCollectionDialogShown = false,
                bannerNotification = "Список коллекций обновлен",
                bannerType = BannerType.Success
            )
        }
    }

    fun toggleLikeReview(reviewId: String) {
        _uiState.update { currentState ->
            val updatedReviews = currentState.reviews.map { review ->
                if (review.id == reviewId) {
                    review.copy(likesCount = review.likesCount + 1)
                } else review
            }
            currentState.copy(reviews = updatedReviews.toMutableList())
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null, bannerType = null) }
    }

    fun onNumberException(){
        _uiState.update { it.copy(bannerNotification = "Поле должно содержать целое число", bannerType = BannerType.Failed) }
    }

}
