package ru.shelf.client.android.ui.screens.communities

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.ui.viewModels.CreatePublicationViewModel

@Composable
fun SuggestPublicationScreen(
    communityId: String = "",
    viewModel: CreatePublicationViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onSubmitSuccess: () -> Unit = {}
) {
    PublicationEditorScreen(communityId, true, viewModel, onBackClick, onSubmitSuccess)
}
