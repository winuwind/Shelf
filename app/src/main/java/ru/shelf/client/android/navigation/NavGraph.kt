package ru.shelf.client.android.navigation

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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.mockApplicationPiranesi
import ru.shelf.client.android.data.mockApplicationsList
import ru.shelf.client.android.data.mockUserMe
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
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.mockUserAdmin
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.ui.screens.communities.CommunityDetailScreen
import ru.shelf.client.android.ui.screens.communities.CommunityManagementScreen
import ru.shelf.client.android.ui.screens.communities.CreateCommunityScreen
import ru.shelf.client.android.ui.screens.communities.CreatePublicationScreen
import ru.shelf.client.android.ui.screens.communities.DetailPublicationScreen
import ru.shelf.client.android.ui.screens.communities.SuggestPublicationScreen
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

@Composable
fun AppNavGraph(
    initialIsAuthorized: Boolean = false
) {
    val navController = rememberNavController()

    var isAuthorized by remember { mutableStateOf(initialIsAuthorized) }
    var currentUser by remember { mutableStateOf<User?>(if (initialIsAuthorized) mockUserMe else null) }
    var activeProfileUserId by remember { mutableStateOf<String>(CURRENT_USER_ID) }

    var pendingTargetRoute by remember { mutableStateOf<String?>(null) }
    var lastSelectedTabRoute by remember { mutableStateOf(Routes.Catalog.route) }

    var collectionBannerMessage by remember {
        mutableStateOf<String?>(null)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.Catalog.route

    val authRoutes = remember {
        setOf(
            Routes.SignIn.route,
            Routes.SignUp.route,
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

    LaunchedEffect(currentRoute, navBackStackEntry) {
        if (currentRoute == Routes.Catalog.route && navController.previousBackStackEntry == null) {
            lastSelectedTabRoute = Routes.Catalog.route
        }
    }

    val navBarRoute = if (currentRoute in authRoutes) currentRoute else lastSelectedTabRoute

    Scaffold(
        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        bottomBar = {
            if (currentUser?.isAdmin != true) {
                AppBottomNavigationBar(
                    currentRoute = navBarRoute,
                    pendingTargetRoute = pendingTargetRoute,
                    onTabSelected = { item ->
                        if (item.route == Routes.Profile.route) {
                            activeProfileUserId = CURRENT_USER_ID
                        }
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
                startDestination = Routes.Catalog.route
            ) {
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
                    val selectedCategory = backStackEntry.savedStateHandle.get<String>("selectedCategory") ?: ""
                    
                    SuggestObjectScreen(
                        initialCategory = selectedCategory,
                        onBackClick = { navController.popBackStack() },
                        onSubmitClick = { title, category, desc, hasImage -> 
                            val newId = (1050..9999).random().toString()
                            val dateFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
                            val currentDate = dateFormat.format(Date())

                            val newApp = ApplicationDetail(
                                id = newId,
                                title = title,
                                sendDate = currentDate,
                                proposedCategory = category,
                                description = desc,
                                status = ApplicationStatus.MODERATION,
                                fileName = if (hasImage) "uploaded_image.jpg" else null
                            )
                            mockApplicationsList.add(0, newApp)
                            
                            navController.navigate(Routes.SuggestObjectSuccess.createRoute(newId)) 
                        },
                        onSelectCategoryClick = { navController.navigate(Routes.CategorySelection.route) }
                    )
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
                    val id = backStackEntry.arguments?.getString("applicationId") ?: ""
                    val application = mockApplicationsList.find { it.id == id }
                        ?: mockApplicationPiranesi

                    SuggestObjectSuccessScreen(
                        application = application,
                        onBackClick = { navController.popBackStack() },
                        onMyApplicationsClick = { navController.navigate(Routes.MyApplications.route) }
                    )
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
                    val id = backStackEntry.arguments?.getString("applicationId") ?: "1042"
                    
                    val application = mockApplicationsList.find { it.id == id }
                        ?: mockApplicationPiranesi
                    
                    ApplicationDetailScreen(
                        application = application,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToObject = { objectId -> 
                            navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                        }
                    )
                }

                composable(Routes.ObjectDetail.route) { backStackEntry ->
                    val objectId = backStackEntry.arguments?.getString("objectId") ?: "1"
                    ru.shelf.client.android.ui.screens.objects.ObjectDetailScreen(
                        objectId = objectId,
                        isAuthorized = isAuthorized,
                        onBackClick = { navController.popBackStack() }
                    )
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
                                activeProfileUserId = userId
                                navController.navigate(Routes.Profile.route)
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

                composable(Routes.Profile.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminProfileScreen(
                            user = currentUser ?: mockUserAdmin,
                            onOpenModerationClick = {
                                navController.navigate(Routes.AdminModeration.route)
                            },
                            onLogoutClick = {
                                isAuthorized = false
                                currentUser = null
                                navController.navigate(Routes.SignIn.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        ProfileScreen(
                            userId = activeProfileUserId,
                            onBackClick = { navController.popBackStack() },
                            onOpenFriendsClick = {
                                navController.navigate(Routes.Friends.route)
                            },
                            onOpenCommunitiesClick = {
                                navController.navigate(Routes.Communities.route)
                            },
                            onOpenCollectionsClick = {
                                navController.navigate(Routes.Collections.route)
                            }
                        )
                    }
                }

                composable(Routes.AdminProfile.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminProfileScreen(
                            user = currentUser ?: mockUserAdmin,
                            onOpenModerationClick = {
                                navController.navigate(Routes.AdminModeration.route)
                            },
                            onLogoutClick = {
                                isAuthorized = false
                                currentUser = null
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
                        val appId = backStackEntry.arguments?.getString("applicationId") ?: "1042"
                        AdminApplicationDetailScreen(
                            applicationId = appId,
                            onBackClick = { navController.popBackStack() },
                            onNavigateToObject = { objectId ->
                                navController.navigate(Routes.ObjectDetail.createRoute(objectId))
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

                composable(Routes.AdminAccessDenied.route) {
                    AdminAccessDeniedScreen(
                        title = "Административная панель",
                        onBackClick = { navController.popBackStack() },
                        onNavigateHome = { navController.navigate(Routes.AdminProfile.route) }
                    )
                }

                composable(Routes.Friends.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Друзья",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        FriendsScreen(
                            userId = activeProfileUserId,
                            onBackClick = { navController.popBackStack() },
                            onUserClick = { friend ->
                                activeProfileUserId = friend.id
                                navController.navigate(Routes.Profile.route)
                            }
                        )
                    }
                }

                composable(Routes.Communities.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Сообщества",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        ru.shelf.client.android.ui.screens.communities.CommunitiesScreen(
                            userId = activeProfileUserId,
                            onBackClick = { navController.popBackStack() },
                            onCommunityClick = { community ->
                                navController.navigate(Routes.CommunityDetail.createRoute(community.id))
                            },
                            onCreateCommunityClick = {
                                navController.navigate(Routes.CreateCommunity.route)
                            }
                        )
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
                        val communityId = backStackEntry.arguments?.getString("communityId") ?: "1"
                        val prevRoute = navController.previousBackStackEntry?.destination?.route
                        val previousScreenName = when (prevRoute) {
                            Routes.Search.route -> "Поиск"
                            Routes.Communities.route, Routes.CreateCommunity.route -> "Сообщества"
                            else -> "Назад"
                        }
                        val effectiveUserId = if (isAuthorized) (currentUser?.id ?: CURRENT_USER_ID) else null
                        CommunityDetailScreen(
                            communityId = communityId,
                            previousScreenName = previousScreenName,
                            currentUserId = effectiveUserId,
                            onBackClick = { navController.popBackStack() },
                            onOpenManagementClick = {
                                navController.navigate(Routes.CommunityManagement.createRoute(communityId))
                            },
                            onOpenCreatePublicationClick = {
                                navController.navigate(Routes.CreatePublication.createRoute(communityId))
                            },
                            onOpenSuggestPublicationClick = {
                                navController.navigate(Routes.SuggestPublication.createRoute(communityId))
                            },
                            onOpenPublicationClick = { publicationId ->
                                navController.navigate(Routes.DetailPublication.createRoute(publicationId))
                            },
                            onCommunityClick = { targetCommunityId ->
                                if (targetCommunityId != communityId) {
                                    navController.navigate(Routes.CommunityDetail.createRoute(targetCommunityId))
                                }
                            },
                            onAuthorClick = { authorId ->
                                activeProfileUserId = authorId
                                navController.navigate(Routes.Profile.route)
                            },
                            onObjectClick = { objectId ->
                                navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                            },
                            onCollectionClick = { collectionId ->
                                navController.navigate(Routes.CollectionDetail.createRoute(collectionId))
                            }
                        )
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
                        val communityId = backStackEntry.arguments?.getString("communityId") ?: "1"
                        val effectiveUserId = if (isAuthorized) (currentUser?.id ?: CURRENT_USER_ID) else null
                        CommunityManagementScreen(
                            communityId = communityId,
                            currentUserId = effectiveUserId,
                            onBackClick = { navController.popBackStack() },
                            onCommunityDeleted = {
                                navController.popBackStack(Routes.CommunityDetail.route, inclusive = true)
                            },
                            onOpenPublicationClick = { publicationId ->
                                navController.navigate(Routes.DetailPublication.createRoute(publicationId))
                            },
                            onAuthorClick = { authorId ->
                                activeProfileUserId = authorId
                                navController.navigate(Routes.Profile.route)
                            },
                            onObjectClick = { objectId ->
                                navController.navigate(Routes.ObjectDetail.createRoute(objectId))
                            },
                            onCollectionClick = { collectionId ->
                                navController.navigate(Routes.CollectionDetail.createRoute(collectionId))
                            }
                        )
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
                        val publicationId = backStackEntry.arguments?.getString("publicationId") ?: ""
                        DetailPublicationScreen(
                            publicationId = publicationId,
                            onBackClick = { navController.popBackStack() }
                        )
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
                        val collectionId = backStackEntry.arguments?.getString("collectionId")
                        val collection = collectionId?.let {
                            CollectionsRepository.getById(it)
                        }

                        if (collection != null) {
                            CollectionScreen(
                                collection = collection,
                                currentUserId = currentUser?.id ?: "",
                                ownerName = UsersRepository.getById(collection.ownerId)?.name ?: "",
                                bannerMessage = collectionBannerMessage,
                                onBackClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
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
                        val communityId = backStackEntry.arguments?.getString("communityId") ?: "1"
                        CreatePublicationScreen(
                            communityId = communityId,
                            onBackClick = { navController.popBackStack() },
                            onSubmitClick = { navController.popBackStack() }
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
                        val communityId = backStackEntry.arguments?.getString("communityId") ?: "1"
                        SuggestPublicationScreen(
                            communityId = communityId,
                            onBackClick = { navController.popBackStack() },
                            onSubmitClick = { navController.popBackStack() }
                        )
                    }
                }

                composable(Routes.Collections.route) {
                    if (currentUser?.isAdmin == true) {
                        AdminAccessDeniedScreen(
                            title = "Коллекции",
                            onBackClick = {
                                navController.popBackStack()
                            },
                            onNavigateHome = { navController.navigate(Routes.Catalog.route) }
                        )
                    } else {
                        ru.shelf.client.android.ui.screens.collections.CollectionsScreen(
                            userId = activeProfileUserId,
                            onBackClick = { navController.popBackStack() },
                            onCollectionClick = { collection ->
                                navController.navigate(
                                    Routes.CollectionDetail.createRoute(collection.id)
                                )
                            }
                        )
                    }
                }

                composable(Routes.SignIn.route) {
                    if(!isAuthorized){
                        SignInScreen(
                            onSignInSuccess = {
                                isAuthorized = true
                                if (currentUser?.isAdmin == true) {
                                    navController.navigate(Routes.AdminProfile.route) {
                                        popUpTo(Routes.SignIn.route) { inclusive = true }
                                        launchSingleTop = true
                                    }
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
            }
        }
    }
}

@Composable
fun SearchPlaceholderScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Экран Поиска",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )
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
