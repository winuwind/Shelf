package ru.shelf.client.android.ui.viewModels

import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.data.PublicationReaction

enum class PublicationCommentSort(val label: String) {
    Oldest("Сначала старые"),
    Newest("Сначала новые"),
    Popular("Сначала популярные")
}

internal data class PublicationCommentThread(
    val root: PublicationComment,
    val replies: List<PublicationCommentReply>
) {
    fun visibleReplies(limit: Int, revealedCommentIds: Set<String>): List<PublicationCommentReply> {
        val includedIds = mutableSetOf<String>()
        val byId = replies.associateBy { it.comment.id }
        revealedCommentIds.forEach { id ->
            var next = byId[id]
            while (next != null && includedIds.add(next.comment.id)) {
                next = byId[next.comment.parentCommentId]
            }
        }
        return replies.filterIndexed { index, reply -> index < limit || reply.comment.id in includedIds }
    }
}

internal data class PublicationCommentReply(val comment: PublicationComment, val depth: Int)

internal fun buildPublicationCommentThreads(
    comments: List<PublicationComment>,
    sort: PublicationCommentSort
): List<PublicationCommentThread> {
    val ids = comments.mapTo(HashSet()) { it.id }
    val byParent = comments.groupBy { comment -> comment.parentCommentId?.takeIf { it in ids } }
    val roots = byParent[null].orEmpty()
    val orderedRoots = when (sort) {
        PublicationCommentSort.Oldest -> roots.sortedBy { it.createdAt }
        PublicationCommentSort.Newest -> roots.sortedByDescending { it.createdAt }
        PublicationCommentSort.Popular -> roots.sortedWith(
            compareByDescending<PublicationComment> { comment ->
                comment.likes + comment.reactions.values.count { it == PublicationReaction.LIKE }
            }.thenByDescending { it.createdAt }
        )
    }

    return orderedRoots.map { root ->
        val replies = buildList {
            fun addChildren(parentId: String, depth: Int) {
                byParent[parentId].orEmpty().sortedBy { it.createdAt }.forEach { comment ->
                    add(PublicationCommentReply(comment, depth))
                    addChildren(comment.id, depth + 1)
                }
            }
            addChildren(root.id, 1)
        }
        PublicationCommentThread(root, replies)
    }
}
