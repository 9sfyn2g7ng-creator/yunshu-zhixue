CREATE TABLE system_setting (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '设置 ID',
  setting_key VARCHAR(100) NOT NULL COMMENT '设置键',
  setting_value VARCHAR(500) NOT NULL COMMENT '设置值（统一用字符串保存，按业务解析）',
  description VARCHAR(200) NULL DEFAULT NULL COMMENT '设置说明',
  updated_by BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '最近修改人后台用户 ID',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_system_setting_key (setting_key) COMMENT '设置键唯一'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统设置';

INSERT INTO system_setting (setting_key, setting_value, description) VALUES
  ('platform_name', '云枢智学', '平台名称'),
  ('verification_code_ttl_seconds', '300', '验证码有效期（秒）'),
  ('verification_code_resend_seconds', '60', '验证码重发间隔（秒）'),
  ('verification_code_daily_limit', '10', '单账号单日验证码上限'),
  ('login_fail_limit', '10', '登录失败次数上限'),
  ('login_fail_window_minutes', '5', '登录失败统计窗口（分钟）');