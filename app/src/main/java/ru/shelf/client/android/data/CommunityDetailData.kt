package ru.shelf.client.android.data

data class CommunityDetailData(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val isPrivate: Boolean = false,
    val whoCanPublish: WhoCanPublishOption = WhoCanPublishOption.ALL_MEMBERS,
    val allowProposals: Boolean = true,
    val membersCount: Int = 0,
    val isOwner: Boolean = false,
    val isMember: Boolean = false,
    val isJoinPending: Boolean = false,
    val rulesText: String = "",
    val bannerUrl: String? = null,
    val avatarUrl: String? = null,
    val catalogCategories: List<String> = emptyList()
)
