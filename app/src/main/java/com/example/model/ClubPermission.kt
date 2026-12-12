package com.example.model

enum class ClubPermission(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    VIEW_MEMBERS("VIEW_MEMBERS", "عرض الأعضاء", "View members"),
    ADD_MEMBERS("ADD_MEMBERS", "إضافة الأعضاء", "Add members"),
    EDIT_MEMBERS("EDIT_MEMBERS", "تعديل الأعضاء", "Edit members"),
    DELETE_MEMBERS("DELETE_MEMBERS", "حذف الأعضاء", "Delete members"),
    ARCHIVE_MEMBERS("ARCHIVE_MEMBERS", "أرشفة الأعضاء", "Archive members"),
    VIEW_SUPERVISORS("VIEW_SUPERVISORS", "عرض المشرفين", "View supervisors"),
    ADD_SUPERVISORS("ADD_SUPERVISORS", "إضافة المشرفين", "Add supervisors"),
    EDIT_SUPERVISORS("EDIT_SUPERVISORS", "تعديل المشرفين", "Edit supervisors"),
    DELETE_SUPERVISORS("DELETE_SUPERVISORS", "حذف المشرفين", "Delete supervisors"),
    ASSIGN_PERMISSIONS("ASSIGN_PERMISSIONS", "تعيين الصلاحيات", "Assign permissions"),
    VIEW_REGISTRATIONS("VIEW_REGISTRATIONS", "عرض سجلات التسجيل", "View registration records"),
    VIEW_REPORTS("VIEW_REPORTS", "عرض التقارير", "View reports"),
    EXPORT_REPORTS("EXPORT_REPORTS", "تصدير التقارير", "Export reports"),
    MANAGE_DEPARTMENTS("MANAGE_DEPARTMENTS", "إدارة الأقسام والمجموعات", "Manage departments"),
    MANAGE_SETTINGS("MANAGE_SETTINGS", "إدارة الإعدادات العامة", "Manage settings"),
    ACCESS_LOGS("ACCESS_LOGS", "الوصول لسجلات النشاط", "Access activity logs"),
    MANAGE_BACKUPS("MANAGE_BACKUPS", "إدارة النسخ الاحتياطي", "Manage backups");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromKey(key: String): ClubPermission? = entries.firstOrNull { it.key == key }
        val allKeys: List<String> = entries.map { it.key }
    }
}
