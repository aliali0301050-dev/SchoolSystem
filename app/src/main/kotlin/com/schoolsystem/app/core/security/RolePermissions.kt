package com.schoolsystem.app.core.security

enum class Permission(val code: String, val displayName: String, val category: String) {
    VIEW_STUDENTS("VIEW_STUDENTS", "عرض سجلات الطلاب", "الطلاب"),
    EDIT_STUDENTS("EDIT_STUDENTS", "إضافة وتعديل الطلاب", "الطلاب"),
    DELETE_STUDENTS("DELETE_STUDENTS", "حذف الطلاب", "الطلاب"),
    RECORD_ATTENDANCE("RECORD_ATTENDANCE", "تسجيل الحضور والغياب", "الحضور"),
    MANAGE_GRADES("MANAGE_GRADES", "إدخال وتعديل الدرجات", "الدرجات"),
    MANAGE_BEHAVIOR("MANAGE_BEHAVIOR", "إدارة السلوك والانضباط", "السلوك"),
    MANAGE_QUESTIONS("MANAGE_QUESTIONS", "إدارة بنك الأسئلة والامتحانات", "الامتحانات"),
    EXPORT_REPORTS("EXPORT_REPORTS", "تصدير التقارير والنسخ الاحتياطي", "التقارير"),
    MANAGE_USERS("MANAGE_USERS", "إدارة المستخدمين وسجل التدقيق", "الإدارة")
}

data class RoleDefinition(
    val name: String,
    val description: String,
    val permissions: Set<Permission>
)

object RolePermissionsManager {

    val defaultRoles = mapOf(
        "ADMIN" to RoleDefinition(
            "مدير النظام",
            "صلاحيات كاملة على جميع الأقسام والإعدادات",
            Permission.values().toSet()
        ),
        "EXAM_COMMITTEE" to RoleDefinition(
            "لجنة الامتحانات",
            "إدارة بنك الأسئلة ورصد الدرجات وتصدير كشوفات الاختبارات",
            setOf(
                Permission.VIEW_STUDENTS,
                Permission.MANAGE_GRADES,
                Permission.MANAGE_QUESTIONS,
                Permission.EXPORT_REPORTS
            )
        ),
        "TEACHER" to RoleDefinition(
            "معلم / مدرس",
            "إدارة الطلاب والحضور والانضباط وبنك الأسئلة الخاص بمادته",
            setOf(
                Permission.VIEW_STUDENTS,
                Permission.EDIT_STUDENTS,
                Permission.RECORD_ATTENDANCE,
                Permission.MANAGE_BEHAVIOR,
                Permission.MANAGE_QUESTIONS,
                Permission.MANAGE_GRADES
            )
        ),
        "COUNSELOR" to RoleDefinition(
            "مرشد طلابي",
            "متابعة انضباط الطلاب والملاحظات السلوكية ومؤشرات خطر التسرب",
            setOf(
                Permission.VIEW_STUDENTS,
                Permission.MANAGE_BEHAVIOR,
                Permission.RECORD_ATTENDANCE
            )
        )
    )
}
