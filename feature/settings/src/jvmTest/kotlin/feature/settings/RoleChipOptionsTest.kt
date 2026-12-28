package feature.settings

import model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals

class RoleChipOptionsTest {
    @Test
    fun `管理者の行には管理者だけを出す`() {
        assertEquals(listOf(UserRole.ADMIN), roleChipOptions(UserRole.ADMIN))
    }

    @Test
    fun `管理者以外の行には一般と bot だけを出す`() {
        assertEquals(listOf(UserRole.GENERAL, UserRole.BOT), roleChipOptions(UserRole.GENERAL))
        assertEquals(listOf(UserRole.GENERAL, UserRole.BOT), roleChipOptions(UserRole.BOT))
    }
}
