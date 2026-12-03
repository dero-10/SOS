package com.sos.studentonstudy.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sos.studentonstudy.ui.BottomItem
import com.sos.studentonstudy.ui.SosBackground
import com.sos.studentonstudy.ui.SosBottomBar
import com.sos.studentonstudy.ui.answer.AnswerAcceptedScreen
import com.sos.studentonstudy.ui.answer.AnswerAcceptedViewModel
import com.sos.studentonstudy.ui.answer.AnswerFormScreen
import com.sos.studentonstudy.ui.answer.AnswerFormViewModel
import com.sos.studentonstudy.ui.answer.ReviewAnswerScreen
import com.sos.studentonstudy.ui.answer.ReviewAnswerViewModel
import com.sos.studentonstudy.ui.auth.LoginScreen
import com.sos.studentonstudy.ui.balance.BalanceScreen
import com.sos.studentonstudy.ui.auth.RegisterScreen
import com.sos.studentonstudy.ui.chat.ChatDetailScreen
import com.sos.studentonstudy.ui.chat.ChatDetailViewModel
import com.sos.studentonstudy.ui.chat.ChatListScreen
import com.sos.studentonstudy.ui.dashboard.DashboardScreen
import com.sos.studentonstudy.ui.explore.ExploreScreen
import com.sos.studentonstudy.ui.helper.HelperProfileScreen
import com.sos.studentonstudy.ui.history.HistoryScreen
import com.sos.studentonstudy.ui.helper.HelperProfileViewModel
import com.sos.studentonstudy.ui.profile.ProfileScreen
import com.sos.studentonstudy.ui.recent.RecentScreen
import com.sos.studentonstudy.ui.request.RequestDetailScreen
import com.sos.studentonstudy.ui.request.RequestDetailViewModel
import com.sos.studentonstudy.ui.request.RequestFormScreen
import com.sos.studentonstudy.ui.request.RequestFormViewModel

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CHAT = "chat"
    const val RECENT = "recent"
    const val PROFILE = "profile"
    const val REQUEST_FORM = "request_form?${RequestFormViewModel.REQUEST_ID_ARG}={${RequestFormViewModel.REQUEST_ID_ARG}}" +
        "&${RequestFormViewModel.HELPER_ID_ARG}={${RequestFormViewModel.HELPER_ID_ARG}}"
    const val CHAT_DETAIL = "chat/{${ChatDetailViewModel.HELPER_ID_ARG}}"
    const val REQUEST_DETAIL = "request_detail/{${RequestDetailViewModel.REQUEST_ID_ARG}}"
    const val HELPER_PROFILE = "helper_profile/{${HelperProfileViewModel.HELPER_ID_ARG}}"
    const val ANSWER_FORM = "answer_form?${AnswerFormViewModel.REQUEST_ID_ARG}={${AnswerFormViewModel.REQUEST_ID_ARG}}" +
        "&${AnswerFormViewModel.ANSWER_ID_ARG}={${AnswerFormViewModel.ANSWER_ID_ARG}}"
    const val REVIEW_ANSWER = "review_answer/{${ReviewAnswerViewModel.ANSWER_ID_ARG}}"
    const val ANSWER_ACCEPTED = "answer_accepted/{${AnswerAcceptedViewModel.ANSWER_ID_ARG}}"
    const val BALANCE = "balance"
    const val HISTORY = "history"

    fun requestForm(requestId: Long = RequestFormViewModel.NEW_REQUEST_ID, helperId: Long = RequestFormViewModel.NO_HELPER) =
        "request_form?${RequestFormViewModel.REQUEST_ID_ARG}=$requestId&${RequestFormViewModel.HELPER_ID_ARG}=$helperId"

    fun chatDetail(helperId: Long) = "chat/$helperId"

    fun requestDetail(requestId: Long) = "request_detail/$requestId"

    fun helperProfile(helperId: Long) = "helper_profile/$helperId"

    /** Answer form: pass [requestId] to answer a request, or [answerId] to revise an answer. */
    fun answerForm(requestId: Long = AnswerFormViewModel.NONE, answerId: Long = AnswerFormViewModel.NONE) =
        "answer_form?${AnswerFormViewModel.REQUEST_ID_ARG}=$requestId&${AnswerFormViewModel.ANSWER_ID_ARG}=$answerId"

    fun reviewAnswer(answerId: Long) = "review_answer/$answerId"

    fun answerAccepted(answerId: Long) = "answer_accepted/$answerId"
}

