package com.example.notebook.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.notebook.ui.editor.ContinuousEditorScreen
import com.example.notebook.ui.home.HomeScreen
import com.example.notebook.ui.search.SearchScreen

@Composable
fun NotebookApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onOpenNote = { noteId ->
                    navController.navigate("editor/$noteId")
                },
                onOpenSearch = {
                    navController.navigate("search")
                }
            )
        }

        composable("search") {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenNote = { noteId ->
                    navController.navigate("editor/$noteId")
                }
            )
        }

        composable(
            route = "editor/{noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId").orEmpty()
            ContinuousEditorScreen(
                noteId = noteId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
