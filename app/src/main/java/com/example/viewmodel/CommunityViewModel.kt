package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityRepository
import com.example.model.Announcement
import com.example.model.ChatMessage
import com.example.model.ClubEvent
import com.example.model.CommunicationAssignment
import com.example.model.CommunityProfile
import com.example.model.ContentReport
import com.example.model.Conversation
import com.example.model.EventComment
import com.example.model.EventRegistration
import com.example.model.ModerationAction
import com.example.model.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CommunicationMetrics(
    val activeConversations: Int = 0,
    val groupChats: Int = 0,
    val privateChats: Int = 0,
    val upcomingEvents: Int = 0,
    val totalEventRegistrations: Int = 0,
    val publishedAnnouncements: Int = 0,
    val openReports: Int = 0
)

class CommunityViewModel(
    val communityRepo: CommunityRepository,
    val currentUserId: String
) : ViewModel() {

    private val _feedback = MutableSharedFlow<String>()
    val feedback = _feedback.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun <T> safeStream(fallback: T, block: () -> Flow<T>): StateFlow<T> = flow {
        emitAll(
            block().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(fallback)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), fallback)

    val profiles: StateFlow<List<CommunityProfile>> = safeStream(emptyList()) { communityRepo.observeCommunityProfiles() }
    val conversations: StateFlow<List<Conversation>> = safeStream(emptyList()) { communityRepo.observeConversations(currentUserId) }
    val assignments: StateFlow<List<CommunicationAssignment>> = safeStream(emptyList()) { communityRepo.observeCommunicationAssignments() }
    val events: StateFlow<List<ClubEvent>> = safeStream(emptyList()) { communityRepo.observeEvents() }
    val announcements: StateFlow<List<Announcement>> = safeStream(emptyList()) { communityRepo.observeAnnouncements() }
    val reports: StateFlow<List<ContentReport>> = safeStream(emptyList()) { communityRepo.observeContentReports() }
    val moderationActions: StateFlow<List<ModerationAction>> = safeStream(emptyList()) { communityRepo.observeModerationActions() }

    val commMetrics: StateFlow<CommunicationMetrics> = combine(
        conversations,
        events,
        announcements,
        reports
    ) { convs, evts, anns, reps ->
        CommunicationMetrics(
            activeConversations = convs.count { !it.archivedByUids.contains(currentUserId) },
            groupChats = convs.count { it.type == "GROUP" },
            privateChats = convs.count { it.type == "PRIVATE" || it.type == "SUPPORT" },
            upcomingEvents = evts.count { it.status in listOf("PUBLISHED", "UPCOMING", "ONGOING") },
            totalEventRegistrations = evts.sumOf { it.registeredCount.toInt() },
            publishedAnnouncements = anns.size,
            openReports = reps.count { it.status == "OPEN" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CommunicationMetrics())

    fun messagesFlow(conversation: Conversation): Flow<List<ChatMessage>> =
        communityRepo.observeMessages(conversation, currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun eventRegistrationsFlow(eventId: String): Flow<List<EventRegistration>> =
        communityRepo.observeEventRegistrations(eventId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun eventCommentsFlow(eventId: String): Flow<List<EventComment>> =
        communityRepo.observeEventComments(eventId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun runAction(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _busy.value = true
            val res = block()
            _busy.value = false
            res.onSuccess {
                if (!successMsg.isNullOrBlank()) _feedback.emit(successMsg)
            }.onFailure {
                _feedback.emit(it.localizedMessage ?: "Error")
            }
        }
    }

    fun openOrStartPrivateChat(actor: UserAccount, targetUid: String, targetName: String, isSupport: Boolean = false, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.startOrGetPrivateConversation(actor, targetUid, targetName, isSupport)
            _busy.value = false
            res.onSuccess(onReady).onFailure { _feedback.emit(it.localizedMessage ?: "Cannot start chat") }
        }
    }

    fun createGroup(
        actor: UserAccount,
        title: String,
        description: String,
        category: String,
        departmentId: String,
        participantUids: List<String>,
        isPublic: Boolean,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.createGroupConversation(actor, title, description, category, departmentId, participantUids, isPublic)
            _busy.value = false
            res.onSuccess(onCreated).onFailure { _feedback.emit(it.localizedMessage ?: "Failed to create group") }
        }
    }
}
