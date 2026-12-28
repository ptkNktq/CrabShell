package feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import core.network.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import model.User
import model.UserRole

data class UserManagementUiState(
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

class UserManagementViewModel(
    private val userRepository: UserRepository,
) : ViewModel() {
    var uiState by mutableStateOf(UserManagementUiState())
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

    /**
     * 変更のあった表示名（uid → 新しい表示名）をまとめて保存する。
     * 1 つのコルーチンで順に保存し、全部終わってから isSaving を戻す（1 件ごとに戻すと、残りの保存中に
     * 種類の保存が始められ、遅れて届いた表示名の応答が種類を古い値で上書きしうるため）。
     * 途中で失敗した場合は、そこで止めてエラーを表示する（それまでに保存できた分は一覧に反映する）。
     * 一覧への反映は最後に 1 回だけ行う（1 件ごとに反映すると、画面の入力欄が作り直され、
     * まだ保存中のほかのユーザーの入力が一時的に元に戻るため）。
     */
    fun onSaveDisplayNames(changes: Map<String, String>) {
        if (changes.isEmpty()) return
        // 種類の保存中は受け付けない（どちらも User 全体を返すため、遅れて届いた方が他方の変更を上書きしうる）
        if (uiState.isSaving || uiState.roleSavingUid != null) return
        uiState = uiState.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val saved = mutableMapOf<String, User>()
            val message =
                try {
                    for ((uid, displayName) in changes) {
                        saved[uid] = userRepository.updateDisplayName(uid, displayName)
                    }
                    "保存しました"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "保存に失敗しました: ${e.message}"
                }
            uiState =
                uiState.copy(
                    users = uiState.users.map { saved[it.uid] ?: it },
                    isSaving = false,
                    message = message,
                )
        }
    }

    fun onUpdateRole(
        uid: String,
        role: UserRole,
    ) {
        // 管理者の付与は画面からはできない（サーバーでも拒否する）
        if (role == UserRole.ADMIN) return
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
