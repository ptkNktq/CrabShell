package server.user

import model.UserRole

/**
 * 画面（API）からの種類の変更が許されるかを判定し、許されない場合は理由を返す（許される場合は null）。
 *
 * 管理者の付与・解除は API ではできない（README のスクリプトでだけ行う）。Web 側が侵入されたときに、
 * この経路で管理者権限を取られたり、管理者を降格されたりしないようにするため。
 * 操作する人は管理者なので、自分自身の種類を変えることもこれで防がれる。
 */
fun roleChangeRejection(
    currentRole: UserRole,
    requestedRole: UserRole,
): String? =
    when {
        requestedRole == UserRole.ADMIN -> "管理者には変更できません"
        currentRole == UserRole.ADMIN -> "管理者の種類は変更できません"
        else -> null
    }
