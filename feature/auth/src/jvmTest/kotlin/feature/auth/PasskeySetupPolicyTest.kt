package feature.auth

import model.User
import model.UserRole
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PasskeySetupPolicyTest {
    private val general = User(uid = "u1", email = "u1@example.com")
    private val bot = User(uid = "b1", email = "b1@example.com", role = UserRole.BOT)

    @Test
    fun `パスキー未登録でパスワードでログインした一般ユーザーには案内を出す`() {
        assertTrue(shouldShowPasskeySetup(general, signedInViaPasskey = false, passkeyRegistered = false))
    }

    @Test
    fun `パスキーでログインした場合や登録済みの場合は出さない`() {
        assertFalse(shouldShowPasskeySetup(general, signedInViaPasskey = true, passkeyRegistered = false))
        assertFalse(shouldShowPasskeySetup(general, signedInViaPasskey = false, passkeyRegistered = true))
    }

    @Test
    fun `bot には出さない`() {
        assertFalse(shouldShowPasskeySetup(bot, signedInViaPasskey = false, passkeyRegistered = false))
    }
}
