package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    // Primary Bottom Tabs
    @Serializable data object Dashboard : AppRoute
    @Serializable data object MembersList : AppRoute
    @Serializable data object CommunityHome : AppRoute
    @Serializable data object EventsFeed : AppRoute
    @Serializable data object AdminHub : AppRoute

    // Management Screens (1..19)
    @Serializable data object AddMember : AppRoute
    @Serializable data class MemberProfile(val memberId: String) : AppRoute
    @Serializable data class EditMember(val memberId: String) : AppRoute
    @Serializable data object SupervisorsList : AppRoute
    @Serializable data object AddSupervisor : AppRoute
    @Serializable data class SupervisorProfile(val supervisorId: String) : AppRoute
    @Serializable data object PermissionsManagement : AppRoute
    @Serializable data object Applications : AppRoute
    @Serializable data object Departments : AppRoute
    @Serializable data object ActivityLogs : AppRoute
    @Serializable data object Reports : AppRoute
    @Serializable data class MembershipCard(val memberId: String = "") : AppRoute
    @Serializable data object Notifications : AppRoute
    @Serializable data object GeneralSettings : AppRoute
    @Serializable data object BackupRestore : AppRoute
    @Serializable data object UserAccountSettings : AppRoute

    // Community & Communication Screens (20..37)
    @Serializable data object GroupChats : AppRoute
    @Serializable data object PrivateMessages : AppRoute
    @Serializable data class IndividualConversation(val conversationId: String) : AppRoute
    @Serializable data class GroupConversation(val conversationId: String) : AppRoute
    @Serializable data class GroupManagement(val conversationId: String) : AppRoute
    @Serializable data object CreateGroup : AppRoute
    @Serializable data object CommunicationAssignments : AppRoute
    @Serializable data object CreateEvent : AppRoute
    @Serializable data class EventDetails(val eventId: String) : AppRoute
    @Serializable data class EventRegistrations(val eventId: String) : AppRoute
    @Serializable data class EventAttendance(val eventId: String) : AppRoute
    @Serializable data object Announcements : AppRoute
    @Serializable data object CreateAnnouncement : AppRoute
    @Serializable data class CommunityProfileDetail(val uid: String) : AppRoute
    @Serializable data object ModerationCenter : AppRoute
    @Serializable data object CommunicationSettings : AppRoute
    @Serializable data object AttendanceManagement : AppRoute
    @Serializable data class EditEvent(val eventId: String) : AppRoute
}
