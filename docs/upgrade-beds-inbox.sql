-- MySQL 8，已有库仅执行一次。旧记录按学生 ID 临时编号，核实后再确认。
ALTER TABLE student_info
  ADD COLUMN bed_no INT NULL COMMENT '房间内床号',
  ADD COLUMN bed_confirmed INT NOT NULL DEFAULT 0 COMMENT '1 已确认，0 未分配或待核实',
  ADD UNIQUE KEY uk_room_bed (room_id,bed_no);

UPDATE student_info s
JOIN (SELECT student_id, ROW_NUMBER() OVER (PARTITION BY room_id ORDER BY student_id) AS rn
      FROM student_info WHERE room_id IS NOT NULL) t ON t.student_id=s.student_id
SET s.bed_no=t.rn;

CREATE TABLE message_read (
  user_id INT NOT NULL,
  event_key VARCHAR(100) NOT NULL,
  read_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id,event_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
