package com.example.data

import com.example.model.Announcement
import com.example.model.ChatMessage
import com.example.model.ClubEvent
import com.example.model.ClubRole
import com.example.model.CommunicationAssignment
import com.example.model.CommunityProfile
import com.example.model.ContentReport
import com.example.model.Conversation
import com.example.model.EventComment
import com.example.model.EventRegistration
import com.example.model.ModerationAction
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val managementRepo: ClubManagementRepository
) {
    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    private fun nowDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path)
        throw error
    }

    // --- Community Profiles ---

    fun observeCommunityProfiles(): Flow<List<CommunityProfile>> =
        db.collection("community_profiles")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName }
            }
            .handleStreamErrors(OperationType.LIST, "community_profiles")

    suspend fun updatePrivacyBio(bio: String, showLastSeen: Boolean): Result<Unit> = try {
        val uid = requireUid()
        db.collection("community_profiles").document(uid).update(
            mapOf(
                "bio" to bio.trim().take(400),
                "showLastSeen" to showLastSeen,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "community_profiles")
        Result.failure(e)
    }

    // --- Conversations & Real-time Chat ---

    fun observeConversations(uid: String): Flow<List<Conversation>> {
        val participantFlow = db.collection("conversations")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val publicFlow = db.collection("conversations")
            .whereEqualTo("isPublicClubChannel", true)
            .snapshots()
            .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        return combine(participantFlow, publicFlow) { priv, pub ->
            (priv + pub).distinctBy { it.id }
                .sortedByDescending { it.lastMessageAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        }.handleStreamErrors(OperationType.LIST, "conversations")
    }

    fun observeMessages(conversation: Conversation, uid: String): Flow<List<ChatMessage>> {
        val col = db.collection("conversations").document(conversation.id).collection("messages")
        val alignedQuery = if (conversation.isPublicClubChannel) {
            col.whereEqualTo("isPublicClubChannel", true)
        } else {
            col.whereArrayContains("participantUids", uid)
        }
        return alignedQuery
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .handleStreamErrors(OperationType.LIST, "conversations/${conversation.id}/messages")
    }

    suspend fun createGroupConversation(
        actor: UserAccount,
        title: String,
        description: String,
        groupCategory: String,
        departmentId: String,
        participantUids: List<String>,
        isPublicClubChannel: Boolean
    ): Result<String> = try {
        val uid = requireUid()
        val participants = (participantUids + uid).distinct()
        val ref = db.collection("conversations").document()
        ref.set(
            mapOf(
                "type" to "GROUP",
                "groupCategory" to groupCategory,
                "title" to title.trim().take(140),
                "description" to description.trim().take(400),
                "photoUrl" to "",
                "departmentId" to departmentId,
                "isPublicClubChannel" to isPublicClubChannel,
                "participantUids" to participants,
                "adminUids" to listOf(uid),
                "moderatorUids" to emptyList<String>(),
                "mutedByUids" to emptyList<String>(),
                "archivedByUids" to emptyList<String>(),
                "restricted" to false,
                "pinnedMessageId" to "",
                "pinnedMessageText" to "",
                "lastMessageText" to "تم إنشاء المجموعة",
                "lastMessageSenderName" to actor.displayName,
                "createdByUid" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        managementRepo.logActivity(actor, "CREATE_GROUP_CHAT", "CONVERSATION", ref.id, title.trim())
        managementRepo.createNotification(
            category = "GROUP_INVITE",
            title = "مجموعة جديدة: ${title.trim()}",
            body = description.trim(),
            referenceId = ref.id
        )
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    suspend fun startOrGetPrivateConversation(
        actor: UserAccount,
        targetUid: String,
        targetName: String,
        isSupportThread: Boolean = false
    ): Result<String> = try {
        val uid = requireUid()
        require(!actor.messagingRestricted) { "Your messaging privileges are currently restricted" }
        val sortedIds = listOf(uid, targetUid).sorted()
        val docId = if (isSupportThread) "sup_${sortedIds[0]}_${sortedIds[1]}" else "dm_${sortedIds[0]}_${sortedIds[1]}"
        val ref = db.collection("conversations").document(docId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "type" to if (isSupportThread) "SUPPORT" else "PRIVATE",
                    "groupCategory" to "PRIVATE_DM",
                    "title" to "${actor.displayName} • $targetName".take(140),
                    "description" to if (isSupportThread) "Official ART CLUB Support" else "Direct Private Conversation",
                    "photoUrl" to "",
                    "departmentId" to "",
                    "isPublicClubChannel" to false,
                    "participantUids" to listOf(uid, targetUid).distinct(),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "mutedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "restricted" to false,
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "",
                    "lastMessageText" to "",
                    "lastMessageSenderName" to "",
                    "createdByUid" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(docId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    suspend fun sendMessage(
        actor: UserAccount,
        conversation: Conversation,
        text: String,
        replyToId: String = "",
        replyToSnippet: String = "",
        forwardedFrom: String = "",
        attachmentType: String = "",
        attachmentUrl: String = "",
        attachmentName: String = ""
    ): Result<Unit> = try {
        val uid = requireUid()
        require(!actor.messagingRestricted) { "Messaging is restricted for this account" }
        require(!conversation.restricted) { "This conversation is restricted by moderation" }
        require(text.isNotBlank() || attachmentUrl.isNotBlank()) { "Message cannot be empty" }

        val participants = (conversation.participantUids + uid).distinct()
        val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document()
        msgRef.set(
            mapOf(
                "conversationId" to conversation.id,
                "participantUids" to participants,
                "isPublicClubChannel" to conversation.isPublicClubChannel,
                "senderUid" to uid,
                "senderName" to actor.displayName.ifBlank { actor.email },
                "senderPhotoUrl" to actor.photoUrl,
                "text" to text.trim().take(2000),
                "attachmentType" to attachmentType,
                "attachmentUrl" to attachmentUrl.take(1000),
                "attachmentName" to attachmentName.take(200),
                "replyToMessageId" to replyToId,
                "replyToSnippet" to replyToSnippet.take(250),
                "forwardedFrom" to forwardedFrom.take(120),
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "edited" to false,
                "deleted" to false,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("conversations").document(conversation.id).update(
            mapOf(
                "participantUids" to participants,
                "lastMessageText" to (text.trim().ifBlank { attachmentName }).take(400),
                "lastMessageSenderName" to actor.displayName,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (conversation.type == "PRIVATE" || conversation.type == "SUPPORT") {
            val recipientUid = conversation.participantUids.firstOrNull { it != uid }
            if (!recipientUid.isNullOrBlank()) {
                runCatching {
                    managementRepo.createNotification(
                        recipientUid = recipientUid,
                        isGlobal = false,
                        category = "NEW_MESSAGE",
                        title = actor.displayName.ifBlank { "ART CLUB" },
                        body = text.trim().ifBlank { attachmentName }.take(200),
                        referenceId = conversation.id
                    )
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages")
        Result.failure(e)
    }

    suspend fun toggleMessageReaction(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> = try {
        val uid = requireUid()
        val updated = message.reactions.toMutableMap()
        val currentList = updated[emoji]?.toMutableList() ?: mutableListOf()
        if (currentList.contains(uid)) currentList.remove(uid) else currentList.add(uid)
        if (currentList.isEmpty()) updated.remove(emoji) else updated[emoji] = currentList
        db.collection("conversations").document(conversationId).collection("messages").document(message.id)
            .update(
                mapOf(
                    "reactions" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
        Result.failure(e)
    }

    suspend fun editOrDeleteMessage(
        conversationId: String,
        message: ChatMessage,
        newText: String?,
        deleteMessage: Boolean
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (deleteMessage) {
            updates["deleted"] = true
            updates["text"] = "[تم حذف الرسالة / Message deleted]"
        } else if (newText != null) {
            updates["text"] = newText.trim().take(2000)
            updates["edited"] = true
        }
        db.collection("conversations").document(conversationId).collection("messages").document(message.id)
            .update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
        Result.failure(e)
    }

    suspend fun pinMessage(conversationId: String, message: ChatMessage, pinned: Boolean): Result<Unit> = try {
        requireUid()
        db.collection("conversations").document(conversationId).collection("messages").document(message.id)
            .update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
        db.collection("conversations").document(conversationId)
            .update(
                mapOf(
                    "pinnedMessageId" to if (pinned) message.id else "",
                    "pinnedMessageText" to if (pinned) message.text.take(300) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
        Result.failure(e)
    }

    suspend fun toggleMuteOrArchiveConversation(conversation: Conversation, mute: Boolean? = null, archive: Boolean? = null): Result<Unit> = try {
        val uid = requireUid()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (mute != null) {
            updates["mutedByUids"] = if (mute) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        }
        if (archive != null) {
            updates["archivedByUids"] = if (archive) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        }
        db.collection("conversations").document(conversation.id).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
        Result.failure(e)
    }

    suspend fun updateGroupManagement(
        actor: UserAccount,
        conversationId: String,
        title: String,
        description: String,
        participantUids: List<String>,
        adminUids: List<String>,
        moderatorUids: List<String>,
        restricted: Boolean
    ): Result<Unit> = try {
        requireUid()
        db.collection("conversations").document(conversationId).update(
            mapOf(
                "title" to title.trim().take(140),
                "description" to description.trim().take(400),
                "participantUids" to participantUids.distinct(),
                "adminUids" to adminUids.distinct(),
                "moderatorUids" to moderatorUids.distinct(),
                "restricted" to restricted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        managementRepo.logActivity(actor, "UPDATE_GROUP_SETTINGS", "CONVERSATION", conversationId, title.trim())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
        Result.failure(e)
    }

    // --- Administrative Communication Assignments ---

    fun observeCommunicationAssignments(): Flow<List<CommunicationAssignment>> =
        db.collection("communication_assignments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(CommunicationAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "communication_assignments")

    suspend fun createCommunicationAssignment(
        actor: UserAccount,
        supervisorUid: String,
        supervisorName: String,
        memberUid: String,
        memberName: String,
        assignmentType: String,
        notes: String
    ): Result<Unit> = try {
        val uid = requireUid()
        require(actor.clubRole() in listOf(ClubRole.SUPER_ADMIN, ClubRole.GENERAL_MANAGER, ClubRole.ADMINISTRATOR)) {
            "Only authorized administrators can manage communication assignments"
        }
        val convId = if (assignmentType != "RESTRICTED" && memberUid.isNotBlank() && supervisorUid.isNotBlank()) {
            val ids = listOf(supervisorUid, memberUid).sorted()
            val cid = "assign_${ids[0]}_${ids[1]}"
            val cRef = db.collection("conversations").document(cid)
            if (!cRef.get().await().exists()) {
                cRef.set(
                    mapOf(
                        "type" to if (assignmentType == "SUPPORT_THREAD") "SUPPORT" else "PRIVATE",
                        "groupCategory" to "PRIVATE_DM",
                        "title" to "$supervisorName ↔ $memberName".take(140),
                        "description" to notes.take(400),
                        "photoUrl" to "",
                        "departmentId" to "",
                        "isPublicClubChannel" to false,
                        "participantUids" to listOf(supervisorUid, memberUid).distinct(),
                        "adminUids" to listOf(supervisorUid),
                        "moderatorUids" to emptyList<String>(),
                        "mutedByUids" to emptyList<String>(),
                        "archivedByUids" to emptyList<String>(),
                        "restricted" to false,
                        "pinnedMessageId" to "",
                        "pinnedMessageText" to "",
                        "lastMessageText" to "Assigned Support / Mentoring Channel",
                        "lastMessageSenderName" to actor.displayName,
                        "createdByUid" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            cid
        } else ""

        val ref = db.collection("communication_assignments").document()
        ref.set(
            mapOf(
                "supervisorUid" to supervisorUid,
                "supervisorName" to supervisorName,
                "memberId" to memberUid,
                "memberName" to memberName,
                "memberUid" to memberUid,
                "departmentId" to "",
                "assignmentType" to assignmentType,
                "conversationId" to convId,
                "status" to "ACTIVE",
                "notes" to notes.trim().take(500),
                "assignedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        managementRepo.logActivity(
            actor = actor,
            actionType = "COMM_ASSIGNMENT_CREATE",
            targetType = "ASSIGNMENT",
            targetId = ref.id,
            targetName = "$supervisorName -> $memberName",
            newValue = assignmentType
        )
        managementRepo.createNotification(
            recipientUid = supervisorUid,
            isGlobal = false,
            category = "SUPERVISOR_ASSIGNMENT",
            title = "تعيين تواصل جديد",
            body = "$memberName ($assignmentType)",
            referenceId = ref.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "communication_assignments")
        Result.failure(e)
    }

    suspend fun updateCommunicationAssignmentStatus(
        actor: UserAccount,
        assignment: CommunicationAssignment,
        newStatus: String,
        newSupervisorUid: String = assignment.supervisorUid,
        newSupervisorName: String = assignment.supervisorName
    ): Result<Unit> = try {
        requireUid()
        db.collection("communication_assignments").document(assignment.id).update(
            mapOf(
                "status" to newStatus,
                "supervisorUid" to newSupervisorUid,
                "supervisorName" to newSupervisorName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        managementRepo.logActivity(
            actor,
            "COMM_ASSIGNMENT_UPDATE",
            "ASSIGNMENT",
            assignment.id,
            assignment.memberName,
            previousValue = "${assignment.supervisorName} (${assignment.status})",
            newValue = "$newSupervisorName ($newStatus)"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "communication_assignments/${assignment.id}")
        Result.failure(e)
    }

    // --- Events & Activities ---

    fun observeEvents(): Flow<List<ClubEvent>> =
        db.collection("events")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(ClubEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .handleStreamErrors(OperationType.LIST, "events")

    fun observeEventRegistrations(eventId: String): Flow<List<EventRegistration>> =
        db.collection("events").document(eventId).collection("registrations")
            .whereEqualTo("eventId", eventId)
            .snapshots()
            .map { snap ->
                snap.toObjects(EventRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .handleStreamErrors(OperationType.LIST, "events/$eventId/registrations")

    fun observeEventComments(eventId: String): Flow<List<EventComment>> =
        db.collection("events").document(eventId).collection("comments")
            .whereEqualTo("eventId", eventId)
            .snapshots()
            .map { snap ->
                snap.toObjects(EventComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .handleStreamErrors(OperationType.LIST, "events/$eventId/comments")

    suspend fun createEvent(
        actor: UserAccount,
        title: String,
        description: String,
        category: String,
        eventDate: String,
        startTime: String,
        endTime: String,
        location: String,
        onlineMeeting: Boolean,
        meetingLink: String,
        targetAudience: String,
        approvalRequired: Boolean,
        maxCapacity: Long,
        instructions: String,
        posterUrl: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection("events").document()
        ref.set(
            mapOf(
                "clubScope" to "ART_CLUB",
                "title" to title.trim().take(160),
                "description" to description.trim().take(2500),
                "posterUrl" to posterUrl.trim().take(500),
                "category" to category.take(80),
                "publicationDate" to nowDate(),
                "eventDate" to eventDate.ifBlank { nowDate() }.take(32),
                "startTime" to startTime.ifBlank { "18:00" }.take(32),
                "endTime" to endTime.ifBlank { "21:00" }.take(32),
                "location" to location.ifBlank { "ART CLUB Main Hall" }.take(200),
                "onlineMeeting" to onlineMeeting,
                "meetingLink" to meetingLink.trim().take(500),
                "publisherUid" to uid,
                "publisherName" to actor.displayName,
                "targetAudience" to targetAudience.ifBlank { "All Members" }.take(120),
                "approvalRequired" to approvalRequired,
                "maxCapacity" to maxCapacity.coerceIn(1L, 100000L),
                "registeredCount" to 0L,
                "interestedUids" to emptyList<String>(),
                "favoriteUids" to emptyList<String>(),
                "status" to "PUBLISHED",
                "instructions" to instructions.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        managementRepo.logActivity(actor, "CREATE_EVENT", "EVENT", ref.id, title.trim())
        managementRepo.createNotification(
            category = "EVENT_PUBLISHED",
            title = "فعالية جديدة: ${title.trim()}",
            body = "$eventDate • $location",
            referenceId = ref.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "events")
        Result.failure(e)
    }

    suspend fun updateEvent(
        actor: UserAccount,
        event: ClubEvent,
        title: String,
        description: String,
        category: String,
        eventDate: String,
        startTime: String,
        endTime: String,
        location: String,
        onlineMeeting: Boolean,
        meetingLink: String,
        targetAudience: String,
        approvalRequired: Boolean,
        maxCapacity: Long,
        instructions: String,
        posterUrl: String
    ): Result<Unit> = try {
        requireUid()
        db.collection("events").document(event.id).update(
            mapOf(
                "title" to title.trim().take(160),
                "description" to description.trim().take(2500),
                "posterUrl" to posterUrl.trim().take(500),
                "category" to category.take(80),
                "eventDate" to eventDate.ifBlank { event.eventDate }.take(32),
                "startTime" to startTime.ifBlank { event.startTime }.take(32),
                "endTime" to endTime.ifBlank { event.endTime }.take(32),
                "location" to location.ifBlank { event.location }.take(200),
                "onlineMeeting" to onlineMeeting,
                "meetingLink" to meetingLink.trim().take(500),
                "targetAudience" to targetAudience.ifBlank { "All Members" }.take(120),
                "approvalRequired" to approvalRequired,
                "maxCapacity" to maxCapacity.coerceIn(1L, 100000L),
                "instructions" to instructions.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        managementRepo.logActivity(actor, "UPDATE_EVENT", "EVENT", event.id, title.trim())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "events/${event.id}")
        Result.failure(e)
    }

    suspend fun deleteEvent(actor: UserAccount, event: ClubEvent): Result<Unit> = try {
        requireUid()
        db.collection("events").document(event.id).delete().await()
        managementRepo.logActivity(actor, "DELETE_EVENT", "EVENT", event.id, event.title)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "events/${event.id}")
        Result.failure(e)
    }

    suspend fun toggleEventInterestOrFavorite(event: ClubEvent, interested: Boolean? = null, favorite: Boolean? = null): Result<Unit> = try {
        val uid = requireUid()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (interested != null) {
            updates["interestedUids"] = if (interested) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        }
        if (favorite != null) {
            updates["favoriteUids"] = if (favorite) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        }
        db.collection("events").document(event.id).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "events/${event.id}")
        Result.failure(e)
    }

    suspend fun registerForEvent(actor: UserAccount, event: ClubEvent, membershipNumber: String = ""): Result<String> = try {
        val uid = requireUid()
        val regRef = db.collection("events").document(event.id).collection("registrations").document(uid)
        val newStatus = when {
            event.approvalRequired -> "PENDING_APPROVAL"
            event.registeredCount >= event.maxCapacity -> "WAITLIST"
            else -> "REGISTERED"
        }
        regRef.set(
            mapOf(
                "eventId" to event.id,
                "userId" to uid,
                "userName" to actor.displayName,
                "membershipNumber" to membershipNumber,
                "status" to newStatus,
                "attended" to false,
                "rating" to 0L,
                "feedback" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (newStatus == "REGISTERED") {
            db.collection("events").document(event.id).update(
                mapOf(
                    "registeredCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        managementRepo.createNotification(
            recipientUid = uid,
            isGlobal = false,
            category = "EVENT_REGISTRATION",
            title = "تسجيل فعالية: ${event.title}",
            body = newStatus,
            referenceId = event.id
        )
        Result.success(newStatus)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "events/${event.id}/registrations")
        Result.failure(e)
    }

    suspend fun cancelEventRegistration(event: ClubEvent, reg: EventRegistration): Result<Unit> = try {
        val uid = requireUid()
        db.collection("events").document(event.id).collection("registrations").document(uid).update(
            mapOf(
                "status" to "CANCELLED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if ((reg.status == "REGISTERED" || reg.status == "APPROVED") && event.registeredCount > 0) {
            db.collection("events").document(event.id).update(
                mapOf(
                    "registeredCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "events/${event.id}/registrations")
        Result.failure(e)
    }

    suspend fun updateRegistrationAdmin(
        actor: UserAccount,
        event: ClubEvent,
        reg: EventRegistration,
        newStatus: String? = null,
        attended: Boolean? = null
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (newStatus != null) updates["status"] = newStatus
        if (attended != null) updates["attended"] = attended
        db.collection("events").document(event.id).collection("registrations").document(reg.id)
            .update(updates).await()

        if (newStatus == "APPROVED" && reg.status != "APPROVED" && reg.status != "REGISTERED") {
            db.collection("events").document(event.id).update(
                mapOf(
                    "registeredCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        managementRepo.logActivity(actor, "EVENT_REG_UPDATE", "EVENT", event.id, reg.userName, newValue = newStatus ?: "Attended=$attended")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "events/${event.id}/registrations/${reg.id}")
        Result.failure(e)
    }

    suspend fun submitEventCommentAndFeedback(
        actor: UserAccount,
        eventId: String,
        commentText: String,
        rating: Long? = null
    ): Result<Unit> = try {
        val uid = requireUid()
        if (commentText.isNotBlank()) {
            db.collection("events").document(eventId).collection("comments").document().set(
                mapOf(
                    "eventId" to eventId,
                    "authorUid" to uid,
                    "authorName" to actor.displayName,
                    "text" to commentText.trim().take(800),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        if (rating != null && rating in 1L..5L) {
            val regRef = db.collection("events").document(eventId).collection("registrations").document(uid)
            if (regRef.get().await().exists()) {
                regRef.update(
                    mapOf(
                        "rating" to rating,
                        "feedback" to commentText.trim().take(600),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "events/$eventId/comments")
        Result.failure(e)
    }

    // --- Announcements ---

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("clubScope", "ART_CLUB")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<Announcement> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .handleStreamErrors(OperationType.LIST, "announcements")

    suspend fun createAnnouncement(
        actor: UserAccount,
        title: String,
        content: String,
        category: String,
        targetDepartmentName: String,
        pinned: Boolean,
        expirationDate: String,
        imageUrl: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection("announcements").document()
        ref.set(
            mapOf(
                "clubScope" to "ART_CLUB",
                "title" to title.trim().take(180),
                "content" to content.trim().take(3000),
                "imageUrl" to imageUrl.trim().take(500),
                "category" to category.take(80),
                "targetDepartmentId" to "",
                "targetDepartmentName" to targetDepartmentName.ifBlank { "All Departments" }.take(100),
                "pinned" to pinned,
                "scheduledDate" to nowDate(),
                "expirationDate" to expirationDate.trim().take(32),
                "publisherUid" to uid,
                "publisherName" to actor.displayName,
                "readByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        managementRepo.logActivity(actor, "PUBLISH_ANNOUNCEMENT", "ANNOUNCEMENT", ref.id, title.trim())
        managementRepo.createNotification(
            category = "ANNOUNCEMENT",
            title = "إعلان رسمي: ${title.trim()}",
            body = content.trim().take(200),
            referenceId = ref.id
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "announcements")
        Result.failure(e)
    }

    suspend fun markAnnouncementRead(announcementId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("announcements").document(announcementId).update(
            mapOf(
                "readByUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAnnouncement(actor: UserAccount, announcement: Announcement): Result<Unit> = try {
        requireUid()
        db.collection("announcements").document(announcement.id).delete().await()
        managementRepo.logActivity(actor, "DELETE_ANNOUNCEMENT", "ANNOUNCEMENT", announcement.id, announcement.title)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "announcements/${announcement.id}")
        Result.failure(e)
    }

    // --- Moderation & Safety ---

    fun observeContentReports(): Flow<List<ContentReport>> =
        db.collection("content_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "content_reports")

    fun observeModerationActions(): Flow<List<ModerationAction>> =
        db.collection("moderation_actions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(ModerationAction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(OperationType.LIST, "moderation_actions")

    suspend fun reportContent(
        actor: UserAccount,
        targetType: String,
        targetId: String,
        conversationId: String,
        reportedUid: String,
        reportedName: String,
        snippet: String,
        reason: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection("content_reports").document()
        ref.set(
            mapOf(
                "reporterUid" to uid,
                "reporterName" to actor.displayName,
                "targetType" to targetType,
                "targetId" to targetId,
                "conversationId" to conversationId,
                "reportedUid" to reportedUid,
                "reportedName" to reportedName,
                "snippet" to snippet.take(400),
                "reason" to reason.trim().take(500),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        managementRepo.logActivity(actor, "REPORT_CONTENT", targetType, targetId, reportedName, newValue = reason)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "content_reports")
        Result.failure(e)
    }

    suspend fun executeModerationAction(
        actor: UserAccount,
        report: ContentReport,
        actionType: String,
        reason: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val targetUid = report.reportedUid.ifBlank { report.targetId }
        val actionRef = db.collection("moderation_actions").document()
        actionRef.set(
            mapOf(
                "moderatorUid" to uid,
                "moderatorName" to actor.displayName,
                "targetUid" to targetUid,
                "targetName" to report.reportedName.ifBlank { "Member" },
                "actionType" to actionType,
                "reason" to reason.trim().take(500),
                "reportId" to report.id,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("content_reports").document(report.id).update(
            mapOf(
                "status" to "ACTION_TAKEN",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (targetUid.isNotBlank() && (actionType == "RESTRICT_MESSAGING" || actionType == "SUSPEND_COMMUNITY")) {
            val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (actionType == "RESTRICT_MESSAGING") userUpdates["messagingRestricted"] = true
            if (actionType == "SUSPEND_COMMUNITY") userUpdates["communityRestricted"] = true
            db.collection("users").document(targetUid).update(userUpdates).await()
        }

        if (actionType == "REMOVE_CONTENT" && report.conversationId.isNotBlank() && report.targetId.isNotBlank()) {
            db.collection("conversations").document(report.conversationId)
                .collection("messages").document(report.targetId)
                .update(
                    mapOf(
                        "deleted" to true,
                        "text" to "[Removed by Moderation]",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

        managementRepo.logActivity(
            actor = actor,
            actionType = "MODERATION_$actionType",
            targetType = "REPORT",
            targetId = report.id,
            targetName = report.reportedName,
            newValue = reason
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "moderation_actions")
        Result.failure(e)
    }
}
