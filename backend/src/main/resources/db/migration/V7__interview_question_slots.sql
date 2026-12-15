-- 面试改为“共 5 题”：追问占用下一题号，每题最多追问一次。
-- interview_session_question 由“题库关联”升级为“题目槽”，追问槽直接保存生成的题目文本。

ALTER TABLE interview_session_question
    MODIFY COLUMN question_id BIGINT UNSIGNED NULL COMMENT '主问题 ID；AI 追问槽为空',
    ADD COLUMN parent_id BIGINT UNSIGNED NULL COMMENT '追问所属题目槽 ID' AFTER question_id,
    ADD COLUMN question_type VARCHAR(16) NOT NULL DEFAULT 'main' COMMENT 'main / follow_up' AFTER parent_id,
    ADD COLUMN question_text TEXT NULL COMMENT '题目文本快照；追问槽必填' AFTER question_type,
    ADD COLUMN reference_answer TEXT NULL COMMENT '参考答案快照；追问槽可复用父题参考' AFTER question_text,
    ADD KEY idx_interview_session_question_parent (parent_id);

ALTER TABLE interview_answer
    ADD COLUMN session_question_id BIGINT UNSIGNED NULL COMMENT '面试会话题目槽 ID' AFTER session_id,
    MODIFY COLUMN question_id BIGINT UNSIGNED NULL COMMENT '主问题 ID；追问槽为空',
    ADD UNIQUE KEY uk_interview_answer_slot (session_question_id);

UPDATE interview_answer a
    JOIN interview_session_question sq
      ON sq.session_id = a.session_id AND sq.question_id = a.question_id
SET a.session_question_id = sq.id;

ALTER TABLE interview_answer
    MODIFY COLUMN session_question_id BIGINT UNSIGNED NOT NULL COMMENT '面试会话题目槽 ID';