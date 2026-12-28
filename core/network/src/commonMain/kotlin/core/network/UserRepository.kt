package core.network

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import model.UpdateDisplayNameRequest
import model.UpdateUserRoleRequest
import model.User
import model.UserRole

interface UserRepository {
    suspend fun getUsers(): List<User>

    suspend fun updateDisplayName(
        uid: String,
        displayName: String,
    ): User

    /** ユーザーの種類を一般 / bot に切り替える（admin のみ）。管理者の付与・解除はできない（サーバーが 400 を返す） */
    suspend fun updateRole(
        uid: String,
        role: UserRole,
    ): User
}

class UserRepositoryImpl(
    private val client: HttpClient,
) : UserRepository {
    override suspend fun getUsers(): List<User> = client.get("/api/users").body()

    override suspend fun updateDisplayName(
        uid: String,
        displayName: String,
    ): User =
        client
            .put("/api/users/$uid/name") {
                contentType(ContentType.Application.Json)
                setBody(UpdateDisplayNameRequest(displayName))
            }.body()

    override suspend fun updateRole(
        uid: String,
        role: UserRole,
    ): User =
        client
            .put("/api/users/$uid/role") {
                contentType(ContentType.Application.Json)
                setBody(UpdateUserRoleRequest(role))
            }.body()
}
