-- 课程封面：支持内容运营上传图片，保留 B 站外链作为回退。
-- 2026-12-06 确认：课程封面可由内容运营上传，超管审核时可见。

ALTER TABLE course
  ADD COLUMN cover_file_id BIGINT UNSIGNED NULL DEFAULT NULL
    COMMENT '上传封面文件 ID；为空时使用 cover_url 外链' AFTER cover_url,
  ADD KEY idx_course_cover_file (cover_file_id) COMMENT '上传封面关联';

ALTER TABLE file_asset
  DROP CHECK chk_file_asset_category,
  ADD CONSTRAINT chk_file_asset_category
    CHECK (category IN ('avatar','question_image','course_cover','import_file','report_pdf','other'));