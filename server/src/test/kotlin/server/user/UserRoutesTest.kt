package server.user

import com.google.firebase.auth.FirebaseToken
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.serialization.json.Json
import model.User
import model.UserRole
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import server.auth.FirebaseAuthRepository
import server.auth.configureAuth
import server.configureStatusPages
import kotlin.test.Test
import kotlin.test.assertEquals

class UserRoutesTest {
    private val firebaseAuthRepository = mockk<FirebaseAuthRepository>()

    private val adminUser = User(uid = "admin1", email = "admin@example.com", isAdmin = true, role = UserRole.ADMIN)
    private val generalUser = User(uid = "general1", email = "general@example.com")
    private val botUser = User(uid = "bot1", email = "bot@example.com", role = UserRole.BOT)

    init {
        every { firebaseAuthRepository.verifyIdToken("admin-token") } returns token(uid = "admin1", admin = true)
        every { firebaseAuthRepository.verifyIdToken("general-token") } returns token(uid = "general1", admin = false)
        every { firebaseAuthRepository.findUser("admin1") } returns adminUser
        every { firebaseAuthRepository.findUser("admin2") } returns adminUser.copy(uid = "admin2")
        every { firebaseAuthRepository.findUser("general1") } returns generalUser
        every { firebaseAuthRepository.findUser("bot1") } returns botUser
        every { firebaseAuthRepository.findUser("missing") } returns null
    }

    private fun token(
        uid: String,
        admin: Boolean,
    ): FirebaseToken =
        mockk {
            every { this@mockk.uid } returns uid
            every { claims } returns if (admin) mapOf("admin" to true) else emptyMap()
        }

    private fun ApplicationTestBuilder.setUp() {
        application {
            configureStatusPages()
            install(Koin) {
                modules(module { single { firebaseAuthRepository } })
            }
            configureAuth()
            // 本番（Application.module）と同じく、ContentNegotiation はルーティングのルートに入れる
            routing {
                install(ContentNegotiation) { json() }
                route("/api") { userRoutes() }
            }
        }
    }

    private suspend fun ApplicationTestBuilder.putRole(
        uid: String,
        role: String,
        token: String = "admin-token",
    ): HttpResponse =
        client.put("/api/users/$uid/role") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody("""{"role":"$role"}""")
        }

    @Test
    fun `管理者は一般を bot に変更できる`() =
        testApplication {
            setUp()
            val updated = generalUser.copy(role = UserRole.BOT)
            every { firebaseAuthRepository.updateRole("general1", UserRole.BOT) } returns updated

            val response = putRole("general1", "BOT")

            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(updated, Json.decodeFromString(User.serializer(), response.bodyAsText()))
            verify(exactly = 1) { firebaseAuthRepository.updateRole("general1", UserRole.BOT) }
        }

    @Test
    fun `管理者は bot を一般に変更できる`() =
        testApplication {
            setUp()
            every { firebaseAuthRepository.updateRole("bot1", UserRole.GENERAL) } returns botUser.copy(role = UserRole.GENERAL)

            val response = putRole("bot1", "GENERAL")

            assertEquals(HttpStatusCode.OK, response.status)
            verify(exactly = 1) { firebaseAuthRepository.updateRole("bot1", UserRole.GENERAL) }
        }

    @Test
    fun `管理者には変更できない`() =
        testApplication {
            setUp()

            val response = putRole("general1", "ADMIN")

            assertEquals(HttpStatusCode.BadRequest, response.status)
            verify(exactly = 0) { firebaseAuthRepository.updateRole(any(), any()) }
        }

    @Test
    fun `ほかの管理者の種類は変更できない`() =
        testApplication {
            setUp()

            val response = putRole("admin2", "GENERAL")

            assertEquals(HttpStatusCode.BadRequest, response.status)
            verify(exactly = 0) { firebaseAuthRepository.updateRole(any(), any()) }
        }

    @Test
    fun `自分自身の種類は変更できない`() =
        testApplication {
            setUp()

            val response = putRole("admin1", "BOT")

            assertEquals(HttpStatusCode.BadRequest, response.status)
            verify(exactly = 0) { firebaseAuthRepository.updateRole(any(), any()) }
        }

    @Test
    fun `存在しないユーザーは 404`() =
        testApplication {
            setUp()

            val response = putRole("missing", "BOT")

            assertEquals(HttpStatusCode.NotFound, response.status)
            verify(exactly = 0) { firebaseAuthRepository.updateRole(any(), any()) }
        }

    @Test
    fun `管理者以外は種類を変更できない`() =
        testApplication {
            setUp()

            val response = putRole("bot1", "GENERAL", token = "general-token")

            assertEquals(HttpStatusCode.Forbidden, response.status)
            verify(exactly = 0) { firebaseAuthRepository.updateRole(any(), any()) }
        }
}
