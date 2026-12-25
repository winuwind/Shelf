package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager

data class SuggestObjectUiState(
    val objectName: String = "",
    val selectedCategory: String = "",
    val otherCategoryName: String = "",
    val objectDescription: String = "",
    val imageUri: Uri? = null,
    val showErrors: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSubmitted: Boolean = false,
    val submissionId: Long? = null
)

class SuggestObjectViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SuggestObjectUiState())
    val uiState: StateFlow<SuggestObjectUiState> = _uiState.asStateFlow()

    fun onObjectNameChange(value: String) {
        _uiState.update { it.copy(objectName = value, errorMessage = null) }
    }

    fun onCategoryChange(value: String) {
        _uiState.update { it.copy(selectedCategory = value, errorMessage = null) }
    }

    fun onOtherCategoryNameChange(value: String) {
        _uiState.update { it.copy(otherCategoryName = value, errorMessage = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(objectDescription = value, errorMessage = null) }
    }

    fun onImageSelected(uri: Uri?) {
        _uiState.update { it.copy(imageUri = uri, errorMessage = null) }
    }

    fun removeImage() {
        _uiState.update { it.copy(imageUri = null) }
    }

    fun submit(context: Context) {
        val state = _uiState.value
        val isCategoryOther = state.selectedCategory == "Другой раздел"
        val isOtherCategoryInvalid = isCategoryOther && state.otherCategoryName.isBlank()

        val isNameExceeded = state.objectName.length > 200
        val isOtherNameExceeded = state.otherCategoryName.length > 100
        val isDescExceeded = state.objectDescription.length > 5000

        if (state.objectName.isBlank() || state.selectedCategory.isBlank() || isOtherCategoryInvalid || isNameExceeded || isOtherNameExceeded || isDescExceeded) {
            _uiState.update { it.copy(showErrors = true) }
            return
        }

        _uiState.update { it.copy(showErrors = false, isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Для отправки заявки требуется авторизация"
                        )
                    }
                    return@launch
                }

                val titleBody = state.objectName.trim().toRequestBody("text/plain".toMediaTypeOrNull())
                val descBody = state.objectDescription.trim()
                    .takeIf { it.isNotBlank() }
                    ?.toRequestBody("text/plain".toMediaTypeOrNull())

                val categoryName = if (isCategoryOther) state.otherCategoryName.trim() else state.selectedCategory.trim()
                val categoryIdBody = mapCategoryToIdRequestBody(categoryName)
                val proposedCategoryNameBody = if (categoryIdBody == null && categoryName.isNotBlank()) {
                    categoryName.toRequestBody("text/plain".toMediaTypeOrNull())
                } else null

                val imagePart = state.imageUri?.let { uriToMultipartBodyPart(context, it) }

                val response = NetworkClient.catalogServiceApi.createSubmission(
                    userBearerHeader = token,
                    title = titleBody,
                    categoryId = categoryIdBody,
                    proposedCategoryName = proposedCategoryNameBody,
                    description = descBody,
                    image = imagePart
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSubmitted = true,
                            submissionId = body.id
                        )
                    }
                    return@launch
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Не удалось отправить заявку. Код ошибки: ${response.code()}"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ошибка сети при отправке заявки"
                    )
                }
            }
        }
    }

    private fun mapCategoryToIdRequestBody(categoryName: String): okhttp3.RequestBody? {
        val id = when (categoryName.lowercase()) {
            "фильмы", "кино" -> 1L
            "книги", "литература" -> 2L
            "игры" -> 3L
            "аниме" -> 4L
            "манга" -> 5L
            else -> null
        }
        return id?.toString()?.toRequestBody("text/plain".toMediaTypeOrNull())
    }

    private fun uriToMultipartBodyPart(context: Context, uri: Uri, partName: String = "image"): MultipartBody.Part? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            inputStream.close()

            var fileName = "image.jpg"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex != -1) {
                    fileName = cursor.getString(nameIndex) ?: "image.jpg"
                }
            }

            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            MultipartBody.Part.createFormData(partName, fileName, requestBody)
        } catch (e: Exception) {
            null
        }
    }
}