private data class TopLevelDestination(val route: String, val label: String, val icon: ImageVector)

// Same order as the Figma bottom bar.
private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "Home", Icons.Outlined.Home),
    TopLevelDestination(Routes.EXPLORE, "Explore", Icons.Outlined.Explore),
    TopLevelDestination(Routes.CHAT, "Chat", Icons.Outlined.Chat),
    TopLevelDestination(Routes.RECENT, "Recent", Icons.Outlined.Schedule),
    TopLevelDestination(Routes.PROFILE, "Profile", Icons.Outlined.Person)
)

@Composable
fun SosNavHost(isLoggedIn: Boolean, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = topLevelDestinations.any { it.route == currentRoute }

    Scaffold(
        containerColor = SosBackground,
        bottomBar = {
            if (showBottomBar) {
                SosBottomBar {
                    topLevelDestinations.forEach { destination ->
                        BottomItem(destination.label, destination.icon, currentRoute == destination.route) {
                            navController.navigateToTopLevel(destination.route)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            NavHost(
                navController = navController,
                startDestination = if (isLoggedIn) Routes.HOME else Routes.LOGIN,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()
            ) {
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onLoggedIn = { navController.enterApp() },
                        onRegister = { navController.navigate(Routes.REGISTER) { launchSingleTop = true } }
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onRegistered = { navController.enterApp() },
                        onLogin = { navController.popBackStack() }
                    )
                }
                composable(Routes.HOME) {
                    DashboardScreen(
                        onAddRequest = { navController.navigate(Routes.requestForm()) },
                        onOpenRequest = { navController.navigate(Routes.requestDetail(it)) },
                        onSeeAll = { navController.navigateToTopLevel(Routes.EXPLORE) }
                    )
                }
                composable(Routes.EXPLORE) {
                    ExploreScreen(
                        onAddRequest = { navController.navigate(Routes.requestForm()) },
                        onOpenRequest = { navController.navigate(Routes.requestDetail(it)) },
                        onOpenHelper = { navController.navigate(Routes.helperProfile(it)) }
                    )
                }
                composable(
                    Routes.REQUEST_DETAIL,
                    arguments = listOf(navArgument(RequestDetailViewModel.REQUEST_ID_ARG) { type = NavType.LongType })
                ) { entry ->
                    RequestDetailScreen(
                        onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.requestForm(it)) },
                        onAnswer = { navController.navigate(Routes.answerForm(requestId = it)) },
                        onReviewAnswer = { navController.navigate(Routes.reviewAnswer(it)) },
                        onReviseAnswer = { navController.navigate(Routes.answerForm(answerId = it)) },
                        onAnswerAccepted = { navController.navigate(Routes.answerAccepted(it)) }
                    )
                }
                composable(
                    Routes.ANSWER_FORM,
                    arguments = listOf(
                        navArgument(AnswerFormViewModel.REQUEST_ID_ARG) {
                            type = NavType.LongType
                            defaultValue = AnswerFormViewModel.NONE
                        },
                        navArgument(AnswerFormViewModel.ANSWER_ID_ARG) {
                            type = NavType.LongType
                            defaultValue = AnswerFormViewModel.NONE
                        }
                    )
                ) { entry ->
                    AnswerFormScreen(onDone = { if (navController.currentBackStackEntry == entry) navController.popBackStack() })
                }
                composable(
                    Routes.REVIEW_ANSWER,
                    arguments = listOf(navArgument(ReviewAnswerViewModel.ANSWER_ID_ARG) { type = NavType.LongType })
                ) { entry ->
                    ReviewAnswerScreen(onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() })
                }
                composable(
                    Routes.ANSWER_ACCEPTED,
                    arguments = listOf(navArgument(AnswerAcceptedViewModel.ANSWER_ID_ARG) { type = NavType.LongType })
                ) { entry ->
                    AnswerAcceptedScreen(
                        onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                        onViewWallet = { navController.navigate(Routes.BALANCE) },
                        onHome = { navController.navigateToTopLevel(Routes.HOME) }
                    )
                }
                composable(Routes.BALANCE) { entry ->
                    BalanceScreen(onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() })
                }
                composable(Routes.HISTORY) { entry ->
                    HistoryScreen(
                        onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                        onOpenRequest = { navController.navigate(Routes.requestDetail(it)) },
                        onReviseAnswer = { navController.navigate(Routes.answerForm(answerId = it)) },
                        onAnswerAccepted = { navController.navigate(Routes.answerAccepted(it)) }
                    )
                }
                composable(
                    Routes.HELPER_PROFILE,
                    arguments = listOf(navArgument(HelperProfileViewModel.HELPER_ID_ARG) { type = NavType.LongType })
                ) { entry ->
                    HelperProfileScreen(
                        onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                        onChatHelper = { navController.navigate(Routes.requestForm(helperId = it)) }
                    )
                }
                composable(
                    Routes.REQUEST_FORM,
                    arguments = listOf(
                        navArgument(RequestFormViewModel.REQUEST_ID_ARG) {
                            type = NavType.LongType
                            defaultValue = RequestFormViewModel.NEW_REQUEST_ID
                        },
                        navArgument(RequestFormViewModel.HELPER_ID_ARG) {
                            type = NavType.LongType
                            defaultValue = RequestFormViewModel.NO_HELPER
                        }
                    )
                ) { entry ->
                    RequestFormScreen(
                        onDone = {
                            // Guard against a double pop when save and back fire together.
                            if (navController.currentBackStackEntry == entry) navController.popBackStack()
                        },
                        onSent = { helperId ->
                            // The form is replaced by the chat, so Back from the chat returns to the helper profile.
                            navController.navigate(Routes.chatDetail(helperId)) {
                                popUpTo(Routes.REQUEST_FORM) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.CHAT) {
                    ChatListScreen(onOpenChat = { navController.navigate(Routes.chatDetail(it)) })
                }
                composable(
                    Routes.CHAT_DETAIL,
                    arguments = listOf(navArgument(ChatDetailViewModel.HELPER_ID_ARG) { type = NavType.LongType })
                ) { entry ->
                    ChatDetailScreen(onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() })
                }
                composable(Routes.RECENT) {
                    RecentScreen(onOpenRequest = { navController.navigate(Routes.requestDetail(it)) })
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onLoggedOut = { navController.leaveApp() },
                        onOpenBalance = { navController.navigate(Routes.BALANCE) },
                        onOpenHistory = { navController.navigate(Routes.HISTORY) }
                    )
                }
            }
        }
    }
}

/** Switches bottom-bar tabs, keeping Home as the root and saving each tab's state. */
private fun NavHostController.navigateToTopLevel(route: String) = navigate(route) {
    popUpTo(Routes.HOME) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** After login/register: Home becomes the root so Back exits the app instead of returning to Login. */
private fun NavHostController.enterApp() = navigate(Routes.HOME) {
    popUpTo(graph.id) { inclusive = true }
}

/** After logout: clear the whole back stack so Back cannot reopen private screens. */
private fun NavHostController.leaveApp() = navigate(Routes.LOGIN) {
    popUpTo(graph.id) { inclusive = true }
}
