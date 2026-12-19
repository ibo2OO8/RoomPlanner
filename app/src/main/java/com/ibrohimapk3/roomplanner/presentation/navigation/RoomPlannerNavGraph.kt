package com.ibrohimapk3.roomplanner.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ibrohimapk3.roomplanner.AppContainer
import com.ibrohimapk3.roomplanner.presentation.create_room.CreateRoomScreen
import com.ibrohimapk3.roomplanner.presentation.create_room.CreateRoomViewModel
import com.ibrohimapk3.roomplanner.presentation.home.HomeScreen
import com.ibrohimapk3.roomplanner.presentation.home.HomeViewModel
import com.ibrohimapk3.roomplanner.presentation.room_editor.RoomEditorScreen
import com.ibrohimapk3.roomplanner.presentation.room_editor.RoomEditorViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object CreateRoomRoute

@Serializable
data class RoomEditorRoute(val roomId: String)

@Composable
fun RoomPlannerNavGraph(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val lastActiveRoomId = remember { container.lastOpenedProjectStore.getLastActiveRoomId() }

    LaunchedEffect(lastActiveRoomId) {
        if (!lastActiveRoomId.isNullOrBlank()) {
            val exists = container.roomRepository.getRoom(lastActiveRoomId) != null
            if (exists) {
                navController.navigate(RoomEditorRoute(lastActiveRoomId))
            } else {
                container.lastOpenedProjectStore.setLastActiveRoomId(null)
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier
    ) {
        composable<HomeRoute> {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(container.roomRepository)
            )
            HomeScreen(
                viewModel = homeViewModel,
                onCreateRoomClick = { navController.navigate(CreateRoomRoute) },
                onOpenRoomClick = { roomId -> navController.navigate(RoomEditorRoute(roomId)) }
            )
        }

        composable<CreateRoomRoute> {
            val createRoomViewModel: CreateRoomViewModel = viewModel(
                factory = CreateRoomViewModel.factory(container.roomRepository)
            )
            CreateRoomScreen(
                viewModel = createRoomViewModel,
                onNavigateBack = { navController.popBackStack() },
                onRoomCreated = { newRoomId ->
                    navController.navigate(RoomEditorRoute(newRoomId)) {
                        popUpTo(CreateRoomRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<RoomEditorRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RoomEditorRoute>()
            val editorViewModel: RoomEditorViewModel = viewModel(
                key = "editor_${route.roomId}",
                factory = RoomEditorViewModel.factory(
                    roomId = route.roomId,
                    repository = container.roomRepository,
                    lastOpenedStore = container.lastOpenedProjectStore,
                    layoutPlanner = container.layoutPlanner
                )
            )
            RoomEditorScreen(
                viewModel = editorViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack(HomeRoute, inclusive = false)) {
                        navController.navigate(HomeRoute) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}
