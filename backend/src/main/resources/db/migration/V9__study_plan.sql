-- 学员学习活跃日与周学习目标。

CREATE TABLE student_study_day (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
    student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
    study_date DATE NOT NULL COMMENT '学习日期（Asia/Shanghai）',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_study_day_student_date (student_id, study_date)
        COMMENT '学员每天只记一条',
    KEY idx_student_study_day_date (student_id, study_date)
        COMMENT '周统计 / 连续学习'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员学习活跃日';

CREATE TABLE student_study_plan (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '计划 ID',
    student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
    weekly_days TINYINT UNSIGNED NOT NULL DEFAULT 5 COMMENT '每周学习天数目标',
    weekly_courses TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '每周完成课程数目标',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_study_plan_student (student_id) COMMENT '一个学员一条计划',
    CONSTRAINT chk_student_study_plan_days CHECK (weekly_days BETWEEN 1 AND 7),
    CONSTRAINT chk_student_study_plan_courses CHECK (weekly_courses BETWEEN 1 AND 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员周学习目标';