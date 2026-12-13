package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.data.ClubManagementRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardMetrics(
    val totalMembers: Int = 0,
    val registeredToday: Int = 0,
    val activeMembers: Int = 0,
    val suspendedMembers: Int = 0,
    val pendingApplications: Int = 0,
    val totalSupervisors: Int = 0,
    val totalAdmins: Int = 0,
    val dailyRegistrations: List<Pair<String, Int>> = emptyList(),
    val monthlyRegistrations: List<Pair<String, Int>> = emptyList(),
    val yearlyRegistrations: List<Pair<String, Int>> = emptyList()
)

class ArtClubViewModel(
    private val authRepo: AuthRepository,
    val managementRepo: ClubManagementRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _bootstrapped = MutableStateFlow(false)
    val bootstrapped: StateFlow<Boolean> = _bootstrapped.asStateFlow()

    init {
        viewModelScope.launch {
            authRepo.ensureSessionBootstrapped()
                .onSuccess { _bootstrapped.value = true }
                .onFailure { _toastMessage.emit(it.localizedMessage ?: "Session bootstrap failed") }
        }
    }

    private fun <T> Flow<T>.toSafeUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> safeListStream(
        fallback: T,
        block: () -> Flow<T>
    ): StateFlow<T> = flow {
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

    val currentAccount: StateFlow<UiState<UserAccount?>> =
        authRepo.observeCurrentUserAccount(currentUserId).toSafeUiState("Failed to load account")

    val members: StateFlow<List<Member>> = safeListStream(emptyList()) { managementRepo.observeMembers() }
    val supervisors: StateFlow<List<Supervisor>> = safeListStream(emptyList()) { managementRepo.observeSupervisors() }
    val applications: StateFlow<List<MembershipApplication>> = safeListStream(emptyList()) { managementRepo.observeApplications() }
    val departments: StateFlow<List<Department>> = safeListStream(emptyList()) { managementRepo.observeDepartments() }
    val roles: StateFlow<List<RoleDefinition>> = safeListStream(emptyList()) { managementRepo.observeRoles() }
    val users: StateFlow<List<UserAccount>> = safeListStream(emptyList()) { managementRepo.observeUsers() }
    val cards: StateFlow<List<MembershipCard>> = safeListStream(emptyList()) { managementRepo.observeMembershipCards() }
    val activityLogs: StateFlow<List<ActivityLog>> = safeListStream(emptyList()) { managementRepo.observeActivityLogs() }
    val notifications: StateFlow<List<ClubNotification>> = safeListStream(emptyList()) { managementRepo.observeNotifications(currentUserId) }
    val backups: StateFlow<List<BackupRecord>> = safeListStream(emptyList()) { managementRepo.observeBackups() }
    val clubSettings: StateFlow<ClubSettings> = safeListStream(ClubSettings()) { managementRepo.observeClubSettings() }
    val attendanceRecords: StateFlow<List<AttendanceRecord>> = safeListStream(emptyList()) { managementRepo.observeAttendanceRecords() }

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        members,
        applications,
        supervisors,
        users
    ) { memList, appList, supList, userList ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val activeCount = memList.count { it.status == "ACTIVE" && !it.archived }
        val suspendedCount = memList.count { it.status == "SUSPENDED" }
        val todayCount = memList.count { it.registrationDate == today }
        val pendingCount = appList.count { it.status in listOf("NEW", "UNDER_REVIEW", "NEEDS_INFO") }
        val adminsCount = userList.count {
            it.clubRole() in listOf(ClubRole.SUPER_ADMIN, ClubRole.GENERAL_MANAGER, ClubRole.ADMINISTRATOR)
        }

        val dailyGroups = memList.groupBy { it.registrationDate.takeIf { d -> d.length >= 10 } ?: today }
            .entries.sortedBy { it.key }.takeLast(7).map { it.key.takeLast(5) to it.value.size }
        val monthlyGroups = memList.groupBy { it.registrationDate.take(7).ifBlank { today.take(7) } }
            .entries.sortedBy { it.key }.takeLast(6).map { it.key to it.value.size }
        val yearlyGroups = memList.groupBy { it.registrationDate.take(4).ifBlank { today.take(4) } }
            .entries.sortedBy { it.key }.takeLast(5).map { it.key to it.value.size }

        DashboardMetrics(
            totalMembers = memList.size,
            registeredToday = todayCount,
            activeMembers = activeCount,
            suspendedMembers = suspendedCount,
            pendingApplications = pendingCount,
            totalSupervisors = supList.size,
            totalAdmins = adminsCount.coerceAtLeast(1),
            dailyRegistrations = dailyGroups,
            monthlyRegistrations = monthlyGroups,
            yearlyRegistrations = yearlyGroups
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    fun actorOrDefault(): UserAccount {
        return (currentAccount.value as? UiState.Success)?.data
            ?: UserAccount(uid = currentUserId, displayName = "Member", role = ClubRole.MEMBER.key)
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _toastMessage.emit(message) }
    }

    fun runAction(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess {
                if (!successMsg.isNullOrBlank()) _toastMessage.emit(successMsg)
            }.onFailure {
                _toastMessage.emit(it.localizedMessage ?: "Operation failed")
            }
        }
    }

    fun addMember(
        fullName: String,
        username: String,
        phone: String,
        email: String,
        dob: String,
        membershipType: String,
        department: Department?,
        supervisor: Supervisor?,
        photoUrl: String,
        notes: String,
        onCreated: (Member) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val actor = actorOrDefault()
            val res = managementRepo.addMember(
                actor = actor,
                fullName = fullName,
                username = username,
                phone = phone,
                email = email,
                dateOfBirth = dob,
                membershipType = membershipType,
                departmentId = department?.id.orEmpty(),
                departmentName = department?.nameEn.orEmpty(),
                supervisorId = supervisor?.id.orEmpty(),
                supervisorName = supervisor?.fullName ?: actor.displayName,
                photoUrl = photoUrl,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess { member ->
                _toastMessage.emit("✔ ${member.membershipNumber}")
                onCreated(member)
            }.onFailure {
                _toastMessage.emit(it.localizedMessage ?: "Failed to add member")
            }
        }
    }

    fun updateMember(
        member: Member,
        fullName: String,
        username: String,
        phone: String,
        email: String,
        dob: String,
        membershipType: String,
        department: Department?,
        photoUrl: String,
        notes: String,
        onDone: () -> Unit
    ) {
        runAction("✔") {
            val res = managementRepo.updateMember(
                actorOrDefault(), member, fullName, username, phone, email, dob,
                membershipType, department?.id.orEmpty(), department?.nameEn.orEmpty(), photoUrl, notes
            )
            if (res.isSuccess) onDone()
            res
        }
    }

    fun updateOwnProfile(displayName: String, username: String, phone: String, photoUrl: String) {
        runAction("✔") { authRepo.updateOwnProfile(displayName, username, phone, photoUrl) }
    }

    fun updateRolePermissions(role: RoleDefinition, permissions: List<String>) {
        runAction("✔") { managementRepo.updateRolePermissions(actorOrDefault(), role, permissions) }
    }

    fun assignUserRole(target: UserAccount, role: ClubRole, permissions: List<String>, status: String) {
        runAction("✔") { managementRepo.assignUserRoleAndPermissions(actorOrDefault(), target, role, permissions, status) }
    }

    fun hasPerm(permission: ClubPermission): Boolean = actorOrDefault().hasPermission(permission)
}
