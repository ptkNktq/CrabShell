package feature.settings

import core.network.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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

@OptIn(ExperimentalCoroutinesApi::class)
class UserNameViewModelTest {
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

    private fun createViewModel(): UserNameViewModel {
        coEvery { userRepository.getUsers() } returns testUsers
        return UserNameViewModel(userRepository)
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
            val viewModel = UserNameViewModel(userRepository)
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

            viewModel.onUpdateDisplayName("u1", "Alice2")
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

            viewModel.onUpdateDisplayName("u1", "New")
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

            viewModel.onUpdateDisplayName("u1", "New")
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

            coEvery { userRepository.updateRole("u2", UserRole.ADMIN) } throws RuntimeException("role error")

            viewModel.onUpdateRole("u2", UserRole.ADMIN)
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
            viewModel.onUpdateRole("u1", UserRole.ADMIN)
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
            viewModel.onUpdateDisplayName("u1", "New")
            advanceUntilIdle()
            coVerify(exactly = 0) { userRepository.updateDisplayName(any(), any()) }

            // 表示名の保存中は種類の保存を受け付けない
            viewModel.onUpdateDisplayName("u1", "New")
            viewModel.onUpdateRole("u1", UserRole.ADMIN)
            advanceUntilIdle()
            coVerify(exactly = 0) { userRepository.updateRole("u1", any()) }
        }
}
