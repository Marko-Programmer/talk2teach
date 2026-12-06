-- Test data for local development (profile "dev" only, see application-dev.yml).
-- Repeatable migration: Flyway runs it again every time this file changes.
-- It first deletes ALL data, so never point the dev profile at a real database.
--
-- Every user has the password: Test1234!   (BCrypt hash below)
-- Names, e-mails and phones are made up.

TRUNCATE TABLE admin_actions, meetings, time_slots, teacher_classrooms, teacher_subjects,
    teacher_profiles, children, parent_profiles, users RESTART IDENTITY CASCADE;

-- ===== Users: 1 admin, 5 teachers, 10 parents =====

INSERT INTO users (email, password_hash, full_name, phone, role, created_at, updated_at, privacy_accepted_at)
VALUES
    ('admin@talk2teach.test',     '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Адміністратор Школи',   NULL,            'ADMIN',   now(), now(), NULL),

    ('teacher1@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Олена Коваленко',       '+380501110001', 'TEACHER', now(), now(), NULL),
    ('teacher2@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Ігор Шевчук',           '+380501110002', 'TEACHER', now(), now(), NULL),
    ('teacher3@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Наталія Бондар',        '+380501110003', 'TEACHER', now(), now(), NULL),
    ('teacher4@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Андрій Мельник',        '+380501110004', 'TEACHER', now(), now(), NULL),
    ('teacher5@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Світлана Ткаченко',     '+380501110005', 'TEACHER', now(), now(), NULL),

    ('parent1@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Марія Іваненко',        '+380671110001', 'PARENT',  now(), now(), now()),
    ('parent2@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Петро Литвиненко',      '+380671110002', 'PARENT',  now(), now(), now()),
    ('parent3@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Оксана Кравчук',        '+380671110003', 'PARENT',  now(), now(), now()),
    ('parent4@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Василь Олійник',        '+380671110004', 'PARENT',  now(), now(), now()),
    ('parent5@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Ірина Савченко',        '+380671110005', 'PARENT',  now(), now(), now()),
    ('parent6@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Тарас Руденко',         '+380671110006', 'PARENT',  now(), now(), now()),
    ('parent7@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Юлія Марченко',         '+380671110007', 'PARENT',  now(), now(), now()),
    ('parent8@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Роман Поліщук',         '+380671110008', 'PARENT',  now(), now(), now()),
    ('parent9@talk2teach.test',   '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Галина Лисенко',        '+380671110009', 'PARENT',  now(), now(), now()),
    ('parent10@talk2teach.test',  '$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6', 'Дмитро Захарченко',     '+380671110010', 'PARENT',  now(), now(), now());

-- ===== Teachers: profiles, subjects, classrooms =====

INSERT INTO teacher_profiles (user_id, homeroom_class)
SELECT id,
       CASE email
           WHEN 'teacher1@talk2teach.test' THEN '5-А'
           WHEN 'teacher2@talk2teach.test' THEN '7-Б'
           WHEN 'teacher3@talk2teach.test' THEN '9-А'
       END
FROM users
WHERE role = 'TEACHER'
ORDER BY id;

INSERT INTO teacher_subjects (teacher_id, subject)
SELECT t.id, s.subject
FROM teacher_profiles t
JOIN users u ON u.id = t.user_id
JOIN (VALUES
          ('teacher1@talk2teach.test', 'Математика'),
          ('teacher1@talk2teach.test', 'Алгебра'),
          ('teacher2@talk2teach.test', 'Українська мова'),
          ('teacher2@talk2teach.test', 'Українська література'),
          ('teacher3@talk2teach.test', 'Англійська мова'),
          ('teacher4@talk2teach.test', 'Історія України'),
          ('teacher4@talk2teach.test', 'Всесвітня історія'),
          ('teacher5@talk2teach.test', 'Фізична культура')
     ) AS s (email, subject) ON s.email = u.email;

INSERT INTO teacher_classrooms (teacher_id, classroom)
SELECT t.id, c.classroom
FROM teacher_profiles t
JOIN users u ON u.id = t.user_id
JOIN (VALUES
          ('teacher1@talk2teach.test', '214'),
          ('teacher2@talk2teach.test', '108'),
          ('teacher3@talk2teach.test', '305'),
          ('teacher3@talk2teach.test', '306'),
          ('teacher4@talk2teach.test', '201'),
          ('teacher5@talk2teach.test', 'Спортзал')
     ) AS c (email, classroom) ON c.email = u.email;

-- ===== Parents: profiles and children =====

INSERT INTO parent_profiles (user_id)
SELECT id FROM users WHERE role = 'PARENT' ORDER BY id;

INSERT INTO children (parent_id, full_name, class_group)
SELECT p.id, c.full_name, c.class_group
FROM parent_profiles p
JOIN users u ON u.id = p.user_id
JOIN (VALUES
          ('parent1@talk2teach.test',  'Софія Іваненко',     '5-А'),
          ('parent1@talk2teach.test',  'Максим Іваненко',    '9-А'),
          ('parent2@talk2teach.test',  'Артем Литвиненко',   '7-Б'),
          ('parent3@talk2teach.test',  'Анна Кравчук',       '5-А'),
          ('parent4@talk2teach.test',  'Богдан Олійник',     '9-А'),
          ('parent5@talk2teach.test',  'Вікторія Савченко',  '7-Б'),
          ('parent5@talk2teach.test',  'Олег Савченко',      '11-А'),
          ('parent6@talk2teach.test',  'Дарина Руденко',     '6-В'),
          ('parent7@talk2teach.test',  'Назар Марченко',     '5-А'),
          ('parent8@talk2teach.test',  'Єва Поліщук',        '8-Б'),
          ('parent9@talk2teach.test',  'Кирило Лисенко',     '10-А'),
          ('parent10@talk2teach.test', 'Злата Захарченко',   '7-Б')
     ) AS c (email, full_name, class_group) ON c.email = u.email;

-- ===== Slots: next 2 weeks, Monday to Friday, 3 slots of 20 minutes from 15:00 =====

INSERT INTO time_slots (teacher_id, start_at, end_at, classroom, status, version, created_at)
SELECT t.id,
       d.day + s.start_time,
       d.day + s.start_time + INTERVAL '20 minutes',
       (SELECT MIN(c.classroom) FROM teacher_classrooms c WHERE c.teacher_id = t.id),
       'AVAILABLE',
       0,
       now()
FROM teacher_profiles t
CROSS JOIN generate_series(CURRENT_DATE + 1, CURRENT_DATE + 14, INTERVAL '1 day') AS d (day)
CROSS JOIN (VALUES (INTERVAL '15:00'), (INTERVAL '15:20'), (INTERVAL '15:40')) AS s (start_time)
WHERE EXTRACT(ISODOW FROM d.day) BETWEEN 1 AND 5;
