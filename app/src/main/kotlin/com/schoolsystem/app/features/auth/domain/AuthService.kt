package com.schoolsystem.app.features.auth.domain

import com.schoolsystem.app.core.audit.AuditEvent
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.User
import org.mindrot.jbcrypt.BCrypt
import java.time.Instant
import java.time.temporal.ChronoUnit

class AuthService {
    companion object {
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_MINUTES = 15L
    }

    fun ensureInitialAdmin() {
        DatabaseManager.transaction { connection ->
            connection.prepareStatement("SELECT 1 FROM users LIMIT 1").use { query ->
                query.executeQuery().use { result ->
                    if (!result.next()) {
                        connection.prepareStatement(
                            "INSERT INTO users(username,password_hash,full_name,role,must_change_password) VALUES(?,?,?,?,1)"
                        ).use { insert ->
                            insert.setString(1, "admin")
                            insert.setString(2, BCrypt.hashpw("admin123", BCrypt.gensalt()))
                            insert.setString(3, "مدير النظام")
                            insert.setString(4, "ADMIN")
                            insert.executeUpdate()
                        }
                        AuditLogger.append(
                            connection,
                            listOf(AuditEvent("admin", "INITIAL_ADMIN_CREATED", "role=ADMIN; must_change_password=1"))
                        )
                    }
                }
            }
        }
    }

    fun authenticate(username: String, password: String): User? =
        DatabaseManager.transaction { connection ->
            connection.prepareStatement(
                """SELECT id, username, password_hash, full_name, role, must_change_password,
                          failed_login_attempts, lockout_until
                   FROM users WHERE username=? AND active=1"""
            ).use { query ->
                query.setString(1, username.trim())
                query.executeQuery().use { result ->
                    if (!result.next()) return@transaction null

                    val now = Instant.now()
                    val lockoutValue = result.getString("lockout_until").orEmpty()
                    if (lockoutValue.isNotBlank()) {
                        val lockedUntil = runCatching { Instant.parse(lockoutValue) }.getOrNull()
                        if (lockedUntil != null && lockedUntil.isAfter(now)) {
                            return@transaction null
                        }
                    }

                    val userId = result.getLong("id")
                    val hash = result.getString("password_hash")
                    if (!BCrypt.checkpw(password, hash)) {
                        val attempts = result.getInt("failed_login_attempts") + 1
                        val lockoutUntil = if (attempts >= MAX_FAILED_ATTEMPTS) {
                            now.plus(LOCKOUT_MINUTES, ChronoUnit.MINUTES).toString()
                        } else {
                            ""
                        }
                        connection.prepareStatement(
                            "UPDATE users SET failed_login_attempts=?, lockout_until=? WHERE id=?"
                        ).use { update ->
                            update.setInt(1, attempts)
                            update.setString(2, lockoutUntil)
                            update.setLong(3, userId)
                            update.executeUpdate()
                        }
                        AuditLogger.append(
                            connection,
                            listOf(AuditEvent(username.trim(), "LOGIN_FAILED", "failed_attempts=$attempts"))
                        )
                        return@transaction null
                    }

                    connection.prepareStatement(
                        "UPDATE users SET failed_login_attempts=0, lockout_until='' WHERE id=?"
                    ).use { update ->
                        update.setLong(1, userId)
                        update.executeUpdate()
                    }
                    User(
                        userId,
                        result.getString("username"),
                        result.getString("full_name"),
                        result.getString("role"),
                        result.getInt("must_change_password") == 1
                    )
                }
            }
        }

    fun changePassword(username: String, currentPassword: String, newPassword: String): Boolean {
        require(newPassword.length >= 8) { "كلمة المرور الجديدة يجب ألا تقل عن 8 أحرف" }
        return DatabaseManager.transaction { connection ->
            val currentHash = connection.prepareStatement(
                "SELECT password_hash FROM users WHERE username=? AND active=1"
            ).use { query ->
                query.setString(1, username)
                query.executeQuery().use { result ->
                    if (result.next()) result.getString("password_hash") else null
                }
            } ?: return@transaction false

            if (!BCrypt.checkpw(currentPassword, currentHash)) return@transaction false
            connection.prepareStatement(
                "UPDATE users SET password_hash=?, must_change_password=0, failed_login_attempts=0, lockout_until='' WHERE username=?"
            ).use { update ->
                update.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt()))
                update.setString(2, username)
                val changed = update.executeUpdate() == 1
                if (changed) {
                    AuditLogger.append(
                        connection,
                        listOf(AuditEvent(username, "CHANGE_PASSWORD", "old=password_hash; new=password_hash; must_change_password=0"))
                    )
                }
                changed
            }
        }
    }

    fun register(username: String, password: String, fullName: String, role: String): Boolean {
        require(username.isNotBlank()) { "اسم المستخدم مطلوب" }
        require(password.length >= 8) { "كلمة المرور يجب ألا تقل عن 8 أحرف" }
        require(fullName.isNotBlank()) { "الاسم الكامل مطلوب" }
        require(role in setOf("ADMIN", "EXAM_COMMITTEE", "TEACHER", "COUNSELOR", "STAFF")) { "الدور غير صالح" }

        return DatabaseManager.transaction { connection ->
            val exists = connection.prepareStatement("SELECT 1 FROM users WHERE username=?").use { query ->
                query.setString(1, username.trim())
                query.executeQuery().next()
            }
            if (exists) throw IllegalArgumentException("اسم المستخدم مستخدم مسبقاً، اختر اسم مستخدم آخر")

            connection.prepareStatement(
                "INSERT INTO users(username, password_hash, full_name, role, active, must_change_password) VALUES(?,?,?,?,1,0)"
            ).use { insert ->
                insert.setString(1, username.trim())
                insert.setString(2, BCrypt.hashpw(password, BCrypt.gensalt()))
                insert.setString(3, fullName.trim())
                insert.setString(4, role)
                insert.executeUpdate()
            }
            AuditLogger.append(connection, listOf(AuditEvent(username.trim(), "USER_REGISTER", "role=$role")))
            true
        }
    }

    fun resetPassword(username: String, newPassword: String): Boolean {
        require(username.isNotBlank()) { "اسم المستخدم مطلوب" }
        require(newPassword.length >= 8) { "كلمة المرور الجديدة يجب ألا تقل عن 8 أحرف" }

        return DatabaseManager.transaction { connection ->
            val userId = connection.prepareStatement("SELECT id FROM users WHERE username=? AND active=1").use { query ->
                query.setString(1, username.trim())
                query.executeQuery().use { if (it.next()) it.getLong("id") else null }
            } ?: throw IllegalArgumentException("اسم المستخدم غير موجود أو الحساب معطل")

            connection.prepareStatement(
                "UPDATE users SET password_hash=?, must_change_password=0, failed_login_attempts=0, lockout_until='' WHERE id=?"
            ).use { update ->
                update.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt()))
                update.setLong(2, userId)
                val updated = update.executeUpdate() == 1
                if (updated) {
                    AuditLogger.append(connection, listOf(AuditEvent(username.trim(), "PASSWORD_RESET", "status=success")))
                }
                updated
            }
        }
    }
}
