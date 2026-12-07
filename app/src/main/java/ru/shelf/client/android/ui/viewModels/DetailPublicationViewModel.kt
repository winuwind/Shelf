package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.CommunityFull
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.isOwnedBy
import ru.shelf.client.android.data.canViewPublications

sealed interface DetailPublicationState {
    data object Loading : DetailPublicationState
    data object NotFound : DetailPublicationState
    data object LoadError : DetailPublicationState
    data object Deleted : DetailPublicationState
    data class Restricted(val communityId: String) : DetailPublicationState
    data class Available(val publication: PublicationItem) : DetailPublicationState
}

internal fun resolvePublicationDetails(
    publication: PublicationItem?,
    community: CommunityFull?,
    currentUserId: String?
): DetailPublicationState {
    if (publication == null || publication.status == PublicationStatus.DELETED) {
        return DetailPublicationState.NotFound
    }
    if (community == null) return DetailPublicationState.LoadError

    val isOwner = community.isOwnedBy(currentUserId)
    return when {
        !community.canViewPublications(currentUserId) ->
            DetailPublicationState.Restricted(community.id)
        publication.status != PublicationStatus.PUBLISHED && !isOwner && publication.authorId != currentUserId ->
            DetailPublicationState.NotFound
        else -> DetailPublicationState.Available(publication)
    }
}

class DetailPublicationViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private val _state = MutableStateFlow<DetailPublicationState>(DetailPublicationState.Loading)
    val state = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load(publicationId: String, currentUserId: String?) {
        loadJob?.cancel()
        _state.value = DetailPublicationState.Loading
        loadJob = viewModelScope.launch {
            var wasAvailable = false
            combine(publications.snapshots, CommunitiesRepository.communities) { snapshot, communities ->
                val publication = snapshot.publications.find { it.id == publicationId }
                val community = publication?.let { item -> communities.find { it.id == item.communityId } }
                if (wasAvailable && publication?.status == PublicationStatus.DELETED) {
                    DetailPublicationState.Deleted
                } else {
                    resolvePublicationDetails(publication, community, currentUserId)
                }
            }.catch {
                emit(DetailPublicationState.LoadError)
            }.collect { result ->
                if (result is DetailPublicationState.Available) wasAvailable = true
                _state.value = result
            }
        }
    }
}
