package ru.shelf.client.android.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.Collection
import androidx.compose.runtime.collectAsState
import ru.shelf.client.android.data.UserSessionManager
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.ui.screens.account.ChangePasswordScreen
import ru.shelf.client.android.ui.screens.account.RestoreAccessScreen
import ru.shelf.client.android.ui.screens.account.SignInScreen
import ru.shelf.client.android.ui.screens.help.FaqScreen
import ru.shelf.client.android.ui.screens.objects.SuggestObjectScreen
import ru.shelf.client.android.ui.screens.objects.SuggestObjectSuccessScreen
import ru.shelf.client.android.ui.screens.objects.MyApplicationsScreen
import ru.shelf.client.android.ui.screens.objects.ApplicationDetailScreen
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ru.shelf.client.android.ui.screens.objects.CategorySelectionScreen
import ru.shelf.client.android.ui.screens.profile.ProfileScreen
import ru.shelf.client.android.ui.screens.communities.CommunityDetailScreen
import ru.shelf.client.android.ui.screens.communities.CommunityManagementScreen
import ru.shelf.client.android.ui.screens.communities.CreateCommunityScreen
import ru.shelf.client.android.ui.screens.communities.CreatePublicationScreen
import ru.shelf.client.android.ui.screens.communities.DetailPublicationScreen
import ru.shelf.client.android.ui.screens.communities.SuggestPublicationScreen
import ru.shelf.client.android.ui.screens.communities.FeedScreen
import ru.shelf.client.android.ui.screens.collections.CollectionScreen
import ru.shelf.client.android.ui.screens.admin.AdminAccessDeniedScreen
import ru.shelf.client.android.ui.screens.admin.AdminApplicationDetailScreen
import ru.shelf.client.android.ui.screens.admin.AdminModerationScreen
import ru.shelf.client.android.ui.screens.admin.AdminProfileScreen
import ru.shelf.client.android.ui.screens.registration.EmailSentErrorScreen
import ru.shelf.client.android.ui.screens.registration.EmailSentSuccessScreen
import ru.shelf.client.android.ui.screens.registration.EmailVerifyErrorScreen
import ru.shelf.client.android.ui.screens.registration.EmailVerifySuccessScreen
import ru.shelf.client.android.ui.screens.registration.RegistrationScreen
import ru.shelf.client.android.ui.screens.search.SearchScreen
import ru.shelf.client.android.ui.screens.users.FriendsScreen
import ru.shelf.client.android.ui.screens.account.AccountSettingsScreen
import ru.shelf.client.android.ui.screens.account.ChangeEmailScreen
import ru.shelf.client.android.ui.screens.account.SecuritySettingsScreen
import ru.shelf.client.android.ui.screens.account.SettingsChangePasswordScreen
import ru.shelf.client.android.ui.screens.collections.AddObjectToCollectionScreen
import ru.shelf.client.android.ui.screens.collections.CollectionsScreen
import ru.shelf.client.android.ui.screens.collections.CreateCollectionScreen
import ru.shelf.client.android.ui.screens.collections.EditAccessToCollectionScreen
import ru.shelf.client.android.ui.screens.collections.EditCollectionScreen
import ru.shelf.client.android.ui.screens.communities.CommunitiesScreen
import ru.shelf.client.android.ui.screens.profile.ProfileNotFoundScreen
import ru.shelf.client.android.ui.screens.profile.ProfileSettingsScreen
import ru.shelf.client.android.ui.screens.users.BlockedUsersScreen
import ru.shelf.client.android.ui.viewModels.CommunityDetailViewModel

