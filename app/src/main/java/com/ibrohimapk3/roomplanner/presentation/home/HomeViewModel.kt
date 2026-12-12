package com.ibrohimapk3.roomplanner.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ibrohimapk3.roomplanner.domain.model.RoomSummary
import com.ibrohimapk3.roomplanner.domain.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val projects: List<RoomSummary> = emptyList(),
    val isLoading: Boolean = true,
    val pendingDeleteProject: RoomSummary? = null
)

class HomeViewModel(
    private val repository: RoomRepository
) : ViewModel() {

    private val pendingDelete = MutableStateFlow<RoomSummary?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRoomSummaries(),
        pendingDelete
    ) { summaries, toDelete ->
        HomeUiState(
            projects = summaries,
            isLoading = false,
            pendingDeleteProject = toDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun requestDelete(project: RoomSummary) {
        pendingDelete.value = project
    }

    fun cancelDelete() {
        pendingDelete.value = null
    }

    fun confirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            repository.deleteRoom(target.id)
        }
    }

    companion object {
        fun factory(repository: RoomRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository) as T
                }
            }
    }
}
