package com.schoolsystem.app.core.security

import com.schoolsystem.app.core.database.BackupService
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.AttendanceInput
import com.schoolsystem.app.domain.AuditEntry
import com.schoolsystem.app.domain.GradeAssessment
import com.schoolsystem.app.domain.GradeInput
import com.schoolsystem.app.domain.NewQuestion
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.domain.GradingEngine
import com.schoolsystem.app.features.attendance.data.AttendanceRepository
import com.schoolsystem.app.features.behavior.data.BehaviorRepository
import com.schoolsystem.app.features.grades.data.GradeRepository
import com.schoolsystem.app.features.questionbank.data.QuestionBankRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.features.auth.data.UserRepository
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.audit.AuditEvent
import java.nio.file.Path

class SchoolService(private val user: User) {
    private val students = StudentRepository()
    private val attendance = AttendanceRepository()
    private val behavior = BehaviorRepository()
    private val grades = GradeRepository()
    private val questions = QuestionBankRepository()
    private val users = UserRepository()

    fun saveStudent(student: Student) {
        requireRole("ADMIN", "TEACHER")
        DatabaseManager.transaction { connection ->
            val old = if (student.id == 0L) null else students.findById(connection, student.id)
            students.save(connection, student)
            AuditLogger.append(
                connection,
                listOf(AuditEvent(user.username, "STUDENT_SAVE", "old=${old ?: "none"}; new=$student"))
            )
        }
    }

    fun deleteStudent(id: Long) {
        requireRole("ADMIN")
        DatabaseManager.transaction { connection ->
            val old = students.findById(connection, id) ?: throw IllegalArgumentException("الطالب غير موجود")
            students.delete(connection, id)
            AuditLogger.append(connection, listOf(AuditEvent(user.username, "STUDENT_DELETE", "old=$old; new=deleted")))
        }
    }

    fun recordAttendance(input: AttendanceInput) {
        recordAttendanceBatch(listOf(input))
    }

    fun recordAttendanceForAllActive(date: String, status: String) {
        requireRole("ADMIN", "TEACHER")
        val inputs = mutableListOf<AttendanceInput>()
        var offset = 0
        while (true) {
            val page = students.all(limit = 500, offset = offset, statusFilter = "ACTIVE")
            inputs += page.map { AttendanceInput(it.id, date, status) }
            if (page.size < 500) break
            offset += page.size
        }
        recordAttendanceBatch(inputs)
    }

    fun recordAttendanceBatch(inputs: List<AttendanceInput>) {
        requireRole("ADMIN", "TEACHER")
        DatabaseManager.transaction { connection ->
            val oldStatuses = inputs.groupBy { it.date }.flatMap { (date, dateInputs) ->
                dateInputs.chunked(500).flatMap { batch ->
                    attendance.statusesFor(connection, batch.map { it.studentId }, date).map { (studentId, status) ->
                        (studentId to date) to status
                    }
                }
            }.toMap()
            attendance.recordMany(connection, inputs)
            AuditLogger.append(
                connection,
                inputs.map { input ->
                    val old = oldStatuses[input.studentId to input.date] ?: "none"
                    AuditEvent(
                        user.username,
                        "ATTENDANCE_CHANGE",
                        "${input.date}: $old -> ${input.status}; studentId=${input.studentId}"
                    )
                }
            )
        }
    }

    fun addBehavior(studentId: Long, date: String, category: String, details: String, points: Int) {
        requireRole("ADMIN", "TEACHER", "COUNSELOR")
        DatabaseManager.transaction { connection ->
            behavior.add(connection, studentId, date, category, details, points)
            AuditLogger.append(
                connection,
                listOf(AuditEvent(user.username, "BEHAVIOR_ADD", "old=none; new=studentId=$studentId; $date; $category; points=$points; $details"))
            )
        }
    }

    fun addGrade(input: GradeInput) {
        addGrades(listOf(input))
    }

    fun assessGrade(score: Double, maxScore: Double): GradeAssessment =
        GradingEngine.assess(score, maxScore)

    fun addGrades(inputs: List<GradeInput>) {
        requireRole("ADMIN", "EXAM_COMMITTEE", "TEACHER")
        DatabaseManager.transaction { connection ->
            grades.addMany(connection, inputs)
            AuditLogger.append(
                connection,
                inputs.map {
                    AuditEvent(
                        user.username,
                        "GRADE_ADD",
                        "old=none; new=studentId=${it.studentId}, subjectId=${it.subjectId}, " +
                            "assessment=${it.assessment}, score=${it.score}/${it.maxScore}"
                    )
                }
            )
        }
    }

