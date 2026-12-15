package com.usj.petcare.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.usj.petcare.ui.breeds.BreedGuideRoute
import com.usj.petcare.ui.pets.PetDetailRoute
import com.usj.petcare.ui.pets.PetFormRoute
import com.usj.petcare.ui.pets.PetListRoute
import com.usj.petcare.ui.settings.SettingsRoute
import com.usj.petcare.ui.tasks.CareTaskFormRoute
import com.usj.petcare.ui.today.CareHistoryRoute
import com.usj.petcare.ui.today.TodayRoute

object PetCareDestinations {
    const val PET_ID_ARG = "petId"
    const val TASK_ID_ARG = "taskId"

    const val PET_LIST = "pets"
    const val PET_ADD = "pets/add"
    const val PET_DETAIL = "pets/{$PET_ID_ARG}"
    const val PET_EDIT = "pets/{$PET_ID_ARG}/edit"
    const val BREED_GUIDE = "breed-guide"
    const val TODAY = "today"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val TASK_ADD = "pets/{$PET_ID_ARG}/tasks/add"
    const val TASK_EDIT = "pets/{$PET_ID_ARG}/tasks/{$TASK_ID_ARG}"

    fun petDetail(petId: Long) = "pets/$petId"

    fun petEdit(petId: Long) = "pets/$petId/edit"

    fun taskAdd(petId: Long) = "pets/$petId/tasks/add"

    fun taskEdit(petId: Long, taskId: Long) = "pets/$petId/tasks/$taskId"
}

@Composable
fun PetCareNavHost(navController: NavHostController, openToday: Boolean = false) {
    val petIdArgument = listOf(
        navArgument(PetCareDestinations.PET_ID_ARG) {
            type = NavType.LongType
        }
    )

    NavHost(
        navController = navController,
        startDestination = PetCareDestinations.PET_LIST
    ) {
        composable(PetCareDestinations.PET_LIST) {
            PetListRoute(
                onAddPet = {
                    navController.navigate(PetCareDestinations.PET_ADD)
                },
                onOpenPet = { petId ->
                    navController.navigate(
                        PetCareDestinations.petDetail(petId)
                    )
                },
                onOpenBreedGuide = {
                    navController.navigate(PetCareDestinations.BREED_GUIDE)
                },
                onOpenToday = {
                    navController.navigate(PetCareDestinations.TODAY)
                },
                onOpenSettings = {
                    navController.navigate(PetCareDestinations.SETTINGS)
                }
            )
        }

        composable(PetCareDestinations.SETTINGS) {
            SettingsRoute(onBack = { navController.popBackStack() })
        }

        composable(PetCareDestinations.TODAY) {
            TodayRoute(
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(PetCareDestinations.HISTORY) }
            )
        }

        composable(PetCareDestinations.HISTORY) {
            CareHistoryRoute(onBack = { navController.popBackStack() })
        }

        composable(PetCareDestinations.BREED_GUIDE) {
            BreedGuideRoute(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(PetCareDestinations.PET_ADD) {
            PetFormRoute(
                onBack = {
                    navController.popBackStack()
                },
                onSaved = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            PetCareDestinations.PET_DETAIL,
            arguments = petIdArgument
        ) { entry ->

            val petId = entry.arguments?.getLong(
                PetCareDestinations.PET_ID_ARG
            ) ?: 0L

            PetDetailRoute(
                onBack = {
                    navController.popBackStack()
                },
                onEdit = {
                    navController.navigate(
                        PetCareDestinations.petEdit(petId)
                    )
                },
                onAddTask = {
                    navController.navigate(PetCareDestinations.taskAdd(petId))
                },
                onOpenTask = { taskId ->
                    navController.navigate(PetCareDestinations.taskEdit(petId, taskId))
                }
            )
        }

        composable(
            PetCareDestinations.TASK_ADD,
            arguments = petIdArgument
        ) {
            CareTaskFormRoute(
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        composable(
            PetCareDestinations.TASK_EDIT,
            arguments = petIdArgument + navArgument(PetCareDestinations.TASK_ID_ARG) {
                type = NavType.LongType
            }
        ) {
            CareTaskFormRoute(
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        composable(
            PetCareDestinations.PET_EDIT,
            arguments = petIdArgument
        ) {
            PetFormRoute(
                onBack = {
                    navController.popBackStack()
                },
                onSaved = {
                    navController.popBackStack()
                }
            )
        }
    }

    // Opened from a reminder notification: show Today's care on top of "My pets".
    LaunchedEffect(openToday) {
        if (openToday) navController.navigate(PetCareDestinations.TODAY)
    }
}
