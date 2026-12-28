package feature.auth

import model.User

/**
 * ログイン後にパスキーの案内（PasskeySetupScreen）を出すかを判定する。
 * - パスキーでログインした場合や、この端末で登録済みの場合は出さない
 * - bot はパスキーを使えない環境（API 経由の自動化など）でのログインを想定しているため出さない
 */
internal fun shouldShowPasskeySetup(
    user: User,
    signedInViaPasskey: Boolean,
    passkeyRegistered: Boolean,
): Boolean = !user.isBot && !signedInViaPasskey && !passkeyRegistered
