ALTER TABLE learning_record
    ADD COLUMN last_page SMALLINT UNSIGNED NULL DEFAULT NULL
        COMMENT '最近观看的第几 P，从 1 开始'
        AFTER last_viewed_at;