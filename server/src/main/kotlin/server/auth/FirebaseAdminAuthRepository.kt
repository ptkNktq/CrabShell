package server.auth

import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseToken
import com.google.firebase.auth.UserRecord
import model.User
import model.UserRole
import org.slf4j.LoggerFactory

/** Firebase Admin SDK による [FirebaseAuthRepository] の実装 */
class FirebaseAdminAuthRepository(
    private val firebaseAuth: FirebaseAuth,
) : FirebaseAuthRepository {
    private val logger = LoggerFactory.getLogger(FirebaseAdminAuthRepository::class.java)

    override fun verifyIdToken(idToken: String): FirebaseToken? =
        try {
            firebaseAuth.verifyIdToken(idToken)
        } catch (e: Exception) {
            logger.warn("Firebase token verification failed", e)
            null
        }

    override fun getUserStatus(uid: String): FirebaseUserStatus =
        try {
            val user = firebaseAuth.getUser(uid)
            if (user.isDisabled) FirebaseUserStatus.DISABLED else FirebaseUserStatus.ACTIVE
        } catch (e: FirebaseAuthException) {
            if (e.authErrorCode == AuthErrorCode.USER_NOT_FOUND) FirebaseUserStatus.NOT_FOUND else throw e
        }

    override fun getDisplayName(uid: String): String? =
        try {
            firebaseAuth
                .getUser(uid)
                .displayName
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            logger.warn("Failed to get displayName for uid={}", uid, e)
            null
        }

    override fun findUser(uid: String): User? =
        try {
            firebaseAuth.getUser(uid).toUser()
        } catch (e: FirebaseAuthException) {
            if (e.authErrorCode == AuthErrorCode.USER_NOT_FOUND) null else throw e
        }

    // ページ送りは SDK の iterateAll() に任せる
    override fun listUsers(): List<User> = firebaseAuth.listUsers(null).iterateAll().map { it.toUser() }

    override fun updateDisplayName(
        uid: String,
        displayName: String,
    ): User = firebaseAuth.updateUser(UserRecord.UpdateRequest(uid).setDisplayName(displayName)).toUser()

    override fun updateRole(
        uid: String,
        role: UserRole,
    ): User {
        val current = firebaseAuth.getUser(uid).customClaims
        firebaseAuth.setCustomUserClaims(uid, claimsWithRole(current, role))
        return firebaseAuth.getUser(uid).toUser()
    }

    override fun createCustomToken(uid: String): String? =
        try {
            firebaseAuth.createCustomToken(uid)
        } catch (e: Exception) {
            logger.warn("Failed to create custom token for uid={}", uid, e)
            null
        }

    private fun UserRecord.toUser(): User =
        User(
            uid = uid,
            email = email ?: "",
            displayName = displayName,
            isAdmin = customClaims[ADMIN_CLAIM] == true,
            role = userRoleOf(customClaims),
        )
}
