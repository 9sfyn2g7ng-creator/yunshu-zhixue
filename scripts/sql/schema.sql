-- ============================================================
-- 云枢智学 · 一期数据库 Schema
-- 依据：docs/design/03.数据库设计.md
-- 数据库：MySQL 8.0+ / InnoDB / utf8mb4 / utf8mb4_0900_ai_ci
-- 说明：本脚本用于首次初始化；生产结构变更必须通过 Flyway 迁移。
-- 执行：mysql -u <user> -p < scripts/sql/schema.sql
-- ============================================================

SET NAMES utf8mb4;
SET time_zone = '+08:00';

CREATE DATABASE IF NOT EXISTS yunshu_zhixue
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE yunshu_zhixue;

-- ------------------------------------------------------------
-- 1. 后台账号
-- ------------------------------------------------------------
CREATE TABLE admin_user (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '后台用户 ID',
  account VARCHAR(100) NOT NULL COMMENT '登录账号',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希（Argon2id / bcrypt）',
  name VARCHAR(50) NOT NULL COMMENT '显示名',
  role VARCHAR(30) NOT NULL COMMENT '角色：super_admin / content_operator / customer_service',
  status VARCHAR(20) NOT NULL DEFAULT 'active' COMMENT '状态：active / disabled',
  last_login_at DATETIME(3) NULL DEFAULT NULL COMMENT '最近登录时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_user_account (account) COMMENT '登录账号唯一',
  KEY idx_admin_user_role_status (role, status) COMMENT '后台用户列表 / 权限筛选',
  CONSTRAINT chk_admin_user_role CHECK (role IN ('super_admin','content_operator','customer_service')),
  CONSTRAINT chk_admin_user_status CHECK (status IN ('active','disabled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='后台账号';

-- ------------------------------------------------------------
-- 2. 学员账号
-- 注意：avatar_file_id 为逻辑关联字段，由应用层校验；建索引。
-- ------------------------------------------------------------
CREATE TABLE student (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学员 ID',
  phone_enc VARBINARY(512) NULL COMMENT '手机号 AES-256-GCM 密文；注销置空',
  phone_hash CHAR(64) NULL COMMENT '手机号 HMAC-SHA256；注销置空以释放唯一键',
  email_enc VARBINARY(512) NULL COMMENT '邮箱 AES-256-GCM 密文；注销置空',
  email_hash CHAR(64) NULL COMMENT '邮箱 HMAC-SHA256；注销置空以释放唯一键',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希（Argon2id / bcrypt）',
  nickname VARCHAR(50) NOT NULL COMMENT '昵称；注销匿名化',
  avatar_file_id BIGINT UNSIGNED NULL COMMENT '头像文件 ID；注销置空',
  status VARCHAR(20) NOT NULL DEFAULT 'active' COMMENT '状态：active / disabled / cancelled',
  cancelled_at DATETIME(3) NULL DEFAULT NULL COMMENT '注销时间',
  last_login_at DATETIME(3) NULL DEFAULT NULL COMMENT '最近登录时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '注册时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_phone_hash (phone_hash) COMMENT '手机号唯一；注销置空后允许重新注册',
  UNIQUE KEY uk_student_email_hash (email_hash) COMMENT '邮箱唯一；注销置空后允许重新注册',
  KEY idx_student_avatar_file (avatar_file_id) COMMENT '头像关联索引',
  KEY idx_student_status_created (status, created_at) COMMENT '后台学员列表：状态 + 注册时间',
  KEY idx_student_last_login (last_login_at) COMMENT '最近登录查询',
  CONSTRAINT chk_student_status CHECK (status IN ('active','disabled','cancelled')),
  CONSTRAINT chk_student_contact CHECK (status = 'cancelled' OR ((phone_hash IS NULL) <> (email_hash IS NULL)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员账号';

-- ------------------------------------------------------------
-- 3. 文件元数据
-- ------------------------------------------------------------
CREATE TABLE file_asset (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文件 ID',
  category VARCHAR(30) NOT NULL COMMENT '类别：avatar / question_image / course_cover / import_file / report_pdf / other',
  storage_path VARCHAR(500) NOT NULL COMMENT '相对存储路径，不对外暴露',
  original_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
  mime_type VARCHAR(100) NOT NULL COMMENT 'MIME 类型',
  size_bytes BIGINT UNSIGNED NOT NULL COMMENT '文件大小（字节）',
  sha256 CHAR(64) NOT NULL COMMENT '文件 SHA-256',
  access_scope VARCHAR(20) NOT NULL DEFAULT 'private' COMMENT '访问范围：public / private',
  student_id BIGINT UNSIGNED NULL COMMENT '学员上传人',
  admin_user_id BIGINT UNSIGNED NULL COMMENT '后台上传人',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_file_asset_storage_path (storage_path) COMMENT '存储路径唯一，避免覆盖',
  KEY idx_file_asset_student (student_id, created_at) COMMENT '学员上传记录',
  KEY idx_file_asset_admin (admin_user_id, created_at) COMMENT '后台上传记录',
  KEY idx_file_asset_category (category, created_at) COMMENT '按类别清理 / 统计',
  CONSTRAINT chk_file_asset_category CHECK (category IN ('avatar','question_image','course_cover','import_file','report_pdf','other')),
  CONSTRAINT chk_file_asset_access CHECK (access_scope IN ('public','private')),
  CONSTRAINT chk_file_asset_size CHECK (size_bytes >= 0),
  CONSTRAINT chk_file_asset_owner CHECK (student_id IS NULL OR admin_user_id IS NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件元数据';


-- ------------------------------------------------------------
-- 4. 验证码
-- ------------------------------------------------------------
CREATE TABLE verification_code (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '验证码记录 ID',
  target_type VARCHAR(10) NOT NULL COMMENT '目标类型：phone / email',
  target_hash CHAR(64) NOT NULL COMMENT '手机号 / 邮箱 HMAC-SHA256',
  purpose VARCHAR(30) NOT NULL COMMENT '用途：register / login / reset_password',
  code_hash CHAR(64) NOT NULL COMMENT '验证码哈希，不存明文',
  expires_at DATETIME(3) NOT NULL COMMENT '过期时间（5 分钟）',
  used_at DATETIME(3) NULL DEFAULT NULL COMMENT '使用时间；非空即已用',
  attempt_count TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '校验失败次数',
  request_ip VARCHAR(45) NULL DEFAULT NULL COMMENT '请求 IP',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_verification_code_target (target_hash, purpose, created_at) COMMENT '查询最近验证码 / 发送频率',
  KEY idx_verification_code_expires (expires_at) COMMENT '清理过期验证码',
  CONSTRAINT chk_verification_code_target CHECK (target_type IN ('phone','email')),
  CONSTRAINT chk_verification_code_purpose CHECK (purpose IN ('register','login','reset_password')),
  CONSTRAINT chk_verification_code_attempt CHECK (attempt_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='验证码';

-- ------------------------------------------------------------
-- 5. 学员登录日志
-- ------------------------------------------------------------
CREATE TABLE student_login_log (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  login_type VARCHAR(20) NOT NULL COMMENT '登录方式：password / code',
  login_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '登录时间',
  ip VARCHAR(45) NULL DEFAULT NULL COMMENT '登录 IP',
  user_agent VARCHAR(255) NULL DEFAULT NULL COMMENT '浏览器 UA',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_student_login_log_student (student_id, login_at) COMMENT '学员登录历史',
  KEY idx_student_login_log_login_at (login_at) COMMENT '日活 / 周活聚合',
  CONSTRAINT chk_student_login_log_type CHECK (login_type IN ('password','code'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员登录日志';

-- ------------------------------------------------------------
-- 6. 后台操作日志
-- ------------------------------------------------------------
CREATE TABLE operation_log (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志 ID',
  admin_user_id BIGINT UNSIGNED NOT NULL COMMENT '操作人',
  action VARCHAR(50) NOT NULL COMMENT '动作：login / create / update / review 等',
  object_type VARCHAR(50) NOT NULL COMMENT '对象类型：course / question / student 等',
  object_id VARCHAR(64) NULL DEFAULT NULL COMMENT '对象 ID（字符串）',
  detail JSON NULL COMMENT '变更摘要；不含敏感明文',
  request_id VARCHAR(64) NULL DEFAULT NULL COMMENT '请求追踪 ID',
  ip VARCHAR(45) NULL DEFAULT NULL COMMENT '操作 IP',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '操作时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_operation_log_admin (admin_user_id, created_at) COMMENT '按操作人查日志',
  KEY idx_operation_log_object (object_type, object_id, created_at) COMMENT '按对象追溯',
  KEY idx_operation_log_created (created_at) COMMENT '时间范围查询 / 清理'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='后台操作日志';

-- ------------------------------------------------------------
-- 7. 学习方向
-- ------------------------------------------------------------
CREATE TABLE learning_direction (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '方向 ID',
  name VARCHAR(100) NOT NULL COMMENT '方向名称',
  description TEXT NULL COMMENT '方向简介',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '展示排序，越小越前',
  status VARCHAR(20) NOT NULL DEFAULT 'draft' COMMENT '状态：draft / pending / online / offline',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人',
  updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  reviewed_by BIGINT UNSIGNED NULL COMMENT '审核人',
  reviewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '审核时间',
  reject_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '驳回原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_learning_direction_name (name) COMMENT '方向名称唯一',
  KEY idx_learning_direction_status_sort (status, sort_order) COMMENT '学员端只取 online 并按排序展示',
  KEY idx_learning_direction_created_by (created_by) COMMENT '创建人关联',
  KEY idx_learning_direction_updated_by (updated_by) COMMENT '最后修改人关联',
  KEY idx_learning_direction_reviewed_by (reviewed_by) COMMENT '审核人关联',
  CONSTRAINT chk_learning_direction_status CHECK (status IN ('draft','pending','approved','online','offline'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习方向';

-- ------------------------------------------------------------
-- 8. 学习阶段
-- ------------------------------------------------------------
CREATE TABLE learning_stage (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '阶段 ID',
  direction_id BIGINT UNSIGNED NOT NULL COMMENT '所属方向',
  name VARCHAR(100) NOT NULL COMMENT '阶段名称',
  description TEXT NULL COMMENT '阶段简介',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '阶段内排序',
  status VARCHAR(20) NOT NULL DEFAULT 'draft' COMMENT '状态：draft / pending / online / offline',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人',
  updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  reviewed_by BIGINT UNSIGNED NULL COMMENT '审核人',
  reviewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '审核时间',
  reject_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '驳回原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_learning_stage_direction_name (direction_id, name) COMMENT '同方向下阶段名唯一',
  KEY idx_learning_stage_direction_status_sort (direction_id, status, sort_order) COMMENT '方向详情按状态与排序取阶段',
  KEY idx_learning_stage_created_by (created_by) COMMENT '创建人关联',
  KEY idx_learning_stage_updated_by (updated_by) COMMENT '最后修改人关联',
  KEY idx_learning_stage_reviewed_by (reviewed_by) COMMENT '审核人关联',
  CONSTRAINT chk_learning_stage_status CHECK (status IN ('draft','pending','approved','online','offline'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习阶段';

-- ------------------------------------------------------------
-- 9. 课程
-- ------------------------------------------------------------
CREATE TABLE course (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '课程 ID',
  stage_id BIGINT UNSIGNED NOT NULL COMMENT '所属阶段',
  name VARCHAR(200) NOT NULL COMMENT '课程名称',
  description TEXT NULL COMMENT '课程简介',
  cover_url VARCHAR(500) NULL COMMENT 'B 站封面外链',
  cover_file_id BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '上传封面文件 ID；为空时使用 cover_url 外链',
  bilibili_url VARCHAR(500) NOT NULL COMMENT '课程对应的具体 B 站视频 / 合集链接',
  bvid VARCHAR(32) NULL DEFAULT NULL COMMENT 'B 站 BV 号',
  duration_seconds INT UNSIGNED NULL COMMENT '合集总时长（秒）',
  video_count INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'P 数',
  up_name VARCHAR(100) NULL DEFAULT NULL COMMENT 'UP 主',
  difficulty VARCHAR(20) NOT NULL COMMENT '难度：basic / advanced',
  tags JSON NULL COMMENT '标签数组，仅展示不检索',
  is_required TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否必修：0 / 1',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '阶段内排序',
  status VARCHAR(20) NOT NULL DEFAULT 'draft' COMMENT '状态：draft / pending / online / offline',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人',
  updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  reviewed_by BIGINT UNSIGNED NULL COMMENT '审核人',
  reviewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '审核时间',
  reject_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '驳回原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_stage_name (stage_id, name) COMMENT '同阶段下课程名唯一',
  KEY idx_course_stage_status_sort (stage_id, status, sort_order) COMMENT '阶段详情 / 学习路线',
  KEY idx_course_cover_file (cover_file_id) COMMENT '上传封面关联',
  KEY idx_course_status_required_difficulty (status, is_required, difficulty) COMMENT '进度分母、模考抽题、看板筛选',
  KEY idx_course_created_by (created_by) COMMENT '创建人关联',
  KEY idx_course_updated_by (updated_by) COMMENT '最后修改人关联',
  KEY idx_course_reviewed_by (reviewed_by) COMMENT '审核人关联',
  CONSTRAINT chk_course_status CHECK (status IN ('draft','pending','approved','online','offline')),
  CONSTRAINT chk_course_difficulty CHECK (difficulty IN ('basic','advanced')),
  CONSTRAINT chk_course_required CHECK (is_required IN (0,1)),
  CONSTRAINT chk_course_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
  CONSTRAINT chk_course_video_count CHECK (video_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程';

-- ------------------------------------------------------------
-- 10. 首页推荐课程
-- ------------------------------------------------------------
CREATE TABLE recommended_course (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '推荐记录 ID',
  course_id BIGINT UNSIGNED NOT NULL COMMENT '被推荐课程',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '推荐排序',
  created_by BIGINT UNSIGNED NULL COMMENT '操作人',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_recommended_course_course (course_id) COMMENT '同一课程最多一条推荐',
  KEY idx_recommended_course_sort (sort_order) COMMENT '首页按运营排序取推荐',
  KEY idx_recommended_course_created_by (created_by) COMMENT '操作人关联'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='首页推荐课程';

-- ------------------------------------------------------------
-- 11. 刷题题目
-- ------------------------------------------------------------
CREATE TABLE question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题目 ID',
  course_id BIGINT UNSIGNED NOT NULL COMMENT '所属课程',
  type VARCHAR(20) NOT NULL COMMENT '题型：judgment / single / multiple / short',
  stem MEDIUMTEXT NOT NULL COMMENT '题干，支持 Markdown / 代码块 / 图片',
  options JSON NULL COMMENT '选项数组；简答题为空',
  answer JSON NULL COMMENT '答案：判断 0/1、单选索引、多选索引数组、简答参考答案',
  explanation MEDIUMTEXT NULL COMMENT '解析',
  difficulty VARCHAR(20) NOT NULL COMMENT '难度：basic / advanced',
  score_points JSON NULL COMMENT '简答得分点数组（3–5 个）',
  status VARCHAR(20) NOT NULL DEFAULT 'draft' COMMENT '状态：draft / pending / online / offline',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人',
  updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  reviewed_by BIGINT UNSIGNED NULL COMMENT '审核人',
  reviewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '审核时间',
  reject_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '驳回原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_question_course_status_difficulty (course_id, status, difficulty) COMMENT '课程专项练习抽题',
  KEY idx_question_status_type_difficulty (status, type, difficulty) COMMENT '模考按题型 / 难度配额抽题',
  KEY idx_question_status_difficulty_course (status, difficulty, course_id) COMMENT '阶段范围按课程聚合抽题',
  KEY idx_question_created_by (created_by) COMMENT '创建人关联',
  KEY idx_question_updated_by (updated_by) COMMENT '最后修改人关联',
  KEY idx_question_reviewed_by (reviewed_by) COMMENT '审核人关联',
  CONSTRAINT chk_question_type CHECK (type IN ('judgment','single','multiple','short')),
  CONSTRAINT chk_question_difficulty CHECK (difficulty IN ('basic','advanced')),
  CONSTRAINT chk_question_status CHECK (status IN ('draft','pending','approved','online','offline')),
  CONSTRAINT chk_question_options CHECK (type = 'short' OR options IS NOT NULL),
  CONSTRAINT chk_question_answer CHECK (status = 'draft' OR answer IS NOT NULL),
  CONSTRAINT chk_question_score_points CHECK (
    type <> 'short' OR (
      score_points IS NOT NULL
      AND JSON_TYPE(score_points) = 'ARRAY'
      AND JSON_LENGTH(score_points) BETWEEN 3 AND 5
    )
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷题题目';

-- ------------------------------------------------------------
-- 12. 面试题目
-- ------------------------------------------------------------
CREATE TABLE interview_question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '面试题 ID',
  direction_id BIGINT UNSIGNED NOT NULL COMMENT '所属方向',
  position VARCHAR(100) NOT NULL COMMENT '岗位；取值待确认',
  difficulty VARCHAR(20) NOT NULL COMMENT '难度：basic / advanced',
  round VARCHAR(20) NOT NULL COMMENT '轮次；取值待确认',
  question_text MEDIUMTEXT NOT NULL COMMENT '题目',
  reference_answer MEDIUMTEXT NOT NULL COMMENT '参考答案',
  follow_up_hint TEXT NULL COMMENT '预设追问方向',
  status VARCHAR(20) NOT NULL DEFAULT 'draft' COMMENT '状态：draft / pending / online / offline',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人',
  updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  reviewed_by BIGINT UNSIGNED NULL COMMENT '审核人',
  reviewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '审核时间',
  reject_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '驳回原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_interview_question_direction (direction_id, difficulty, status) COMMENT '面试抽题（方向 + 难度）',
  KEY idx_interview_question_position (position, round, difficulty, status) COMMENT '按岗位 / 轮次扩展与后台筛选',
  KEY idx_interview_question_created_by (created_by) COMMENT '创建人关联',
  KEY idx_interview_question_updated_by (updated_by) COMMENT '最后修改人关联',
  KEY idx_interview_question_reviewed_by (reviewed_by) COMMENT '审核人关联',
  CONSTRAINT chk_interview_question_difficulty CHECK (difficulty IN ('basic','advanced')),
  CONSTRAINT chk_interview_question_status CHECK (status IN ('draft','pending','approved','online','offline'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试题目';

-- ------------------------------------------------------------
-- 13. 学习记录
-- ------------------------------------------------------------
CREATE TABLE learning_record (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  course_id BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
  last_viewed_at DATETIME(3) NULL DEFAULT NULL COMMENT '最近进入课程时间（继续学习活动）',
  last_page SMALLINT UNSIGNED NULL DEFAULT NULL COMMENT '最近观看的第几 P，从 1 开始',
  completed_at DATETIME(3) NULL DEFAULT NULL COMMENT '标记学完时间；撤销置空',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_learning_record_student_course (student_id, course_id) COMMENT '学员 + 课程唯一',
  KEY idx_learning_record_student_viewed (student_id, last_viewed_at) COMMENT '继续学习 / 最近学习记录',
  KEY idx_learning_record_course_completed (course_id, completed_at) COMMENT '阶段 / 方向完成率聚合',
  KEY idx_learning_record_student_completed (student_id, completed_at) COMMENT '我的学习记录（已学完）',
  CONSTRAINT chk_learning_record_activity CHECK (last_viewed_at IS NOT NULL OR completed_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习记录';

-- ------------------------------------------------------------
-- 13.1 课程收藏
-- ------------------------------------------------------------
CREATE TABLE course_favorite (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏记录 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  course_id BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '收藏时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_favorite_student_course (student_id, course_id) COMMENT '同一学员同一课程只收藏一次',
  KEY idx_course_favorite_student_created (student_id, created_at) COMMENT '我的收藏按时间倒序',
  KEY idx_course_favorite_course (course_id) COMMENT '课程关联 / 统计'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员课程收藏';

-- ------------------------------------------------------------
-- 13.2 学习活跃日与周学习目标
-- ------------------------------------------------------------
CREATE TABLE student_study_day (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  study_date DATE NOT NULL COMMENT '学习日期（Asia/Shanghai）',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_study_day_student_date (student_id, study_date) COMMENT '学员每天只记一条',
  KEY idx_student_study_day_date (student_id, study_date) COMMENT '周统计 / 连续学习'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员学习活跃日';

CREATE TABLE student_study_plan (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '计划 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  weekly_days TINYINT UNSIGNED NOT NULL DEFAULT 5 COMMENT '每周学习天数目标',
  weekly_courses TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '每周完成课程数目标',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_study_plan_student (student_id) COMMENT '一个学员一条计划',
  CONSTRAINT chk_student_study_plan_days CHECK (weekly_days BETWEEN 1 AND 7),
  CONSTRAINT chk_student_study_plan_courses CHECK (weekly_courses BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员周学习目标';

-- ------------------------------------------------------------
-- 13.3 课程笔记
-- ------------------------------------------------------------
CREATE TABLE course_note (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '笔记 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  course_id BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
  content MEDIUMTEXT NOT NULL COMMENT '笔记内容',
  page SMALLINT UNSIGNED NULL DEFAULT NULL COMMENT '关联观看集数，从 1 开始',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_note_student_course (student_id, course_id) COMMENT '同一学员同一课程一条笔记',
  KEY idx_course_note_student_updated (student_id, updated_at) COMMENT '我的笔记按更新时间倒序',
  KEY idx_course_note_course (course_id) COMMENT '课程关联 / 统计'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员课程笔记';

-- ------------------------------------------------------------
-- 14. 练习会话
-- ------------------------------------------------------------
CREATE TABLE practice_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  mode VARCHAR(20) NOT NULL COMMENT '模式：stage / course / wrong / exam',
  stage_id BIGINT UNSIGNED NULL COMMENT '阶段范围；wrong 为空',
  course_id BIGINT UNSIGNED NULL COMMENT '课程范围；仅 course 模式',
  title VARCHAR(200) NOT NULL COMMENT '会话标题快照',
  order_type VARCHAR(16) NOT NULL COMMENT '出题顺序：sequence / random',
  question_count SMALLINT UNSIGNED NOT NULL COMMENT '实际题量',
  current_index SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '当前题号（从 0 开始）',
  elapsed_ms BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已累计净用时（毫秒）',
  timer_state VARCHAR(16) NOT NULL DEFAULT 'paused' COMMENT '计时状态：running / paused；模考不使用',
  last_resumed_at DATETIME(3) NULL DEFAULT NULL COMMENT '最近恢复计时时间；暂停为空',
  status VARCHAR(20) NOT NULL DEFAULT 'in_progress' COMMENT '状态：in_progress / submitted / expired',
  grading_status VARCHAR(16) NOT NULL DEFAULT 'none' COMMENT '判分状态：none / pending / completed / failed',
  submitted_at DATETIME(3) NULL DEFAULT NULL COMMENT '提交时间',
  deadline_at DATETIME(3) NULL DEFAULT NULL COMMENT '模考截止时间（创建 + 30 分钟）',
  expires_at DATETIME(3) NULL DEFAULT NULL COMMENT '未提交练习过期时间（最近活动 + 7 天）；模考为空',
  last_activity_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最近活动时间，用于恢复排序与过期',
  result_snapshot JSON NULL COMMENT '提交时生成、判分完成后补全的整卷快照（题目、答案、解析、得分点、得分）',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_practice_session_student_status_activity (student_id, status, last_activity_at) COMMENT '恢复最近一轮 / 未完成列表',
  KEY idx_practice_session_student_created (student_id, created_at) COMMENT '刷题历史列表',
  KEY idx_practice_session_status_expires (status, expires_at) COMMENT '7 天无活动过期清理',
  KEY idx_practice_session_stage (stage_id) COMMENT '阶段范围查询 / 关联',
  KEY idx_practice_session_course (course_id) COMMENT '课程范围查询 / 关联',
  CONSTRAINT chk_practice_session_mode CHECK (mode IN ('stage','course','wrong','exam')),
  CONSTRAINT chk_practice_session_order CHECK (order_type IN ('sequence','random')),
  CONSTRAINT chk_practice_session_status CHECK (status IN ('in_progress','submitted','expired')),
  CONSTRAINT chk_practice_session_timer CHECK (timer_state IN ('running','paused')),
  CONSTRAINT chk_practice_session_grading CHECK (grading_status IN ('none','pending','completed','failed')),
  CONSTRAINT chk_practice_session_scope CHECK (
    (mode = 'stage' AND stage_id IS NOT NULL AND course_id IS NULL) OR
    (mode = 'course' AND stage_id IS NULL AND course_id IS NOT NULL) OR
    (mode = 'exam' AND stage_id IS NOT NULL AND course_id IS NULL) OR
    (mode = 'wrong' AND stage_id IS NULL AND course_id IS NULL)
  ),
  CONSTRAINT chk_practice_session_count CHECK (question_count > 0 AND current_index < question_count),
  CONSTRAINT chk_practice_session_elapsed CHECK (elapsed_ms >= 0),
  CONSTRAINT chk_practice_session_submitted CHECK (status <> 'submitted' OR submitted_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='练习会话';

-- ------------------------------------------------------------
-- 15. 练习会话题目
-- ------------------------------------------------------------
CREATE TABLE practice_session_question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '练习会话 ID',
  question_id BIGINT UNSIGNED NOT NULL COMMENT '题目 ID',
  sort_order SMALLINT UNSIGNED NOT NULL COMMENT '题目顺序，从 0 开始',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_practice_session_question_order (session_id, sort_order) COMMENT '会话内顺序唯一',
  UNIQUE KEY uk_practice_session_question_question (session_id, question_id) COMMENT '同一会话不重复抽题',
  KEY idx_practice_session_question_question (question_id) COMMENT '题目关联 / 反向查询',
  CONSTRAINT chk_practice_session_question_sort CHECK (sort_order >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='练习会话题目';

-- ------------------------------------------------------------
-- 16. 练习作答与判分
-- ------------------------------------------------------------
CREATE TABLE practice_answer (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '练习会话 ID',
  question_id BIGINT UNSIGNED NOT NULL COMMENT '题目 ID',
  answer_value JSON NULL COMMENT '作答值；未作答为空',
  score DECIMAL(5,2) NULL COMMENT '得分；未判分为空',
  max_score DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '满分',
  is_correct TINYINT(1) NULL COMMENT '是否全对：0 / 1；未判分为空',
  score_point_hits JSON NULL COMMENT '简答得分点命中情况数组',
  ai_comment TEXT NULL COMMENT '简答 AI 文字点评',
  judged_at DATETIME(3) NULL DEFAULT NULL COMMENT '判分时间；为空表示未判分',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_practice_answer_session_question (session_id, question_id) COMMENT '会话 + 题目唯一',
  KEY idx_practice_answer_question (question_id) COMMENT '题目关联 / 统计',
  KEY idx_practice_answer_session_correct (session_id, is_correct) COMMENT '会话正确率 / 错题统计',
  CONSTRAINT chk_practice_answer_max CHECK (max_score > 0),
  CONSTRAINT chk_practice_answer_score CHECK (score IS NULL OR (score >= 0 AND score <= max_score)),
  CONSTRAINT chk_practice_answer_correct CHECK (is_correct IS NULL OR is_correct IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='练习作答与判分';

-- ------------------------------------------------------------
-- 17. 错题本
-- ------------------------------------------------------------
CREATE TABLE wrong_question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  question_id BIGINT UNSIGNED NOT NULL COMMENT '题目 ID',
  last_wrong_at DATETIME(3) NOT NULL COMMENT '最近答错时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '首次收录时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_wrong_question_student_question (student_id, question_id) COMMENT '同一学员 + 题目唯一',
  KEY idx_wrong_question_student_last (student_id, last_wrong_at) COMMENT '错题本按最近答错排序',
  KEY idx_wrong_question_question (question_id) COMMENT '题目关联 / 统计'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='错题本';

-- ------------------------------------------------------------
-- 18. AI 面试会话
-- ------------------------------------------------------------
CREATE TABLE interview_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '面试会话 ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
  direction_id BIGINT UNSIGNED NOT NULL COMMENT '方向 ID',
  difficulty VARCHAR(20) NOT NULL COMMENT '难度：basic / advanced',
  position VARCHAR(100) NOT NULL COMMENT '岗位，按方向默认；取值待确认',
  round VARCHAR(20) NOT NULL COMMENT '轮次，默认初试；取值待确认',
  status VARCHAR(20) NOT NULL DEFAULT 'in_progress' COMMENT '状态：in_progress / generating / completed / failed / expired',
  current_index TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '当前题号 0–4',
  started_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '开始时间',
  expires_at DATETIME(3) NOT NULL COMMENT '24 小时过期时间',
  submitted_at DATETIME(3) NULL DEFAULT NULL COMMENT '交卷时间',
  last_activity_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '最近活动时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_interview_session_student_status (student_id, status, created_at) COMMENT '我的面试记录 / 进行中恢复',
  KEY idx_interview_session_status_expires (status, expires_at) COMMENT '24 小时过期清理',
  KEY idx_interview_session_direction (direction_id) COMMENT '方向筛选 / 关联',
  CONSTRAINT chk_interview_session_status CHECK (status IN ('in_progress','generating','completed','failed','expired')),
  CONSTRAINT chk_interview_session_difficulty CHECK (difficulty IN ('basic','advanced')),
  CONSTRAINT chk_interview_session_index CHECK (current_index BETWEEN 0 AND 4)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 面试会话';

-- ------------------------------------------------------------
-- 19. 面试会话题目
-- ------------------------------------------------------------
CREATE TABLE interview_session_question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '面试会话 ID',
  question_id BIGINT UNSIGNED NULL COMMENT '主问题 ID；AI 追问槽为空',
  parent_id BIGINT UNSIGNED NULL COMMENT '追问所属题目槽 ID',
  question_type VARCHAR(16) NOT NULL DEFAULT 'main' COMMENT 'main / follow_up',
  question_text TEXT NULL COMMENT '题目文本快照；追问槽必填',
  reference_answer TEXT NULL COMMENT '参考答案快照；追问槽可复用父题参考',
  sort_order TINYINT UNSIGNED NOT NULL COMMENT '题目顺序 0–4',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_interview_session_question_order (session_id, sort_order) COMMENT '会话内顺序唯一',
  UNIQUE KEY uk_interview_session_question_question (session_id, question_id) COMMENT '同一会话不重复抽题',
  KEY idx_interview_session_question_question (question_id) COMMENT '题目关联 / 反向查询',
  KEY idx_interview_session_question_parent (parent_id) COMMENT '追问所属题目槽',
  CONSTRAINT chk_interview_session_question_sort CHECK (sort_order BETWEEN 0 AND 4)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试会话题目（5 个题目槽，追问占用下一题号）';

-- ------------------------------------------------------------
-- 20. 面试作答
-- ------------------------------------------------------------
CREATE TABLE interview_answer (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '面试会话 ID',
  session_question_id BIGINT UNSIGNED NOT NULL COMMENT '面试会话题目槽 ID',
  question_id BIGINT UNSIGNED NULL COMMENT '主问题 ID；追问槽为空',
  answer_text MEDIUMTEXT NOT NULL COMMENT '本题作答（文字或转写文本）',
  follow_up_question TEXT NULL COMMENT '追问决策标记：NULL=生成中/失败，空串=无追问，非空=已生成追问槽',
  follow_up_answer TEXT NULL COMMENT '历史字段：旧版追问作答，新流程追问作为独立题目槽',
  score DECIMAL(5,2) NULL COMMENT '本题评分；未生成为空',
  comment TEXT NULL COMMENT '逐题点评',
  answered_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '本题提交时间',
  follow_up_answered_at DATETIME(3) NULL DEFAULT NULL COMMENT '历史字段：旧版追问提交时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_interview_answer_session_question (session_id, question_id) COMMENT '会话 + 主问题唯一',
  UNIQUE KEY uk_interview_answer_slot (session_question_id) COMMENT '一个题目槽一条作答',
  KEY idx_interview_answer_question (question_id) COMMENT '题目关联 / 统计',
  CONSTRAINT chk_interview_answer_follow_up CHECK (follow_up_answer IS NULL OR follow_up_question IS NOT NULL),
  CONSTRAINT chk_interview_answer_score CHECK (score IS NULL OR (score >= 0 AND score <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试作答（每题一槽）';

-- ------------------------------------------------------------
-- 21. 面试报告
-- ------------------------------------------------------------
CREATE TABLE interview_report (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报告 ID',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '面试会话 ID，1:1',
  report_no VARCHAR(40) NOT NULL COMMENT '报告编号（PDF 页脚）',
  total_score DECIMAL(5,2) NOT NULL COMMENT '总分 0–100',
  basic_score DECIMAL(5,2) NOT NULL COMMENT '基础知识 0–100',
  project_score DECIMAL(5,2) NOT NULL COMMENT '项目经验 0–100',
  expression_score DECIMAL(5,2) NOT NULL COMMENT '表达逻辑 0–100',
  strengths TEXT NULL COMMENT '优势',
  weaknesses TEXT NULL COMMENT '不足',
  suggestions TEXT NULL COMMENT '建议',
  snapshot JSON NOT NULL COMMENT '完整报告快照：题目、作答、追问、逐题点评、参考答案、评分维度',
  prompt_version VARCHAR(40) NULL DEFAULT NULL COMMENT '生成时提示词版本',
  model_name VARCHAR(100) NULL DEFAULT NULL COMMENT '生成时模型标识',
  pdf_file_id BIGINT UNSIGNED NULL COMMENT 'PDF 文件 ID',
  download_count INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '报告下载次数（看板指标）',
  generated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '生成完成时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_interview_report_session (session_id) COMMENT '一个会话一份报告',
  UNIQUE KEY uk_interview_report_no (report_no) COMMENT '报告编号唯一',
  KEY idx_interview_report_generated (generated_at) COMMENT '看板 / 历史报告时间范围',
  KEY idx_interview_report_pdf (pdf_file_id) COMMENT 'PDF 关联',
  CONSTRAINT chk_interview_report_score CHECK (
    total_score BETWEEN 0 AND 100
    AND basic_score BETWEEN 0 AND 100
    AND project_score BETWEEN 0 AND 100
    AND expression_score BETWEEN 0 AND 100
  ),
  CONSTRAINT chk_interview_report_download CHECK (download_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试报告';

-- ------------------------------------------------------------
-- 22. 导入批次
-- ------------------------------------------------------------
CREATE TABLE import_batch (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '批次 ID',
  import_type VARCHAR(20) NOT NULL COMMENT '导入类型：course / question / interview_question',
  status VARCHAR(20) NOT NULL DEFAULT 'queued' COMMENT '状态：queued / running / succeeded / partial / failed',
  file_id BIGINT UNSIGNED NOT NULL COMMENT '源 Excel 文件',
  total_rows INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '总行数',
  success_rows INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '成功行数',
  error_rows INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '错误行数',
  error_report_file_id BIGINT UNSIGNED NULL COMMENT '错误报告文件',
  created_by BIGINT UNSIGNED NOT NULL COMMENT '操作人',
  started_at DATETIME(3) NULL DEFAULT NULL COMMENT '开始时间',
  finished_at DATETIME(3) NULL DEFAULT NULL COMMENT '结束时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_import_batch_type_created (import_type, created_at) COMMENT '按类型查导入历史',
  KEY idx_import_batch_status_created (status, created_at) COMMENT '任务状态 / 失败重试',
  KEY idx_import_batch_file (file_id) COMMENT '源文件关联',
  KEY idx_import_batch_error_file (error_report_file_id) COMMENT '错误报告关联',
  KEY idx_import_batch_created_by (created_by) COMMENT '操作人关联',
  CONSTRAINT chk_import_batch_type CHECK (import_type IN ('course','question','interview_question')),
  CONSTRAINT chk_import_batch_status CHECK (status IN ('queued','running','succeeded','partial','failed')),
  CONSTRAINT chk_import_batch_counts CHECK (total_rows >= 0 AND success_rows >= 0 AND error_rows >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导入批次';

-- ------------------------------------------------------------
-- 23. 导入错误行
-- ------------------------------------------------------------
CREATE TABLE import_error_row (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  batch_id BIGINT UNSIGNED NOT NULL COMMENT '导入批次 ID',
  row_no INT UNSIGNED NOT NULL COMMENT 'Excel 行号（从 1 开始）',
  errors JSON NOT NULL COMMENT '错误数组：[{field, message}]',
  raw_data JSON NULL COMMENT '原始行数据（脱敏后）',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_import_error_row_batch_row (batch_id, row_no) COMMENT '同一批次行号唯一',
  KEY idx_import_error_row_batch (batch_id) COMMENT '批次关联 / 错误报告',
  CONSTRAINT chk_import_error_row_no CHECK (row_no > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导入错误行';

-- ============================================================
-- 结束
-- 说明：
-- 1. 本脚本只建结构，不写种子 / 演示数据。
-- 2. 生产变更必须通过 Flyway 迁移，禁止手工 DDL。
-- 3. 清理任务（验证码、日志、过期会话、导入错误）由应用定时任务执行。
-- ============================================================