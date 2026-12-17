package abhishek.gupta.favorite.ui

import abhishek.gupta.common.domain.model.Game
import abhishekg.gupta.favorite.domain.useCase.DeleteUseCase
import abhishekg.gupta.favorite.domain.useCase.GetAllLocalCachedGamesUseCase
import abhishekg.gupta.favorite.domain.useCase.UpsertUseCase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch


class FavoriteViewModel(
    private val getAllLocalCachedGameUseCase: GetAllLocalCachedGamesUseCase,
    private val deleteUseCase: DeleteUseCase,
    private val upsertUseCase: UpsertUseCase
) : ViewModel() {

    // null = still loading from the database (so the screen can show skeleton cards
    // instead of flashing "No favorites yet" for a moment).
    val game = getAllLocalCachedGameUseCase.invoke().stateIn<List<Game>?>(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )

    fun delete(id: Int) = viewModelScope.launch {
        deleteUseCase.invoke(id)
    }

    // Used by the UNDO button on the "Removed from favorites" toast.
    fun restore(game: Game) = viewModelScope.launch {
        upsertUseCase.invoke(id = game.id, image = game.imageUrl, name = game.name)
    }


}