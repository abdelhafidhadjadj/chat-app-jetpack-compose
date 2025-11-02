package com.example.chatapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.chatapp.data.local.UserPreferences
import com.example.chatapp.data.model.Room
import com.example.chatapp.data.model.User
import com.example.chatapp.ui.screens.ChatScreen
import com.example.chatapp.ui.screens.LoginScreen
import com.example.chatapp.ui.screens.RoomDetailsScreen
import com.example.chatapp.ui.screens.RoomListScreen
import com.example.chatapp.ui.theme.ChatAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChatAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ChatAppNavigation()
                }
            }
        }
    }
}

@Composable
fun ChatAppNavigation() {
    val navController = rememberNavController()
    var currentUser by remember { mutableStateOf<User?>(null) }
    val coroutineScope = rememberCoroutineScope()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { user ->
                    currentUser = user
                    navController.navigate("rooms") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("rooms") {
            currentUser?.let { user ->
                RoomListScreen(
                    user = user,
                    onRoomSelected = { room ->
                        navController.navigate("room_details/${room.id}/${room.name}")
                    },
                    onLogout = {
                        // Déconnexion
                        coroutineScope.launch {
                            val userPreferences = UserPreferences(navController.context)
                            userPreferences.clearUser()
                            currentUser = null
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        composable(
            route = "room_details/{roomId}/{roomName}",
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType },
                navArgument("roomName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            currentUser?.let { user ->
                val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
                val roomName = backStackEntry.arguments?.getString("roomName") ?: ""

                RoomDetailsScreen(
                    room = Room(id = roomId, name = roomName),
                    userId = user.id,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onJoinSuccess = {
                        navController.navigate("chat/$roomId/$roomName") {
                            popUpTo("room_details/$roomId/$roomName") { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(
            route = "chat/{roomId}/{roomName}",
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType },
                navArgument("roomName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            currentUser?.let { user ->
                val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
                val roomName = backStackEntry.arguments?.getString("roomName") ?: ""

                ChatScreen(
                    room = Room(id = roomId, name = roomName),
                    userId = user.id,
                    username = user.username,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}