-- المواد الدراسية الأساسية للنظام
UPDATE OR IGNORE subjects SET name = 'التربية الإسلامية' WHERE name = 'التربية الاسلامية' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'اللغة الإنكليزية' WHERE name = 'اللغة الانكليزية' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'الرياضيات' WHERE name = 'رياضيات' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'الاجتماعيات' WHERE name = 'اجتماعيات' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'الأحياء' WHERE name = 'احياء' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'الفيزياء' WHERE name = 'فيزياء' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'الكيمياء' WHERE name = 'كيمياء' AND stage = 'SECONDARY';
UPDATE OR IGNORE subjects SET name = 'التربية الأخلاقية' WHERE name IN ('اخلاقية', 'الأخلاقية') AND stage = 'SECONDARY';

DELETE FROM subjects WHERE name IN ('النشيد', 'نشيد');

INSERT OR IGNORE INTO subjects(name, grade, stage) VALUES
('التربية الإسلامية', 'الابتدائية', 'PRIMARY'),
('اللغة العربية', 'الابتدائية', 'PRIMARY'),
('القراءة', 'الابتدائية', 'PRIMARY'),
('اللغة الإنكليزية', 'الابتدائية', 'PRIMARY'),
('الرياضيات', 'الابتدائية', 'PRIMARY'),
('العلوم', 'الابتدائية', 'PRIMARY'),
('الاجتماعيات', 'الابتدائية', 'PRIMARY'),
('التربية الوطنية', 'الابتدائية', 'PRIMARY'),
('التربية الأخلاقية', 'الابتدائية', 'PRIMARY'),
('الحاسوب', 'الابتدائية', 'PRIMARY'),
('التربية الفنية', 'الابتدائية', 'PRIMARY'),
('التربية الرياضية', 'الابتدائية', 'PRIMARY'),
('الخط', 'الابتدائية', 'PRIMARY'),

('التربية الإسلامية', 'الثانوية', 'SECONDARY'),
('اللغة العربية', 'الثانوية', 'SECONDARY'),
('اللغة الإنكليزية', 'الثانوية', 'SECONDARY'),
('الرياضيات', 'الثانوية', 'SECONDARY'),
('الاجتماعيات', 'الثانوية', 'SECONDARY'),
('الأحياء', 'الثانوية', 'SECONDARY'),
('الفيزياء', 'الثانوية', 'SECONDARY'),
('الكيمياء', 'الثانوية', 'SECONDARY'),
('التربية الأخلاقية', 'الثانوية', 'SECONDARY'),
('الحاسوب', 'الثانوية', 'SECONDARY'),
('التربية الرياضية', 'الثانوية', 'SECONDARY'),
('التربية الفنية', 'الثانوية', 'SECONDARY');
