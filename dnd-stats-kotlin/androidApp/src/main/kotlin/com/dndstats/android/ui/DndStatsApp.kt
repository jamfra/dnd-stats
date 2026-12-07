package com.dndstats.android.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dndstats.android.AppContainer
import com.dndstats.android.ui.characterform.CharacterFormScreen
import com.dndstats.android.ui.characterform.CharacterFormViewModel
import com.dndstats.android.ui.characterlist.CharacterListScreen
import com.dndstats.android.ui.characterlist.CharacterListViewModel
import com.dndstats.android.ui.charactersheet.CharacterSheetScreen
import com.dndstats.android.ui.charactersheet.CharacterSheetViewModel
import com.dndstats.android.ui.charactersheet.SheetFormProviders
import com.dndstats.android.ui.featureform.FeatureFormViewModel
import com.dndstats.android.ui.hitpoints.HitPointFormViewModel
import com.dndstats.android.ui.itemform.ItemFormViewModel
import com.dndstats.android.ui.rest.RestFormViewModel
import com.dndstats.android.ui.weaponform.WeaponFormViewModel
import kotlin.uuid.Uuid

private object Routes {
    const val CHARACTER_LIST = "characters"
    const val CHARACTER_SHEET = "characters/{id}"
    const val CHARACTER_CREATE = "characters/new"
    const val CHARACTER_EDIT = "characters/{id}/edit"

    fun characterSheet(id: Uuid) = "characters/$id"
    fun characterEdit(id: Uuid) = "characters/$id/edit"
}

private const val ID_ARG = "id"

@Composable
fun DndStatsApp(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.CHARACTER_LIST) {
        characterListDestination(container, navController)
        characterSheetDestination(container, navController)
        characterCreateDestination(container, navController)
        characterEditDestination(container, navController)
    }
}

private fun NavGraphBuilder.characterListDestination(container: AppContainer, navController: NavController) {
    composable(Routes.CHARACTER_LIST) {
        val viewModel: CharacterListViewModel = viewModel(
            factory = CharacterListViewModel.Factory(container.listCharacters, container.deleteCharacter)
        )
        CharacterListScreen(
            viewModel = viewModel,
            onNavigateToSheet = { id -> navController.navigate(Routes.characterSheet(id)) },
            onNavigateToCreate = { navController.navigate(Routes.CHARACTER_CREATE) },
        )
    }
}

private fun NavGraphBuilder.characterSheetDestination(container: AppContainer, navController: NavController) {
    composable(Routes.CHARACTER_SHEET, arguments = uuidArguments(ID_ARG)) { backStack ->
        val id = backStack.uuidArgument(ID_ARG) ?: return@composable
        val viewModel: CharacterSheetViewModel = viewModel(
            factory = CharacterSheetViewModel.Factory(container.sheet, id)
        )
        CharacterSheetScreen(
            viewModel = viewModel,
            forms = SheetFormProviders(
                weaponForm = { key, weaponId -> weaponFormViewModel(container, key, id, weaponId) },
                hitPointForm = { key, change, item ->
                    viewModel(key = key, factory = HitPointFormViewModel.Factory(container.hitPoints, id, change, item))
                },
                itemForm = { key, itemId ->
                    viewModel(key = key, factory = ItemFormViewModel.Factory(container.itemForm, id, itemId))
                },
                restForm = { key -> viewModel(key = key, factory = RestFormViewModel.Factory(container.rest, id)) },
                featureForm = { key, featureId ->
                    viewModel(key = key, factory = FeatureFormViewModel.Factory(container.featureForm, id, featureId))
                },
            ),
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEdit = { navController.navigate(Routes.characterEdit(id)) },
        )
    }
}

private fun NavGraphBuilder.characterCreateDestination(container: AppContainer, navController: NavController) {
    composable(Routes.CHARACTER_CREATE) {
        CharacterFormRoute(
            container = container,
            editId = null,
            onSuccess = { id ->
                navController.popBackStack()
                navController.navigate(Routes.characterSheet(id))
            },
            onNavigateBack = { navController.popBackStack() },
        )
    }
}

private fun NavGraphBuilder.characterEditDestination(container: AppContainer, navController: NavController) {
    composable(Routes.CHARACTER_EDIT, arguments = uuidArguments(ID_ARG)) { backStack ->
        val id = backStack.uuidArgument(ID_ARG) ?: return@composable
        CharacterFormRoute(
            container = container,
            editId = id,
            onSuccess = { navController.popBackStack() },
            onNavigateBack = { navController.popBackStack() },
        )
    }
}

@Composable
private fun CharacterFormRoute(container: AppContainer, editId: Uuid?, onSuccess: (Uuid) -> Unit, onNavigateBack: () -> Unit) {
    val viewModel: CharacterFormViewModel = viewModel(
        factory = CharacterFormViewModel.Factory(
            createCharacter = container.createCharacter,
            editCharacter = container.editCharacter,
            getCharacterSheet = container.getCharacterSheet,
            previewCharacter = container.previewCharacter,
            editId = editId,
        )
    )
    CharacterFormScreen(viewModel = viewModel, onSuccess = onSuccess, onNavigateBack = onNavigateBack)
}

@Composable
private fun weaponFormViewModel(container: AppContainer, key: String, characterId: Uuid, weaponId: Uuid?): WeaponFormViewModel =
    viewModel(
        key = key,
        factory = WeaponFormViewModel.Factory(
            addWeapon = container.addWeapon,
            editWeapon = container.editWeapon,
            getCharacterSheet = container.getCharacterSheet,
            previewAttack = container.previewAttack,
            characterId = characterId,
            weaponId = weaponId,
        ),
    )

private fun uuidArguments(vararg names: String) = names.map { navArgument(it) { type = NavType.StringType } }

private fun NavBackStackEntry.uuidArgument(name: String): Uuid? =
    arguments?.getString(name)?.let { runCatching { Uuid.parse(it) }.getOrNull() }
