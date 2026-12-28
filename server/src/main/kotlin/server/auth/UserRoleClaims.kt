package server.auth

import model.UserRole
import model.userRoleFromClaims

/** 管理者を表す custom claim のキー */
const val ADMIN_CLAIM = "admin"

/** bot を表す custom claim のキー */
const val BOT_CLAIM = "bot"

/** custom claims からユーザーの種類を決める */
fun userRoleOf(claims: Map<String, Any?>): UserRole =
    userRoleFromClaims(
        admin = claims[ADMIN_CLAIM] == true,
        bot = claims[BOT_CLAIM] == true,
    )

/**
 * 既存の custom claims にユーザーの種類を反映した claims を返す。
 * 種類に関係しない claim はそのまま残し、admin / bot は種類に応じて付け外しする。
 */
fun claimsWithRole(
    claims: Map<String, Any?>,
    role: UserRole,
): Map<String, Any?> =
    buildMap {
        putAll(claims)
        remove(ADMIN_CLAIM)
        remove(BOT_CLAIM)
        when (role) {
            UserRole.ADMIN -> put(ADMIN_CLAIM, true)
            UserRole.BOT -> put(BOT_CLAIM, true)
            UserRole.GENERAL -> Unit
        }
    }
