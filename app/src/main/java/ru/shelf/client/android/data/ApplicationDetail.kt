package ru.shelf.client.android.data

data class ApplicationDetail(
    val id: String,
    val title: String,
    val sendDate: String,
    val proposedCategory: String,
    val description: String,
    val status: ApplicationStatus,
    val fileName: String? = null,
    val resultDescription: String? = null,
    val reviewDate: String? = null,
    val objectId: String? = null,
    val rejectionReason: String? = null,
    val authorName: String = "",
    val hasNewCategoryProposal: Boolean = false,
    val proposedNewCategoryName: String? = null,
    val proposedCategoryStatuses: List<String> = emptyList(),
    val proposedCategoryHasProgress: Boolean = true,
    val proposedCategoryProgressUnit: String? = "стр.",
    val proposedObjectProgressLimit: Int? = 350,
    val finalCategory: String? = null,
    val isNewCategoryCreated: Boolean = false,
    val reviewerName: String? = null,
    val imageUrl: String? = null
)
