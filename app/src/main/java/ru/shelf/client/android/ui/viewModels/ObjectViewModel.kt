package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.Rating
import ru.shelf.client.android.data.Review
import ru.shelf.client.android.data.mockCatalogObjects
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.collection.CreateCollectionItemDto
import ru.shelf.client.android.network.collection.UpdateObjectRatingDto
import ru.shelf.client.android.network.collection.UpdateObjectStatusDto
import ru.shelf.client.android.ui.components.BannerType

data class ObjectDetailUiState(
    val catalogObject: CatalogObject = mockCatalogObjects.first(),
    val isAuthorized: Boolean = true,
    val userStatus: String? = null,
    val userProgress: Int? = null,
    val userRating: Int? = null,
    val userCollectionId: String? = null,
    val reviewCount: Int = 0,
    val reviews: MutableList<Review> = mutableListOf(
        Review("1", "Анна Смирнова", dateCreated = "24 октября 2026", dateChanged = null, text = "Великолепное произведение! Захватывает с первых страниц и держит в напряжении до самого конца."),
        Review("2", "Максим Петров", dateCreated = "20 октября 2026", dateChanged = "30 октября 2026", text = "Очень глубокий смысл, заставляет задуматься о многом. Рекомендую к прочтению каждому.")
    ),
    val ratings: List<Rating> = listOf(
        Rating(rating = 8.8, "Кинопоиск"),
        Rating(rating = 6.1, "IMDb")
    ),
    val isRateDialogShown: Boolean = false,
    val isAddReviewDialogShown: Boolean = false,
    val isAddCollectionShown: Boolean = false,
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
    val userCollections: List<Collection> = listOf(
        Collection(
            "1",
            "Книги",
            visibility = CollectionVisibility.PUBLIC
        ),
        Collection(
            "2",
            "Фильмы",
            visibility = CollectionVisibility.PRIVATE
        ),
        Collection(
            "3",
            "Новые сериалы",
            visibility = CollectionVisibility.PUBLIC
        )
    ),
    val myReviewExist: Boolean = false
)

class ObjectViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ObjectDetailUiState())
    val uiState: StateFlow<ObjectDetailUiState> = _uiState.asStateFlow()

    fun loadObject(objectId: String) {
        viewModelScope.launch {
            val numericId = objectId.toLongOrNull()
            if (numericId != null) {
                try {
                    val token = TokenManager.authHeader
                    if (token != null) {
                        val interactionRes = NetworkClient.collectionServiceApi.getUserObjectInteraction(numericId, token)
                        if (interactionRes.isSuccessful && interactionRes.body() != null) {
                            val interaction = interactionRes.body()!!
                            _uiState.update {
                                it.copy(
                                    userStatus = interaction.status,
                                    userRating = interaction.rating
                                )
                            }
                        }

                        val collectionsRes = NetworkClient.collectionServiceApi.getUserCollections(CURRENT_USER_ID, token)
                        if (collectionsRes.isSuccessful && collectionsRes.body() != null) {
                            val remoteCollections = collectionsRes.body()!!.map { preview ->
                                Collection(
                                    id = preview.id.toString(),
                                    name = preview.name,
                                    visibility = CollectionVisibility.PUBLIC
                                )
                            }
                            if (remoteCollections.isNotEmpty()) {
                                _uiState.update { it.copy(userCollections = remoteCollections) }
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Fallback to local
                }

                try {
                    val categoriesResponse = NetworkClient.catalogServiceApi.getCategories()
                    val categoriesList = if (categoriesResponse.isSuccessful && categoriesResponse.body() != null) {
                        categoriesResponse.body()!!.items
                    } else emptyList()

                    val response = NetworkClient.catalogServiceApi.getCatalogObjectDetail(numericId)
                    if (response.isSuccessful && response.body() != null) {
                        val dto = response.body()!!
                        val matchedCategoryDto = categoriesList.find { it.id == dto.categoryId }
                        val categoryName = matchedCategoryDto?.name ?: "Раздел ${dto.categoryId}"
                        val categoryObj = Category(
                            id = dto.categoryId.toString(),
                            name = categoryName,
                            listAvailableStatus = matchedCategoryDto?.capabilities?.allowedStatuses ?: emptyList(),
                            isProgressAvailable = false
                        )

                        val remoteObj = CatalogObject(
                            id = dto.id.toString(),
                            category = categoryObj,
                            title = dto.title,
                            description = dto.description ?: "",
                            imageUrl = dto.imageUrl,
                            rating = dto.ratingSummary?.average,
                            ratingsCount = dto.ratingSummary?.count ?: 0,
                            status = _uiState.value.userStatus,
                            myRating = _uiState.value.userRating,
                            progress = null
                        )
                        _uiState.update { currentState ->
                            currentState.copy(
                                catalogObject = remoteObj,
                                userStatus = currentState.userStatus ?: remoteObj.status,
                                userProgress = null,
                                userRating = currentState.userRating ?: remoteObj.myRating
                            )
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Fallback to local mock object
                }
            }

            val found = mockCatalogObjects.find { it.id == objectId } ?: mockCatalogObjects.first()
            _uiState.update { currentState ->
                var flag = false
                currentState.reviews.forEach { review ->
                    flag = flag || review.id == CURRENT_USER_ID
                }
                currentState.copy(
                    catalogObject = found,
                    userStatus = currentState.userStatus ?: found.status,
                    userProgress = found.progress,
                    userRating = currentState.userRating ?: found.myRating,
                    myReviewExist = flag
                )
            }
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
        }
    }

    fun onSetStatus(status: String?){
        val state = _uiState.value
        val numericId = state.catalogObject.id.toLongOrNull()
        val token = TokenManager.authHeader

        if (numericId != null && token != null) {
            viewModelScope.launch {
                try {
                    if (status != null) {
                        NetworkClient.collectionServiceApi.updateObjectStatus(
                            objectId = numericId,
                            userBearerHeader = token,
                            body = UpdateObjectStatusDto(status = status)
                        )
                    } else {
                        NetworkClient.collectionServiceApi.deleteObjectStatus(
                            objectId = numericId,
                            userBearerHeader = token
                        )
                    }
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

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
        }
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
        val state = _uiState.value
        val numericId = state.catalogObject.id.toLongOrNull()
        val token = TokenManager.authHeader

        if (numericId != null && token != null) {
            viewModelScope.launch {
                try {
                    NetworkClient.collectionServiceApi.deleteObjectRating(
                        objectId = numericId,
                        userBearerHeader = token
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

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
        val state = _uiState.value
        val rating = state.selectedRatingInDialog
        val numericId = state.catalogObject.id.toLongOrNull()
        val token = TokenManager.authHeader

        if (numericId != null && token != null) {
            viewModelScope.launch {
                try {
                    NetworkClient.collectionServiceApi.updateObjectRating(
                        objectId = numericId,
                        userBearerHeader = token,
                        body = UpdateObjectRatingDto(rating = rating)
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

        _uiState.update { currentState ->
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
        val oldReview = reviews.find{ it.id == CURRENT_USER_ID }
        reviews.removeIf { review -> review.id == CURRENT_USER_ID }

        val newReview = Review(
            id = CURRENT_USER_ID,
            authorName = "Вы",
            dateCreated = oldReview?.dateCreated ?: "Сегодня",
            dateChanged = "Сегодня", //TODO: получение даты
            text = text,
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
        _uiState.update { it.copy(isAddCollectionShown = true) }
    }

    fun closeCollectionDialog() {
        _uiState.update { it.copy(isAddCollectionShown = false) }
    }

    fun toggleCollectionSelection(collectionId: String) {
        _uiState.update { currentState ->
            currentState.copy(userCollectionId = collectionId)
        }
    }

    fun confirmCollectionSelection() {
        val state = _uiState.value
        val collection = state.userCollections.find { it.id == state.userCollectionId }
        val token = TokenManager.authHeader
        val numericObjId = state.catalogObject.id.toLongOrNull()
        val numericColId = collection?.id?.toLongOrNull()

        if (numericColId != null && numericObjId != null && token != null) {
            viewModelScope.launch {
                try {
                    NetworkClient.collectionServiceApi.addCollectionItem(
                        collectionId = numericColId,
                        userBearerHeader = token,
                        body = CreateCollectionItemDto(objectId = numericObjId)
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

        _uiState.update { currentState ->
            val collectionItem = currentState.userCollections.find { it.id == currentState.userCollectionId }

            if (collectionItem != null) {
                if (collectionItem.objects.find { it.id == currentState.catalogObject.id } != null) {
                    currentState.copy(
                        bannerNotification = "Объект уже добавлен в коллекцию",
                        bannerType = BannerType.Failed
                    )
                } else {
                    val objects = collectionItem.objects + currentState.catalogObject
                    val newCollection = Collection(
                        id = collectionItem.id,
                        name = collectionItem.name,
                        dateCreate = collectionItem.dateCreate,
                        isPrivate = collectionItem.isPrivate,
                        visibility = collectionItem.visibility,
                        countObject = collectionItem.countObject + 1,
                        objects = objects
                    )
                    val newCollections = currentState.userCollections.filterNot { it.id == currentState.userCollectionId } + newCollection
                    currentState.copy(
                        isAddCollectionShown = false,
                        bannerNotification = "Объект добавлен в коллекцию",
                        bannerType = BannerType.Success,
                        userCollectionId = null,
                        userCollections = newCollections
                    )
                }
            } else {
                currentState.copy(
                    bannerNotification = "Коллекция недоступна",
                    bannerType = BannerType.Failed
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null, bannerType = null) }
    }

    fun onNumberException(){
        _uiState.update { it.copy(bannerNotification = "Поле должно содержать целое число", bannerType = BannerType.Failed) }
    }
}
