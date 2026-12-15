ALTER TABLE operation_log
    ADD COLUMN deleted_at DATETIME(3) NULL DEFAULT NULL COMMENT '软删除时间；NULL 表示未删除' AFTER created_at,
    ADD COLUMN deleted_by BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '删除人后台用户 ID' AFTER deleted_at,
    ADD INDEX idx_operation_log_deleted_created (deleted_at, created_at) COMMENT '未删除 / 已删除日志查询';