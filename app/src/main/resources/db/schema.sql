PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS app_metadata (
    metadata_key TEXT PRIMARY KEY,
    metadata_value TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    full_name TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'STAFF',
    active INTEGER NOT NULL DEFAULT 1,
    must_change_password INTEGER NOT NULL DEFAULT 0,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    lockout_until TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS students (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_number TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    grade TEXT NOT NULL,
    class_name TEXT NOT NULL DEFAULT '',
    guardian_name TEXT NOT NULL DEFAULT '',
    guardian_phone TEXT NOT NULL DEFAULT '',
    active INTEGER NOT NULL DEFAULT 1,
    stage TEXT NOT NULL DEFAULT 'SECONDARY',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS attendance (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    attendance_date TEXT NOT NULL,
    status TEXT NOT NULL CHECK(status IN ('PRESENT', 'ABSENT', 'LATE', 'EXCUSED')),
    note TEXT NOT NULL DEFAULT '',
    UNIQUE(student_id, attendance_date)
);

CREATE TABLE IF NOT EXISTS behavior_records (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    record_date TEXT NOT NULL,
    category TEXT NOT NULL,
    details TEXT NOT NULL,
    points INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS subjects (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    grade TEXT NOT NULL DEFAULT '',
    stage TEXT NOT NULL DEFAULT 'SECONDARY',
    UNIQUE(name, stage)
);

CREATE TABLE IF NOT EXISTS questions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    subject_id INTEGER REFERENCES subjects(id) ON DELETE SET NULL,
    prompt TEXT NOT NULL,
    answer TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS grades (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    subject_id INTEGER NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    assessment TEXT NOT NULL,
    score REAL NOT NULL CHECK(score >= 0 AND score <= max_score),
    max_score REAL NOT NULL CHECK(max_score > 0),
    recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS schedules (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    day_of_week TEXT NOT NULL,
    period_number INTEGER NOT NULL,
    subject_id INTEGER REFERENCES subjects(id) ON DELETE CASCADE,
    teacher_name TEXT NOT NULL DEFAULT '',
    stage TEXT NOT NULL DEFAULT 'SECONDARY',
    grade TEXT NOT NULL DEFAULT '',
    class_name TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS exams_schedule (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    exam_date TEXT NOT NULL,
    day_name TEXT NOT NULL,
    subject_id INTEGER REFERENCES subjects(id) ON DELETE CASCADE,
    grade TEXT NOT NULL DEFAULT '',
    exam_time TEXT NOT NULL DEFAULT '08:00 صباحاً',
    hall_name TEXT NOT NULL DEFAULT 'القاعة الامتحانية الرئيسية',
    stage TEXT NOT NULL DEFAULT 'SECONDARY'
);

CREATE TABLE IF NOT EXISTS notifications (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    notice_type TEXT NOT NULL,
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    sent_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS staff_members (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    staff_number TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    role_title TEXT NOT NULL,
    department TEXT NOT NULL DEFAULT '',
    phone TEXT NOT NULL DEFAULT '',
    email TEXT NOT NULL DEFAULT '',
    active INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS staff_attendance (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    staff_id INTEGER NOT NULL REFERENCES staff_members(id) ON DELETE CASCADE,
    attendance_date TEXT NOT NULL,
    status TEXT NOT NULL CHECK(status IN ('PRESENT','ABSENT','LATE','LEAVE','EXCUSED')),
    note TEXT NOT NULL DEFAULT '',
    UNIQUE(staff_id, attendance_date)
);

CREATE TABLE IF NOT EXISTS staff_evaluations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    staff_id INTEGER NOT NULL REFERENCES staff_members(id) ON DELETE CASCADE,
    evaluation_date TEXT NOT NULL,
    evaluation_type TEXT NOT NULL,
    score INTEGER NOT NULL CHECK(score BETWEEN 0 AND 100),
    summary TEXT NOT NULL DEFAULT '',
    evaluator TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS fee_accounts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL UNIQUE REFERENCES students(id) ON DELETE CASCADE,
    total_due REAL NOT NULL CHECK(total_due >= 0),
    total_paid REAL NOT NULL DEFAULT 0 CHECK(total_paid >= 0),
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS fee_payments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    amount REAL NOT NULL CHECK(amount > 0),
    payment_date TEXT NOT NULL,
    receipt_number TEXT NOT NULL UNIQUE,
    note TEXT NOT NULL DEFAULT '',
    recorded_by TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS school_activities (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    category TEXT NOT NULL,
    activity_date TEXT NOT NULL,
    location TEXT NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    active INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS activity_participants (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    activity_id INTEGER NOT NULL REFERENCES school_activities(id) ON DELETE CASCADE,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    result TEXT NOT NULL DEFAULT '',
    UNIQUE(activity_id, student_id)
);

CREATE TABLE IF NOT EXISTS medical_records (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    record_date TEXT NOT NULL,
    record_type TEXT NOT NULL CHECK(record_type IN ('VISIT','MEDICATION','INJURY','ALLERGY','CHRONIC')),
    details TEXT NOT NULL,
    treatment TEXT NOT NULL DEFAULT '',
    confidential INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS app_settings (
    setting_key TEXT PRIMARY KEY,
    setting_value TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL,
    action TEXT NOT NULL,
    details TEXT NOT NULL DEFAULT '',
    previous_hash TEXT NOT NULL DEFAULT '',
    entry_hash TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_attendance_date_status ON attendance(attendance_date,status);
CREATE INDEX IF NOT EXISTS idx_attendance_student ON attendance(student_id);
CREATE INDEX IF NOT EXISTS idx_behavior_student_date ON behavior_records(student_id,record_date);
CREATE INDEX IF NOT EXISTS idx_grades_student ON grades(student_id);
CREATE INDEX IF NOT EXISTS idx_grades_subject_assessment ON grades(subject_id,assessment);
CREATE INDEX IF NOT EXISTS idx_students_grade_class_active ON students(grade,class_name,active);
CREATE INDEX IF NOT EXISTS idx_questions_subject ON questions(subject_id,id);
CREATE INDEX IF NOT EXISTS idx_schedules_day_period ON schedules(day_of_week,period_number);
CREATE INDEX IF NOT EXISTS idx_exams_date ON exams_schedule(exam_date);
CREATE INDEX IF NOT EXISTS idx_notifications_student ON notifications(student_id);
CREATE INDEX IF NOT EXISTS idx_staff_attendance_date ON staff_attendance(attendance_date,status);
CREATE INDEX IF NOT EXISTS idx_staff_evaluations_staff ON staff_evaluations(staff_id,evaluation_date);
CREATE INDEX IF NOT EXISTS idx_fee_payments_student ON fee_payments(student_id,payment_date);
CREATE INDEX IF NOT EXISTS idx_activity_participants_activity ON activity_participants(activity_id);
CREATE INDEX IF NOT EXISTS idx_medical_records_student_date ON medical_records(student_id,record_date);
