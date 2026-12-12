package com.example.model

enum class ClubRole(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val rank: Int,
    val defaultPermissions: List<ClubPermission>
) {
    SUPER_ADMIN(
        key = "SUPER_ADMIN",
        nameAr = "المدير الأعلى (Super Admin)",
        nameEn = "Super Admin",
        rank = 100,
        defaultPermissions = ClubPermission.entries.toList()
    ),
    GENERAL_MANAGER(
        key = "GENERAL_MANAGER",
        nameAr = "المدير العام",
        nameEn = "General Manager",
        rank = 85,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.ADD_MEMBERS,
            ClubPermission.EDIT_MEMBERS,
            ClubPermission.ARCHIVE_MEMBERS,
            ClubPermission.VIEW_SUPERVISORS,
            ClubPermission.ADD_SUPERVISORS,
            ClubPermission.EDIT_SUPERVISORS,
            ClubPermission.VIEW_REGISTRATIONS,
            ClubPermission.VIEW_REPORTS,
            ClubPermission.EXPORT_REPORTS,
            ClubPermission.MANAGE_DEPARTMENTS,
            ClubPermission.ACCESS_LOGS
        )
    ),
    ADMINISTRATOR(
        key = "ADMINISTRATOR",
        nameAr = "إداري",
        nameEn = "Administrator",
        rank = 70,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.ADD_MEMBERS,
            ClubPermission.EDIT_MEMBERS,
            ClubPermission.ARCHIVE_MEMBERS,
            ClubPermission.VIEW_SUPERVISORS,
            ClubPermission.VIEW_REGISTRATIONS,
            ClubPermission.VIEW_REPORTS,
            ClubPermission.EXPORT_REPORTS,
            ClubPermission.MANAGE_DEPARTMENTS,
            ClubPermission.ACCESS_LOGS
        )
    ),
    GENERAL_SUPERVISOR(
        key = "GENERAL_SUPERVISOR",
        nameAr = "المشرف العام",
        nameEn = "General Supervisor",
        rank = 55,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.ADD_MEMBERS,
            ClubPermission.EDIT_MEMBERS,
            ClubPermission.VIEW_SUPERVISORS,
            ClubPermission.VIEW_REGISTRATIONS,
            ClubPermission.VIEW_REPORTS,
            ClubPermission.MANAGE_DEPARTMENTS
        )
    ),
    SUPERVISOR(
        key = "SUPERVISOR",
        nameAr = "مشرف",
        nameEn = "Supervisor",
        rank = 40,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.ADD_MEMBERS,
            ClubPermission.EDIT_MEMBERS,
            ClubPermission.VIEW_REGISTRATIONS
        )
    ),
    REGISTRATION_OFFICER(
        key = "REGISTRATION_OFFICER",
        nameAr = "مسؤول التسجيل",
        nameEn = "Registration Officer",
        rank = 25,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.ADD_MEMBERS,
            ClubPermission.VIEW_REGISTRATIONS
        )
    ),
    REPORT_VIEWER(
        key = "REPORT_VIEWER",
        nameAr = "عارض التقارير",
        nameEn = "Report Viewer",
        rank = 15,
        defaultPermissions = listOf(
            ClubPermission.VIEW_MEMBERS,
            ClubPermission.VIEW_REPORTS,
            ClubPermission.EXPORT_REPORTS
        )
    ),
    MEMBER(
        key = "MEMBER",
        nameAr = "عضو",
        nameEn = "Member",
        rank = 1,
        defaultPermissions = emptyList()
    );

    fun title(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun isStaff(): Boolean = this != MEMBER

    companion object {
        fun fromKey(key: String?): ClubRole =
            entries.firstOrNull { it.key == key } ?: MEMBER

        val staffRoles: List<ClubRole> = entries.filter { it != MEMBER }
    }
}
