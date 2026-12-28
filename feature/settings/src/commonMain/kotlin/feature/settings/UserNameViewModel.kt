package feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import core.network.UserRepository
import kotlinx.coroutines.launch
import model.User
import model.UserRole

data class UserNameUiState(
    val users: List<User> = emptyList(),
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val loadErrorMessage: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null,
    /** 種類を保存中のユーザーの uid（保存中でなければ null） */
    val roleSavingUid: String? = null,
    val roleMessage: String? = null,
)

class UserNameViewModel(
    private val userRepository: UserRepository,
) : ViewModel() {
    var uiState by mutableStateOf(UserNameUiState())
        private set

    init {
        loadUsers()
    }

    fun loadUsers() {
        uiState = uiState.copy(isLoading = true, loadError = false, loadErrorMessage = null)
        viewModelScope.launch {
            try {
                uiState = uiState.copy(users = userRepository.getUsers(), isLoading = false)
            } catch (e: Exception) {
                uiState = uiState.copy(isLoading = false, loadError = true, loadErrorMessage = e.message)
            }
        }
    }

    fun onUpdateDisplayName(
        uid: String,
        displayName: String,
    ) {
        // 種類の保存中は受け付けない（どちらも User 全体を返すため、遅れて届いた方が他方の変更を上書きしうる）
        if (uiState.roleSavingUid != null) return
        uiState = uiState.copy(isSaving = true, message = null)
        viewModelScope.launch {
            try {
                val updated = userRepository.updateDisplayName(uid, displayName)
                uiState =
                    uiState.copy(
                        users = uiState.users.map { if (it.uid == uid) updated else it },
                        isSaving = false,
                        message = "保存しました",
                    )
            } catch (e: Exception) {
                uiState =
                    uiState.copy(
                        isSaving = false,
                        message = "保存に失敗しました: ${e.message}",
                    )
            }
        }
    }

    fun onUpdateRole(
        uid: String,
        role: UserRole,
    ) {
        if (uiState.roleSavingUid != null || uiState.isSaving) return
        uiState = uiState.copy(roleSavingUid = uid, roleMessage = null)
        viewModelScope.launch {
            try {
                val updated = userRepository.updateRole(uid, role)
                uiState =
                    uiState.copy(
                        users = uiState.users.map { if (it.uid == uid) updated else it },
                        roleMessage = "種類を変更しました",
                    )
            } catch (e: Exception) {
                uiState = uiState.copy(roleMessage = "種類の変更に失敗しました: ${e.message}")
            } finally {
                uiState = uiState.copy(roleSavingUid = null)
            }
        }
    }
}
