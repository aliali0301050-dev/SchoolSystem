package com.schoolsystem.app.domain

data class User(
    val id: Long,
    val username: String,
    val fullName: String,
    val role: String,
    val mustChangePassword: Boolean = false
)

data class Student(
    val id: Long,
    val studentNumber: String,
    val fullName: String,
    val grade: String,
    val className: String,
    val guardianName: String,
    val guardianPhone: String,
    val active: Boolean,
    val stage: String = "SECONDARY" // "PRIMARY" or "SECONDARY"
)

data class AttendanceRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val date: String,
    val status: String,
    val note: String
)

data class AttendanceInput(
    val studentId: Long,
    val date: String,
    val status: String,
    val note: String = ""
)

data class BehaviorRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val date: String,
    val category: String,
    val details: String,
    val points: Int
)

data class Subject(
    val id: Long,
    val name: String,
    val grade: String,
    val stage: String = "SECONDARY"
) {
    val localizedName: String
        get() {
            val key = when (name.trim()) {
                "التربية الإسلامية", "التربية الاسلامية", "اسلامية" -> "subject_islamic"
                "اللغة العربية", "عربي" -> "subject_arabic"
                "القراءة" -> "subject_reading"
                "اللغة الإنكليزية", "اللغة الانكليزية", "اللغة الإنجليزية", "انجليزي" -> "subject_english"
                "الرياضيات", "رياضيات" -> "subject_math"
                "العلوم", "علوم" -> "subject_science"
                "الاجتماعيات", "اجتماعيات" -> "subject_social"
                "التربية الوطنية" -> "subject_national"
                "التربية الأخلاقية", "اخلاقية", "الأخلاقية" -> "subject_ethics"
                "الحاسوب", "حاسوب" -> "subject_computer"
                "التربية الفنية", "فنية" -> "subject_art"
                "التربية الرياضية", "رياضة" -> "subject_sports"
                "النشيد" -> "subject_anthem"
                "الخط" -> "subject_calligraphy"
                "الأحياء", "احياء" -> "subject_biology"
                "الفيزياء", "فيزياء" -> "subject_physics"
                "الكيمياء", "كيمياء" -> "subject_chemistry"
                else -> return name
            }
            return com.schoolsystem.app.core.i18n.I18n.t(key)
        }

    val localizedStage: String
        get() = when (stage.trim().uppercase()) {
            "PRIMARY" -> com.schoolsystem.app.core.i18n.I18n.t("stage_primary")
            else -> com.schoolsystem.app.core.i18n.I18n.t("stage_secondary")
        }
}

data class Question(
    val id: Long,
    val subjectId: Long?,
    val prompt: String,
    val answer: String
)

data class NewQuestion(
    val prompt: String,
    val answer: String
)

data class GradeRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val subjectId: Long,
    val subjectName: String,
    val assessment: String,
    val score: Double,
    val maxScore: Double
)

data class GradeInput(
    val studentId: Long,
    val subjectId: Long,
    val assessment: String,
    val score: Double,
    val maxScore: Double
)

data class GradeAssessment(
    val percentage: Double,
    val suggestedGrade: String,
    val usLetterGrade: String = "",
    val gpa: Double = 0.0
)

data class DropoutAssessment(
    val riskScore: Int,
    val suggestedStatus: String,
    val reason: String
)

data class StudentDropoutSummary(
    val studentName: String,
    val absentDays: Int,
    val recordedDays: Int,
    val assessment: DropoutAssessment
)

data class DashboardMetrics(
    val activeStudents: Int,
    val recordedAttendance: Int,
    val absences: Int
)

data class AuditEntry(
    val id: Long,
    val username: String,
    val action: String,
    val details: String,
    val createdAt: String
)

data class StaffMember(
    val id: Long,
    val staffNumber: String,
    val fullName: String,
    val roleTitle: String,
    val department: String,
    val phone: String,
    val email: String,
    val active: Boolean,
    val notes: String = ""
)

data class StaffAttendance(
    val id: Long,
    val staffId: Long,
    val staffName: String,
    val date: String,
    val status: String,
    val note: String
)

data class StaffEvaluation(
    val id: Long,
    val staffId: Long,
    val staffName: String,
    val date: String,
    val evaluationType: String,
    val score: Int,
    val summary: String,
    val evaluator: String
)

data class FeeAccount(
    val studentId: Long,
    val studentName: String,
    val totalDue: Double,
    val totalPaid: Double,
    val balance: Double
)

data class FeePayment(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val amount: Double,
    val paymentDate: String,
    val receiptNumber: String,
    val note: String,
    val recordedBy: String
)

data class SchoolActivity(
    val id: Long,
    val title: String,
    val category: String,
    val date: String,
    val location: String,
    val description: String,
    val active: Boolean
)

data class MedicalRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val date: String,
    val recordType: String,
    val details: String,
    val treatment: String,
    val confidential: Boolean
)

data class ExamScheduleItem(
    val id: Long,
    val examDate: String,
    val dayName: String,
    val subjectId: Long?,
    val subjectName: String,
    val grade: String,
    val examTime: String,
    val hallName: String,
    val stage: String
)
