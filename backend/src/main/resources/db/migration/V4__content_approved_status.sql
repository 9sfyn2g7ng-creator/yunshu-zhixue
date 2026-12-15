-- 内容 / 题库审核与上架分离（2026-12-06 确认）
-- 新增 approved（待上架）状态：内容运营提交 -> 超管审核通过 -> 内容运营上架。
-- 审核通过不再直接进入 online。

ALTER TABLE learning_direction
  DROP CHECK chk_learning_direction_status,
  ADD CONSTRAINT chk_learning_direction_status
    CHECK (status IN ('draft','pending','approved','online','offline'));

ALTER TABLE learning_stage
  DROP CHECK chk_learning_stage_status,
  ADD CONSTRAINT chk_learning_stage_status
    CHECK (status IN ('draft','pending','approved','online','offline'));

ALTER TABLE course
  DROP CHECK chk_course_status,
  ADD CONSTRAINT chk_course_status
    CHECK (status IN ('draft','pending','approved','online','offline'));

ALTER TABLE question
  DROP CHECK chk_question_status,
  ADD CONSTRAINT chk_question_status
    CHECK (status IN ('draft','pending','approved','online','offline'));

ALTER TABLE interview_question
  DROP CHECK chk_interview_question_status,
  ADD CONSTRAINT chk_interview_question_status
    CHECK (status IN ('draft','pending','approved','online','offline'));