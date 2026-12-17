package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.CampusAiRepository
import com.example.data.local.SessionStore
import com.example.data.model.UserRole
import com.example.data.repository.CampusRepository
import com.example.ui.admin.AdminPortalScreen
import com.example.ui.admin.AdminViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.landing.LandingScreen
import com.example.ui.staff.StaffPortalScreen
import com.example.ui.staff.StaffViewModel
import com.example.ui.student.StudentPortalScreen
import com.example.ui.student.StudentViewModel
import com.example.ui.theme.CampusPulseTheme
import com.example.ui.theme.SlateBackground
import kotlinx.coroutines.launch

const val ROUTE_LANDING = "landing"
const val ROUTE_AUTH = "auth"
const val ROUTE_STUDENT = "student_portal"
const val ROUTE_ADMIN = "admin_portal"
const val ROUTE_STAFF = "staff_portal"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val sessionStore = SessionStore(applicationContext)
        val repository = CampusRepository(sessionStore)
        val aiRepository = CampusAiRepository()

        setContent {
            CampusPulseTheme {
                Surface(
                    color = SlateBackground,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CampusPulseApp(
                        repository = repository,
                        aiRepository = aiRepository
                    )
                }
            }
        }
    }
}

@Composable
private fun CampusPulseApp(
    repository: CampusRepository,
    aiRepository: CampusAiRepository
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val session by repository.sessionFlow.collectAsStateWithLifecycle(initialValue = null)

    val authViewModel: AuthViewModel = viewModel(
        factory = remember {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AuthViewModel(repository) as T
            }
        }
    )

    // Auto-navigate to the user's role portal if a persisted Supabase session exists on launch
    LaunchedEffect(session) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        val activeSession = session
        if (activeSession != null && (currentRoute == null || currentRoute == ROUTE_LANDING)) {
            val target = routeForRole(activeSession.role)
            navController.navigate(target) {
                popUpTo(ROUTE_LANDING) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_LANDING
    ) {
        composable(ROUTE_LANDING) {
            LandingScreen(
                onGetStarted = { role ->
                    authViewModel.setInitialMode(role = role, register = true)
                    navController.navigate(ROUTE_AUTH)
                },
                onLoginClick = { role ->
                    authViewModel.setInitialMode(role = role, register = false)
                    navController.navigate(ROUTE_AUTH)
                }
            )
        }

        composable(ROUTE_AUTH) {
            AuthScreen(
                viewModel = authViewModel,
                onBackToLanding = {
                    if (!navController.popBackStack()) {
                        navController.navigate(ROUTE_LANDING) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onAuthenticated = { userSession, _ ->
                    val target = routeForRole(userSession.role)
                    navController.navigate(target) {
                        popUpTo(ROUTE_LANDING) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_STUDENT) {
            val activeSession = session
            if (activeSession == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(ROUTE_LANDING) { popUpTo(0) { inclusive = true } }
                }
            } else {
                val studentViewModel: StudentViewModel = viewModel(
                    key = "student_${activeSession.userId}",
                    factory = remember(activeSession.userId) {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                StudentViewModel(repository, aiRepository) as T
                        }
                    }
                )
                StudentPortalScreen(
                    session = activeSession,
                    viewModel = studentViewModel,
                    onSignOut = {
                        scope.launch {
                            repository.signOut()
                            navController.navigate(ROUTE_LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        composable(ROUTE_ADMIN) {
            val activeSession = session
            if (activeSession == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(ROUTE_LANDING) { popUpTo(0) { inclusive = true } }
                }
            } else {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_${activeSession.userId}",
                    factory = remember(activeSession.userId) {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                AdminViewModel(repository, aiRepository) as T
                        }
                    }
                )
                AdminPortalScreen(
                    session = activeSession,
                    viewModel = adminViewModel,
                    onSignOut = {
                        scope.launch {
                            repository.signOut()
                            navController.navigate(ROUTE_LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        composable(ROUTE_STAFF) {
            val activeSession = session
            if (activeSession == null) {
                LaunchedEffect(Unit) {
                    navController.navigate(ROUTE_LANDING) { popUpTo(0) { inclusive = true } }
                }
            } else {
                val staffViewModel: StaffViewModel = viewModel(
                    key = "staff_${activeSession.userId}",
                    factory = remember(activeSession.userId) {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                StaffViewModel(repository) as T
                        }
                    }
                )
                StaffPortalScreen(
                    session = activeSession,
                    viewModel = staffViewModel,
                    onSignOut = {
                        scope.launch {
                            repository.signOut()
                            navController.navigate(ROUTE_LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun routeForRole(role: UserRole): String = when (role) {
    UserRole.STUDENT -> ROUTE_STUDENT
    UserRole.ADMIN -> ROUTE_ADMIN
    UserRole.STAFF -> ROUTE_STAFF
}
