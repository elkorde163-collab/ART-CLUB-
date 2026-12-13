package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val phone: String = "",
    val role: String = ClubRole.MEMBER.key,
    val permissions: List<String> = emptyList(),
    val departmentId: String = "",
    val accountStatus: String = "ACTIVE",
    val communityRestricted: Boolean = false,
    val messagingRestricted: Boolean = false,
    val failedLoginAttempts: Long = 0L,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun clubRole(): ClubRole = ClubRole.fromKey(role)

    fun hasPermission(perm: ClubPermission): Boolean {
        if (clubRole() == ClubRole.SUPER_ADMIN && accountStatus == "ACTIVE") return true
        return accountStatus == "ACTIVE" && permissions.contains(perm.key)
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val clubScope: String = "ART_CLUB",
    val fullName: String = "",
    val membershipNumber: String = "",
    val departmentName: String = "",
    val membershipCategory: String = "General",
    val accountStatus: String = "ACTIVE",
    val assignedSupervisorName: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val online: Boolean = true,
    val showLastSeen: Boolean = true,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoleDefinition(
    @DocumentId val id: String = "",
    val clubScope: String = "ART_CLUB",
    val roleKey: String = ClubRole.MEMBER.key,
    val nameAr: String = "",
    val nameEn: String = "",
    val rank: Long = 1L,
    val permissions: List<String> = emptyList(),
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val membershipNumber: String = "",
    val fullName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val phone: String = "",
    val email: String = "",
    val dateOfBirth: String = "",
    val registrationDate: String = "",
    val registrationTime: String = "",
    val membershipType: String = "Standard",
    val departmentId: String = "",
    val departmentName: String = "",
    val supervisorId: String = "",
    val supervisorName: String = "",
    val status: String = "ACTIVE",
    val notes: String = "",
    val archived: Boolean = false,
    val linkedUserId: String = "",
    val createdByUid: String = "",
    val renewalDate: String = "",
    @ServerTimestamp val lastActivityAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Supervisor(
    @DocumentId val id: String = "",
    val supervisorCode: String = "",
    val fullName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val phone: String = "",
    val email: String = "",
    val appointmentDate: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val permissionLevel: String = ClubRole.SUPERVISOR.key,
    val permissions: List<String> = emptyList(),
    val accountStatus: String = "ACTIVE",
    val registeredMembersCount: Long = 0L,
    val linkedUserId: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MembershipApplication(
    @DocumentId val id: String = "",
    val applicantName: String = "",
    val username: String = "",
    val phone: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val applicationDate: String = "",
    val applicationTime: String = "",
    val membershipType: String = "General",
    val departmentId: String = "",
    val departmentName: String = "",
    val assignedSupervisorId: String = "",
    val assignedSupervisorName: String = "",
    val status: String = "NEW",
    val notes: String = "",
    val generatedMembershipNumber: String = "",
    val submittedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Department(
    @DocumentId val id: String = "",
    val clubScope: String = "ART_CLUB",
    val nameAr: String = "",
    val nameEn: String = "",
    val description: String = "",
    val kind: String = "DEPARTMENT",
    val headSupervisorId: String = "",
    val headSupervisorName: String = "",
    val memberCount: Long = 0L,
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr.ifBlank { nameEn } else nameEn.ifBlank { nameAr }
}

@Keep
@IgnoreExtraProperties
data class MembershipCard(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val membershipNumber: String = "",
    val fullName: String = "",
    val membershipCategory: String = "",
    val registrationDate: String = "",
    val status: String = "ACTIVE",
    val qrPayload: String = "",
    val photoUrl: String = "",
    val issuedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val operationResult: String = "SUCCESS",
    val dateText: String = "",
    val timeText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClubNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    @get:PropertyName("isGlobal") @PropertyName("isGlobal")
    val isGlobal: Boolean = false,
    val category: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val referenceId: String = "",
    val readByUids: List<String> = emptyList(),
    val senderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val type: String = "GROUP",
    val groupCategory: String = "CUSTOM",
    val title: String = "",
    val description: String = "",
    val photoUrl: String = "",
    val departmentId: String = "",
    @get:PropertyName("isPublicClubChannel") @PropertyName("isPublicClubChannel")
    val isPublicClubChannel: Boolean = false,
    val participantUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val moderatorUids: List<String> = emptyList(),
    val mutedByUids: List<String> = emptyList(),
    val archivedByUids: List<String> = emptyList(),
    val restricted: Boolean = false,
    val pinnedMessageId: String = "",
    val pinnedMessageText: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderName: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantUids: List<String> = emptyList(),
    @get:PropertyName("isPublicClubChannel") @PropertyName("isPublicClubChannel")
    val isPublicClubChannel: Boolean = false,
    val senderUid: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String = "",
    val text: String = "",
    val attachmentType: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val replyToMessageId: String = "",
    val replyToSnippet: String = "",
    val forwardedFrom: String = "",
    val reactions: Map<String, List<String>> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunicationAssignment(
    @DocumentId val id: String = "",
    val supervisorUid: String = "",
    val supervisorName: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberUid: String = "",
    val departmentId: String = "",
    val assignmentType: String = "ONE_TO_ONE",
    val conversationId: String = "",
    val status: String = "ACTIVE",
    val notes: String = "",
    val assignedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClubEvent(
    @DocumentId val id: String = "",
    val clubScope: String = "ART_CLUB",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val category: String = "Artistic Events",
    val publicationDate: String = "",
    val eventDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val location: String = "",
    val onlineMeeting: Boolean = false,
    val meetingLink: String = "",
    val publisherUid: String = "",
    val publisherName: String = "",
    val targetAudience: String = "All Members",
    val approvalRequired: Boolean = false,
    val maxCapacity: Long = 100L,
    val registeredCount: Long = 0L,
    val interestedUids: List<String> = emptyList(),
    val favoriteUids: List<String> = emptyList(),
    val status: String = "PUBLISHED",
    val instructions: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventRegistration(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val userId: String = "",
    val userName: String = "",
    val membershipNumber: String = "",
    val status: String = "REGISTERED",
    val attended: Boolean = false,
    val rating: Long = 0L,
    val feedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventComment(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val clubScope: String = "ART_CLUB",
    val title: String = "",
    val content: String = "",
    val imageUrl: String = "",
    val category: String = "Administrative Decisions",
    val targetDepartmentId: String = "",
    val targetDepartmentName: String = "",
    val pinned: Boolean = false,
    val scheduledDate: String = "",
    val expirationDate: String = "",
    val publisherUid: String = "",
    val publisherName: String = "",
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "MESSAGE",
    val targetId: String = "",
    val conversationId: String = "",
    val reportedUid: String = "",
    val reportedName: String = "",
    val snippet: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationAction(
    @DocumentId val id: String = "",
    val moderatorUid: String = "",
    val moderatorName: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val actionType: String = "WARNING",
    val reason: String = "",
    val reportId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupRecord(
    @DocumentId val id: String = "",
    val backupName: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val membersCount: Long = 0L,
    val supervisorsCount: Long = 0L,
    val eventsCount: Long = 0L,
    val departmentsCount: Long = 0L,
    val snapshotJson: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClubSettings(
    @DocumentId val id: String = "",
    val clubName: String = "ART CLUB",
    val slogan: String = "MORE THAN A CLUB — A COMMUNITY OF CREATIVITY AND EXCELLENCE.",
    val logoUrl: String = "",
    val primaryAccentHex: String = "#D4AF37",
    val secondaryAccentHex: String = "#6D28D9",
    val membershipCategories: List<String> = listOf("VIP", "Gold", "Artist", "Musician", "General"),
    val autoApproveRegistrations: Boolean = false,
    val requireSupervisorAssignment: Boolean = true,
    val backupSchedule: String = "DAILY",
    val sessionTimeoutMinutes: Long = 30L,
    val defaultLanguage: String = "ar",
    val notificationsEnabled: Boolean = true,
    val allowMemberToMemberChat: Boolean = true,
    val whoCanCreateGroups: String = "STAFF",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val clubScope: String = "ART_CLUB",
    val memberId: String = "",
    val membershipNumber: String = "",
    val memberName: String = "",
    val departmentName: String = "",
    val attendanceDate: String = "",
    val attendanceTime: String = "",
    val status: String = "PRESENT",
    val notes: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

