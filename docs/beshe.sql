-- =====================================================================
-- 校园宿舍管理系统 数据库初始化脚本
-- MySQL 8.0.25 | 数据库: beshe | 字符集: utf8mb4
-- 执行方式: mysql -uroot -p --default-character-set=utf8mb4 < docs/beshe.sql
-- 所有演示账号密码均为: 123456
-- =====================================================================

CREATE DATABASE IF NOT EXISTS beshe
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE beshe;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 1. 角色表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  role_id    INT          NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  role_name  VARCHAR(50)  NOT NULL COMMENT '角色名称',
  role_key   VARCHAR(50)  NOT NULL COMMENT '角色标识',
  perms      VARCHAR(500) DEFAULT '' COMMENT '菜单权限键,逗号分隔',
  remark     VARCHAR(200) DEFAULT '' COMMENT '备注',
  PRIMARY KEY (role_id),
  UNIQUE KEY uk_role_key (role_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ---------------------------------------------------------------------
-- 2. 用户表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  user_id     INT          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
  password    VARCHAR(64)  NOT NULL COMMENT '密码(MD5)',
  real_name   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
  role_id     INT          NOT NULL DEFAULT 1 COMMENT '角色ID: 1学生 2宿管 3辅导员 4维修人员 5管理员',
  phone       VARCHAR(20)  DEFAULT '' COMMENT '手机号',
  class_scope VARCHAR(500) DEFAULT '' COMMENT '辅导员管辖班级,逗号分隔',
  building_id INT          DEFAULT NULL COMMENT '负责楼栋ID(宿管专属,每宿管一栋楼)',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_username (username),
  KEY idx_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------------------------------------------------------------------
-- 3. 楼栋表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS dorm_building;
CREATE TABLE dorm_building (
  building_id   INT          NOT NULL AUTO_INCREMENT COMMENT '楼栋ID',
  building_name VARCHAR(50)  NOT NULL COMMENT '楼栋名称',
  building_code VARCHAR(50)  NOT NULL COMMENT '楼栋编号',
  floor_count   INT          NOT NULL DEFAULT 6 COMMENT '楼层数',
  remark        VARCHAR(200) DEFAULT '' COMMENT '备注',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (building_id),
  UNIQUE KEY uk_building_code (building_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='楼栋表';

-- ---------------------------------------------------------------------
-- 4. 宿舍表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS dorm_room;
CREATE TABLE dorm_room (
  room_id     INT          NOT NULL AUTO_INCREMENT COMMENT '宿舍ID',
  room_no     VARCHAR(20)  NOT NULL COMMENT '宿舍号',
  building_id INT          NOT NULL COMMENT '所属楼栋ID',
  floor       INT          NOT NULL COMMENT '楼层',
  bed_count   INT          NOT NULL DEFAULT 4 COMMENT '床位数',
  used_beds   INT          NOT NULL DEFAULT 0 COMMENT '已住人数',
  remark      VARCHAR(200) DEFAULT '' COMMENT '备注',
  PRIMARY KEY (room_id),
  UNIQUE KEY uk_room (building_id, room_no),
  KEY idx_floor (building_id, floor)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宿舍表';

-- ---------------------------------------------------------------------
-- 5. 学生信息表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS student_info;
CREATE TABLE student_info (
  student_id   INT          NOT NULL AUTO_INCREMENT COMMENT '学生ID',
  student_no   VARCHAR(30)  NOT NULL COMMENT '学号',
  name         VARCHAR(50)  NOT NULL COMMENT '姓名',
  gender       TINYINT      NOT NULL DEFAULT 1 COMMENT '性别: 1男 2女',
  class_name   VARCHAR(50)  NOT NULL COMMENT '班级',
  room_id      INT          DEFAULT NULL COMMENT '所属宿舍ID(空=未入住)',
  user_id      INT          DEFAULT NULL COMMENT '关联用户ID(已开通账号)',
  checkin_time DATETIME     DEFAULT NULL COMMENT '入住时间',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0离校 1正常',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (student_id),
  UNIQUE KEY uk_student_no (student_no),
  KEY idx_class (class_name),
  KEY idx_room (room_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生信息表';

-- ---------------------------------------------------------------------
-- 6. 报修工单表
-- 状态机: 0待审核 -> 1待派单 -> 2维修中 -> 3待验收 -> 4已完成 / 5已驳回
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS repair_order;
CREATE TABLE repair_order (
  order_id      INT           NOT NULL AUTO_INCREMENT COMMENT '工单ID',
  order_no      VARCHAR(32)   NOT NULL COMMENT '工单编号',
  user_id       INT           NOT NULL COMMENT '报修人用户ID',
  room_id       INT           NOT NULL COMMENT '宿舍ID',
  fault_type    VARCHAR(30)   NOT NULL COMMENT '故障类型: 水电故障/门窗故障/家具设施/网络故障/其他',
  description   VARCHAR(500)  NOT NULL COMMENT '故障描述',
  image         VARCHAR(255)  DEFAULT '' COMMENT '故障图片URL',
  status        TINYINT       NOT NULL DEFAULT 0 COMMENT '状态: 0待审核 1待派单 2维修中 3待验收 4已完成 5已驳回',
  repair_user_id INT          DEFAULT NULL COMMENT '维修人员用户ID',
  audit_remark  VARCHAR(500)  DEFAULT '' COMMENT '审核/驳回备注',
  repair_result VARCHAR(500)  DEFAULT '' COMMENT '维修结果',
  material      VARCHAR(200)  DEFAULT '' COMMENT '耗材记录',
  create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  audit_time    DATETIME      DEFAULT NULL COMMENT '审核时间',
  assign_time   DATETIME      DEFAULT NULL COMMENT '派单时间',
  finish_time   DATETIME      DEFAULT NULL COMMENT '维修完成时间',
  accept_time   DATETIME      DEFAULT NULL COMMENT '验收时间',
  PRIMARY KEY (order_id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_status (status),
  KEY idx_user (user_id),
  KEY idx_repair_user (repair_user_id),
  KEY idx_room (room_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报修工单表';

-- ---------------------------------------------------------------------
-- 7. 工单操作日志表(全流程留痕)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS repair_log;
CREATE TABLE repair_log (
  log_id        INT          NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  order_id      INT          NOT NULL COMMENT '工单ID',
  operator_id   INT          DEFAULT NULL COMMENT '操作人用户ID',
  operator_name VARCHAR(50)  DEFAULT '' COMMENT '操作人姓名',
  action        VARCHAR(50)  NOT NULL COMMENT '操作动作',
  remark        VARCHAR(500) DEFAULT '' COMMENT '备注',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (log_id),
  KEY idx_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单操作日志表';

-- ---------------------------------------------------------------------
-- 8. 卫生检查表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS health_record;
CREATE TABLE health_record (
  record_id   INT          NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  room_id     INT          NOT NULL COMMENT '宿舍ID',
  checker_id  INT          NOT NULL COMMENT '检查人用户ID',
  score       DECIMAL(5,1) NOT NULL COMMENT '评分(0-100)',
  remark      VARCHAR(500) DEFAULT '' COMMENT '检查备注',
  check_time  DATETIME     NOT NULL COMMENT '检查时间',
  PRIMARY KEY (record_id),
  KEY idx_room_time (room_id, check_time),
  KEY idx_time (check_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卫生检查表';

-- ---------------------------------------------------------------------
-- 9. 通知公告表
-- target_role: ALL=全部角色 1=学生 2=宿管 3=辅导员 4=维修人员 5=管理员
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS notice;
CREATE TABLE notice (
  notice_id      INT           NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  title          VARCHAR(100)  NOT NULL COMMENT '标题',
  content        TEXT          NOT NULL COMMENT '内容',
  publisher_id   INT           NOT NULL COMMENT '发布人用户ID',
  publisher_name VARCHAR(50)   NOT NULL COMMENT '发布人姓名',
  target_role    VARCHAR(10)   NOT NULL DEFAULT 'ALL' COMMENT '发布角色范围',
  create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (notice_id),
  KEY idx_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知公告表';

-- ---------------------------------------------------------------------
-- 10. 住宿申请表(调宿/退宿)
-- type: 1调宿 2退宿 | status: 0待审核 1通过 2驳回
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS stay_apply;
CREATE TABLE stay_apply (
  apply_id       INT          NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  student_id     INT          NOT NULL COMMENT '学生ID',
  user_id        INT          NOT NULL COMMENT '申请人用户ID',
  type           TINYINT      NOT NULL COMMENT '类型: 1调宿 2退宿',
  target_room_id INT          DEFAULT NULL COMMENT '目标宿舍ID(调宿时必填)',
  reason         VARCHAR(500) NOT NULL COMMENT '申请原因',
  status         TINYINT      NOT NULL DEFAULT 0 COMMENT '状态: 0待审核 1通过 2驳回',
  audit_user_id  INT          DEFAULT NULL COMMENT '审核人用户ID',
  audit_remark   VARCHAR(500) DEFAULT '' COMMENT '审核备注',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  audit_time     DATETIME     DEFAULT NULL COMMENT '审核时间',
  PRIMARY KEY (apply_id),
  KEY idx_status (status),
  KEY idx_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='住宿申请表';

-- =====================================================================
-- 种子数据
-- =====================================================================

-- 角色
INSERT INTO sys_role (role_id, role_name, role_key, perms, remark) VALUES
(1, '学生', 'student', 'stay:my,stay:apply,repair:my,health:list,notice:list', '在校学生'),
(2, '宿管', 'dorm_manager', 'dashboard,dorm:building,dorm:room,dorm:student,stay:checkin,stay:checkout,stay:audit,repair:manage,health:check,health:list,notice:publish,notice:list,stats', '宿舍管理员'),
(3, '辅导员', 'counselor', 'dashboard,stay:class,repair:list,health:list,notice:publish,notice:list', '班级辅导员'),
(4, '维修人员', 'repairman', 'dashboard,repair:worker', '维修师傅'),
(5, '管理员', 'admin', 'ALL', '系统管理员');

-- 用户 (密码统一 123456 -> MD5 e10adc3949ba59abbe56e057f20f883e)
INSERT INTO sys_user (user_id, username, password, real_name, role_id, phone, class_scope, building_id, status) VALUES
(1,  'admin',      'e10adc3949ba59abbe56e057f20f883e', '系统管理员', 5, '13800000001', '',                  NULL, 1),
(2,  'suguan',     'e10adc3949ba59abbe56e057f20f883e', '王阿姨',     2, '13800000002', '',                  1,    1),
(3,  'fudaoyuan',  'e10adc3949ba59abbe56e057f20f883e', '李老师',     3, '13800000003', '计算机2101,计算机2102', NULL, 1),
(4,  'weixiu',     'e10adc3949ba59abbe56e057f20f883e', '张师傅',     4, '13800000004', '',                  NULL, 1),
(5,  'stu20210101','e10adc3949ba59abbe56e057f20f883e', '张三',       1, '13900000101', '',                  NULL, 1),
(6,  'stu20210102','e10adc3949ba59abbe56e057f20f883e', '李四',       1, '13900000102', '',                  NULL, 1),
(7,  'stu20210103','e10adc3949ba59abbe56e057f20f883e', '王五',       1, '13900000103', '',                  NULL, 1),
(8,  'stu20210104','e10adc3949ba59abbe56e057f20f883e', '赵六',       1, '13900000104', '',                  NULL, 1),
(9,  'stu20210201','e10adc3949ba59abbe56e057f20f883e', '陈七',       1, '13900000201', '',                  NULL, 1),
(10, 'stu20210202','e10adc3949ba59abbe56e057f20f883e', '刘八',       1, '13900000202', '',                  NULL, 1),
(11, 'stu20210301','e10adc3949ba59abbe56e057f20f883e', '周九',       1, '13900000301', '',                  NULL, 1),
(12, 'stu20210302','e10adc3949ba59abbe56e057f20f883e', '吴十',       1, '13900000302', '',                  NULL, 1),
(13, 'suguan2',    'e10adc3949ba59abbe56e057f20f883e', '王叔',       2, '13800000005', '',                  2,    1),
(14, 'suguan3',    'e10adc3949ba59abbe56e057f20f883e', '赵阿姨',     2, '13800000006', '',                  3,    1);

-- 楼栋
INSERT INTO dorm_building (building_id, building_name, building_code, floor_count, remark) VALUES
(1, '1号楼', 'A01', 6, '男生楼'),
(2, '2号楼', 'B02', 6, '男生楼'),
(3, '3号楼', 'C03', 5, '女生楼');

-- 宿舍 (每栋10间, 床位数4/6交替)
INSERT INTO dorm_room (room_id, room_no, building_id, floor, bed_count, used_beds, remark) VALUES
(1,  '101', 1, 1, 4, 4, ''), (2,  '102', 1, 1, 4, 2, ''),
(3,  '103', 1, 1, 4, 0, ''), (4,  '104', 1, 1, 4, 0, ''),
(5,  '105', 1, 1, 4, 0, ''), (6,  '106', 1, 1, 4, 0, ''),
(7,  '107', 1, 1, 4, 0, ''), (8,  '108', 1, 1, 4, 0, ''),
(9,  '109', 1, 1, 4, 0, ''), (10, '110', 1, 1, 4, 0, ''),
(11, '201', 2, 2, 6, 4, ''), (12, '202', 2, 2, 6, 3, ''),
(13, '203', 2, 2, 6, 0, ''), (14, '204', 2, 2, 6, 0, ''),
(15, '205', 2, 2, 6, 0, ''), (16, '206', 2, 2, 6, 0, ''),
(17, '207', 2, 2, 6, 0, ''), (18, '208', 2, 2, 6, 0, ''),
(19, '209', 2, 2, 6, 0, ''), (20, '210', 2, 2, 6, 0, ''),
(21, '301', 3, 3, 4, 4, ''), (22, '302', 3, 3, 4, 3, ''),
(23, '303', 3, 3, 4, 0, ''), (24, '304', 3, 3, 4, 0, ''),
(25, '305', 3, 3, 4, 0, ''), (26, '306', 3, 3, 4, 0, ''),
(27, '307', 3, 3, 4, 0, ''), (28, '308', 3, 3, 4, 0, ''),
(29, '309', 3, 3, 4, 0, ''), (30, '310', 3, 3, 4, 0, '');

-- 学生 (8名已开通账号, 12名未开通; 20名已入住, 5名未入住)
INSERT INTO student_info (student_id, student_no, name, gender, class_name, room_id, user_id, checkin_time, status) VALUES
(1,  'stu20210101', '张三', 1, '计算机2101', 1,  5,  '2026-09-01 09:00:00', 1),
(2,  'stu20210102', '李四', 1, '计算机2101', 1,  6,  '2026-09-01 09:05:00', 1),
(3,  'stu20210103', '王五', 1, '计算机2101', 1,  7,  '2026-09-01 09:10:00', 1),
(4,  'stu20210104', '赵六', 1, '计算机2101', 1,  8,  '2026-09-01 09:15:00', 1),
(5,  'stu20210105', '钱七', 1, '计算机2101', 2,  NULL, '2026-09-01 09:20:00', 1),
(6,  'stu20210106', '孙八', 1, '计算机2101', 2,  NULL, '2026-09-01 09:25:00', 1),
(7,  'stu20210107', '周同学', 1, '计算机2101', NULL, NULL, NULL, 1),
(8,  'stu20210108', '吴同学', 2, '计算机2101', NULL, NULL, NULL, 1),
(9,  'stu20210201', '陈七', 1, '计算机2102', 11, 9,  '2026-09-01 10:00:00', 1),
(10, 'stu20210202', '刘八', 1, '计算机2102', 11, 10, '2026-09-01 10:05:00', 1),
(11, 'stu20210203', '郑十一', 1, '计算机2102', 11, NULL, '2026-09-01 10:10:00', 1),
(12, 'stu20210204', '冯十二', 1, '计算机2102', 11, NULL, '2026-09-01 10:15:00', 1),
(13, 'stu20210205', '蒋十三', 1, '计算机2102', 12, NULL, '2026-09-01 10:20:00', 1),
(14, 'stu20210206', '沈十四', 1, '计算机2102', 12, NULL, '2026-09-01 10:25:00', 1),
(15, 'stu20210207', '韩十五', 1, '计算机2102', 12, NULL, '2026-09-01 10:30:00', 1),
(16, 'stu20210208', '杨十六', 2, '计算机2102', NULL, NULL, NULL, 1),
(17, 'stu20210301', '周九', 2, '软件2101', 21, 11, '2026-09-01 11:00:00', 1),
(18, 'stu20210302', '吴十', 2, '软件2101', 21, 12, '2026-09-01 11:05:00', 1),
(19, 'stu20210303', '许十七', 2, '软件2101', 21, NULL, '2026-09-01 11:10:00', 1),
(20, 'stu20210304', '何十八', 2, '软件2101', 21, NULL, '2026-09-01 11:15:00', 1),
(21, 'stu20210305', '吕十九', 2, '软件2101', 22, NULL, '2026-09-01 11:20:00', 1),
(22, 'stu20210306', '施二十', 2, '软件2101', 22, NULL, '2026-09-01 11:25:00', 1),
(23, 'stu20210307', '张二一', 2, '软件2101', 22, NULL, '2026-09-01 11:30:00', 1),
(24, 'stu20210308', '孔二二', 2, '软件2101', NULL, NULL, NULL, 1),
(25, 'stu20210309', '曹二三', 2, '软件2101', NULL, NULL, NULL, 1);

-- 报修工单 (覆盖全部状态)
INSERT INTO repair_order (order_id, order_no, user_id, room_id, fault_type, description, image, status, repair_user_id, audit_remark, repair_result, material, create_time, audit_time, assign_time, finish_time, accept_time) VALUES
(1,  'RO20261101001', 5,  1,  '水电故障', '宿舍卫生间水龙头漏水，地面经常积水。', '', 4, 4, '', '更换水龙头密封圈并紧固接口，漏水已解决。', '密封圈x2', '2026-11-01 08:30:00', '2026-11-01 09:00:00', '2026-11-01 09:10:00', '2026-11-01 15:00:00', '2026-11-01 17:20:00'),
(2,  'RO20261201001', 6,  1,  '门窗故障', '阳台推拉门滑轨卡死，无法正常开关。', '', 3, 4, '', '', '', '2026-12-10 10:00:00', '2026-12-10 10:30:00', '2026-12-10 10:40:00', '2026-12-10 14:30:00', NULL),
(3,  'RO20261202001', 7,  2,  '网络故障', '宿舍宽带无法连接，网线接口松动。', '', 2, 4, '', '', '', '2026-12-11 14:00:00', '2026-12-11 14:20:00', '2026-12-11 14:30:00', NULL, NULL),
(4,  'RO20261203001', 8,  2,  '家具设施', '上铺床板断裂，存在安全隐患。', '', 1, NULL, '', '', '', '2026-12-12 09:00:00', '2026-12-12 09:30:00', NULL, NULL, NULL),
(5,  'RO20261204001', 9,  11, '水电故障', '宿舍电灯闪烁，疑似线路接触不良。', '', 0, NULL, '', '', '', '2026-12-13 16:00:00', NULL, NULL, NULL, NULL),
(6,  'RO20261102001', 10, 11, '门窗故障', '宿舍门锁损坏，无法上锁。', '', 5, NULL, '经核查门锁为人为损坏，请自行承担维修费用后重新报修。', '', '', '2026-11-05 09:00:00', '2026-11-05 10:00:00', NULL, NULL, NULL),
(7,  'RO20261103001', 11, 21, '水电故障', '热水器不出热水。', '', 4, 4, '', '更换加热棒，热水器恢复正常。', '加热棒x1', '2026-11-08 20:00:00', '2026-11-09 09:00:00', '2026-11-09 09:10:00', '2026-11-09 16:00:00', '2026-11-09 18:00:00'),
(8,  'RO20261205001', 12, 21, '网络故障', '无线网络信号弱，靠近走廊无信号。', '', 4, 4, '', '调整无线路由位置并重启，信号恢复。', '', '2026-12-05 11:00:00', '2026-12-05 11:30:00', '2026-12-05 11:40:00', '2026-12-05 15:30:00', '2026-12-06 09:00:00'),
(9,  'RO20261206001', 9,  11, '家具设施', '衣柜门合页脱落。', '', 1, NULL, '', '', '', '2026-12-14 08:30:00', '2026-12-14 09:00:00', NULL, NULL, NULL),
(10, 'RO20261104001', 5,  1,  '水电故障', '日光灯管烧坏不亮。', '', 4, 4, '', '更换灯管并检查镇流器。', '灯管x1', '2026-11-15 13:00:00', '2026-11-15 13:20:00', '2026-11-15 13:30:00', '2026-11-15 16:00:00', '2026-11-15 19:00:00');

-- 工单操作日志
INSERT INTO repair_log (order_id, operator_id, operator_name, action, remark) VALUES
(1, 5,  '张三',   '提交报修', '水龙头漏水'),
(1, 2,  '王阿姨', '审核通过', '情况属实'),
(1, 2,  '王阿姨', '派单', '分配给张师傅'),
(1, 4,  '张师傅', '开始维修', ''),
(1, 4,  '张师傅', '维修完成', '更换密封圈'),
(1, 5,  '张三',   '验收通过', '维修及时'),
(2, 6,  '李四',   '提交报修', '推拉门卡死'),
(2, 2,  '王阿姨', '审核通过', ''),
(2, 2,  '王阿姨', '派单', '分配给张师傅'),
(2, 4,  '张师傅', '维修完成', '更换滑轮'),
(3, 7,  '王五',   '提交报修', '网线接口松动'),
(3, 2,  '王阿姨', '审核通过', ''),
(3, 2,  '王阿姨', '派单', '分配给张师傅'),
(3, 4,  '张师傅', '开始维修', ''),
(4, 8,  '赵六',   '提交报修', '床板断裂'),
(4, 2,  '王阿姨', '审核通过', ''),
(5, 9,  '陈七',   '提交报修', '电灯闪烁'),
(6, 10, '刘八',   '提交报修', '门锁损坏'),
(6, 13, '王叔',   '审核驳回', '人为损坏'),
(7, 11, '周九',   '提交报修', '热水器故障'),
(7, 14, '赵阿姨', '审核通过', ''),
(7, 14, '赵阿姨', '派单', '分配给张师傅'),
(7, 4,  '张师傅', '维修完成', '更换加热棒'),
(7, 11, '周九',   '验收通过', ''),
(8, 12, '吴十',   '提交报修', '无线信号弱'),
(8, 14, '赵阿姨', '审核通过', ''),
(8, 14, '赵阿姨', '派单', '分配给张师傅'),
(8, 4,  '张师傅', '维修完成', '调整路由'),
(8, 12, '吴十',   '验收通过', ''),
(9, 9,  '陈七',   '提交报修', '衣柜合页脱落'),
(9, 13, '王叔',   '审核通过', ''),
(10, 5, '张三',   '提交报修', '灯管烧坏'),
(10, 2, '王阿姨', '审核通过', ''),
(10, 2, '王阿姨', '派单', '分配给张师傅'),
(10, 4, '张师傅', '维修完成', '更换灯管'),
(10, 5, '张三',   '验收通过', '');

-- 卫生检查记录 (近6个月, 覆盖趋势图)
INSERT INTO health_record (record_id, room_id, checker_id, score, remark, check_time) VALUES
(1,  1,  2, 92.0, '地面干净,物品摆放整齐', '2026-07-05 10:00:00'),
(2,  1,  2, 88.0, '床铺整理一般', '2026-08-05 10:00:00'),
(3,  1,  2, 95.0, '整体优秀', '2026-09-05 10:00:00'),
(4,  1,  2, 90.0, '卫生间清洁良好', '2026-10-08 10:00:00'),
(5,  1,  2, 86.0, '桌面物品较乱', '2026-11-08 10:00:00'),
(6,  1,  2, 93.0, '进步明显', '2026-12-08 10:00:00'),
(7,  2,  2, 85.0, '地面有垃圾', '2026-09-06 10:00:00'),
(8,  2,  2, 91.0, '整改到位', '2026-11-06 10:00:00'),
(9,  2,  2, 87.0, '床铺不整齐', '2026-12-06 10:00:00'),
(10, 11, 13, 78.0, '宿舍异味明显,垃圾未倒', '2026-08-10 10:00:00'),
(11, 11, 13, 84.0, '有所改善', '2026-09-10 10:00:00'),
(12, 11, 13, 89.0, '卫生良好', '2026-10-10 10:00:00'),
(13, 11, 13, 55.0, '检查不合格:地面脏乱,垃圾堆积', '2026-11-10 10:00:00'),
(14, 11, 13, 90.0, '整改后复查合格', '2026-11-17 10:00:00'),
(15, 11, 13, 92.0, '保持良好', '2026-12-10 10:00:00'),
(16, 12, 13, 82.0, '物品摆放杂乱', '2026-09-12 10:00:00'),
(17, 12, 13, 88.0, '较上次有进步', '2026-11-12 10:00:00'),
(18, 12, 13, 90.0, '整体良好', '2026-12-12 10:00:00'),
(19, 21, 14, 96.0, '模范宿舍', '2026-07-15 10:00:00'),
(20, 21, 14, 94.0, '保持优秀', '2026-08-15 10:00:00'),
(21, 21, 14, 97.0, '非常干净整洁', '2026-09-15 10:00:00'),
(22, 21, 14, 93.0, '优秀', '2026-10-15 10:00:00'),
(23, 21, 14, 95.0, '优秀', '2026-11-15 10:00:00'),
(24, 21, 14, 96.0, '优秀', '2026-12-15 10:00:00'),
(25, 22, 14, 89.0, '良好', '2026-10-15 10:00:00'),
(26, 22, 14, 91.0, '良好', '2026-12-15 10:00:00');

-- 通知公告
INSERT INTO notice (notice_id, title, content, publisher_id, publisher_name, target_role, create_time) VALUES
(1, '关于开展冬季宿舍安全大检查的通知', '各位同学：为加强宿舍安全管理，学校将于下周三开展冬季宿舍安全大检查，重点检查违规电器、私拉电线等情况，请同学们提前自查自纠。', 1, '系统管理员', 'ALL', '2026-12-01 09:00:00'),
(2, '关于期末宿舍卫生评比的通知', '各位同学：期末考试临近，请大家保持宿舍卫生，宿管将于每周五进行卫生检查并打分，成绩将纳入文明宿舍评比。', 2, '王阿姨', '1', '2026-12-05 09:00:00'),
(3, '关于寒假留宿登记的通知', '各位辅导员：请统计本班寒假留宿学生名单，于12月25日前报宿管中心备案。', 1, '系统管理员', '3', '2026-12-08 09:00:00'),
(4, '维修师傅冬季值班表', '各位维修师傅：冬季水管易冻裂，请按值班表值守，接单后2小时内响应。', 1, '系统管理员', '4', '2026-12-10 09:00:00');

-- 住宿申请
INSERT INTO stay_apply (apply_id, student_id, user_id, type, target_room_id, reason, status, audit_user_id, audit_remark, create_time, audit_time) VALUES
(1, 6,  6,  1, 3,   '与室友作息时间冲突，申请调换宿舍。', 0, NULL, '', '2026-12-13 10:00:00', NULL),
(2, 12, 12, 2, NULL, '下学期外出实习，申请退宿。', 0, NULL, '', '2026-12-14 10:00:00', NULL),
(3, 15, 15, 1, 13, '宿舍噪音较大影响休息，申请调换。', 1, 13, '同意调换', '2026-11-20 10:00:00', '2026-11-21 09:00:00');

SET FOREIGN_KEY_CHECKS = 1;

DROP TABLE IF EXISTS message_read;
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
