package com.example.tasks.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tasks.ui.detail.TaskDetailScreen
import com.example.tasks.ui.detail.TaskDetailViewModel
import com.example.tasks.ui.editor.TaskEditorScreen
import com.example.tasks.ui.editor.TaskEditorViewModel
import com.example.tasks.ui.list.TaskListScreen
import com.example.tasks.ui.list.TaskListViewModel

private object Routes {
    const val LIST = "tasks"
    const val DETAIL = "task/{taskId}"
    const val NEW_TASK = "new-task/{date}"
    const val EDIT_TASK = "edit-task/{taskId}"
}

@Composable
fun TasksApp() {
    val navController = rememberNavController()
    Surface(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.LIST
        ) {
            composable(Routes.LIST) {
                TaskListScreen(
                    viewModel = viewModel(factory = TaskListViewModel.Factory),
                    onAddTask = { date ->
                        navController.navigate("new-task/${date.toEpochDay()}")
                    },
                    onTaskClick = { taskId ->
                        navController.navigate("task/$taskId")
                    }
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType })
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: 0L
                TaskDetailScreen(
                    viewModel = viewModel(
                        key = "task-detail-$taskId",
                        factory = TaskDetailViewModel.factory(taskId)
                    ),
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("edit-task/$taskId") }
                )
            }
            composable(
                route = Routes.NEW_TASK,
                arguments = listOf(navArgument("date") { type = NavType.LongType })
            ) { entry ->
                val dateEpochDay = entry.arguments?.getLong("date") ?: 0L
                TaskEditorScreen(
                    viewModel = viewModel(
                        key = "task-new-$dateEpochDay",
                        factory = TaskEditorViewModel.factory(null, dateEpochDay)
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Routes.EDIT_TASK,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType })
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: 0L
                TaskEditorScreen(
                    viewModel = viewModel(
                        key = "task-edit-$taskId",
                        factory = TaskEditorViewModel.factory(taskId, 0L)
                    ),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
