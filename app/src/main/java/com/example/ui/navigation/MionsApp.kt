package com.example.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.auth.isFirebaseInitialized
import com.example.core.auth.performSignOut
import com.example.core.data.MionsRepository
import com.example.core.data.PreferencesRepository
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.theme.StarGold
import com.example.ui.viewmodel.MionsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(val tag: String) {
    HOME("nav_home"),
    SERVICES("nav_services"),
    PUBLISH("nav_publish"),
    MESSAGES("nav_messages"),
    PROFILE("nav_profile")
}

private sealed interface SubScreen {
    data object None : SubScreen
    data object Community : SubScreen
    data object Notifications : SubScreen
    data object Admin : SubScreen
}

@Composable
fun MionsApp() {
    val context = LocalContext.current
    val appStrings = remember { AppStrings.forLanguage(AppLanguage.FR) }
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    var currentUser by remember {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        val user = currentUser
        if (user == null || !firebaseReady) {
            AuthScreen(
                onAuthSuccess = {
                    if (isFirebaseInitialized(context)) {
                        currentUser = Firebase.auth.currentUser
                    }
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: MionsViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            MionsViewModel(
                                repository = MionsRepository(db),
                                preferencesRepository = PreferencesRepository(app),
                                currentUserId = uid,
                                currentUserEmail = user.email.orEmpty(),
                                currentUserDisplayName = user.displayName.orEmpty(),
                                currentUserPhotoUrl = user.photoUrl?.toString().orEmpty(),
                                isEmailVerified = user.isEmailVerified
                            )
                        }
                    }
                )
                AuthenticatedShell(vm = vm)
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(vm: MionsViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val prefs by vm.localPreferences.collectAsStateWithLifecycle()
    val remoteProfiles by vm.remoteProfiles.collectAsStateWithLifecycle()
    val remotePosts by vm.remotePosts.collectAsStateWithLifecycle()
    val remoteServices by vm.remoteServices.collectAsStateWithLifecycle()
    val remoteCommunity by vm.remoteCommunityItems.collectAsStateWithLifecycle()
    val remoteReviews by vm.remoteReviews.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val blockedIds by vm.blockedIds.collectAsStateWithLifecycle()
    val likedPostIds by vm.likedPostIds.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val activeComments by vm.activeComments.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val categories by vm.remoteCategories.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val currentProfile = vm.currentProfile(remoteProfiles)
    val allProfiles = vm.mergedProfiles(remoteProfiles)
    val authorPhotos = remember(allProfiles) { allProfiles.associate { it.userId to it.photoUrl } }
    val allPosts = vm.mergedPosts(remotePosts, blockedIds)
    val allServices = vm.mergedServices(remoteServices, blockedIds)
    val allCommunity = vm.mergedCommunity(remoteCommunity)
    val allReviews = vm.mergedReviews(remoteReviews)

    val unreadNotifCount = notifications.count { !it.read }
    val unreadMessagesCount = conversations.count { vm.currentUserId in it.unreadBy }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    var selectedConvId by remember { mutableStateOf<String?>(null) }
    var reviewTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // targetUserId to interactionId

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail && subScreen == SubScreen.None && !(activeTab == MainTab.MESSAGES && selectedConvId != null)) {
                    NavigationBar(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = when (tab) {
                                MainTab.HOME -> strings.navHome
                                MainTab.SERVICES -> strings.navServices
                                MainTab.PUBLISH -> strings.navPublish
                                MainTab.MESSAGES -> strings.navMessages
                                MainTab.PROFILE -> strings.navProfile
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeTab = tab
                                    subScreen = SubScreen.None
                                },
                                icon = {
                                    if (tab == MainTab.MESSAGES && unreadMessagesCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadMessagesCount") } }) {
                                            Icon(
                                                if (selected) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                                contentDescription = label
                                            )
                                        }
                                    } else {
                                        val icon = when (tab) {
                                            MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                            MainTab.SERVICES -> if (selected) Icons.Rounded.Handshake else Icons.Outlined.Handshake
                                            MainTab.PUBLISH -> Icons.Rounded.AddCircle
                                            MainTab.MESSAGES -> if (selected) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline
                                            MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                                        }
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            modifier = if (tab == MainTab.PUBLISH) Modifier.size(30.dp) else Modifier.size(24.dp)
                                        )
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && subScreen == SubScreen.None) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = when (tab) {
                                MainTab.HOME -> strings.navHome
                                MainTab.SERVICES -> strings.navServices
                                MainTab.PUBLISH -> strings.navPublish
                                MainTab.MESSAGES -> strings.navMessages
                                MainTab.PROFILE -> strings.navProfile
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    val icon = when (tab) {
                                        MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                        MainTab.SERVICES -> if (selected) Icons.Rounded.Handshake else Icons.Outlined.Handshake
                                        MainTab.PUBLISH -> Icons.Rounded.AddCircle
                                        MainTab.MESSAGES -> if (selected) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline
                                        MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                                    }
                                    Icon(icon, contentDescription = label)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (subScreen) {
                        SubScreen.Community -> CommunityScreen(
                            items = allCommunity,
                            onBack = { subScreen = SubScreen.None }
                        )
                        SubScreen.Notifications -> NotificationsScreen(
                            notifications = notifications,
                            onMarkAllRead = { vm.markAllNotificationsRead() },
                            onBack = { subScreen = SubScreen.None }
                        )
                        SubScreen.Admin -> AdminScreen(
                            isAdmin = vm.isAdmin,
                            reports = reports,
                            posts = remotePosts,
                            servicesCount = allServices.size,
                            profiles = allProfiles,
                            categories = categories,
                            onUpdateReport = { id, status -> vm.adminUpdateReport(id, status) },
                            onModeratePost = { id, status -> vm.adminModeratePost(id, status) },
                            onToggleVerified = { uid, cur -> vm.adminToggleVerified(uid, cur) },
                            onToggleSuspended = { uid, susp -> vm.adminToggleSuspended(uid, susp) },
                            onAddCategory = { slug, fr, ar, en -> vm.adminAddCategory(slug, fr, ar, en) },
                            onBack = { subScreen = SubScreen.None }
                        )
                        SubScreen.None -> {
                            when (activeTab) {
                                MainTab.HOME -> HomeScreen(
                                    currentUser = currentProfile,
                                    posts = allPosts,
                                    authorPhotos = authorPhotos,
                                    selectedCategory = selectedCategory,
                                    likedPostIds = likedPostIds,
                                    followingIds = followingIds,
                                    activeComments = activeComments,
                                    unreadNotificationCount = unreadNotifCount,
                                    onSelectCategory = { vm.selectCategory(it) },
                                    onToggleLike = { vm.toggleLike(it) },
                                    onSharePost = { vm.sharePost(it, strings.shareSuccess) },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onOpenComments = { vm.startObservingComments(it) },
                                    onCloseComments = { vm.stopObservingComments() },
                                    onAddComment = { post, text, parentId -> vm.addComment(post, text, parentId) },
                                    onOpenCommunity = { subScreen = SubScreen.Community },
                                    onOpenNotifications = { subScreen = SubScreen.Notifications },
                                    onMessageAuthor = { authorId, authorName ->
                                        vm.startConversation(authorId, authorName) { convId ->
                                            selectedConvId = convId
                                            activeTab = MainTab.MESSAGES
                                        }
                                    },
                                    onReportPost = { postId, reason, details ->
                                        vm.submitReport("POST", postId, reason, details, strings.reportSent)
                                    },
                                    onBlockUser = { vm.toggleBlock(it, strings.blockedSuccess) }
                                )

                                MainTab.SERVICES -> ServicesScreen(
                                    currentUserId = vm.currentUserId,
                                    services = allServices,
                                    authorPhotos = authorPhotos,
                                    onContactAuthor = { srv ->
                                        vm.startConversation(
                                            otherUserId = srv.authorId,
                                            otherUserName = srv.authorName,
                                            serviceId = srv.id,
                                            serviceTitle = srv.title
                                        ) { convId ->
                                            selectedConvId = convId
                                            activeTab = MainTab.MESSAGES
                                        }
                                    },
                                    onMarkCompleted = { srv ->
                                        vm.markServiceCompleted(srv.id, strings.completedBadge)
                                    },
                                    onLeaveReview = { srv ->
                                        reviewTarget = srv.authorId to srv.id
                                    }
                                )

                                MainTab.PUBLISH -> PublishScreen(
                                    defaultCity = currentProfile.city,
                                    defaultNeighborhood = currentProfile.neighborhood,
                                    isBusy = isBusy,
                                    onPublishPost = { cat, content, city, hood, mType, mRef, lat, lng ->
                                        vm.publishPost(cat, content, city, hood, mType, mRef, lat, lng, strings.publishSuccessPost) {
                                            activeTab = MainTab.HOME
                                        }
                                    },
                                    onPublishService = { type, title, desc, cat, city, hood, avail, price, free, exchange, mRef, lat, lng ->
                                        vm.publishService(type, title, desc, cat, city, hood, avail, price, free, exchange, mRef, lat, lng, strings.publishSuccessService) {
                                            activeTab = MainTab.SERVICES
                                        }
                                    },
                                    onPublishCommunity = { type, title, desc, city, hood, date, mRef ->
                                        vm.publishCommunityItem(type, title, desc, city, hood, date, mRef, strings.publishSuccessCommunity) {
                                            subScreen = SubScreen.Community
                                        }
                                    }
                                )

                                MainTab.MESSAGES -> MessagesScreen(
                                    currentUserId = vm.currentUserId,
                                    conversations = conversations,
                                    authorPhotos = authorPhotos,
                                    activeMessages = activeMessages,
                                    blockedIds = blockedIds,
                                    selectedConversationId = selectedConvId,
                                    onSelectConversation = { selectedConvId = it },
                                    onOpenMessages = { vm.openMessages(it) },
                                    onCloseMessages = { vm.closeMessages() },
                                    onSendMessage = { conv, text, media -> vm.sendMessage(conv, text, media) },
                                    onToggleBlock = { vm.toggleBlock(it, strings.blockedSuccess) },
                                    onReportUser = { uid, reason, details ->
                                        vm.submitReport("USER", uid, reason, details, strings.reportSent)
                                    },
                                    onLeaveReview = { otherUid, convId ->
                                        reviewTarget = otherUid to convId
                                    }
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    profile = currentProfile,
                                    myPosts = allPosts.filter { it.authorId == vm.currentUserId },
                                    myServices = allServices.filter { it.authorId == vm.currentUserId },
                                    receivedReviews = allReviews.filter { it.targetUserId == vm.currentUserId },
                                    followingCount = followingIds.size,
                                    preferences = prefs,
                                    isAdmin = vm.isAdmin,
                                    onUpdateProfilePhoto = { uri ->
                                        vm.updateProfilePhoto(uri, strings.profilePhotoUpdatedMsg)
                                    },
                                    onUpdateProfile = { name, city, hood, bio, offered ->
                                        vm.updateProfile(name, city, hood, bio, offered, strings.profileUpdatedMsg) {}
                                    },
                                    onUpdatePrivacy = { loc, notif, gdpr -> vm.updatePrivacy(loc, notif, gdpr) },
                                    onExportData = {
                                        scope.launch { snackbarHostState.showSnackbar(strings.exportDataMessage) }
                                    },
                                    onDeleteAccountGdpr = {
                                        vm.deleteUserDataGdpr(strings.deleteAccountSuccess) {
                                            performSignOut(credentialManager, scope)
                                        }
                                    },
                                    onOpenAdmin = { subScreen = SubScreen.Admin },
                                    onOpenCommunity = { subScreen = SubScreen.Community },
                                    onSignOut = { performSignOut(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Verified 5-star review dialog
    if (reviewTarget != null) {
        val (targetUid, interactionId) = reviewTarget!!
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text(strings.reviewModalTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.reviewVerifiedNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        for (i in 1..5) {
                            IconButton(onClick = { rating = i }) {
                                Icon(
                                    imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$i",
                                    tint = StarGold,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(strings.reviewCommentHint) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (comment.trim().length >= 3) {
                        vm.submitReview(targetUid, interactionId, rating, comment, strings.reviewSavedMsg) {
                            reviewTarget = null
                        }
                    }
                }) { Text(strings.submitReviewBtn) }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text(strings.cancelBtn) }
            }
        )
    }
}
