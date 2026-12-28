package feature.settings

import core.network.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import model.User
import model.UserRole
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UserManagementViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepository: UserRepository

    private val testUsers =
        listOf(
            User(uid = "u1", email = "alice@example.com", displayName = "Alice"),
            User(uid = "u2", email = "bob@example.com", displayName = "Bob"),
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userRepository = mockk()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): UserManagementViewModel {
        coEvery { userRepository.getUsers() } returns testUsers
        return UserManagementViewModel(userRepository)
    }

    @Test
    fun `init loads users`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            assertEquals(testUsers, viewModel.uiState.users)
        }

    @Test
    fun `init load failure keeps empty list`() =
        runTest {
            coEvery { userRepository.getUsers() } throws RuntimeException("error")
            val viewModel = UserManagementViewModel(userRepository)
            advanceUntilIdle()

            assertEquals(emptyList(), viewModel.uiState.users)
        }

    @Test
    fun `update display name success shows message and updates list`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val updatedUser = User(uid = "u1", email = "alice@example.com", displayName = "Alice2")
            coEvery { userRepository.updateDisplayName("u1", "Alice2") } returns updatedUser

            viewModel.onSaveDisplayNames(mapOf("u1" to "Alice2"))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.isSaving)
            assertEquals("保存しました", viewModel.uiState.message)
            assertEquals(
                "Alice2",
                viewModel.uiState.users
                    .first { it.uid == "u1" }
                    .displayName,
            )
            assertEquals(
                "Bob",
                viewModel.uiState.users
                    .first { it.uid == "u2" }
                    .displayName,
            )
        }

    @Test
    fun `update display name failure shows error`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            coEvery { userRepository.updateDisplayName("u1", "New") } throws RuntimeException("save error")

            viewModel.onSaveDisplayNames(mapOf("u1" to "New"))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.isSaving)
            assertEquals("保存に失敗しました: save error", viewModel.uiState.message)
        }

    @Test
    fun `update display name sets isSaving during save`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val updatedUser = User(uid = "u1", email = "alice@example.com", displayName = "New")
            coEvery { userRepository.updateDisplayName("u1", "New") } returns updatedUser

            viewModel.onSaveDisplayNames(mapOf("u1" to "New"))
            assertNull(viewModel.uiState.message)

            advanceUntilIdle()
            assertFalse(viewModel.uiState.isSaving)
        }

    @Test
    fun `update role success updates list and clears saving uid`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val updatedUser = testUsers[1].copy(role = UserRole.BOT)
            coEvery { userRepository.updateRole("u2", UserRole.BOT) } returns updatedUser

            viewModel.onUpdateRole("u2", UserRole.BOT)
            assertEquals("u2", viewModel.uiState.roleSavingUid)

            advanceUntilIdle()
            assertNull(viewModel.uiState.roleSavingUid)
            assertEquals("種類を変更しました", viewModel.uiState.roleMessage)
            assertEquals(
                UserRole.BOT,
                viewModel.uiState.users
                    .first { it.uid == "u2" }
                    .role,
            )
            assertEquals(
                UserRole.GENERAL,
                viewModel.uiState.users
                    .first { it.uid == "u1" }
                    .role,
            )
        }

    @Test
    fun `update role failure shows error and keeps list`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            coEvery { userRepository.updateRole("u2", UserRole.BOT) } throws RuntimeException("role error")

            viewModel.onUpdateRole("u2", UserRole.BOT)
            advanceUntilIdle()

            assertNull(viewModel.uiState.roleSavingUid)
            assertEquals("種類の変更に失敗しました: role error", viewModel.uiState.roleMessage)
            assertEquals(testUsers, viewModel.uiState.users)
        }

    @Test
    fun `update role is ignored while another role update is saving`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            coEvery { userRepository.updateRole(any(), any()) } returns testUsers[1].copy(role = UserRole.BOT)

            viewModel.onUpdateRole("u2", UserRole.BOT)
            viewModel.onUpdateRole("u1", UserRole.BOT)
            advanceUntilIdle()

            coVerify(exactly = 1) { userRepository.updateRole(any(), any()) }
            coVerify(exactly = 0) { userRepository.updateRole("u1", any()) }
        }

    @Test
    fun `role update and display name update do not run at the same time`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            coEvery { userRepository.updateRole(any(), any()) } returns testUsers[1].copy(role = UserRole.BOT)
            coEvery { userRepository.updateDisplayName(any(), any()) } returns testUsers[0].copy(displayName = "New")

            // 種類の保存中は表示名の保存を受け付けない
            viewModel.onUpdateRole("u2", UserRole.BOT)
            viewModel.onSaveDisplayNames(mapOf("u1" to "New"))
            advanceUntilIdle()
            coVerify(exactly = 0) { userRepository.updateDisplayName(any(), any()) }

            // 表示名の保存中は種類の保存を受け付けない
            viewModel.onSaveDisplayNames(mapOf("u1" to "New"))
            viewModel.onUpdateRole("u1", UserRole.BOT)
            advanceUntilIdle()
            coVerify(exactly = 0) { userRepository.updateRole("u1", any()) }
        }

    @Test
    fun `saving multiple display names keeps isSaving until all are saved`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val secondSave = CompletableDeferred<User>()
            coEvery { userRepository.updateDisplayName("u1", "A") } returns testUsers[0].copy(displayName = "A")
            coEvery { userRepository.updateDisplayName("u2", "B") } coAnswers { secondSave.await() }

            viewModel.onSaveDisplayNames(mapOf("u1" to "A", "u2" to "B"))
            advanceUntilIdle()

            // 1 件目が終わっても、2 件目の保存中は isSaving のまま。種類の保存も受け付けない
            assertTrue(viewModel.uiState.isSaving)
            // 一覧への反映は全部終わってから（途中で反映すると入力欄が作り直されるため）
            assertEquals(
                "Alice",
                viewModel.uiState.users
                    .first { it.uid == "u1" }
                    .displayName,
            )
            viewModel.onUpdateRole("u2", UserRole.BOT)
            assertNull(viewModel.uiState.roleSavingUid)

            secondSave.complete(testUsers[1].copy(displayName = "B"))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.isSaving)
            assertEquals("保存しました", viewModel.uiState.message)
            assertEquals(
                "A",
                viewModel.uiState.users
                    .first { it.uid == "u1" }
                    .displayName,
            )
            assertEquals(
                "B",
                viewModel.uiState.users
                    .first { it.uid == "u2" }
                    .displayName,
            )
        }

    @Test
    fun `saving display names stops at the first failure`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            coEvery { userRepository.updateDisplayName("u1", "A") } returns testUsers[0].copy(displayName = "A")
            coEvery { userRepository.updateDisplayName("u2", "B") } throws RuntimeException("save error")
            coEvery { userRepository.updateDisplayName("u3", "C") } returns User(uid = "u3", email = "c@example.com")

            viewModel.onSaveDisplayNames(mapOf("u1" to "A", "u2" to "B", "u3" to "C"))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.isSaving)
            assertEquals("保存に失敗しました: save error", viewModel.uiState.message)
            coVerify(exactly = 0) { userRepository.updateDisplayName("u3", any()) }
            // 失敗する前に保存できた分は一覧に反映する
            assertEquals(
                "A",
                viewModel.uiState.users
                    .first { it.uid == "u1" }
                    .displayName,
            )
            assertEquals(
                "Bob",
                viewModel.uiState.users
                    .first { it.uid == "u2" }
                    .displayName,
            )
        }

    @Test
    fun `update role to admin is ignored`() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onUpdateRole("u2", UserRole.ADMIN)
            advanceUntilIdle()

            assertNull(viewModel.uiState.roleSavingUid)
            coVerify(exactly = 0) { userRepository.updateRole(any(), any()) }
        }
}
