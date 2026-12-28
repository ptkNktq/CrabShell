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
            description =
                "一般 / bot を custom claims に反映する。管理者の付与・解除はできない（スクリプトでだけ行う）。" +
                "操作する人は管理者なので、自分自身の種類も変更できない。"
            request {
                pathParameter<String>("uid") { description = "ユーザー UID" }
                body<UpdateUserRoleRequest>()
            }
            response {
                code(HttpStatusCode.OK) {
                    body<User>()
                }
                code(HttpStatusCode.BadRequest) { description = "管理者に変更しようとした、または管理者の種類を変更しようとした" }
                code(HttpStatusCode.NotFound) { description = "ユーザーが存在しない" }
            }
        }) {
            val uid = call.parameters.getOrFail("uid")
            val request = call.receive<UpdateUserRoleRequest>()
            val operatorUid = call.firebasePrincipal.uid

            val target = firebaseAuthRepository.findUser(uid)
            if (target == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "User not found"))
                return@put
            }
            val rejection = roleChangeRejection(currentRole = target.role, requestedRole = request.role)
            if (rejection != null) {
                logger.warn("User role change rejected: target={} role={} by={}", uid, request.role, operatorUid)
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to rejection))
                return@put
            }

            val updated = firebaseAuthRepository.updateRole(uid, request.role)
            // 権限を変える操作のため、誰が誰をどの種類にしたかを残す
            logger.info("User role changed: target={} role={} by={}", uid, request.role, operatorUid)
            call.respond(updated)
        }
    }
}
