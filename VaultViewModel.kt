package com.example.ui.vault

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SavedClip
import com.example.data.model.StudioProject
import com.example.data.model.UiState
import com.example.data.repository.VaultRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "VaultViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L

class VaultViewModel(
    private val repository: VaultRepository,
    private val currentUserId: String
) : ViewModel() {

    val clipsState: StateFlow<UiState<List<SavedClip>>> = repository.observeSavedClips(currentUserId)
        .map<List<SavedClip>, UiState<List<SavedClip>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing clips", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load saved clips"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val projectsState: StateFlow<UiState<List<StudioProject>>> = repository.observeStudioProjects(currentUserId)
        .map<List<StudioProject>, UiState<List<StudioProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing studio projects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load studio projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun deleteClip(clipId: String) {
        viewModelScope.launch {
            repository.deleteClip(clipId).fold(
                onSuccess = { _actionMessage.value = "Clip removed from Vault." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Failed to delete clip." }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteStudioProject(projectId).fold(
                onSuccess = { _actionMessage.value = "Project removed from Vault." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Failed to delete project." }
            )
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
