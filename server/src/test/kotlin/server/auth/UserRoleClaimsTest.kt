package server.auth

import model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals

class UserRoleClaimsTest {
    @Test
    fun `claims から種類を決める`() {
        assertEquals(UserRole.ADMIN, userRoleOf(mapOf("admin" to true)))
        assertEquals(UserRole.BOT, userRoleOf(mapOf("bot" to true)))
        assertEquals(UserRole.GENERAL, userRoleOf(emptyMap()))
        // true 以外の値は立っていないものとして扱う
        assertEquals(UserRole.GENERAL, userRoleOf(mapOf("admin" to "true", "bot" to false)))
    }

    @Test
    fun `管理者にすると admin だけが立ち bot は外れる`() {
        assertEquals(mapOf("admin" to true), claimsWithRole(mapOf("bot" to true), UserRole.ADMIN))
    }

    @Test
    fun `bot にすると bot だけが立ち admin は外れる`() {
        assertEquals(mapOf("bot" to true), claimsWithRole(mapOf("admin" to true), UserRole.BOT))
    }

    @Test
    fun `一般にすると admin と bot が外れる`() {
        assertEquals(emptyMap(), claimsWithRole(mapOf("admin" to true, "bot" to true), UserRole.GENERAL))
    }

    @Test
    fun `種類に関係しない claim は残す`() {
        assertEquals(
            mapOf("other" to "x", "bot" to true),
            claimsWithRole(mapOf("other" to "x", "admin" to true), UserRole.BOT),
        )
    }
}
