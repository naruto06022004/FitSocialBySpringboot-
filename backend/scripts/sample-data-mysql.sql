-- FitSocial / FitNet sample data (MySQL 8+)
-- mysql -h localhost -P 3306 -u root -p < scripts/sample-data-mysql.sql

SET NAMES utf8mb4;
SET time_zone = '+00:00';

/* -------------------------------------------------------------------------- */
/* 1) fitnet_user — user_profiles                                             */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_user
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_user;

INSERT INTO user_profiles (id, external_id, display_name, email, role, created_at, updated_at)
VALUES
  (1, '11111111-1111-1111-1111-111111111111', 'Demo Student', 'student@demo.local', 'user',
   '2026-01-10 08:00:00.000000', '2026-01-10 08:00:00.000000'),
  (2, '22222222-2222-2222-2222-222222222222', 'Demo Teacher', 'teacher@demo.local', 'staff',
   '2026-01-10 08:05:00.000000', '2026-01-10 08:05:00.000000'),
  (3, '33333333-3333-3333-3333-333333333333', 'Demo Admin', 'admin@demo.local', 'admin',
   '2026-01-10 08:10:00.000000', '2026-01-10 08:10:00.000000')
ON DUPLICATE KEY UPDATE
  display_name = VALUES(display_name),
  email = VALUES(email),
  role = VALUES(role),
  updated_at = VALUES(updated_at);

ALTER TABLE user_profiles AUTO_INCREMENT = 10;

/* -------------------------------------------------------------------------- */
/* 2) fitnet_admin — admin_roles, admin_user_extra                            */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_admin
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_admin;

INSERT IGNORE INTO admin_roles (role_key, label, permissions_json) VALUES
('user', 'Student',
 '{"admin_access":false,"users_manage":false,"posts_manage":false,"exercises_manage":false,"ranking_manage":false,"roles_manage":false}'),
('staff', 'Teacher',
 '{"admin_access":true,"users_manage":true,"posts_manage":false,"exercises_manage":false,"ranking_manage":true,"roles_manage":false}'),
('admin', 'Admin',
 '{"admin_access":true,"users_manage":true,"posts_manage":true,"exercises_manage":true,"ranking_manage":true,"roles_manage":true}');

INSERT INTO admin_user_extra (user_id, status, avatar_url, bio, gym_name)
VALUES
  (1, 'Active', NULL, 'Sinh viên demo — bio mẫu.', 'Fitnet Gym Q1'),
  (2, 'Active', NULL, 'Giáo viên demo.', 'Fitnet Gym Thủ Đức'),
  (3, 'Active', NULL, 'Quản trị demo.', NULL)
ON DUPLICATE KEY UPDATE
  status = VALUES(status),
  avatar_url = VALUES(avatar_url),
  bio = VALUES(bio),
  gym_name = VALUES(gym_name);

ALTER TABLE admin_roles AUTO_INCREMENT = 100;
ALTER TABLE admin_user_extra AUTO_INCREMENT = 1;

/* -------------------------------------------------------------------------- */
/* 3) fitnet_workout — catalog_exercises                                      */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_workout
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_workout;

INSERT INTO catalog_exercises
  (id, name, type, difficulty, met, coeff, is_approved, posts_count, rating_avg, rating_count, created_at, updated_at)
VALUES
  (1, 'Push-up', 'strength', 2, 3.30, 1.00, 1, 12, 4.2, 5, '2026-01-08 10:00:00.000000', '2026-01-09 12:00:00.000000'),
  (2, 'Squat', 'strength', 3, 5.00, 1.10, 1, 8, 4.5, 4, '2026-01-08 10:01:00.000000', '2026-01-09 12:00:00.000000'),
  (3, 'Plank', 'core', 2, 3.00, 0.95, 1, 20, 4.7, 10, '2026-01-08 10:02:00.000000', '2026-01-10 09:00:00.000000')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  type = VALUES(type),
  difficulty = VALUES(difficulty),
  met = VALUES(met),
  coeff = VALUES(coeff),
  is_approved = VALUES(is_approved),
  updated_at = VALUES(updated_at);

ALTER TABLE catalog_exercises AUTO_INCREMENT = 50;

/* -------------------------------------------------------------------------- */
/* 4) fitnet_gym — gyms                                                       */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_gym
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_gym;

INSERT INTO gyms (id, name, address, latitude, longitude, created_at)
VALUES
  (1, 'Fitnet Gym Q1 (mẫu SQL)', 'Quận 1, TP.HCM', 10.78, 106.70, '2026-01-05 09:00:00.000000'),
  (2, 'Fitnet Gym Thủ Đức (mẫu SQL)', 'TP. Thủ Đức', 10.85, 106.73, '2026-01-05 09:01:00.000000'),
  (3, 'Gym Demo Tân Bình', 'Tân Bình', 10.80, 106.66, '2026-01-06 11:00:00.000000')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  address = VALUES(address),
  latitude = VALUES(latitude),
  longitude = VALUES(longitude);

ALTER TABLE gyms AUTO_INCREMENT = 20;

/* -------------------------------------------------------------------------- */
/* 5) fitnet_social — feed_posts, feed_comments, post_ratings                 */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_social
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_social;

