package server.user

import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.put
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.util.getOrFail
import model.UpdateDisplayNameRequest
import model.UpdateUserRoleRequest
import model.User
import org.koin.ktor.ext.inject
import org.slf4j.LoggerFactory
import server.auth.FirebaseAuthRepository
import server.auth.adminOnly
import server.auth.authenticated
import server.auth.firebasePrincipal

private val logger = LoggerFactory.getLogger("server.user.UserRoutes")

fun Route.userRoutes() {
    val firebaseAuthRepository by inject<FirebaseAuthRepository>()

    authenticated {
        get("/users", {
            tags = listOf("user")
            summary = "ユーザー一覧取得"
            response {
                code(HttpStatusCode.OK) {
                    body<List<User>>()
                }
            }
        }) {
            call.respond(firebaseAuthRepository.listUsers())
        }
    }

    adminOnly {
        put("/users/{uid}/name", {
            tags = listOf("user")
            summary = "ユーザー表示名更新（admin）"
            request {
                pathParameter<String>("uid") { description = "ユーザー UID" }
                body<UpdateDisplayNameRequest>()
            }
            response {
                code(HttpStatusCode.OK) {
                    body<User>()
                }
            }
        }) {
            val uid = call.parameters.getOrFail("uid")
            val request = call.receive<UpdateDisplayNameRequest>()

            call.respond(firebaseAuthRepository.updateDisplayName(uid, request.displayName))
        }

        put("/users/{uid}/role", {
            tags = listOf("user")
            summary = "ユーザーの種類更新（admin）"
            description = "管理者 / 一般 / bot を custom claims に反映する。自分自身の種類は変更できない。"
            request {
                pathParameter<String>("uid") { description = "ユーザー UID" }
                body<UpdateUserRoleRequest>()
            }
            response {
                code(HttpStatusCode.OK) {
                    body<User>()
                }
                code(HttpStatusCode.BadRequest) { description = "自分自身の種類を変更しようとした" }
            }
        }) {
            val uid = call.parameters.getOrFail("uid")
            val request = call.receive<UpdateUserRoleRequest>()

            val operatorUid = call.firebasePrincipal.uid

            // 管理者が自分を一般・bot にして管理者がいなくなるのを防ぐ
            if (uid == operatorUid) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "自分自身の種類は変更できません"))
                return@put
            }

            val updated = firebaseAuthRepository.updateRole(uid, request.role)
            // 権限を変える操作のため、誰が誰をどの種類にしたかを残す
            logger.info("User role changed: target={} role={} by={}", uid, request.role, operatorUid)
            call.respond(updated)
        }
    }
}
