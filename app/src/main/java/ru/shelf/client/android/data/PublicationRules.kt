package ru.shelf.client.android.data

internal object PublicationRules {
    const val MAX_TEXT_LENGTH = 10_000
    const val MAX_IMAGE_SIZE_MB = 10
    const val MAX_PENDING_PROPOSALS = 100
    const val MAX_POSTS_PER_HOUR = 100
    const val MAX_REJECTION_REASON_LENGTH = 500
    const val REJECTED_PROPOSAL_LIFETIME_DAYS = 30L

    fun modeFor(isOwner: Boolean, isMember: Boolean, whoCanPublish: WhoCanPublishOption, allowProposals: Boolean): PublicationMode? =
        when {
            isOwner || (isMember && whoCanPublish == WhoCanPublishOption.ALL_MEMBERS) -> PublicationMode.Direct
            isMember && allowProposals -> PublicationMode.Proposal
            else -> null
        }

    fun textError(text: String): String? = when {
        text.length > MAX_TEXT_LENGTH -> "Текст не должен превышать $MAX_TEXT_LENGTH символов"
        CommunityValidation.containsDisallowedChars(text) -> "Текст содержит недопустимые символы"
        else -> null
    }
}

internal fun CommunityFull.isOwnedBy(userId: String?): Boolean =
    userId != null && (ownerId == userId || (userId == CURRENT_USER_ID && isOwner))

internal fun CommunityFull.hasMember(userId: String?): Boolean =
    userId != null && ((userId == CURRENT_USER_ID && isMember) || members.any { it.id == userId })

internal fun CommunityFull.publicationModeFor(userId: String?): PublicationMode? =
    PublicationRules.modeFor(isOwnedBy(userId), hasMember(userId), whoCanPublish, allowProposals)
