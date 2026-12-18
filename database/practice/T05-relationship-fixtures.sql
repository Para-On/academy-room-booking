-- T05 • Prepared relationship and workflow fixtures for the scratch database.
-- Run this AFTER your own sites and rooms DDL, and after inserting rooms 11 and 12:
--   docker compose exec -T db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u learner scratch' < database/practice/T05-relationship-fixtures.sql
-- It assumes your room table is named rooms with a BIGINT primary key id.
-- Booking times are stored in UTC: 01:00 UTC is 09:00 in Manila.
DROP TABLE IF EXISTS practice_bookings;
DROP TABLE IF EXISTS practice_windows;
CREATE TABLE practice_windows(id BIGINT PRIMARY KEY, room_id BIGINT NOT NULL, weekday INT NOT NULL,
    opens TIME NOT NULL, closes TIME NOT NULL, FOREIGN KEY(room_id) REFERENCES rooms(id));
CREATE TABLE practice_bookings(id BIGINT AUTO_INCREMENT PRIMARY KEY, room_id BIGINT NOT NULL,
    requester_id INT NOT NULL, starts_at DATETIME NOT NULL, ends_at DATETIME NOT NULL, attendees INT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING', FOREIGN KEY(room_id) REFERENCES rooms(id));
INSERT INTO practice_windows VALUES (1,11,1,'09:00','17:00'),(2,12,1,'09:00','17:00');
INSERT INTO practice_bookings(room_id,requester_id,starts_at,ends_at,attendees,status) VALUES
    (11,11,'2026-06-22 01:00:00','2026-06-22 02:00:00',6,'CONFIRMED'),
    (12,12,'2026-06-22 02:00:00','2026-06-22 03:00:00',2,'PENDING');
-- Invalid reference check: run this on its own and record the error you get.
-- INSERT INTO practice_bookings(room_id,requester_id,starts_at,ends_at,attendees) VALUES (999,11,'2026-06-22 01:00:00','2026-06-22 02:00:00',1);
