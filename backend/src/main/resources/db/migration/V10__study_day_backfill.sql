-- 用已有学习 / 练习 / 面试记录回填学习活跃日，避免新计划上线后历史进度全为空。
INSERT IGNORE INTO student_study_day (student_id, study_date)
SELECT student_id, DATE(last_viewed_at)
FROM learning_record
WHERE last_viewed_at IS NOT NULL;

INSERT IGNORE INTO student_study_day (student_id, study_date)
SELECT student_id, DATE(completed_at)
FROM learning_record
WHERE completed_at IS NOT NULL;

INSERT IGNORE INTO student_study_day (student_id, study_date)
SELECT student_id, DATE(submitted_at)
FROM practice_session
WHERE submitted_at IS NOT NULL;

INSERT IGNORE INTO student_study_day (student_id, study_date)
SELECT student_id, DATE(submitted_at)
FROM interview_session
WHERE submitted_at IS NOT NULL;