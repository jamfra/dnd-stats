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
import com.dndstats.android.ui.weaponform.WeaponFormScreen
import com.dndstats.android.ui.weaponform.WeaponFormViewModel
import kotlin.uuid.Uuid

private object Routes {
    const val CHARACTER_LIST = "characters"
    const val CHARACTER_SHEET = "characters/{id}"
    const val CHARACTER_CREATE = "characters/new"
    const val CHARACTER_EDIT = "characters/{id}/edit"
    const val WEAPON_CREATE = "characters/{id}/weapons/new"
    const val WEAPON_EDIT = "characters/{id}/weapons/{weaponId}/edit"

    fun characterSheet(id: Uuid) = "characters/$id"
    fun characterEdit(id: Uuid) = "characters/$id/edit"
    fun weaponCreate(characterId: Uuid) = "characters/$characterId/weapons/new"
    fun weaponEdit(characterId: Uuid, weaponId: Uuid) = "characters/$characterId/weapons/$weaponId/edit"
}

private const val ID_ARG = "id"
private const val WEAPON_ID_ARG = "weaponId"

@Composable
fun DndStatsApp(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.CHARACTER_LIST) {
        characterListDestination(container, navController)
        characterSheetDestination(container, navController)
        characterCreateDestination(container, navController)
        characterEditDestination(container, navController)
        weaponCreateDestination(container, navController)
        weaponEditDestination(container, navController)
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
            factory = CharacterSheetViewModel.Factory(
                container.getCharacterSheet,
                container.deleteWeapon,
                container.equipWeapon,
                container.unequipWeapon,
                id,
            )
        )
        CharacterSheetScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEdit = { navController.navigate(Routes.characterEdit(id)) },
            onNavigateToAddWeapon = { navController.navigate(Routes.weaponCreate(id)) },
            onNavigateToEditWeapon = { weaponId -> navController.navigate(Routes.weaponEdit(id, weaponId)) },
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

private fun NavGraphBuilder.weaponCreateDestination(container: AppContainer, navController: NavController) {
    composable(Routes.WEAPON_CREATE, arguments = uuidArguments(ID_ARG)) { backStack ->
        val id = backStack.uuidArgument(ID_ARG) ?: return@composable
        WeaponFormRoute(container, id, weaponId = null, onDone = { navController.popBackStack() })
    }
}

private fun NavGraphBuilder.weaponEditDestination(container: AppContainer, navController: NavController) {
    composable(Routes.WEAPON_EDIT, arguments = uuidArguments(ID_ARG, WEAPON_ID_ARG)) { backStack ->
        val id = backStack.uuidArgument(ID_ARG) ?: return@composable
        val weaponId = backStack.uuidArgument(WEAPON_ID_ARG) ?: return@composable
        WeaponFormRoute(container, id, weaponId, onDone = { navController.popBackStack() })
    }
}

@Composable
private fun CharacterFormRoute(container: AppContainer, editId: Uuid?, onSuccess: (Uuid) -> Unit, onNavigateBack: () -> Unit) {
    val viewModel: CharacterFormViewModel = viewModel(
        factory = CharacterFormViewModel.Factory(
            createCharacter = container.createCharacter,
            editCharacter = container.editCharacter,
            getCharacterSheet = container.getCharacterSheet,
            editId = editId,
        )
    )
    CharacterFormScreen(viewModel = viewModel, onSuccess = onSuccess, onNavigateBack = onNavigateBack)
}

@Composable
private fun WeaponFormRoute(container: AppContainer, characterId: Uuid, weaponId: Uuid?, onDone: () -> Unit) {
    val viewModel: WeaponFormViewModel = viewModel(
        factory = WeaponFormViewModel.Factory(
            addWeapon = container.addWeapon,
            editWeapon = container.editWeapon,
            getCharacterSheet = container.getCharacterSheet,
            characterId = characterId,
            weaponId = weaponId,
        )
    )
    WeaponFormScreen(viewModel = viewModel, onSaved = onDone, onNavigateBack = onDone)
}

private fun uuidArguments(vararg names: String) = names.map { navArgument(it) { type = NavType.StringType } }

private fun NavBackStackEntry.uuidArgument(name: String): Uuid? =
    arguments?.getString(name)?.let { runCatching { Uuid.parse(it) }.getOrNull() }