INSERT INTO feed_posts (id, author_external_id, kind, title, content, exercise, created_at, updated_at)
VALUES
  (1, '11111111-1111-1111-1111-111111111111', 'exercise', 'Buổi sá plank 3 phút',
   'Ghi chú buổi tập mẫu.',
   CAST('{"name":"Plank","id":3}' AS JSON),
   '2026-01-11 07:00:00.000000', '2026-01-11 07:00:00.000000'),
  (2, '22222222-2222-2222-2222-222222222222', 'normal', 'Chia sẻ dinh dưỡng',
   'Ăn đủ protein sau tập — bài đăng loại normal.',
   NULL,
   '2026-01-11 08:30:00.000000', '2026-01-11 08:30:00.000000'),
  (3, '11111111-1111-1111-1111-111111111111', 'exercise', '100 push-up challenge',
   NULL,
   CAST('{"name":"Push-up","id":1}' AS JSON),
   '2026-01-12 06:00:00.000000', '2026-01-12 06:00:00.000000')
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  content = VALUES(content),
  exercise = VALUES(exercise),
  updated_at = VALUES(updated_at);

INSERT INTO feed_comments (id, post_id, author_external_id, body, created_at)
VALUES
  (1, 1, '22222222-2222-2222-2222-222222222222', 'Form rất ổn, cố lên!', '2026-01-11 09:00:00.000000'),
  (2, 1, '33333333-3333-3333-3333-333333333333', 'Đã ghim bài.', '2026-01-11 09:15:00.000000'),
  (3, 3, '22222222-2222-2222-2222-222222222222', 'Từ từ tăng rep nhé.', '2026-01-12 07:00:00.000000')
ON DUPLICATE KEY UPDATE body = VALUES(body);

INSERT INTO post_ratings (id, post_id, voter_external_id, stars)
VALUES
  (1, 1, '22222222-2222-2222-2222-222222222222', 5),
  (2, 1, '33333333-3333-3333-3333-333333333333', 4),
  (3, 3, '22222222-2222-2222-2222-222222222222', 5)
ON DUPLICATE KEY UPDATE stars = VALUES(stars);

ALTER TABLE feed_posts AUTO_INCREMENT = 50;
ALTER TABLE feed_comments AUTO_INCREMENT = 50;
ALTER TABLE post_ratings AUTO_INCREMENT = 50;

/* -------------------------------------------------------------------------- */
/* 6) fitnet_chat — chat_messages (sender_id / recipient_id = user_profiles.id) */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_chat
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_chat;

INSERT INTO chat_messages (id, sender_id, recipient_id, body, created_at, read_at)
VALUES
  (1, 1, 2, 'Chào thầy, em muốn hỏi về buổi plank.', '2026-01-11 10:00:00.000000', '2026-01-11 10:05:00.000000'),
  (2, 2, 1, 'Chào em, plank giữ thẳng lưng nhé.', '2026-01-11 10:06:00.000000', NULL),
  (3, 1, 2, 'Dạ em cảm ơn thầy.', '2026-01-11 10:08:00.000000', NULL),
  (4, 3, 1, 'Admin: chào bạn student demo.', '2026-01-12 09:00:00.000000', NULL)
ON DUPLICATE KEY UPDATE body = VALUES(body);

ALTER TABLE chat_messages AUTO_INCREMENT = 100;

/* -------------------------------------------------------------------------- */
/* 7) fitnet_notify — notifications                                           */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_notify
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_notify;

INSERT INTO notifications (id, user_id, title, body, read_flag, created_at)
VALUES
  (1, 1, 'Chào mừng', 'Đây là thông báo mẫu (chưa đọc).', 0, '2026-01-11 12:00:00.000000'),
  (2, 1, 'Nhắc tập', 'Nhớ khởi động 5 phút trước khi tập.', 1, '2026-01-10 08:00:00.000000'),
  (3, 2, 'Lớp mới', 'Có học viên đăng ký lớp demo.', 0, '2026-01-12 08:00:00.000000')
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  body = VALUES(body),
  read_flag = VALUES(read_flag);

ALTER TABLE notifications AUTO_INCREMENT = 50;

/* -------------------------------------------------------------------------- */
/* 8) fitnet_media — media_assets                                             */
/* -------------------------------------------------------------------------- */
CREATE DATABASE IF NOT EXISTS fitnet_media
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fitnet_media;

INSERT INTO media_assets (id, content_type, original_name, stored_path, size_bytes, created_at)
VALUES
  (1, 'image/png', 'demo-badge.png', 'var/media-storage/sample-demo.bin', 32, '2026-01-10 14:00:00.000000')
ON DUPLICATE KEY UPDATE
  content_type = VALUES(content_type),
  original_name = VALUES(original_name),
  stored_path = VALUES(stored_path);

ALTER TABLE media_assets AUTO_INCREMENT = 20;

/*
USE fitnet_media;
DELETE FROM media_assets WHERE id = 1;

USE fitnet_notify;
DELETE FROM notifications WHERE id IN (1,2,3);

USE fitnet_chat;
DELETE FROM chat_messages WHERE id IN (1,2,3,4);

USE fitnet_social;
DELETE FROM post_ratings WHERE id IN (1,2,3);
DELETE FROM feed_comments WHERE id IN (1,2,3);
DELETE FROM feed_posts WHERE id IN (1,2,3);

USE fitnet_gym;
DELETE FROM gyms WHERE id IN (1,2,3);

USE fitnet_workout;
DELETE FROM catalog_exercises WHERE id IN (1,2,3);

USE fitnet_admin;
DELETE FROM admin_user_extra WHERE user_id IN (1,2,3);
DELETE FROM admin_roles WHERE role_key IN ('user','staff','admin');

USE fitnet_user;
DELETE FROM user_profiles WHERE id IN (1,2,3);
*/

SELECT 'Sample data applied. Remember: Keycloak subject must match external_id for JWT demo users.' AS note;
