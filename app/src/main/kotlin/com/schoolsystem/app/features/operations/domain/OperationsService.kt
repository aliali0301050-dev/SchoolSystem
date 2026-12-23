package com.schoolsystem.app.features.operations.domain

import com.schoolsystem.app.core.audit.AuditEvent
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.FeeAccount
import com.schoolsystem.app.domain.FeePayment
import com.schoolsystem.app.domain.MedicalRecord
import com.schoolsystem.app.domain.SchoolActivity
import com.schoolsystem.app.domain.StaffAttendance
import com.schoolsystem.app.domain.StaffMember
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.operations.data.OperationsRepository

class OperationsService(private val user: User) {
    private val repository = OperationsRepository()

    fun staff(): List<StaffMember> {
        requireRole("ADMIN")
        return repository.staff()
    }

    fun saveStaff(staff: StaffMember) {
        requireRole("ADMIN")
        DatabaseManager.transaction { connection ->
            repository.saveStaff(connection, staff)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "STAFF_SAVE", "staff=${staff.staffNumber}; name=${staff.fullName}")
            ))
        }
    }

    fun recordStaffAttendance(staffId: Long, date: String, status: String, note: String) {
        requireRole("ADMIN")
        require(status in setOf("PRESENT","ABSENT","LATE","LEAVE","EXCUSED"))
        DatabaseManager.transaction { connection ->
            repository.recordStaffAttendance(connection, staffId, date, status, note)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "STAFF_ATTENDANCE", "staffId=$staffId; date=$date; status=$status")
            ))
        }
    }

    fun staffAttendance(date: String): List<StaffAttendance> {
        requireRole("ADMIN")
        return repository.staffAttendance(date)
    }

    fun addStaffEvaluation(staffId: Long, date: String, type: String, score: Int, summary: String) {
        requireRole("ADMIN")
        DatabaseManager.transaction { connection ->
            repository.addEvaluation(connection, staffId, date, type, score, summary, user.fullName)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "STAFF_EVALUATION", "staffId=$staffId; score=$score")
            ))
        }
    }

    fun feeAccounts(): List<FeeAccount> {
        requireRole("ADMIN")
        return repository.feeAccounts()
    }

    fun setFeeAccount(studentId: Long, totalDue: Double) {
        requireRole("ADMIN")
        DatabaseManager.transaction { connection ->
            repository.setFeeAccount(connection, studentId, totalDue)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "FEE_ACCOUNT_SET", "studentId=$studentId; totalDue=$totalDue")
            ))
        }
    }

    fun recordFeePayment(studentId: Long, amount: Double, date: String, note: String): String {
        requireRole("ADMIN")
        return DatabaseManager.transaction { connection ->
            val receipt = repository.recordPayment(connection, studentId, amount, date, note, user.username)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "FEE_PAYMENT", "studentId=$studentId; amount=$amount; receipt=$receipt")
            ))
            receipt
        }
    }

    fun feePayments(limit: Int = 100): List<FeePayment> {
        requireRole("ADMIN")
        return repository.feePayments(limit)
    }

    fun addActivity(title: String, category: String, date: String, location: String, description: String) {
        requireRole("ADMIN", "COUNSELOR")
        DatabaseManager.transaction { connection ->
            repository.addActivity(connection, title, category, date, location, description)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "ACTIVITY_ADD", "title=$title; date=$date")
            ))
        }
    }

    fun activities(): List<SchoolActivity> =
        if (user.role in setOf("ADMIN","COUNSELOR","TEACHER")) repository.activities()
        else throw SecurityException("ليس لديك صلاحية عرض الأنشطة")

    fun addMedicalRecord(studentId: Long, date: String, type: String, details: String, treatment: String) {
        requireRole("ADMIN", "COUNSELOR")
        DatabaseManager.transaction { connection ->
            repository.addMedicalRecord(connection, studentId, date, type, details, treatment)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "MEDICAL_RECORD", "studentId=$studentId; type=$type")
            ))
        }
    }

    fun medicalRecords(studentId: Long): List<MedicalRecord> {
        requireRole("ADMIN", "COUNSELOR")
        return repository.medicalRecords(studentId)
    }

    fun language(): String = repository.setting("language", "ar")

    fun setLanguage(language: String) {
        requireRole("ADMIN")
        require(language in setOf("ar","en","ku"))
        DatabaseManager.transaction { connection ->
            repository.setSetting(connection, "language", language)
            AuditLogger.append(connection, listOf(
                AuditEvent(user.username, "LANGUAGE_CHANGE", "language=$language")
            ))
        }
    }

    private fun requireRole(vararg allowed: String) {
        if (user.role !in allowed) throw SecurityException("ليس لديك صلاحية تنفيذ هذه العملية")
    }
}
