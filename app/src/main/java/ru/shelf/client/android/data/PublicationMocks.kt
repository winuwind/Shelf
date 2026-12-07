package ru.shelf.client.android.data

import java.time.Duration

private val mockPublicationPhotos = listOf(
    "https://picsum.photos/seed/shelf_book_1/800/500",
    "https://picsum.photos/seed/shelf_book_2/800/500",
    "https://picsum.photos/seed/shelf_book_3/800/500",
    "https://picsum.photos/seed/shelf_book_4/800/500",
    "https://picsum.photos/seed/shelf_book_5/800/500"
)

internal val initialPublications = listOf(
    PublicationItem(
        id = "pub_1",
        communityId = "1",
        authorId = "user_anna_smirnova",
        date = "Сегодня в 14:20",
        text = "Всем привет! Завершила чтение нового романа «Пиранези». Потрясающая атмосфера бесконечных залов и загадочного сюжета! Подробный разбор можно найти на https://shelf.ru/reviews/piranesi",
        likesCount = 24,
        dislikesCount = 1,
        commentsCount = 5,
        status = PublicationStatus.PUBLISHED,
        isPopular = true,
        catalogObjectIds = listOf("1")
    ),
    PublicationItem(
        id = "pub_2",
        communityId = "1",
        authorId = "user_dmitry_kovalev",
        date = "Вчера в 18:05",
        text = "Рекомендую ознакомиться со списком классических антиутопий этого месяца. Кто уже перечитал «1984»?\n\nПервая книга из подборки задаёт планку всему жанру, а вторая раскрывает тему выбора и памяти.\nТакже собрал несколько заметок о том, как менялись переводы за последние десятилетия и какие издания сейчас лучше искать в книжных магазинах.\nДелитесь своими любимыми изданиями в комментариях!",
        likesCount = 18,
        dislikesCount = 2,
        commentsCount = 2,
        status = PublicationStatus.PUBLISHED,
        imageUrls = mockPublicationPhotos,
        catalogObjectIds = listOf("1", "10"),
        collectionIds = listOf("col_4", "col_5")
    ),
    PublicationItem(
        id = "pub_2_1",
        communityId = "2",
        authorId = "user_ilya_gromov",
        date = "2 дня назад",
        text = "Пересмотрел «Интерстеллар» в IMAX — музыка Циммера всё ещё вызывает мурашки. Даже теги вроде <b>spoiler</b> не передадут масштаб сцены со стыковкой! Подробнее: https://shelf.ru/movies/interstellar",
        likesCount = 41,
        dislikesCount = 0,
        commentsCount = 9,
        status = PublicationStatus.PUBLISHED,
        isPopular = true,
        catalogObjectIds = listOf("12")
    ),
    PublicationItem(
        id = "pub_3_1",
        communityId = "3",
        authorId = "user_sofia_kim",
        date = "Вчера в 20:10",
        text = "Собрала всю серию в твёрдом переплёте — качество печати просто восторг!",
        likesCount = 32,
        dislikesCount = 1,
        commentsCount = 4,
        status = PublicationStatus.PUBLISHED,
        imageUrls = mockPublicationPhotos.take(4),
        catalogObjectIds = listOf("3", "14")
    ),
    PublicationItem(
        id = "pub_3_2",
        communityId = "3",
        authorId = "user_dmitry_kovalev",
        date = "3 дня назад",
        text = "Анонимное признание: перечитал любимый том уже в пятый раз за год и всё равно нахожу новые детали в рисунке.",
        likesCount = 14,
        dislikesCount = 0,
        commentsCount = 3,
        status = PublicationStatus.PUBLISHED,
        isAnonymous = true
    ),
    PublicationItem(
        id = "pub_4_1",
        communityId = "4",
        authorId = "user_dmitry_kovalev",
        date = "3 дня назад",
        text = "Какой ваш любимый рассказ из сборника «Последнее желание»?",
        likesCount = 27,
        dislikesCount = 0,
        commentsCount = 11,
        status = PublicationStatus.PUBLISHED,
        catalogObjectIds = listOf("6", "missing_object_404"),
        collectionIds = listOf("col_private_hidden")
    ),
    PublicationItem(
        id = "pub_o1",
        communityId = "owner_1",
        authorId = CURRENT_USER_ID,
        date = "Сегодня в 12:00",
        text = "Добро пожаловать в сообщество! Делитесь своими главными открытиями этого месяца.",
        likesCount = 15,
        dislikesCount = 0,
        commentsCount = 3,
        status = PublicationStatus.PUBLISHED,
        collectionIds = listOf("col_1")
    ),
    PublicationItem(
        id = "mp_1",
        communityId = "1",
        authorId = CURRENT_USER_ID,
        date = "Сегодня в 10:15",
        text = "Подборка малоизвестных детективов с неожиданной развязкой — делюсь впечатлениями.",
        likesCount = 0,
        dislikesCount = 0,
        commentsCount = 0,
        status = PublicationStatus.PENDING,
        collectionIds = listOf("col_1")
    ),
    PublicationItem(
        id = "mp_2",
        communityId = "1",
        authorId = CURRENT_USER_ID,
        date = "Вчера в 15:10",
        text = "Сравнение двух переводов романа и список ссылок на внешние блоги.",
        likesCount = 0,
        dislikesCount = 0,
        commentsCount = 0,
        status = PublicationStatus.REJECTED,
        rejectionReason = "Публикация содержит ссылки на сторонние ресурсы без краткого описания.",
        rejectionDate = "Вчера в 18:40",
        rejectedAtMillis = System.currentTimeMillis() - Duration.ofDays(1).toMillis()
    ),
    PublicationItem(id = "test_p1", communityId = "test_limit_proposals", authorId = CURRENT_USER_ID, date = "Сегодня", text = "Тестовая предложка 1", status = PublicationStatus.PENDING),
    PublicationItem(id = "test_p2", communityId = "test_limit_proposals", authorId = CURRENT_USER_ID, date = "Сегодня", text = "Тестовая предложка 2", status = PublicationStatus.PENDING),
    PublicationItem(id = "test_p3", communityId = "test_limit_proposals", authorId = CURRENT_USER_ID, date = "Сегодня", text = "Тестовая предложка 3", status = PublicationStatus.PENDING),
    PublicationItem(id = "test_p4", communityId = "test_limit_proposals", authorId = CURRENT_USER_ID, date = "Сегодня", text = "Тестовая предложка 4", status = PublicationStatus.PENDING),
    PublicationItem(id = "test_p5", communityId = "test_limit_proposals", authorId = CURRENT_USER_ID, date = "Сегодня", text = "Тестовая предложка 5", status = PublicationStatus.PENDING),
    PublicationItem(
        id = "prop_o1",
        communityId = "owner_1",
        authorId = "user_ivan_sokolov",
        date = "Сегодня в 11:30",
        text = "Предлагаю обсудить экранизации классических романов последних пяти лет — какая показалась вам самой удачной?",
        likesCount = 0,
        dislikesCount = 0,
        commentsCount = 0,
        status = PublicationStatus.PENDING,
        catalogObjectIds = listOf("1", "11")
    ),
    PublicationItem(
        id = "prop_o2",
        communityId = "owner_1",
        authorId = "user_maria_orlova",
        date = "Вчера в 19:45",
        text = "Небольшой отзыв на книгу, которую прочитала за выходные. Стоит ли добавлять в подборку?",
        likesCount = 0,
        dislikesCount = 0,
        commentsCount = 0,
        status = PublicationStatus.PENDING
    ),
    PublicationItem(
        id = "prop_o2_1",
        communityId = "owner_2",
        authorId = "user_alina_krylova",
        date = "Сегодня в 09:40",
        text = "Предлагаю на следующий просмотр выбрать один из фильмов Дени Вильнёва.",
        likesCount = 0,
        dislikesCount = 0,
        commentsCount = 0,
        status = PublicationStatus.PENDING,
        catalogObjectIds = listOf("11")
    )
)

internal val initialPublicationReactions = mapOf(
    (CURRENT_USER_ID to "pub_1") to PublicationReaction.LIKE
)
