package app

import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenTest {
    @Test
    fun `管理者はすべての画面を使える`() {
        assertEquals(Screen.entries.toList(), Screen.entries.filter { it.isAccessible(isAdmin = true, isBot = false) })
    }

    @Test
    fun `一般ユーザーは管理者専用以外の画面を使える`() {
        assertEquals(
            Screen.entries.filterNot { it.adminOnly },
            Screen.entries.filter { it.isAccessible(isAdmin = false, isBot = false) },
        )
    }

    @Test
    fun `bot はダッシュボードだけを使える`() {
        assertEquals(listOf(Screen.Dashboard), Screen.entries.filter { it.isAccessible(isAdmin = false, isBot = true) })
    }
}
