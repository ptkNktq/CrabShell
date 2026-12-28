package feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import core.auth.AuthStateHolder
import core.ui.components.AppButton
import core.ui.components.LoadableCardContent
import model.User
import model.UserRole
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun UserManagementScreen(modifier: Modifier = Modifier) {
    val vm: UserNameViewModel = koinViewModel()
    val authStateHolder = koinInject<AuthStateHolder>()
    UserManagementContent(
        state = vm.uiState,
        currentUid = authStateHolder.currentUser?.uid,
        onSaveDisplayNames = vm::onSaveDisplayNames,
        onUpdateRole = vm::onUpdateRole,
        onRetry = vm::loadUsers,
        modifier = modifier,
    )
}

@Composable
internal fun UserManagementContent(
    state: UserNameUiState,
    currentUid: String?,
    onSaveDisplayNames: (Map<String, String>) -> Unit,
    onUpdateRole: (String, UserRole) -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    UserNameManagementCard(
        isLoading = state.isLoading,
        loadError = state.loadError,
        loadErrorMessage = state.loadErrorMessage,
        users = state.users,
        usersSaving = state.isSaving,
        usersMessage = state.message,
        currentUid = currentUid,
        roleSavingUid = state.roleSavingUid,
        roleMessage = state.roleMessage,
        onSaveDisplayNames = onSaveDisplayNames,
        onUpdateRole = onUpdateRole,
        onRetry = onRetry,
        modifier = modifier,
    )
}

@Composable
private fun UserNameManagementCard(
    isLoading: Boolean = false,
    loadError: Boolean = false,
    loadErrorMessage: String? = null,
    users: List<User>,
    usersSaving: Boolean,
    usersMessage: String?,
    currentUid: String?,
    roleSavingUid: String?,
    roleMessage: String?,
    onSaveDisplayNames: (Map<String, String>) -> Unit,
    onUpdateRole: (String, UserRole) -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // 表示名と種類の保存を同時に走らせない（どちらも User 全体を返すため、遅れて届いた方が他方の変更を上書きしうる）
    val anySaving = usersSaving || roleSavingUid != null
    // 表示名が変わったときだけ作り直す。種類の変更で users が置き換わっても、保存前の入力を消さない
    var editedNames by remember(users.map { it.uid to it.displayName }) {
        mutableStateOf(users.associate { it.uid to (it.displayName ?: "") })
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        LoadableCardContent(
            isLoading = isLoading,
            loadError = loadError,
            loadErrorMessage = loadErrorMessage,
            onRetry = onRetry,
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                for (user in users) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = editedNames[user.uid] ?: "",
                            onValueChange = { value ->
                                editedNames = editedNames.toMutableMap().apply { put(user.uid, value) }
                            },
                            label = { Text(user.uid) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !anySaving,
                        )
                        UserRoleSelector(
                            role = user.role,
                            isSelf = user.uid == currentUid,
                            enabled = !anySaving,
                            onSelect = { role -> onUpdateRole(user.uid, role) },
                        )
                    }
                }

                if (roleMessage != null) {
                    Text(text = roleMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                if (usersMessage != null) {
                    Text(text = usersMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                AppButton(
                    onClick = {
                        val changes =
                            users
                                .mapNotNull { user ->
                                    val newName = editedNames[user.uid] ?: ""
                                    if (newName != (user.displayName ?: "")) user.uid to newName else null
                                }.toMap()
                        onSaveDisplayNames(changes)
                    },
                    modifier = Modifier.height(48.dp),
                    enabled = !anySaving,
                ) {
                    if (usersSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("保存する")
                    }
                }
            }
        }
    }
}

private val UserRole.label: String
    get() =
        when (this) {
            UserRole.ADMIN -> "管理者"
            UserRole.GENERAL -> "一般"
            UserRole.BOT -> "bot"
        }

/** ユーザーの種類の切り替え。押した時点で保存する。自分自身の種類は変更できない */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserRoleSelector(
    role: UserRole,
    isSelf: Boolean,
    enabled: Boolean,
    onSelect: (UserRole) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in UserRole.entries) {
                val selected = option == role
                FilterChip(
                    selected = selected,
                    onClick = { if (!selected) onSelect(option) },
                    label = { Text(option.label) },
                    enabled = enabled && !isSelf,
                )
            }
        }
        if (isSelf) {
            Text(
                text = "自分自身の種類は変更できません",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
