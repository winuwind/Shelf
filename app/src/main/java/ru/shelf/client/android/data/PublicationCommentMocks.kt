package ru.shelf.client.android.data

internal val initialPublicationComments = mapOf(
    "pub_2" to listOf(
        PublicationComment("book_1", "user_dmitry_kovalev", "Мне больше всего запомнилось, как в романе показана память.", 1793780400000, likes = 6),
        PublicationComment("book_2", "user_anna_smirnova", "Согласна, перечитывать его оказалось особенно интересно.", 1793781000000, likes = 6, dislikes = 1),
        PublicationComment("book_3", "user_sofia_kim", "Мне понравились заметки о переводах. Спасибо за подборку!", 1793781600000, parentCommentId = "book_1"),
        PublicationComment("book_4", "user_anna_smirnova", "Какое издание лучше взять для первого чтения?", 1793782200000, parentCommentId = "book_1"),
        PublicationComment("book_5", "user_dmitry_kovalev", "Можно начать с издания из прикреплённой коллекции.", 1793782800000, replyToAuthorId = "user_anna_smirnova", parentCommentId = "book_4"),
        PublicationComment("book_6", "user_sofia_kim", "Добавлю книгу в список на выходные.", 1793783400000, parentCommentId = "book_1"),
        PublicationComment("book_7", "user_anna_smirnova", "Спасибо, поищу его в библиотеке!", 1793784000000, replyToAuthorId = "user_dmitry_kovalev", parentCommentId = "book_5"),
        PublicationComment("book_8", "user_dmitry_kovalev", "Если прочитаете, поделитесь впечатлениями здесь.", 1793784600000)
    )
)

