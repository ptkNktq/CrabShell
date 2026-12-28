package server.user

import model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserRoleChangeRuleTest {
    @Test
    fun `一般と bot の間は変更できる`() {
        assertNull(roleChangeRejection(UserRole.GENERAL, UserRole.BOT))
        assertNull(roleChangeRejection(UserRole.BOT, UserRole.GENERAL))
        assertNull(roleChangeRejection(UserRole.GENERAL, UserRole.GENERAL))
    }

    @Test
    fun `管理者には変更できない`() {
        assertEquals("管理者には変更できません", roleChangeRejection(UserRole.GENERAL, UserRole.ADMIN))
        assertEquals("管理者には変更できません", roleChangeRejection(UserRole.BOT, UserRole.ADMIN))
        assertEquals("管理者には変更できません", roleChangeRejection(UserRole.ADMIN, UserRole.ADMIN))
    }

    @Test
    fun `管理者の種類は変更できない`() {
        assertEquals("管理者の種類は変更できません", roleChangeRejection(UserRole.ADMIN, UserRole.GENERAL))
        assertEquals("管理者の種類は変更できません", roleChangeRejection(UserRole.ADMIN, UserRole.BOT))
    }
}
