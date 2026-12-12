package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.model.ClubPermission
import com.example.model.ClubRole
import com.example.model.UserAccount
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        private const val TAG = "AuthRepo"
        private const val FOUNDER_EMAIL = "elkorde163@gmail.com"
    }

    private fun resolveDefaultWebClientId(context: Context): String? {
        @Suppress("DiscouragedApi")
        val candidates = listOf(
            context to context.packageName,
            context.applicationContext to context.applicationContext.packageName,
            context to "com.example"
        )
        for ((ctx, pkg) in candidates) {
            val resId = ctx.resources.getIdentifier("default_web_client_id", "string", pkg)
            if (resId != 0) {
                val value = runCatching { ctx.getString(resId) }.getOrNull()?.trim()
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }

    private var autoSignInJob: Job? = null

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val activity = context.findActivity() ?: run {
            onUnauthenticated()
            return
        }
        val clientId = resolveDefaultWebClientId(context) ?: run {
            onUnauthenticated()
            return
        }
        autoSignInJob?.cancel()
        autoSignInJob = scope.launch {
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    private fun isExplicitUserCancellation(
        e: GetCredentialCancellationException,
        elapsedMs: Long
    ): Boolean {
        if (elapsedMs < 600L) return false
        val msg = e.message.orEmpty().lowercase(Locale.US)
        val looksLikeSystemRejection =
            msg.contains("16") ||
            msg.contains("10") ||
            msg.contains("reauth") ||
            msg.contains("caller") ||
            msg.contains("developer") ||
            msg.contains("verified") ||
            msg.contains("matching credential")
        if (looksLikeSystemRejection) return false
        return msg.contains("user") || msg.contains("cancel") || msg.isBlank()
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val activity = context.findActivity() ?: run {
            onAuthError("Unable to launch Google Sign-In without an Activity context")
            return
        }
        val clientId = resolveDefaultWebClientId(context) ?: run {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }

        autoSignInJob?.cancel()
        autoSignInJob = null

        scope.launch {
            val primaryStartMs = System.currentTimeMillis()
            try {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                val elapsed = System.currentTimeMillis() - primaryStartMs
                Log.w("Auth", "GetSignInWithGoogleOption cancelled (${elapsed}ms): ${e.message}", e)
                if (isExplicitUserCancellation(e, elapsed)) {
                    onAuthCancelled()
                    return@launch
                }
                // System/Play-Services rejection or instant cancel: fallback to interactive GoogleIdOption picker
                tryInteractiveGoogleIdFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    clientId = clientId,
                    primaryError = e,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    onAuthCancelled = onAuthCancelled
                )
            } catch (e: NoCredentialException) {
                Log.w("Auth", "NoCredentialException on GetSignInWithGoogleOption: ${e.message}", e)
                tryInteractiveGoogleIdFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    clientId = clientId,
                    primaryError = e,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    onAuthCancelled = onAuthCancelled
                )
            } catch (e: GetCredentialException) {
                Log.w("Auth", "GetCredentialException on GetSignInWithGoogleOption: ${e.message}", e)
                tryInteractiveGoogleIdFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    clientId = clientId,
                    primaryError = e,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    onAuthCancelled = onAuthCancelled
                )
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed")
            }
        }
    }

    private suspend fun tryInteractiveGoogleIdFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        clientId: String,
        primaryError: Exception,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val fallbackStartMs = System.currentTimeMillis()
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val cred = credentialManager.getCredential(activity, fallbackRequest).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val elapsed = System.currentTimeMillis() - fallbackStartMs
            Log.w("Auth", "Fallback GoogleIdOption cancelled (${elapsed}ms): ${e.message}", e)
            if (isExplicitUserCancellation(e, elapsed)) {
                onAuthCancelled()
            } else {
                val detail = e.message ?: primaryError.message ?: "Google Play Services rejected or cancelled sign-in"
                onAuthError("Google Sign-In error (${e::class.simpleName}): $detail")
            }
        } catch (e: Exception) {
            Log.e("Auth", "Fallback Google Sign-In failed", e)
            val detail = e.localizedMessage ?: primaryError.localizedMessage ?: e::class.simpleName ?: "Sign in failed"
            onAuthError("Google Sign-In failed: $detail")
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    fun observeCurrentUserAccount(uid: String): Flow<UserAccount?> {
        val docPath = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, docPath)
                }
                throw error
            }
    }

    suspend fun ensureSessionBootstrapped(): Result<UserAccount> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val userDocRef = db.collection("users").document(uid)
        var currentPath = userDocRef.path
        var currentOp = OperationType.WRITE
        return try {
            currentOp = OperationType.GET
            val existing = userDocRef.get().await()
            val email = (user.email?.takeIf { it.isNotBlank() } ?: "$uid@artclub.local").take(200)
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")).take(120)
            val username = email.substringBefore("@").replace(Regex("[^a-zA-Z0-9_.]"), "_").ifBlank { "member" }.take(30)
            val photoUrl = user.photoUrl?.toString().orEmpty().take(500)
            val isFounder = email.equals(FOUNDER_EMAIL, ignoreCase = true) && user.isEmailVerified

            currentOp = OperationType.WRITE
            if (!existing.exists()) {
                val role = if (isFounder) ClubRole.SUPER_ADMIN else ClubRole.MEMBER
                val perms = if (isFounder) ClubPermission.allKeys else emptyList()
                val userPayload = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "username" to username,
                    "photoUrl" to photoUrl,
                    "phone" to (user.phoneNumber ?: "").take(40),
                    "role" to role.key,
                    "permissions" to perms,
                    "departmentId" to "",
                    "accountStatus" to "ACTIVE",
                    "communityRestricted" to false,
                    "messagingRestricted" to false,
                    "failedLoginAttempts" to 0L,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(userPayload).await()
            } else if (isFounder && existing.getString("role") != ClubRole.SUPER_ADMIN.key) {
                userDocRef.update(
                    mapOf(
                        "role" to ClubRole.SUPER_ADMIN.key,
                        "permissions" to ClubPermission.allKeys,
                        "accountStatus" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDocRef.update(
                    mapOf(
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure community profile exists
            val profileRef = db.collection("community_profiles").document(uid)
            currentPath = profileRef.path
            currentOp = OperationType.GET
            val profileSnap = profileRef.get().await()
            currentOp = OperationType.WRITE
            if (!profileSnap.exists()) {
                profileRef.set(
                    mapOf(
                        "uid" to uid,
                        "clubScope" to "ART_CLUB",
                        "fullName" to displayName,
                        "membershipNumber" to "",
                        "departmentName" to if (isFounder) "Administration" else "General Members",
                        "membershipCategory" to if (isFounder) "Founder" else "Member",
                        "accountStatus" to "ACTIVE",
                        "assignedSupervisorName" to "",
                        "photoUrl" to photoUrl,
                        "bio" to "",
                        "online" to true,
                        "showLastSeen" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                profileRef.update(
                    mapOf(
                        "online" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Seed structural club config, roles, departments, counter, and official club chat when Super Admin logs in
            currentPath = userDocRef.path
            currentOp = OperationType.GET
            val loadedUser = userDocRef.get().await()
                .toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserAccount(uid = uid, email = email, displayName = displayName, role = if (isFounder) ClubRole.SUPER_ADMIN.key else ClubRole.MEMBER.key)

            if (loadedUser.clubRole() == ClubRole.SUPER_ADMIN || isFounder) {
                currentPath = "seed_club_structure"
                currentOp = OperationType.WRITE
                seedClubStructureIfNeeded(uid, displayName)
            }

            // Record login audit entry
            currentPath = "activity_logs"
            currentOp = OperationType.CREATE
            val now = Date()
            val dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
            val timeText = SimpleDateFormat("HH:mm:ss", Locale.US).format(now)
            db.collection("activity_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to displayName,
                    "actorRole" to loadedUser.role,
                    "actionType" to "SESSION_LOGIN",
                    "targetType" to "USER",
                    "targetId" to uid,
                    "targetName" to email,
                    "newValue" to "Google Sign-In Verified",
                    "operationResult" to "SUCCESS",
                    "dateText" to dateText,
                    "timeText" to timeText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(loadedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    private suspend fun seedClubStructureIfNeeded(uid: String, actorName: String) {
        // 1. Club Settings
        val settingsRef = db.collection("club_settings").document("club_config")
        if (!settingsRef.get().await().exists()) {
            settingsRef.set(
                mapOf(
                    "clubName" to "ART CLUB",
                    "slogan" to "MORE THAN A CLUB — A COMMUNITY OF CREATIVITY AND EXCELLENCE.",
                    "logoUrl" to "",
                    "primaryAccentHex" to "#D4AF37",
                    "secondaryAccentHex" to "#6D28D9",
                    "membershipCategories" to listOf("VIP", "Gold", "Artist", "Musician", "Performer", "General"),
                    "autoApproveRegistrations" to false,
                    "requireSupervisorAssignment" to true,
                    "backupSchedule" to "DAILY",
                    "sessionTimeoutMinutes" to 30L,
                    "defaultLanguage" to "ar",
                    "notificationsEnabled" to true,
                    "allowMemberToMemberChat" to true,
                    "whoCanCreateGroups" to "STAFF",
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 2. Monotonic Membership Counter
        val counterRef = db.collection("counters").document("members_seq")
        if (!counterRef.get().await().exists()) {
            counterRef.set(
                mapOf(
                    "prefix" to "ART",
                    "nextNumber" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 3. Default 7 Roles + MEMBER
        val rolesCol = db.collection("roles")
        if (rolesCol.whereEqualTo("clubScope", "ART_CLUB").limit(1).get().await().isEmpty) {
            val batch = db.batch()
            ClubRole.entries.forEach { role ->
                val ref = rolesCol.document(role.key.lowercase(Locale.US))
                batch.set(
                    ref,
                    mapOf(
                        "clubScope" to "ART_CLUB",
                        "roleKey" to role.key,
                        "nameAr" to role.nameAr,
                        "nameEn" to role.nameEn,
                        "rank" to role.rank.toLong(),
                        "permissions" to role.defaultPermissions.map { it.key },
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

        // 4. Suggested 8 Departments
        val deptCol = db.collection("departments")
        if (deptCol.whereEqualTo("clubScope", "ART_CLUB").limit(1).get().await().isEmpty) {
            val defaults = listOf(
                Triple("dept_admin", "الإدارة", "Administration"),
                Triple("dept_supervisors", "المشرفون", "Supervisors"),
                Triple("dept_general", "الأعضاء العامّون", "General Members"),
                Triple("dept_pr", "العلاقات العامة", "Public Relations"),
                Triple("dept_media", "القسم الإعلامي", "Media Department"),
                Triple("dept_events", "إدارة الفعاليات", "Event Management"),
                Triple("dept_talents", "المواهب الفنية", "Artistic Talents"),
                Triple("dept_org", "قسم التنظيم", "Organization Department")
            )
            val batch = db.batch()
            defaults.forEach { (id, ar, en) ->
                batch.set(
                    deptCol.document(id),
                    mapOf(
                        "clubScope" to "ART_CLUB",
                        "nameAr" to ar,
                        "nameEn" to en,
                        "description" to en,
                        "kind" to "DEPARTMENT",
                        "headSupervisorId" to "",
                        "headSupervisorName" to actorName,
                        "memberCount" to 0L,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

        // 5. Official ART CLUB Group Chat
        val officialChatRef = db.collection("conversations").document("official_art_club")
        if (!officialChatRef.get().await().exists()) {
            officialChatRef.set(
                mapOf(
                    "type" to "GROUP",
                    "groupCategory" to "OFFICIAL_CLUB",
                    "title" to "ART CLUB Official • المجموعة الرسمية",
                    "description" to "القناة الرسمية لأعضاء ومشرفي وإدارة ART CLUB",
                    "photoUrl" to "",
                    "departmentId" to "dept_general",
                    "isPublicClubChannel" to true,
                    "participantUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to listOf(uid),
                    "mutedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "restricted" to false,
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "مرحباً بكم في المجتمع الرسمي لنادي ART CLUB",
                    "lastMessageText" to "تم تفعيل القناة الرسمية للنادي",
                    "lastMessageSenderName" to actorName,
                    "createdByUid" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateOwnProfile(displayName: String, username: String, phone: String, photoUrl: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(120),
                    "username" to username.trim().take(60),
                    "phone" to phone.trim().take(40),
                    "photoUrl" to photoUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("community_profiles").document(uid).update(
                mapOf(
                    "fullName" to displayName.trim().take(120),
                    "photoUrl" to photoUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }
}
