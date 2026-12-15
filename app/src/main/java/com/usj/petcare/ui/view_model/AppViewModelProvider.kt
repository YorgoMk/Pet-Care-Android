package com.usj.petcare.ui.view_model

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.usj.petcare.PetCareApplication

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            PetListViewModel(
                petCareApplication().container.petRepository
            )
        }

        initializer {
            PetDetailViewModel(
                createSavedStateHandle(),
                petCareApplication().container.petRepository,
                petCareApplication().container.careTaskRepository
            )
        }

        initializer {
            PetFormViewModel(
                createSavedStateHandle(),
                petCareApplication().container.petRepository
            )
        }

        initializer {
            CareTaskFormViewModel(
                createSavedStateHandle(),
                petCareApplication().container.careTaskRepository,
                reminderSettings = petCareApplication().container.reminderSettings
            )
        }

        initializer {
            TodayViewModel(
                petCareApplication().container.petRepository,
                petCareApplication().container.careTaskRepository,
                petCareApplication().container.careLogRepository
            )
        }

        initializer {
            CareHistoryViewModel(
                petCareApplication().container.petRepository,
                petCareApplication().container.careLogRepository
            )
        }

        initializer {
            SettingsViewModel(
                petCareApplication().container.reminderSettings,
                petCareApplication().container.reminderSync
            )
        }

        initializer {
            BreedViewModel(
                petCareApplication().container.breedRepository
            )
        }
    }
}

fun CreationExtras.petCareApplication(): PetCareApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
            as PetCareApplication
