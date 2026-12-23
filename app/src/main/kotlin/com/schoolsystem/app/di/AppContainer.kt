package com.schoolsystem.app.di

import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.attendance.data.AttendanceRepository
import com.schoolsystem.app.features.auth.data.UserRepository
import com.schoolsystem.app.features.auth.domain.AuthService
import com.schoolsystem.app.features.behavior.data.BehaviorRepository
import com.schoolsystem.app.features.dashboard.data.DashboardRepository
import com.schoolsystem.app.features.grades.data.GradeRepository
import com.schoolsystem.app.features.grades.data.SubjectRepository
import com.schoolsystem.app.features.questionbank.data.QuestionBankRepository
import com.schoolsystem.app.features.schedule.data.ScheduleRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.core.security.SchoolService

class AppContainer {
    val authService: AuthService by lazy { AuthService() }
    val studentRepository: StudentRepository by lazy { StudentRepository() }
    val attendanceRepository: AttendanceRepository by lazy { AttendanceRepository() }
    val behaviorRepository: BehaviorRepository by lazy { BehaviorRepository() }
    val gradeRepository: GradeRepository by lazy { GradeRepository() }
    val questionBankRepository: QuestionBankRepository by lazy { QuestionBankRepository() }
    val subjectRepository: SubjectRepository by lazy { SubjectRepository() }
    val userRepository: UserRepository by lazy { UserRepository() }
    val dashboardRepository: DashboardRepository by lazy { DashboardRepository() }
    val scheduleRepository: ScheduleRepository by lazy { ScheduleRepository() }

    fun createSchoolService(user: User): SchoolService = SchoolService(user)
}
