-- 学员课程收藏：仅课程，个人私有，一个学员 + 一门课程唯一。
CREATE TABLE course_favorite (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏记录 ID',
    student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
    course_id BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_favorite_student_course (student_id, course_id)
        COMMENT '同一学员同一课程只收藏一次',
    KEY idx_course_favorite_student_created (student_id, created_at)
        COMMENT '我的收藏按时间倒序',
    KEY idx_course_favorite_course (course_id)
        COMMENT '课程关联 / 统计'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员课程收藏';