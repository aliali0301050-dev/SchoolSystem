package com.schoolsystem.app.features.schedule.domain

import com.schoolsystem.app.core.audit.AuditEvent
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.schedule.data.ExamRow
import com.schoolsystem.app.features.schedule.data.MasterScheduleRow
import com.schoolsystem.app.features.schedule.data.ScheduleRepository
import com.schoolsystem.app.features.schedule.data.TimetableSlot
import java.sql.Connection

class ScheduleService(private val user: User) {
    private val repository = ScheduleRepository()

    val canEditTimetable = user.role in setOf("ADMIN", "TEACHER", "EXAM_COMMITTEE")
    val canEditExams = user.role in setOf("ADMIN", "TEACHER", "EXAM_COMMITTEE")

    fun timetable(stage: String, grade: String, className: String): List<TimetableSlot> {
        requireViewer()
        return repository.timetable(stage, grade, className)
    }

    fun teacherConflicts(stage: String, excludeGrade: String, excludeClass: String): Map<Triple<String, Int, String>, com.schoolsystem.app.features.schedule.data.TeacherConflict> {
        requireViewer()
        return repository.teacherConflicts(stage, excludeGrade, excludeClass)
    }

    fun teacherSuggestions(stage: String): List<String> {
        requireViewer()
        return repository.teacherSuggestions(stage)
    }

    fun allMasterSlots(stage: String): List<MasterScheduleRow> {
        requireViewer()
        return repository.allMasterSlots(stage)
    }

    fun exams(stage: String): List<ExamRow> {
        requireViewer()
        return repository.exams(stage)
    }

    fun saveTimetable(stage: String, grade: String, className: String, slots: List<TimetableSlot>) {
        if (!canEditTimetable) deny()
        change("TIMETABLE_SAVE", "$stage; $grade; $className; slots=$slots") {
            repository.saveTimetable(it, stage, grade, className, slots)
        }
    }

    fun addExam(exam: ExamRow) {
        if (!canEditExams) deny()
        change("EXAM_ADD", exam.toString()) { repository.addExam(it, exam) }
    }

    fun deleteExam(exam: ExamRow) {
        if (!canEditExams) deny()
        change("EXAM_DELETE", exam.toString()) { repository.deleteExam(it, exam.id) }
    }

    private fun change(action: String, details: String, block: (Connection) -> Unit) {
        DatabaseManager.transaction { connection ->
            block(connection)
            AuditLogger.append(connection, listOf(AuditEvent(user.username, action, details)))
        }
    }

    private fun requireViewer() {
        if (user.role !in setOf("ADMIN", "TEACHER", "EXAM_COMMITTEE")) deny()
    }

    private fun deny(): Nothing =
        throw SecurityException("ليس لديك صلاحية تنفيذ هذه العملية (${user.role})")
}
