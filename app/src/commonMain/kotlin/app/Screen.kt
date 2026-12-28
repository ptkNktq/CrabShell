package app

enum class Screen(
    val title: String,
    val path: String,
    val adminOnly: Boolean = false,
    /** bot ユーザーも使える画面か。bot は API 経由の自動化用のため、画面はダッシュボードだけを使う */
    val botAllowed: Boolean = false,
) {
    Dashboard("ダッシュボード", "/dashboard", botAllowed = true),
    Feeding("ごはん", "/feeding"),
    Payment("お支払い", "/payment"),
    Report("家計レポート", "/report"),
    Money("お金の管理", "/money", adminOnly = true),
    Overpayment("過払い額", "/overpayment", adminOnly = true),
    Quest("クエスト", "/quest"),
    Settings("設定", "/settings"),
    ;

    /** ユーザーの種類からこの画面を使えるかを判定する */
    fun isAccessible(
        isAdmin: Boolean,
        isBot: Boolean,
    ): Boolean =
        when {
            isBot -> botAllowed
            adminOnly -> isAdmin
            else -> true
        }

    companion object {
        fun fromPath(path: String): Screen = entries.find { it.path == path } ?: Dashboard
    }
}