    fun updateGrade(id: Long, input: GradeInput) {
        requireRole("ADMIN", "EXAM_COMMITTEE")
        DatabaseManager.transaction { connection ->
            val old = grades.findById(connection, id) ?: throw IllegalArgumentException("الدرجة غير موجودة")
            grades.update(connection, id, input)
            AuditLogger.append(
                connection,
                listOf(
                    AuditEvent(
                        user.username,
                        "GRADE_UPDATE",
                        "old=${old.score}/${old.maxScore}; new=${input.score}/${input.maxScore}; " +
                            "studentId=${input.studentId}; subjectId=${input.subjectId}; assessment=${input.assessment}"
                    )
                )
            )
        }
    }

    fun addQuestion(subjectId: Long?, prompt: String, answer: String) {
        requireRole("ADMIN", "EXAM_COMMITTEE", "TEACHER")
        DatabaseManager.transaction { connection ->
            questions.add(connection, subjectId, prompt, answer)
            AuditLogger.append(
                connection,
                listOf(
                    AuditEvent(
                        user.username,
                        "QUESTION_ADD",
                        "old=none; new=subjectId=$subjectId; prompt=$prompt; answer=$answer"
                    )
                )
            )
        }
    }

    fun addQuestions(subjectId: Long?, newQuestions: List<NewQuestion>) {
        requireRole("ADMIN", "EXAM_COMMITTEE", "TEACHER")
        require(newQuestions.size in 1..6) { "اختر من سؤال واحد إلى ستة أسئلة" }
        val normalizedPrompts = newQuestions.map { it.prompt.trim().lowercase() }
        require(normalizedPrompts.distinct().size == normalizedPrompts.size) {
            "توجد أسئلة مكررة ضمن القائمة"
        }
        DatabaseManager.transaction { connection ->
            require(newQuestions.none { questions.containsPrompt(connection, subjectId, it.prompt) }) {
                "بعض الأسئلة موجودة مسبقاً في المادة المحددة"
            }
            questions.addMany(connection, subjectId, newQuestions)
            AuditLogger.append(
                connection,
                newQuestions.map {
                    AuditEvent(
                        user.username,
                        "QUESTION_ADD",
                        "old=none; new=subjectId=$subjectId; prompt=${it.prompt}; answer=${it.answer}"
                    )
                }
            )
        }
    }

    fun createUser(username: String, password: String, fullName: String, role: String) {
        requireRole("ADMIN")
        DatabaseManager.transaction { connection ->
            users.create(connection, username.trim(), password, fullName, role)
            AuditLogger.append(
                connection,
                listOf(AuditEvent(user.username, "USER_CREATE", "old=none; new=username=$username; fullName=$fullName; role=$role"))
            )
        }
    }

    fun users(): List<User> {
        requireRole("ADMIN")
        return users.all()
    }

    fun studentsForExport(): List<Student> {
        requireRole("ADMIN", "EXAM_COMMITTEE")
        val result = mutableListOf<Student>()
        var offset = 0
        while (true) {
            val page = students.all(limit = 500, offset = offset)
            result.addAll(page)
            if (page.size < 500) return result
            offset += page.size
        }
    }

    fun recordExport(path: String) {
        requireRole("ADMIN", "EXAM_COMMITTEE")
        recordChange("EXPORT", "none", path)
    }

    fun createBackup(): Path {
        requireRole("ADMIN")
        return BackupService.createBackup().also {
            recordChange("BACKUP_CREATE", "none", it.toString())
        }
    }

    fun auditEntries(): List<AuditEntry> {
        requireRole("ADMIN")
        return AuditLogger.recent()
    }

    fun canCreateBackup(): Boolean = user.role == "ADMIN"
    fun canDeleteStudent(): Boolean = user.role == "ADMIN"

    fun canAccessPage(page: String): Boolean = when (user.role) {
        "ADMIN" -> true
        "EXAM_COMMITTEE" -> page in setOf("dashboard", "questions", "grades", "reports", "exams", "fees")
        "TEACHER" -> page in setOf("dashboard", "students", "attendance", "behavior", "schedule", "questions", "grades", "activities", "exams", "fees")
        "COUNSELOR" -> page in setOf("dashboard", "behavior", "operations", "medical", "fees")
        else -> true
    }

    private fun recordChange(action: String, oldValue: String, newValue: String) {
        recordAuditAfterChange(
            listOf(AuditEvent(user.username, action, "old=$oldValue; new=$newValue"))
        )
    }

    private fun recordAuditAfterChange(events: List<AuditEvent>) {
        try {
            AuditLogger.recordMany(events)
        } catch (exception: Exception) {
            throw IllegalStateException(
                "تم حفظ التغيير، لكن تعذر تسجيله في سجل التدقيق: ${exception.message}",
                exception
            )
        }
    }

    private fun requireRole(vararg allowedRoles: String) {
        if (user.role !in allowedRoles) {
            throw SecurityException("ليس لديك صلاحية تنفيذ هذه العملية (${user.role})")
        }
    }
}
