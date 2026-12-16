DELETE FROM alice_links;
DELETE FROM lessons;
DELETE FROM courses;
DELETE FROM users WHERE id BETWEEN 10 AND 13;
INSERT INTO users(id, username, password_hash, role, name) VALUES
    (10,'first','x','TEACHER',NULL), (11,'second','x','TEACHER',NULL),
    (12,'Дима77','x','STUDENT','  '), (13,'hidden','x','STUDENT','Маша');
INSERT INTO courses(id,teacher_id,student_id,academic_year) VALUES (10,10,12,'2026'),(11,11,13,'2026');
INSERT INTO lessons(course_id,title,scheduled_at,outcome) VALUES
    (10,'a','2026-12-17T00:00','AUTO'),(10,'b','2026-12-17T14:00','CANCELLED'),
    (10,'c','2026-12-21T17:00','AUTO'),(11,'d','2026-12-18T19:30','AUTO');