@Composable
fun AppNavGraph(
    initialIsAuthorized: Boolean = false
) {
    val navController = rememberNavController()

    val sessionCurrentUser by UserSessionManager.currentUserState.collectAsState()
    val sessionIsAuthorized by UserSessionManager.isAuthorizedState.collectAsState()

    val isAuthorized = sessionIsAuthorized
    val currentUser = sessionCurrentUser

    var pendingTargetRoute by remember { mutableStateOf<String?>(null) }
    var lastSelectedTabRoute by remember { mutableStateOf(Routes.Feed.route) }

    var collectionBannerMessage by remember {
        mutableStateOf<String?>(null)
    }

    var collectionsBannerMessage by remember {
        mutableStateOf<String?>(null)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.Feed.route
   // val currentRoute = navBackStackEntry?.destination?.route ?: Routes.Catalog.route

    val authRoutes = remember {
        setOf(
            Routes.SignIn.route,
            Routes.Registration.route,
            Routes.RestoreAccess.route,
            Routes.ChangePassword.route,
            Routes.Faq.route,
            Routes.EmailSentSuccess.route,
            Routes.EmailSentError.route,
            Routes.EmailVerifySuccess.route,
            Routes.EmailVerifyError.route
        )
    }

//    LaunchedEffect(currentRoute, navBackStackEntry) {
    //        if (currentRoute == Routes.Catalog.route && navController.previousBackStackEntry == null) {
    //            lastSelectedTabRoute = Routes.Catalog.route
//        }
//    }

    val navBarRoute = if (currentRoute in authRoutes) currentRoute else lastSelectedTabRoute

    Scaffold(
        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        bottomBar = {
            if (currentUser?.isAdmin != true) {
                AppBottomNavigationBar(
                    currentRoute = navBarRoute,
                    pendingTargetRoute = pendingTargetRoute,
                    onTabSelected = { item ->
                        if (item.requiresAuth && !isAuthorized) {
                            pendingTargetRoute = item.route
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        } else {
                            lastSelectedTabRoute = item.route
                            pendingTargetRoute = null
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        },
        containerColor = Color(0xFFFFF9F5)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.Feed.route
            ) {
                composable(Routes.Feed.route) {
                    FeedScreen(
                        currentUserId = if (isAuthorized) {
                            currentUser?.id ?: CURRENT_USER_ID
                        } else {
                            null
                        },

                        onCatalogClick = {
                            lastSelectedTabRoute = Routes.Feed.route
                            navController.navigate(Routes.Catalog.route)
                        },

                        onSignInClick = {
                            pendingTargetRoute = Routes.Feed.route
                            navController.navigate(Routes.SignIn.route)
                        },

                        onSignUpClick = {
                            pendingTargetRoute = Routes.Feed.route
                            navController.navigate(Routes.Registration.route)
                        },

                        onCommunityClick = { communityId ->
                            navController.navigate(
                                Routes.CommunityDetail.createRoute(communityId)
                            )
                        },

                        onAuthorClick = { authorId ->
                            navController.navigate(Routes.Profile.createRoute(authorId))
                        },

                        onPublicationClick = { publicationId ->
                            navController.navigate(
                                Routes.DetailPublication.createRoute(publicationId)
                            )
                        },

                        onObjectClick = { objectId ->
                            navController.navigate(
                                Routes.ObjectDetail.createRoute(objectId)
                            )
                        },

                        onCollectionClick = { collectionId ->
                            navController.navigate(
                                Routes.CollectionDetail.createRoute(collectionId)
                            )
                        }
                    )
                }

                composable(Routes.Catalog.route) {
                    ru.shelf.client.android.ui.screens.objects.CatalogScreen(
                        previousScreenName = "Лента",
                        onBackClick = { navController.popBackStack() },
                        onNavigateToObject = { objectId ->
                            navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                        },
                        onProposeObjectClick = {
                            navController.navigate(Routes.SuggestObject.route)
                        },
                        onMyApplicationsClick = {
                            navController.navigate(Routes.MyApplications.route)
                        }
                    )
                }

                composable(Routes.SuggestObject.route) { backStackEntry ->
                    val selectedCategory = backStackEntry.savedStateHandle.get<String>("selectedCategory")
                    if(selectedCategory != null) {
                        SuggestObjectScreen(
                            initialCategory = selectedCategory,
                            onBackClick = { navController.popBackStack() },
                            onSubmitClick = { title, category, desc, hasImage ->
                                //TODO: Создать заявки, надо вынести во viewmodel
                            },
                            onSelectCategoryClick = { navController.navigate(Routes.CategorySelection.route) }
                        )
                    }
                    else{
                        navController.popBackStack()
                    }
                }
                
                composable(Routes.CategorySelection.route) {
                    CategorySelectionScreen(
                        onBackClick = { navController.popBackStack() },
                        onCategorySelected = { category ->
                            navController.previousBackStackEntry?.savedStateHandle?.set("selectedCategory", category)
                            navController.popBackStack()
                        }
                    )
                }

                composable(Routes.SuggestObjectSuccess.route) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("applicationId")
                    //TODO: хз что тут делать, и откуда сюда попасть, что это за экран

//                    SuggestObjectSuccessScreen(
//                        application = application,
//                        onBackClick = { navController.popBackStack() },
//                        onMyApplicationsClick = { navController.navigate(Routes.MyApplications.route) }
//                    )
                }

                composable(Routes.MyApplications.route) {
                    MyApplicationsScreen(
                        onBackClick = { navController.popBackStack() },
                        onProposeObjectClick = { navController.navigate(Routes.SuggestObject.route) },
                        onApplicationClick = { app -> 
                            navController.navigate(Routes.ApplicationDetail.createRoute(app.id)) 
                        }
                    )
                }

                composable(Routes.ApplicationDetail.route) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("applicationId")
                    //TODO: спасите
//                    ApplicationDetailScreen(
//                        application = application,
//                        onBackClick = { navController.popBackStack() },
//                        onNavigateToObject = { objectId ->
//                            navController.navigate(Routes.ObjectDetail.createRoute(objectId))
//                        }
//                    )
                }

                composable(Routes.ObjectDetail.route) { backStackEntry ->
                    val objectId = backStackEntry.arguments?.getString("objectId")
                    if(objectId != null) {
                        ru.shelf.client.android.ui.screens.objects.ObjectDetailScreen(
                            objectId = objectId,
                            isAuthorized = isAuthorized,
                            onBackClick = { navController.popBackStack() },
                            onCreateCollectionClick = { navController.navigate(Routes.CreateCollection.route) }
                        )
                    }
                    else{
                        navController.popBackStack()
                    }
                }

                composable(Routes.Search.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Поиск",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.AdminProfile.route) }
                        )
                    } else {
                        SearchScreen(
                            onNavigateToUser = { userId ->
                                navController.navigate(Routes.Profile.createRoute(userId))
                            },
                            onNavigateToCommunity = { communityId ->
                                navController.navigate(Routes.CommunityDetail.createRoute(communityId))
                            },
                            onNavigateToCatalog = {
                                lastSelectedTabRoute = Routes.Catalog.route
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    }
                }

                composable(Routes.Messages.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщения",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.AdminProfile.route) }
                        )
                    } else {
                        MessagesPlaceholderScreen()
                    }
                }

                composable(Routes.Profile.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminProfileScreen(
                            user = currentUser,
                            onOpenModerationClick = {
                                navController.navigate(Routes.AdminModeration.route)
                            },
                            onLogoutClick = {
                                UserSessionManager.logout()
                                navController.navigate(Routes.SignIn.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        val uid = backStackEntry.arguments?.getString("profileId")
                        if(uid != null) {
                            ProfileScreen(
                                userId = uid,
                                onBackClick = { navController.popBackStack() },
                                onOpenFriendsClick = {
                                    navController.navigate(Routes.Friends.createRoute(uid))
                                },
                                onOpenCommunitiesClick = {
                                    navController.navigate(Routes.Communities.createRoute(uid))
                                },
                                onOpenCollectionsClick = {
                                    navController.navigate(Routes.Collections.createRoute(uid))
                                },
                                onSettingsClick = {
                                    navController.navigate(Routes.AccountSettings.route)
                                },
                                onNavigateToNotFound = {
                                    navController.popBackStack()
                                    navController.navigate(Routes.ProfileNotFound.route)
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.ProfileNotFound.route){
                    ProfileNotFoundScreen (onBackClick = { navController.popBackStack() })
                }

                composable(Routes.AdminProfile.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminProfileScreen(
                            user = currentUser,
                            onOpenModerationClick = {
                                navController.navigate(Routes.AdminModeration.route)
                            },
                            onLogoutClick = {
                                UserSessionManager.logout()
                                navController.navigate(Routes.SignIn.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        AdminAccessDeniedScreen(
                            title = "Административная панель",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    }
                }

                composable(Routes.AdminModeration.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminModerationScreen(
                            onBackClick = { navController.popBackStack() },
                            onApplicationClick = { appId ->
                                navController.navigate(Routes.AdminApplicationDetail.createRoute(appId))
                            }
                        )
                    } else {
                        AdminAccessDeniedScreen(
                            title = "Административная панель",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    }
                }

                composable(Routes.AdminApplicationDetail.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        val appId = backStackEntry.arguments?.getString("applicationId")
                        if(appId != null){
                            AdminApplicationDetailScreen(
                                applicationId = appId,
                                onBackClick = { navController.popBackStack() },
                                onNavigateToObject = { objectId ->
                                    navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    } else {
                        AdminAccessDeniedScreen(
                            title = "Административная панель",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    }
                }

                composable(Routes.AdminAccessDenied.route) {
                    AdminAccessDeniedScreen(
                        title = "Административная панель",
                        onBackClick = { navController.popBackStack() },
                        onNavigateHome = { navController.navigate(Routes.AdminProfile.route) }
                    )
                }

                composable(Routes.Friends.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Друзья",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        val uid = backStackEntry.arguments?.getString("profileId")
                        if(uid != null) {
                            FriendsScreen(
                                userId = uid,
                                onBackClick = {
                                    navController.popBackStack()
                                },
                                onUserClick = { friend ->
                                    navController.navigate(Routes.Profile.createRoute(friend.id))
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.Communities.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщества",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        val uid = backStackEntry.arguments?.getString("profileId")
                        if(uid != null) {
                            CommunitiesScreen(
                                userId = uid,
                                onBackClick = { navController.popBackStack() },
                                onCommunityClick = { community ->
                                    navController.navigate(
                                        Routes.CommunityDetail.createRoute(
                                            community.id
                                        )
                                    )
                                },
                                onCreateCommunityClick = {
                                    navController.navigate(Routes.CreateCommunity.route)
                                }
                            )
                        }
                    }
                }

                composable(Routes.CreateCommunity.route) {

                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщества",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        CreateCommunityScreen(
                            onBackClick = { navController.popBackStack() },
                            onCommunityCreated = { newCommunityId ->
                                navController.navigate(Routes.CommunityDetail.createRoute(newCommunityId)) {
                                    popUpTo(Routes.CreateCommunity.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                composable(Routes.CommunityDetail.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщество",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        //TODO: Почему тут такая логика?
                        val communityId = backStackEntry.arguments?.getString("communityId")
                        if(communityId != null) {
                            val prevRoute = navController.previousBackStackEntry?.destination?.route
                            val previousScreenName = when (prevRoute) {
                                Routes.Search.route -> "Поиск"
                                Routes.Communities.route, Routes.CreateCommunity.route -> "Сообщества"
                                else -> "Назад"
                            }
                            val effectiveUserId =
                                if (isAuthorized) (currentUser?.id ?: CURRENT_USER_ID) else null

                            val communityDetailViewModel: CommunityDetailViewModel =
                                viewModel(backStackEntry)
                            val successMessage =
                                backStackEntry.savedStateHandle.get<String>("publication_success_message")
                            val publicationDeletedSuccess =
                                backStackEntry.savedStateHandle.get<Boolean>("publication_deleted_success")

                            LaunchedEffect(successMessage) {
                                if (!successMessage.isNullOrEmpty()) {
                                    communityDetailViewModel.showBanner(successMessage)
                                    backStackEntry.savedStateHandle.remove<String>("publication_success_message")
                                }
                            }

                            LaunchedEffect(publicationDeletedSuccess) {
                                if (publicationDeletedSuccess == true) {
                                    communityDetailViewModel.showBanner("Публикация успешно удалена")
                                    backStackEntry.savedStateHandle.remove<Boolean>("publication_deleted_success")
                                }
                            }

                            CommunityDetailScreen(
                                communityId = communityId,
                                previousScreenName = previousScreenName,
                                currentUserId = effectiveUserId,
                                viewModel = communityDetailViewModel,
                                onBackClick = { navController.popBackStack() },
                                onOpenManagementClick = {
                                    navController.navigate(
                                        Routes.CommunityManagement.createRoute(
                                            communityId
                                        )
                                    )
                                },
                                onOpenCreatePublicationClick = {
                                    navController.navigate(
                                        Routes.CreatePublication.createRoute(
                                            communityId
                                        )
                                    )
                                },
                                onOpenSuggestPublicationClick = {
                                    navController.navigate(
                                        Routes.SuggestPublication.createRoute(
                                            communityId
                                        )
                                    )
                                },
                                onOpenPublicationClick = { publicationId ->
                                    navController.navigate(
                                        Routes.DetailPublication.createRoute(
                                            publicationId
                                        )
                                    )
                                },
                                onCommunityClick = { targetCommunityId ->
                                    if (targetCommunityId != communityId) {
                                        navController.navigate(
                                            Routes.CommunityDetail.createRoute(
                                                targetCommunityId
                                            )
                                        )
                                    }
                                },
                                onAuthorClick = { authorId ->
                                    navController.navigate(Routes.Profile.createRoute(authorId))
                                },
                                onObjectClick = { objectId ->
                                    navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                                },
                                onCollectionClick = { collectionId ->
                                    navController.navigate(
                                        Routes.CollectionDetail.createRoute(
                                            collectionId
                                        )
                                    )
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.CommunityManagement.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщество",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        //TODO: Почему тут эта логика?
                        val communityId = backStackEntry.arguments?.getString("communityId")
                        if(communityId != null) {
                            val effectiveUserId =
                                if (isAuthorized) (currentUser?.id ?: CURRENT_USER_ID) else null
                            CommunityManagementScreen(
                                communityId = communityId,
                                currentUserId = effectiveUserId,
                                onBackClick = { navController.popBackStack() },
                                onCommunityDeleted = {
                                    //TODO: почему тут не viewModel и почему тут такая логика? OnBack поставил я
                                    navController.popBackStack()
//                                    navController.popBackStack(
//                                        Routes.CommunityDetail.route,
//                                        inclusive = true
//                                    )
                                },
                                onOpenPublicationClick = { publicationId ->
                                    navController.navigate(
                                        Routes.DetailPublication.createRoute(
                                            publicationId
                                        )
                                    )
                                },
                                onAuthorClick = { authorId ->
                                    navController.navigate(Routes.Profile.createRoute(authorId))
                                },
                                onObjectClick = { objectId ->
                                    navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                                },
                                onCollectionClick = { collectionId ->
                                    navController.navigate(
                                        Routes.CollectionDetail.createRoute(
                                            collectionId
                                        )
                                    )
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.DetailPublication.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Публикация",
                            onBackClick = { navController.popBackStack() },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        val publicationId = backStackEntry.arguments?.getString("publicationId")
                        if(publicationId != null) {
                            DetailPublicationScreen(
                                publicationId = publicationId,
                                onSignIn = { navController.navigate(Routes.SignIn.route) },
                                currentUserId = if (isAuthorized) currentUser?.id
                                    ?: CURRENT_USER_ID else null,
                                onBackClick = { navController.popBackStack() },
                                onDeleted = {
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        "publication_deleted_success",
                                        true
                                    )
                                    navController.popBackStack()
                                },
                                onCommunityClick = { communityId ->
                                    navController.navigate(
                                        Routes.CommunityDetail.createRoute(
                                            communityId
                                        )
                                    )
                                },
                                onAuthorClick = { authorId ->
                                    navController.navigate(Routes.Profile.createRoute(authorId))
                                },
                                onObjectClick = { objectId ->
                                    navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                                },
                                onCollectionClick = { collectionId ->
                                    navController.navigate(
                                        Routes.CollectionDetail.createRoute(
                                            collectionId
                                        )
                                    )
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.CollectionDetail.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Коллекция",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        val collectionId = backStackEntry.arguments
                            ?.getString("collectionId")
                            .orEmpty()

                        CollectionScreen(
                            collectionId = collectionId,
                            currentUserId = currentUser?.id ?: CURRENT_USER_ID,
                            bannerMessage = collectionBannerMessage,
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onOpenProfileClick = { ownerId ->
                                navController.navigate(Routes.Profile.createRoute(ownerId))
                            },
                            onObjectClick = { catalogObject ->
                                navController.navigate(
                                    Routes.ObjectDetail.createRoute(catalogObject.id)
                                )
                            },
                            onAddObjectClick = {
                                navController.navigate(
                                    Routes.AddObjectToCollection.createRoute(collectionId)
                                )
                            },
                            onEditClick = {
                                navController.navigate(
                                    Routes.EditCollection.createRoute(collectionId)
                                )
                            },
                            onAccessSettingsClick = {
                                navController.navigate(
                                    Routes.EditCollectionAccess.createRoute(collectionId)
                                )
                            },
                            onCollectionDeleted = { collectionName ->
                                if (
                                    navController.previousBackStackEntry
                                        ?.destination?.route == Routes.Collections.route
                                ) {
                                    collectionsBannerMessage =
                                        "Коллекция «$collectionName» удалена"
                                }

                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.CreatePublication.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Публикации",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        val communityId = backStackEntry.arguments?.getString("communityId").orEmpty()
                        CreatePublicationScreen(
                            communityId = communityId,
                            currentUserId = if (isAuthorized) currentUser?.id else null,
                            onBackClick = { navController.popBackStack() },
                            onSubmitSuccess = {
                                navController.previousBackStackEntry?.savedStateHandle?.set("publication_success_message", "Публикация опубликована")
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.SuggestPublication.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Публикации",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        val communityId = backStackEntry.arguments?.getString("communityId").orEmpty()
                        SuggestPublicationScreen(
                            communityId = communityId,
                            currentUserId = if (isAuthorized) currentUser?.id else null,
                            onBackClick = { navController.popBackStack() },
                            onSubmitSuccess = {
                                navController.previousBackStackEntry?.savedStateHandle?.set("publication_success_message", "Публикация отправлена на проверку")
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.Collections.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Коллекции",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        val uid = backStackEntry.arguments?.getString("profileId")
                        if(uid != null) {
                            CollectionsScreen(
                                userId = uid,
                                bannerMessage = collectionsBannerMessage,
                                onBackClick = {
                                    navController.popBackStack()
                                },
                                onCreateCollectionClick = {
                                    navController.navigate(Routes.CreateCollection.route)
                                },
                                onCollectionClick = { collection: Collection ->
                                    navController.navigate(
                                        Routes.CollectionDetail.createRoute(collection.id)
                                    )
                                }
                            )
                        }
                        else{
                            navController.popBackStack()
                        }
                    }
                }

                composable(Routes.CreateCollection.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Создание коллекции",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        CreateCollectionScreen(
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onCreated = { collectionId ->
                                collectionBannerMessage = "Коллекция создана"

                                navController.navigate(
                                    Routes.CollectionDetail.createRoute(collectionId)
                                ) {
                                    popUpTo(Routes.CreateCollection.route) {
                                        inclusive = true
                                    }
                                }
                            }
                        )
                    }
                }

                composable(Routes.EditCollection.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Редактирование коллекции",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        val collectionId = backStackEntry.arguments
                            ?.getString("collectionId")
                            .orEmpty()

                        EditCollectionScreen(
                            collectionId = collectionId,
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onSaved = {
                                collectionBannerMessage = "Коллекция обновлена"
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.EditCollectionAccess.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Настройки доступа коллекции",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        val collectionId = backStackEntry.arguments
                            ?.getString("collectionId")
                            .orEmpty()

                        EditAccessToCollectionScreen(
                            collectionId = collectionId,
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onSaved = {
                                collectionBannerMessage = "Настройки доступа сохранены"
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.AddObjectToCollection.route) { backStackEntry ->
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Добавить объект через коллекцию",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        val collectionId = backStackEntry.arguments
                            ?.getString("collectionId")
                            .orEmpty()

                        AddObjectToCollectionScreen(
                            collectionId = collectionId,
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onAdded = {
                                collectionBannerMessage = "Объекты добавлены в коллекцию"
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(Routes.SignIn.route) {
                    if (!isAuthorized) {
                        SignInScreen(
                            onSignInSuccess = { isModerator ->
                                if (isModerator) {
                                    navController.navigate(Routes.AdminProfile.route) {
                                        popUpTo(Routes.SignIn.route) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                } else if (navController.previousBackStackEntry?.destination?.route == Routes.DetailPublication.route) {
                                    pendingTargetRoute = null
                                    navController.popBackStack()
                                } else {
                                    val target = pendingTargetRoute ?: Routes.Profile.route
                                    lastSelectedTabRoute = target
                                    pendingTargetRoute = null
                                    navController.navigate(target) {
                                        popUpTo(Routes.SignIn.route) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onNavigateToSignUp = {
                                navController.navigate(Routes.Registration.route)
                            },
                            onNavigateToRestoreAccess = {
                                navController.navigate(Routes.RestoreAccess.route)
                            },
                            onNavigateToFaq = {
                                navController.navigate(Routes.Faq.route)
                            }
                        )
                    }
                }

                composable(Routes.Registration.route) {
                    RegistrationScreen(
                        onRegisterSuccess = {
                            navController.navigate(Routes.EmailSentSuccess.route)
                        },
                        onRegisterError = {
                            navController.navigate(Routes.EmailSentError.route)
                        },
                        onNavigateToSignIn = {
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.RestoreAccess.route) {
                    RestoreAccessScreen(
                        onSendRestoreEmailClick = {
                            navController.navigate(Routes.EmailSentSuccess.route)
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(Routes.ChangePassword.route) {
                    ChangePasswordScreen(
                        onChangePasswordSuccess = {
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        },
                        onNavigateToSignIn = {
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.Faq.route) {
                    FaqScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onNavigateToRestoreAccess = {
                            navController.navigate(Routes.RestoreAccess.route)
                        },
                        onNavigateToSupport = {
                            navController.navigate(Routes.ChangePassword.route) // TODO: изменить навигацию на другой экран
                        }
                    )
                }

                composable(Routes.EmailSentSuccess.route) {
                    EmailSentSuccessScreen(
                        time = remember { mutableStateOf("01:23:45") },
                        onCloseClick = {
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.EmailSentError.route) {
                    EmailSentErrorScreen(
                        onOkClick = {
                            navController.navigate(Routes.SignIn.route) {
                                 popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.EmailVerifySuccess.route) {
                    EmailVerifySuccessScreen(
                        onNavigateToSignIn = {
                            navController.navigate(Routes.SignIn.route) {
                                popUpTo(Routes.SignIn.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.EmailVerifyError.route) {
                    EmailVerifyErrorScreen(
                        onResendEmailClick = {
                            navController.navigate(Routes.Registration.route) {
                                popUpTo(Routes.Registration.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.AccountSettings.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Настройки учетной записи",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        AccountSettingsScreen(
                            onBackClick = { navController.popBackStack() },
                            onProfileClick = { navController.navigate(Routes.ProfileSettings.route) },
                            onSecurityClick = { navController.navigate(Routes.SecuritySettings.route) }
                        )
                    }
                }

                composable(Routes.ProfileSettings.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Настройки профиля",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = {
                                navController.navigate(Routes.Catalog.route)
                            }
                        )
                    } else {
                        ProfileSettingsScreen(
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onSaveClick = {
                                navController.popBackStack()
                            },
                            onExit = {
                                UserSessionManager.logout()
                                navController.navigate(Routes.SignIn.route) {
                                    popUpTo(0) {
                                        inclusive = true
                                    }
                                }
                            }
                        )
                    }
                }

                composable(Routes.SecuritySettings.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Безопасность",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        SecuritySettingsScreen(
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onChangeEmailClick = {
                                navController.navigate(Routes.SettingsChangeEmail.route)
                            },
                            onChangePasswordClick = {
                                navController.navigate(Routes.SettingsChangePassword.route)
                            },
                            onBlockedUsersClick = {
                                navController.navigate(Routes.BlockedUsers.route)
                            }
                        )
                    }
                }

                composable(Routes.SettingsChangeEmail.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Изменение почты",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        ChangeEmailScreen(
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onCancelClick = {
                                navController.popBackStack()
                            },
                            onSuccess = {
                                navController.navigate(Routes.EmailSentSuccess.route)
                            }
                        )
                    }
                }

                composable(Routes.SettingsChangePassword.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Изменение пароля",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        SettingsChangePasswordScreen(
                            onBackClick = { navController.popBackStack() },
                            onPasswordChanged = { navController.popBackStack() } //TODO: почему тут а не вьюмодель?
                        )
                    }
                }


                composable(Routes.BlockedUsers.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Заблокированные пользователи",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        BlockedUsersScreen(
                            onBackClick = { navController.popBackStack() },
                            onUserClick = { user ->
                                navController.navigate(Routes.Profile.createRoute(user.id))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessagesPlaceholderScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Экран Сообщений",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )
    }
}
