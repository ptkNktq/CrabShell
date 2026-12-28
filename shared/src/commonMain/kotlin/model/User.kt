package model

import kotlinx.serialization.Serializable

/**
 * ユーザーの種類。Firebase の custom claims に保存する（管理者 = `admin: true`、bot = `bot: true`、一般 = どちらもなし）。
 */
@Serializable
enum class UserRole {
    /** 管理者。管理者用メニューを使える */
    ADMIN,

    /** 一般。管理者用メニューは出ない */
    GENERAL,

    /** API 経由の自動化用。画面のユーザー一覧（支払い分担など）には出さない */
    BOT,
    ;

    companion object {
        /** custom claims の値から種類を決める。両方立っている場合は管理者とする */
        fun fromClaims(
            admin: Boolean,
            bot: Boolean,
        ): UserRole =
            when {
                admin -> ADMIN
                bot -> BOT
                else -> GENERAL
            }
    }
}

@Serializable
data class User(
    val uid: String,
    val email: String,
    val displayName: String? = null,
    val isAdmin: Boolean = false,
    val role: UserRole = UserRole.GENERAL,
) {
    val isBot: Boolean get() = role == UserRole.BOT
}

@Serializable
data class UpdateDisplayNameRequest(
    val displayName: String,
)

@Serializable
data class UpdateUserRoleRequest(
    val role: UserRole,
)
