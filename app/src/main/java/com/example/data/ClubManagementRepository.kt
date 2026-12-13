package com.example.data

import com.example.model.ActivityLog
import com.example.model.AttendanceRecord
import com.example.model.BackupRecord
import com.example.model.ClubNotification
import com.example.model.ClubPermission
import com.example.model.ClubRole
import com.example.model.ClubSettings
import com.example.model.Department
import com.example.model.Member
import com.example.model.MembershipApplication
import com.example.model.MembershipCard
import com.example.model.RoleDefinition
import com.example.model.Supervisor
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClubManagementRepository(
    private val db: FirebaseFirestore
) {
    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun nowDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun nowTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path)
        throw error
    }

    // --- Real-time Streams ---

    fun observeMembers(): Flow<List<Member>> =
        db.collection("members")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "members")

    fun observeSupervisors(): Flow<List<Supervisor>> =
        db.collection("supervisors")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(Supervisor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "supervisors")

    fun observeApplications(): Flow<List<MembershipApplication>> =
        db.collection("membership_applications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(MembershipApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "membership_applications")

    fun observeDepartments(): Flow<List<Department>> =
        db.collection("departments")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(Department::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.nameEn }
            }
            .handleStreamErrors(OperationType.LIST, "departments")

    fun observeRoles(): Flow<List<RoleDefinition>> =
        db.collection("roles")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(RoleDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rank }
            }
            .handleStreamErrors(OperationType.LIST, "roles")

    fun observeUsers(): Flow<List<UserAccount>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName }
            }
            .handleStreamErrors(OperationType.LIST, "users")

    fun observeMembershipCards(): Flow<List<MembershipCard>> =
        db.collection("membership_cards")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(MembershipCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "membership_cards")

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.collection("activity_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { it.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "activity_logs")

    fun observeNotifications(uid: String): Flow<List<ClubNotification>> {
        val personal = db.collection("notifications")
            .whereEqualTo("recipientUid", uid)
            .snapshots()
            .map { it.toObjects(ClubNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val global = db.collection("notifications")
            .whereEqualTo("isGlobal", true)
            .snapshots()
            .map { it.toObjects(ClubNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        return combine(personal, global) { a, b ->
            (a + b).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }.handleStreamErrors(OperationType.LIST, "notifications")
    }

    fun observeBackups(): Flow<List<BackupRecord>> =
        db.collection("backup_records")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(BackupRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "backup_records")

    fun observeClubSettings(): Flow<ClubSettings> =
        db.collection("club_settings").document("club_config")
            .snapshots()
            .map { snap ->
                snap.toObject(ClubSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: ClubSettings()
            }
            .handleStreamErrors(OperationType.GET, "club_settings/club_config")

    // --- Audit & Notification Helpers ---

    suspend fun logActivity(
        actor: UserAccount,
        actionType: String,
        targetType: String,
        targetId: String = "",
        targetName: String = "",
        previousValue: String = "",
        newValue: String = "",
        operationResult: String = "SUCCESS"
    ) {
        try {
            val uid = requireUid()
            val payload = mapOf(
                "actorUid" to uid,
                "actorName" to actor.displayName.ifBlank { actor.email },
                "actorRole" to actor.role,
                "actionType" to actionType.take(80),
                "targetType" to targetType.take(60),
                "targetId" to targetId.take(128),
                "targetName" to targetName.take(150),
                "previousValue" to previousValue.take(500),
                "newValue" to newValue.take(500),
                "operationResult" to operationResult,
                "dateText" to nowDate(),
                "timeText" to nowTime(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("activity_logs").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_logs")
        }
    }

    suspend fun createNotification(
        recipientUid: String = "ALL",
        isGlobal: Boolean = true,
        category: String,
        title: String,
        body: String,
        referenceId: String = ""
    ) {
        try {
            val uid = requireUid()
            db.collection("notifications").document().set(
                mapOf(
                    "recipientUid" to recipientUid,
                    "isGlobal" to isGlobal,
                    "category" to category.take(60),
                    "title" to title.take(160),
                    "body" to body.take(600),
                    "referenceId" to referenceId.take(128),
                    "readByUids" to emptyList<String>(),
                    "senderUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("notifications").document(notificationId)
            .update("readByUids", FieldValue.arrayUnion(uid))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
        Result.failure(e)
    }

    suspend fun markAllNotificationsRead(notifications: List<ClubNotification>): Result<Unit> = try {
        val uid = requireUid()
        val unread = notifications.filter { !it.readByUids.contains(uid) }
        if (unread.isNotEmpty()) {
            val batch = db.batch()
            unread.forEach { item ->
                batch.update(
                    db.collection("notifications").document(item.id),
                    "readByUids",
                    FieldValue.arrayUnion(uid)
                )
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications")
        Result.failure(e)
    }

    // --- Member Operations (with Atomic Sequential ART-XXXXXX Generator) ---

    suspend fun addMember(
        actor: UserAccount,
        fullName: String,
        username: String,
        phone: String,
        email: String,
        dateOfBirth: String,
        membershipType: String,
        departmentId: String,
        departmentName: String,
        supervisorId: String,
        supervisorName: String,
        photoUrl: String,
        notes: String
    ): Result<Member> {
        return try {
            val uid = requireUid()
            require(actor.hasPermission(ClubPermission.ADD_MEMBERS)) { "Insufficient permission: ADD_MEMBERS" }
            require(fullName.trim().length >= 2) { "Full name must be at least 2 characters" }
            require(username.trim().length >= 2) { "Username must be at least 2 characters" }
            require(phone.trim().length >= 4) { "Phone number is required" }
            require(email.trim().contains("@")) { "Valid email is required" }

            // Duplicate username / email / phone protection
            val dupEmail = db.collection("members").whereEqualTo("email", email.trim()).limit(1).get().await()
            require(dupEmail.isEmpty) { "A member with this email already exists" }
            val dupUser = db.collection("members").whereEqualTo("username", username.trim()).limit(1).get().await()
            require(dupUser.isEmpty) { "Username is already taken" }

            val regDate = nowDate()
            val regTime = nowTime()
            val counterRef = db.collection("counters").document("members_seq")
            val newMemberRef = db.collection("members").document()

            val generatedNumber = db.runTransaction { tx ->
                val counterSnap = tx.get(counterRef)
                val nextNum = if (counterSnap.exists()) {
                    (counterSnap.getLong("nextNumber") ?: 1L)
                } else {
                    1L
                }
                val formatted = String.format(Locale.US, "ART-%06d", nextNum)
                if (counterSnap.exists()) {
                    tx.update(
                        counterRef,
                        mapOf(
                            "nextNumber" to (nextNum + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        counterRef,
                        mapOf(
                            "prefix" to "ART",
                            "nextNumber" to 2L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val memberPayload = mapOf(
                    "membershipNumber" to formatted,
                    "fullName" to fullName.trim().take(120),
                    "username" to username.trim().take(60),
                    "photoUrl" to photoUrl.trim().take(500),
                    "phone" to phone.trim().take(40),
                    "email" to email.trim().take(200),
                    "dateOfBirth" to dateOfBirth.trim().take(32),
                    "registrationDate" to regDate,
                    "registrationTime" to regTime,
                    "membershipType" to membershipType.ifBlank { "General" }.take(60),
                    "departmentId" to departmentId.take(128),
                    "departmentName" to departmentName.take(100),
                    "supervisorId" to supervisorId.take(128),
                    "supervisorName" to supervisorName.ifBlank { actor.displayName }.take(120),
                    "status" to "ACTIVE",
                    "notes" to notes.trim().take(1000),
                    "archived" to false,
                    "linkedUserId" to "",
                    "createdByUid" to uid,
                    "renewalDate" to regDate,
                    "lastActivityAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(newMemberRef, memberPayload)
                formatted
            }.await()

            // Issue Digital Membership Card automatically
            val cardPayload = mapOf(
                "memberId" to newMemberRef.id,
                "membershipNumber" to generatedNumber,
                "fullName" to fullName.trim().take(120),
                "membershipCategory" to membershipType.ifBlank { "General" }.take(60),
                "registrationDate" to regDate,
                "status" to "ACTIVE",
                "qrPayload" to "ARTCLUB|$generatedNumber|${fullName.trim()}|ACTIVE|$regDate",
                "photoUrl" to photoUrl.trim().take(500),
                "issuedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("membership_cards").document(newMemberRef.id).set(cardPayload).await()

            // Increment department & supervisor counters if selected
            if (departmentId.isNotBlank()) {
                db.collection("departments").document(departmentId)
                    .update(
                        mapOf(
                            "memberCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            if (supervisorId.isNotBlank()) {
                db.collection("supervisors").document(supervisorId)
                    .update(
                        mapOf(
                            "registeredMembersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            logActivity(
                actor = actor,
                actionType = "CREATE_MEMBER",
                targetType = "MEMBER",
                targetId = newMemberRef.id,
                targetName = fullName.trim(),
                newValue = generatedNumber
            )
            createNotification(
                category = "MEMBER_REGISTERED",
                title = "عضو جديد: $generatedNumber",
                body = "${fullName.trim()} ($membershipType)",
                referenceId = newMemberRef.id
            )

            Result.success(
                Member(
                    id = newMemberRef.id,
                    membershipNumber = generatedNumber,
                    fullName = fullName.trim(),
                    username = username.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    registrationDate = regDate,
                    registrationTime = regTime,
                    membershipType = membershipType,
                    departmentId = departmentId,
                    departmentName = departmentName,
                    supervisorId = supervisorId,
                    supervisorName = supervisorName,
                    status = "ACTIVE"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "members")
            Result.failure(e)
        }
    }

    suspend fun updateMember(
        actor: UserAccount,
        member: Member,
        fullName: String,
        username: String,
        phone: String,
        email: String,
        dateOfBirth: String,
        membershipType: String,
        departmentId: String,
        departmentName: String,
        photoUrl: String,
        notes: String
    ): Result<Unit> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.EDIT_MEMBERS)) { "Insufficient permission: EDIT_MEMBERS" }
        db.collection("members").document(member.id).update(
            mapOf(
                "fullName" to fullName.trim().take(120),
                "username" to username.trim().take(60),
                "phone" to phone.trim().take(40),
                "email" to email.trim().take(200),
                "dateOfBirth" to dateOfBirth.trim().take(32),
                "membershipType" to membershipType.take(60),
                "departmentId" to departmentId.take(128),
                "departmentName" to departmentName.take(100),
                "photoUrl" to photoUrl.trim().take(500),
                "notes" to notes.trim().take(1000),
                "lastActivityAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("membership_cards").document(member.id).update(
            mapOf(
                "fullName" to fullName.trim().take(120),
                "membershipCategory" to membershipType.take(60),
                "photoUrl" to photoUrl.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(
            actor = actor,
            actionType = "UPDATE_MEMBER",
            targetType = "MEMBER",
            targetId = member.id,
            targetName = fullName.trim(),
            previousValue = member.fullName,
            newValue = fullName.trim()
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "members/${member.id}")
        Result.failure(e)
    }

    suspend fun changeMemberStatus(
        actor: UserAccount,
        member: Member,
        newStatus: String,
        archived: Boolean = member.archived,
        isRenewal: Boolean = false
    ): Result<Unit> = try {
        requireUid()
        val perm = if (archived && !member.archived) ClubPermission.ARCHIVE_MEMBERS else ClubPermission.EDIT_MEMBERS
        require(actor.hasPermission(perm)) { "Insufficient permission: ${perm.key}" }
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "archived" to archived,
            "lastActivityAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isRenewal) {
            updates["renewalDate"] = nowDate()
        }
        db.collection("members").document(member.id).update(updates).await()

        db.collection("membership_cards").document(member.id).update(
            mapOf(
                "status" to newStatus,
                "qrPayload" to "ARTCLUB|${member.membershipNumber}|${member.fullName}|$newStatus|${member.registrationDate}",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(
            actor = actor,
            actionType = if (isRenewal) "RENEW_MEMBER" else "STATUS_CHANGE_MEMBER",
            targetType = "MEMBER",
            targetId = member.id,
            targetName = "${member.fullName} (${member.membershipNumber})",
            previousValue = member.status,
            newValue = newStatus
        )
        if (newStatus == "SUSPENDED") {
            createNotification(
                category = "MEMBER_SUSPENDED",
                title = "تم إيقاف عضوية: ${member.membershipNumber}",
                body = member.fullName,
                referenceId = member.id
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "members/${member.id}")
        Result.failure(e)
    }

    suspend fun deleteMember(actor: UserAccount, member: Member): Result<Unit> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.DELETE_MEMBERS)) { "Insufficient permission: DELETE_MEMBERS" }
        db.collection("members").document(member.id).delete().await()
        db.collection("membership_cards").document(member.id).delete().await()
        logActivity(
            actor = actor,
            actionType = "DELETE_MEMBER",
            targetType = "MEMBER",
            targetId = member.id,
            targetName = "${member.fullName} (${member.membershipNumber})",
            previousValue = member.status
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "members/${member.id}")
        Result.failure(e)
    }

    // --- Supervisor Operations ---

    suspend fun addSupervisor(
        actor: UserAccount,
        fullName: String,
        username: String,
        phone: String,
        email: String,
        departmentId: String,
        departmentName: String,
        roleKey: String,
        permissions: List<String>,
        photoUrl: String
    ): Result<Unit> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.ADD_SUPERVISORS)) { "Insufficient permission: ADD_SUPERVISORS" }
        val targetRole = ClubRole.fromKey(roleKey)
        require(actor.clubRole() == ClubRole.SUPER_ADMIN || targetRole.rank < actor.clubRole().rank) {
            "Cannot assign a role equal or higher than your own"
        }

        val code = "SUP-${(1000..9999).random()}"
        val supRef = db.collection("supervisors").document()
        supRef.set(
            mapOf(
                "supervisorCode" to code,
                "fullName" to fullName.trim().take(120),
                "username" to username.trim().take(60),
                "photoUrl" to photoUrl.trim().take(500),
                "phone" to phone.trim().take(40),
                "email" to email.trim().take(200),
                "appointmentDate" to nowDate(),
                "departmentId" to departmentId.take(128),
                "departmentName" to departmentName.take(100),
                "permissionLevel" to targetRole.key,
                "permissions" to permissions.distinct(),
                "accountStatus" to "ACTIVE",
                "registeredMembersCount" to 0L,
                "linkedUserId" to "",
                "createdByUid" to uid,
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(
            actor = actor,
            actionType = "CREATE_SUPERVISOR",
            targetType = "SUPERVISOR",
            targetId = supRef.id,
            targetName = fullName.trim(),
            newValue = "$code (${targetRole.key})"
        )
        createNotification(
            category = "SUPERVISOR_APPOINTED",
            title = "تعيين مشرف جديد: $code",
            body = "${fullName.trim()} - $departmentName",
            referenceId = supRef.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "supervisors")
        Result.failure(e)
    }

    suspend fun updateSupervisorStatusOrPermissions(
        actor: UserAccount,
        supervisor: Supervisor,
        accountStatus: String? = null,
        departmentId: String? = null,
        departmentName: String? = null,
        permissionLevel: String? = null,
        permissions: List<String>? = null
    ): Result<Unit> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.EDIT_SUPERVISORS)) { "Insufficient permission: EDIT_SUPERVISORS" }
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (accountStatus != null) updates["accountStatus"] = accountStatus
        if (departmentId != null) updates["departmentId"] = departmentId
        if (departmentName != null) updates["departmentName"] = departmentName
        if (permissionLevel != null) updates["permissionLevel"] = permissionLevel
        if (permissions != null) updates["permissions"] = permissions.distinct()

        db.collection("supervisors").document(supervisor.id).update(updates).await()
        logActivity(
            actor = actor,
            actionType = "UPDATE_SUPERVISOR",
            targetType = "SUPERVISOR",
            targetId = supervisor.id,
            targetName = supervisor.fullName,
            newValue = accountStatus ?: permissionLevel ?: "Updated permissions"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "supervisors/${supervisor.id}")
        Result.failure(e)
    }

    suspend fun triggerSupervisorPasswordResetLog(actor: UserAccount, supervisor: Supervisor): Result<Unit> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.EDIT_SUPERVISORS)) { "Insufficient permission" }
        // Google Sign-In handles credential auth; if email/password is configured manually in Firebase Console, sendPasswordResetEmail handles it.
        // We record the security reset audit event and notify.
        logActivity(
            actor = actor,
            actionType = "SUPERVISOR_ACCESS_RESET",
            targetType = "SUPERVISOR",
            targetId = supervisor.id,
            targetName = supervisor.fullName,
            newValue = "Security credential reset issued for ${supervisor.email}"
        )
        createNotification(
            category = "SECURITY",
            title = "إعادة تعيين الوصول الأمني للمشرف",
            body = supervisor.fullName,
            referenceId = supervisor.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Role & User Permission Matrix (Anti-Escalation Enforced) ---

    suspend fun updateRolePermissions(
        actor: UserAccount,
        role: RoleDefinition,
        newPermissions: List<String>
    ): Result<Unit> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.ASSIGN_PERMISSIONS)) { "Insufficient permission: ASSIGN_PERMISSIONS" }
        require(role.roleKey != ClubRole.SUPER_ADMIN.key || actor.clubRole() == ClubRole.SUPER_ADMIN) {
            "Cannot modify SUPER_ADMIN role"
        }
        require(actor.clubRole() == ClubRole.SUPER_ADMIN || role.rank < actor.clubRole().rank) {
            "Cannot modify a role equal to or higher than your own"
        }
        val filtered = if (actor.clubRole() == ClubRole.SUPER_ADMIN) {
            newPermissions.distinct()
        } else {
            newPermissions.filter { actor.permissions.contains(it) }.distinct()
        }

        db.collection("roles").document(role.id).update(
            mapOf(
                "permissions" to filtered,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(
            actor = actor,
            actionType = "UPDATE_ROLE_PERMISSIONS",
            targetType = "ROLE",
            targetId = role.id,
            targetName = role.roleKey,
            previousValue = role.permissions.joinToString(","),
            newValue = filtered.joinToString(",")
        )
        createNotification(
            category = "PERMISSIONS_CHANGED",
            title = "تحديث مصفوفة الصلاحيات: ${role.nameEn}",
            body = "تم تعديل ${filtered.size} صلاحية",
            referenceId = role.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "roles/${role.id}")
        Result.failure(e)
    }

    suspend fun assignUserRoleAndPermissions(
        actor: UserAccount,
        targetUser: UserAccount,
        newRole: ClubRole,
        newPermissions: List<String>,
        accountStatus: String
    ): Result<Unit> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.ASSIGN_PERMISSIONS)) { "Insufficient permission: ASSIGN_PERMISSIONS" }
        require(targetUser.uid != actor.uid) { "Cannot self-modify your own role or permissions" }
        require(actor.clubRole() == ClubRole.SUPER_ADMIN || newRole.rank < actor.clubRole().rank) {
            "Cannot grant a role equal to or higher than your own"
        }
        val allowedPerms = if (actor.clubRole() == ClubRole.SUPER_ADMIN) {
            newPermissions.distinct()
        } else {
            newPermissions.filter { actor.permissions.contains(it) }.distinct()
        }

        db.collection("users").document(targetUser.uid).update(
            mapOf(
                "role" to newRole.key,
                "permissions" to allowedPerms,
                "accountStatus" to accountStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(
            actor = actor,
            actionType = "ASSIGN_USER_PERMISSIONS",
            targetType = "USER",
            targetId = targetUser.uid,
            targetName = targetUser.displayName,
            previousValue = targetUser.role,
            newValue = "${newRole.key} (${allowedPerms.size} perms)"
        )
        createNotification(
            recipientUid = targetUser.uid,
            isGlobal = false,
            category = "PERMISSIONS_CHANGED",
            title = "تحديث صلاحيات حسابك",
            body = "${newRole.nameAr} / ${newRole.nameEn}",
            referenceId = targetUser.uid
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.uid}")
        Result.failure(e)
    }

    // --- Membership Applications ---

    suspend fun submitApplication(
        actor: UserAccount,
        applicantName: String,
        username: String,
        phone: String,
        email: String,
        membershipType: String,
        departmentId: String,
        departmentName: String,
        photoUrl: String,
        notes: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val appRef = db.collection("membership_applications").document()
        appRef.set(
            mapOf(
                "applicantName" to applicantName.trim().take(120),
                "username" to username.trim().take(60),
                "phone" to phone.trim().take(40),
                "email" to email.trim().take(200),
                "photoUrl" to photoUrl.trim().take(500),
                "applicationDate" to nowDate(),
                "applicationTime" to nowTime(),
                "membershipType" to membershipType.ifBlank { "General" }.take(60),
                "departmentId" to departmentId.take(128),
                "departmentName" to departmentName.take(100),
                "assignedSupervisorId" to "",
                "assignedSupervisorName" to "",
                "status" to "NEW",
                "notes" to notes.trim().take(1000),
                "generatedMembershipNumber" to "",
                "submittedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        createNotification(
            category = "NEW_APPLICATION",
            title = "طلب عضوية جديد",
            body = applicantName.trim(),
            referenceId = appRef.id
        )
        logActivity(
            actor = actor,
            actionType = "SUBMIT_APPLICATION",
            targetType = "APPLICATION",
            targetId = appRef.id,
            targetName = applicantName.trim(),
            newValue = "NEW"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "membership_applications")
        Result.failure(e)
    }

    suspend fun reviewApplication(
        actor: UserAccount,
        application: MembershipApplication,
        newStatus: String,
        notes: String
    ): Result<String?> = try {
        requireUid()
        require(actor.hasPermission(ClubPermission.ADD_MEMBERS) || actor.hasPermission(ClubPermission.EDIT_MEMBERS)) {
            "Insufficient permission to review applications"
        }

        var generatedNum: String? = null
        if (newStatus == "APPROVED" && application.generatedMembershipNumber.isBlank()) {
            val memberResult = addMember(
                actor = actor,
                fullName = application.applicantName,
                username = application.username,
                phone = application.phone,
                email = application.email,
                dateOfBirth = "",
                membershipType = application.membershipType.ifBlank { "General" },
                departmentId = application.departmentId,
                departmentName = application.departmentName,
                supervisorId = application.assignedSupervisorId,
                supervisorName = application.assignedSupervisorName.ifBlank { actor.displayName },
                photoUrl = application.photoUrl,
                notes = notes.ifBlank { application.notes }
            )
            generatedNum = memberResult.getOrThrow().membershipNumber
        }

        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "notes" to notes.trim().take(1000),
            "assignedSupervisorName" to actor.displayName,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (generatedNum != null) {
            updates["generatedMembershipNumber"] = generatedNum
        }

        db.collection("membership_applications").document(application.id).update(updates).await()

        logActivity(
            actor = actor,
            actionType = "REVIEW_APPLICATION",
            targetType = "APPLICATION",
            targetId = application.id,
            targetName = application.applicantName,
            previousValue = application.status,
            newValue = generatedNum ?: newStatus
        )
        createNotification(
            recipientUid = application.submittedByUid,
            isGlobal = false,
            category = "APPLICATION_UPDATE",
            title = if (newStatus == "APPROVED") "تمت الموافقة على طلب العضوية" else "تحديث حالة طلب العضوية",
            body = generatedNum ?: newStatus,
            referenceId = application.id
        )
        Result.success(generatedNum)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "membership_applications/${application.id}")
        Result.failure(e)
    }

    // --- Departments & Groups ---

    suspend fun saveDepartment(
        actor: UserAccount,
        existingId: String? = null,
        nameAr: String,
        nameEn: String,
        description: String,
        kind: String,
        headSupervisorName: String,
        active: Boolean = true
    ): Result<Unit> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.MANAGE_DEPARTMENTS)) { "Insufficient permission: MANAGE_DEPARTMENTS" }
        if (existingId.isNullOrBlank()) {
            val ref = db.collection("departments").document()
            ref.set(
                mapOf(
                    "clubScope" to "ART_CLUB",
                    "nameAr" to nameAr.trim().take(100),
                    "nameEn" to nameEn.trim().take(100),
                    "description" to description.trim().take(500),
                    "kind" to kind,
                    "headSupervisorId" to "",
                    "headSupervisorName" to headSupervisorName.trim().take(120),
                    "memberCount" to 0L,
                    "active" to active,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(actor, "CREATE_DEPARTMENT", "DEPARTMENT", ref.id, nameEn.trim(), newValue = kind)
        } else {
            db.collection("departments").document(existingId).update(
                mapOf(
                    "nameAr" to nameAr.trim().take(100),
                    "nameEn" to nameEn.trim().take(100),
                    "description" to description.trim().take(500),
                    "kind" to kind,
                    "headSupervisorName" to headSupervisorName.trim().take(120),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(actor, "UPDATE_DEPARTMENT", "DEPARTMENT", existingId, nameEn.trim(), newValue = kind)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "departments")
        Result.failure(e)
    }

    // --- Club Settings ---

    suspend fun updateClubSettings(actor: UserAccount, settings: ClubSettings): Result<Unit> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.MANAGE_SETTINGS)) { "Insufficient permission: MANAGE_SETTINGS" }
        db.collection("club_settings").document("club_config").set(
            mapOf(
                "clubName" to settings.clubName.trim().take(120),
                "slogan" to settings.slogan.trim().take(250),
                "logoUrl" to settings.logoUrl.trim().take(500),
                "primaryAccentHex" to settings.primaryAccentHex.take(16),
                "secondaryAccentHex" to settings.secondaryAccentHex.take(16),
                "membershipCategories" to settings.membershipCategories.take(20),
                "autoApproveRegistrations" to settings.autoApproveRegistrations,
                "requireSupervisorAssignment" to settings.requireSupervisorAssignment,
                "backupSchedule" to settings.backupSchedule.take(40),
                "sessionTimeoutMinutes" to settings.sessionTimeoutMinutes.coerceIn(1L, 1440L),
                "defaultLanguage" to settings.defaultLanguage,
                "notificationsEnabled" to settings.notificationsEnabled,
                "allowMemberToMemberChat" to settings.allowMemberToMemberChat,
                "whoCanCreateGroups" to settings.whoCanCreateGroups.take(40),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logActivity(actor, "UPDATE_SETTINGS", "SETTINGS", "club_config", settings.clubName)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "club_settings/club_config")
        Result.failure(e)
    }

    // --- Backups & Restore ---

    suspend fun createBackupSnapshot(actor: UserAccount, backupName: String): Result<BackupRecord> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.MANAGE_BACKUPS)) { "Insufficient permission: MANAGE_BACKUPS" }

        val membersSnap = db.collection("members").get().await()
        val supervisorsSnap = db.collection("supervisors").get().await()
        val eventsSnap = db.collection("events").whereEqualTo("clubScope", "ART_CLUB").get().await()
        val deptsSnap = db.collection("departments").whereEqualTo("clubScope", "ART_CLUB").get().await()

        val rootJson = JSONObject().apply {
            put("createdAt", nowDate() + " " + nowTime())
            put("members", JSONArray(membersSnap.documents.map { doc ->
                JSONObject(doc.data ?: emptyMap<String, Any>()).apply { put("_docId", doc.id) }
            }))
            put("departments", JSONArray(deptsSnap.documents.map { doc ->
                JSONObject(doc.data ?: emptyMap<String, Any>()).apply { put("_docId", doc.id) }
            }))
        }.toString()

        val ref = db.collection("backup_records").document()
        ref.set(
            mapOf(
                "backupName" to backupName.ifBlank { "Backup_${nowDate()}_${nowTime()}" }.take(160),
                "createdByUid" to uid,
                "createdByName" to actor.displayName,
                "membersCount" to membersSnap.size().toLong(),
                "supervisorsCount" to supervisorsSnap.size().toLong(),
                "eventsCount" to eventsSnap.size().toLong(),
                "departmentsCount" to deptsSnap.size().toLong(),
                "snapshotJson" to rootJson.take(690000),
                "status" to "COMPLETED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logActivity(actor, "CREATE_BACKUP", "BACKUP", ref.id, backupName, newValue = "${membersSnap.size()} members")
        Result.success(
            BackupRecord(
                id = ref.id,
                backupName = backupName,
                createdByUid = uid,
                createdByName = actor.displayName,
                membersCount = membersSnap.size().toLong(),
                supervisorsCount = supervisorsSnap.size().toLong(),
                eventsCount = eventsSnap.size().toLong(),
                departmentsCount = deptsSnap.size().toLong(),
                snapshotJson = rootJson
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "backup_records")
        Result.failure(e)
    }

    suspend fun restoreFromBackup(actor: UserAccount, backup: BackupRecord): Result<Int> = try {
        val uid = requireUid()
        require(actor.hasPermission(ClubPermission.MANAGE_BACKUPS)) { "Insufficient permission: MANAGE_BACKUPS" }
        val json = JSONObject(backup.snapshotJson)
        val membersArr = json.optJSONArray("members") ?: JSONArray()
        var restored = 0
        for (i in 0 until membersArr.length()) {
            val obj = membersArr.getJSONObject(i)
            val docId = obj.optString("_docId").takeIf { it.isNotBlank() } ?: continue
            val docRef = db.collection("members").document(docId)
            if (!docRef.get().await().exists()) {
                val payload = mapOf(
                    "membershipNumber" to obj.optString("membershipNumber", "ART-000001"),
                    "fullName" to obj.optString("fullName", "Restored Member"),
                    "username" to obj.optString("username", "restored_$i"),
                    "photoUrl" to obj.optString("photoUrl", ""),
                    "phone" to obj.optString("phone", "0000"),
                    "email" to obj.optString("email", "restored@artclub.local"),
                    "dateOfBirth" to obj.optString("dateOfBirth", ""),
                    "registrationDate" to obj.optString("registrationDate", nowDate()),
                    "registrationTime" to obj.optString("registrationTime", nowTime()),
                    "membershipType" to obj.optString("membershipType", "General"),
                    "departmentId" to obj.optString("departmentId", ""),
                    "departmentName" to obj.optString("departmentName", ""),
                    "supervisorId" to obj.optString("supervisorId", ""),
                    "supervisorName" to obj.optString("supervisorName", actor.displayName),
                    "status" to obj.optString("status", "ACTIVE"),
                    "notes" to obj.optString("notes", ""),
                    "archived" to obj.optBoolean("archived", false),
                    "linkedUserId" to obj.optString("linkedUserId", ""),
                    "createdByUid" to uid,
                    "renewalDate" to obj.optString("renewalDate", nowDate()),
                    "lastActivityAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                restored++
            }
        }
        logActivity(actor, "RESTORE_BACKUP", "BACKUP", backup.id, backup.backupName, newValue = "Restored $restored members")
        Result.success(restored)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "backup_records/${backup.id}")
        Result.failure(e)
    }

    // --- Daily Member Attendance ---

    fun observeAttendanceRecords(): Flow<List<AttendanceRecord>> =
        db.collection("attendance_records")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<AttendanceRecord> { it.attendanceDate }
                            .thenByDescending { it.attendanceTime }
                    )
            }
            .handleStreamErrors(OperationType.LIST, "attendance_records")

    suspend fun recordOrUpdateAttendance(
        actor: UserAccount,
        member: Member,
        attendanceDate: String,
        status: String,
        notes: String = ""
    ): Result<Unit> = try {
        val uid = requireUid()
        val safeDate = attendanceDate.trim().ifBlank { nowDate() }.take(32)
        val docId = "${member.id}_${safeDate.replace("-", "")}"
        val ref = db.collection("attendance_records").document(docId)
        val snap = ref.get().await()
        val timeNow = nowTime()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "status" to status,
                    "attendanceTime" to timeNow,
                    "notes" to notes.trim().take(500),
                    "recordedByUid" to uid,
                    "recordedByName" to actor.displayName.ifBlank { actor.email }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "clubScope" to "ART_CLUB",
                    "memberId" to member.id,
                    "membershipNumber" to member.membershipNumber.ifBlank { "ART-000000" }.take(32),
                    "memberName" to member.fullName.ifBlank { "Member" }.take(120),
                    "departmentName" to member.departmentName.take(100),
                    "attendanceDate" to safeDate,
                    "attendanceTime" to timeNow,
                    "status" to status,
                    "notes" to notes.trim().take(500),
                    "recordedByUid" to uid,
                    "recordedByName" to actor.displayName.ifBlank { actor.email }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logActivity(
            actor = actor,
            actionType = "RECORD_ATTENDANCE",
            targetType = "ATTENDANCE",
            targetId = docId,
            targetName = "${member.fullName} ($safeDate)",
            newValue = status
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "attendance_records")
        Result.failure(e)
    }
}
