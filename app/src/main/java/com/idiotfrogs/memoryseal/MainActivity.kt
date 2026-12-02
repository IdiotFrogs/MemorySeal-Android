package com.idiotfrogs.memoryseal

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultPopTransitionSpec
import com.idiotfrogs.auth.login.LoginRoute
import com.idiotfrogs.auth.signup.SignUpRoute
import com.idiotfrogs.analytics.AnalyticsTracker
import com.idiotfrogs.create.CreateRoute
import com.idiotfrogs.designsystem.theme.MSTheme
import com.idiotfrogs.detail.DetailRoute
import com.idiotfrogs.friend.FriendRoute
import com.idiotfrogs.home.detail.HomeDetailRoute
import com.idiotfrogs.home.component.BottomMenu
import com.idiotfrogs.home.home.HomeRoute
import com.idiotfrogs.management.ManagementRoute
import com.idiotfrogs.memory.MemoryRoute
import com.idiotfrogs.message.MessageRoute
import com.idiotfrogs.navigation.LocalComposeMSNavigator
import com.idiotfrogs.navigation.MSNavigatorImpl
import com.idiotfrogs.navigation.HomeDetailType
import com.idiotfrogs.navigation.Routes
import com.idiotfrogs.open.OpenRoute
import com.idiotfrogs.preview.PreviewRoute
import com.idiotfrogs.profile.editprofile.EditProfileRoute
import com.idiotfrogs.profile.profile.ProfileRoute
import com.idiotfrogs.splash.SplashRoute
import com.idiotfrogs.tutorial.TutorialRoute
import com.idiotfrogs.watering.WateringDetailRoute
import com.idiotfrogs.watering.WateringRoute
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var analyticsTracker: AnalyticsTracker
    private val mainViewModel by viewModels<MainViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handlePush(intent)
        handleAppLink(intent)
        mainViewModel.collectAppSideEffect()
        setContent {
            MSTheme {
                val backStack = rememberNavBackStack(Routes.Splash)
                val navigator = remember(backStack) { MSNavigatorImpl(backStack) }
                val currentRoute = backStack.lastOrNull() as? Routes
                var homeTab by remember { mutableStateOf(BottomMenu.HOME) }
                val screenName = currentRoute?.analyticsScreenName(homeTab)

                LaunchedEffect(currentRoute, screenName) {
                    screenName?.let(analyticsTracker::visitedScreen)
                }
                val pendingInviteCapsuleId by mainViewModel.pendingInviteCapsuleId.collectAsState()
                val isAuthenticatedRoute =
                    currentRoute != null &&
                        currentRoute !is Routes.Splash &&
                        currentRoute !is Routes.Login &&
                        currentRoute !is Routes.SignUp &&
                        currentRoute !is Routes.Tutorial

                LaunchedEffect(Unit) {
                    mainViewModel.event.collect { sideEffect ->
                        when(sideEffect) {
                            MainEvent.NavigateToLogin -> {
                                backStack.clear()
                                navigator.navigate(Routes.Login)
                            }
                            is MainEvent.ShowToast -> {
                                Toast.makeText(
                                    this@MainActivity,
                                    sideEffect.message,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }

                LaunchedEffect(isAuthenticatedRoute, pendingInviteCapsuleId) {
                    if (isAuthenticatedRoute && pendingInviteCapsuleId != null) {
                        mainViewModel.joinPendingInvite()
                    }
                }

                if (isAuthenticatedRoute) {
                    LaunchedEffect(Unit) {
                        mainViewModel.navigationEvent.collect { event ->
                            when (event) {
                                is MainNavigationEvent.NavigateToFriend -> {
                                    navigator.navigate(Routes.Friend(event.capsuleId))
                                }
                                is MainNavigationEvent.NavigateToDetail -> {
                                    navigator.navigate(Routes.Detail(event.capsuleId))
                                    event.toastMessage?.let { message ->
                                        Toast.makeText(
                                            this@MainActivity,
                                            message,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                                is MainNavigationEvent.NavigateToMemory -> {
                                    navigator.navigate(Routes.Memory(event.capsuleId))
                                }
                            }
                        }
                    }
                }

                CompositionLocalProvider(
                    LocalComposeMSNavigator provides navigator
                ) {
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                    ) { _ ->
                        NavDisplay(
                            backStack = backStack,
                            predictivePopTransitionSpec = { _ -> defaultPopTransitionSpec<NavKey>().invoke(this) },
                            entryDecorators = listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator()
                            ),
                            entryProvider = entryProvider {
                                entry<Routes.Splash> { SplashRoute() }
                                entry<Routes.Login> { LoginRoute() }
                                entry<Routes.SignUp> { SignUpRoute() }
                                entry<Routes.Tutorial> { TutorialRoute() }
                                entry<Routes.Home> {
                                    HomeRoute(
                                        selectedMenu = homeTab,
                                        onSelectChange = { homeTab = it },
                                    )
                                }
                                entry<Routes.HomeDetail> { HomeDetailRoute(it.homeDetailType) }
                                entry<Routes.Create> { CreateRoute() }
                                entry<Routes.Profile> { ProfileRoute() }
                                entry<Routes.EditProfile> { EditProfileRoute() }
                                entry<Routes.Detail> { DetailRoute(capsuleId = it.id) }
                                entry<Routes.Message> { MessageRoute(capsuleId = it.id) }
                                entry<Routes.Preview> { PreviewRoute(capsuleId = it.id) }
                                entry<Routes.Memory> { MemoryRoute(capsuleId = it.id) }
                                entry<Routes.Friend> { FriendRoute(it.id) }
                                entry<Routes.Management> {
                                    ManagementRoute(
                                        capsuleId = it.id,
                                        capsuleTitle = it.title,
                                    )
                                }
                                entry<Routes.Watering> { WateringRoute(capsuleId = it.id) }
                                entry<Routes.WateringDetail> { WateringDetailRoute(capsuleId = it.id) }
                                entry<Routes.Open> { OpenRoute(capsuleId = it.id) }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            mainViewModel.onLauncherEntry()
        }
        handlePush(intent)
        handleAppLink(intent)
    }

    private fun handlePush(intent: Intent?) {
        mainViewModel.onPushReceived(
            action = intent?.getStringExtra("action"),
            capsuleId = intent?.getStringExtra("capsuleId"),
        )

        intent?.removeExtra("action")
        intent?.removeExtra("capsuleId")
    }

    private fun handleAppLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return

        val uri = intent.data ?: return
        mainViewModel.onAppLinkReceived(uri)
        intent.data = null
    }
}

private fun Routes.analyticsScreenName(homeTab: BottomMenu): String = when (this) {
    Routes.Splash -> "Splash"
    Routes.Login -> "Login"
    Routes.SignUp -> "SignUp"
    Routes.Tutorial -> "Tutorial"
    Routes.Home -> if (homeTab == BottomMenu.HOME) "Home" else "OpenedTicketList"
    is Routes.HomeDetail -> when (homeDetailType) {
        HomeDetailType.BEFORE_BURIED -> "TicketList"
        HomeDetailType.BURIED -> "BuriedTicketList"
    }
    Routes.Create -> "CreateTicket"
    Routes.Profile -> "Profile"
    Routes.EditProfile -> "EditProfile"
    is Routes.Friend -> "Friend"
    is Routes.Detail -> "TicketDetail"
    is Routes.Message -> "Message"
    is Routes.Management -> "Management"
    is Routes.Preview -> "Preview"
    is Routes.Memory -> "Memory"
    is Routes.Watering -> "Watering"
    is Routes.WateringDetail -> "WateringDetail"
    is Routes.Open -> "TicketOpen"
}
