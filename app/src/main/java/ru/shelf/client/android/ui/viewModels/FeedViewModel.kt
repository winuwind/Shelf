package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.CommunityFull
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.mockCatalogObjects

enum class FeedMode(val title: String) {
    NEW("Новые"),
    POPULAR("Популярные"),
    RECOMMENDED("Рекомендованные")
}

data class FeedItem(
    val publication: PublicationItem,
    val recommendationLabel: String? = null
)

data class FeedUiState(
    val selectedMode: FeedMode = FeedMode.NEW,
    val items: List<FeedItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class FeedViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val selectedMode = MutableStateFlow(FeedMode.NEW)

    private var currentUserId: String? = null
    private var feedJob: Job? = null

    fun loadFeed(userId: String?) {
        if (currentUserId == userId && feedJob?.isActive == true) {
            return
        }

        currentUserId = userId

        if (userId == null) {
            selectedMode.value = FeedMode.NEW
        }

        feedJob?.cancel()

        feedJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            combine(
                PublicationsRepository.snapshots,
                CommunitiesRepository.communities,
                selectedMode
            ) { snapshot, communities, mode ->

                val publications = snapshot.publications.filter {
                    it.status == PublicationStatus.PUBLISHED
                }

                val result = when {
                    userId == null -> {
                        buildGuestFeed(publications, communities)
                    }

                    mode == FeedMode.NEW -> {
                        buildNewFeed(publications, communities)
                    }

                    mode == FeedMode.POPULAR -> {
                        buildPopularFeed(publications, communities)
                    }

                    else -> {
                        buildRecommendedFeed(publications, communities)
                    }
                }

                mode to result
            }.collect { (mode, items) ->
                _uiState.value = FeedUiState(
                    selectedMode = mode,
                    items = items,
                    isLoading = false,
                    errorMessage = null
                )
            }
        }
    }

    fun selectMode(mode: FeedMode) {
        if (currentUserId == null) return
        if (selectedMode.value == mode) return

        selectedMode.value = mode
    }

    fun retry() {
        val userId = currentUserId

        feedJob?.cancel()
        feedJob = null

        loadFeed(userId)
    }

    private fun buildGuestFeed(
        publications: List<PublicationItem>,
        communities: List<CommunityFull>
    ): List<FeedItem> {
        val publicCommunityIds = communities
            .filter { !it.isPrivate }
            .map { it.id }
            .toSet()

        return publications
            .filter { it.communityId in publicCommunityIds }
            .sortedByDescending { it.publishedAtMillis ?: it.createdAtMillis ?: 0L }
            .map { FeedItem(it) }
    }

    private fun buildNewFeed(
        publications: List<PublicationItem>,
        communities: List<CommunityFull>
    ): List<FeedItem> {
        val subscribedCommunityIds = communities
            .filter { it.isMember || it.isOwner }
            .map { it.id }
            .toSet()

        return publications
            .filter { it.communityId in subscribedCommunityIds }
            .sortedByDescending { it.publishedAtMillis ?: it.createdAtMillis ?: 0L }
            .map { FeedItem(it) }
    }

    private fun buildPopularFeed(
        publications: List<PublicationItem>,
        communities: List<CommunityFull>
    ): List<FeedItem> {
        val availableCommunityIds = communities
            .filter { !it.isPrivate || it.isMember || it.isOwner }
            .map { it.id }
            .toSet()

        return publications
            .filter { it.communityId in availableCommunityIds }
            .sortedWith(
                compareByDescending<PublicationItem> { it.isPopular }
                    .thenByDescending {
                        it.likesCount + it.commentsCount * 2 - it.dislikesCount
                    }
            )
            .map { FeedItem(it) }
    }

    private fun buildRecommendedFeed(
        publications: List<PublicationItem>,
        communities: List<CommunityFull>
    ): List<FeedItem> {
        val myCommunities = communities.filter { it.isMember || it.isOwner }
        val myCommunityIds = myCommunities.map { it.id }.toSet()

        val myCategories = myCommunities
            .flatMap { it.catalogCategories }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val myObjectIds = publications
            .filter { it.communityId in myCommunityIds }
            .flatMap { it.catalogObjectIds }
            .toSet()

        val recommendedCommunities = communities.filter { community ->
            !community.isPrivate &&
                    community.id !in myCommunityIds &&
                    community.catalogCategories.any { it.trim() in myCategories }
        }

        val recommendedCommunityIds = recommendedCommunities
            .map { it.id }
            .toSet()

        return publications.mapNotNull { publication ->
            if (publication.communityId !in recommendedCommunityIds) {
                return@mapNotNull null
            }

            val community = recommendedCommunities.firstOrNull {
                it.id == publication.communityId
            } ?: return@mapNotNull null

            val matchingObjectId = publication.catalogObjectIds
                .firstOrNull { it in myObjectIds }

            val matchingObject = matchingObjectId?.let { id ->
                mockCatalogObjects.firstOrNull { it.id == id }
            }

            val matchingCategory = community.catalogCategories
                .firstOrNull { it.trim() in myCategories }

            val relation = matchingObject?.title ?: matchingCategory
            ?: return@mapNotNull null

            FeedItem(
                publication = publication,
                recommendationLabel = relation
            )
        }.sortedWith(
            compareByDescending<FeedItem> {
                it.publication.likesCount + it.publication.commentsCount * 2
            }.thenByDescending {
                it.publication.publishedAtMillis
                    ?: it.publication.createdAtMillis
                    ?: 0L
            }
        )
    }
}
