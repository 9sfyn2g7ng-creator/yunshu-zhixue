-- 学员课程笔记：一个学员 + 一门课程最多一条，可关联最近观看集数。
CREATE TABLE course_note (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '笔记 ID',
    student_id BIGINT UNSIGNED NOT NULL COMMENT '学员 ID',
    course_id BIGINT UNSIGNED NOT NULL COMMENT '课程 ID',
    content MEDIUMTEXT NOT NULL COMMENT '笔记内容',
    page SMALLINT UNSIGNED NULL DEFAULT NULL COMMENT '关联观看集数，从 1 开始',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_note_student_course (student_id, course_id)
        COMMENT '同一学员同一课程一条笔记',
    KEY idx_course_note_student_updated (student_id, updated_at)
        COMMENT '我的笔记按更新时间倒序',
    KEY idx_course_note_course (course_id)
        COMMENT '课程关联 / 统计'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员课程笔记';