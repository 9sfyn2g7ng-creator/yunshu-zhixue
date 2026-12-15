# 云枢智学 · 数据库设计规则

> 状态：正式版 v1.1（2026-12-05 修订）
> 适用范围：云枢智学一期（MySQL，单机构，学员 1000 人以内）
> 依据：`云枢智学-需求文档.md`（v1.3）、`云枢智学-页面结构与流程.md`（v0.4）、`prototype/`、`CLAUDE.md`
> 变更：v1.1 按 2026-12-05 评审确认，禁止创建物理外键；改用逻辑关联字段 + 索引 + 应用层引用完整性校验。
> 说明：本规则不新增 PRD 未定义的业务功能；外部服务选型不影响本规则执行。

---

## 1. 基本原则

1. **三阶段推进**：概念模型（ER）→ 逻辑模型（关系模式）→ 物理模型（DDL / 迁移），不得跳过 ER 直接建表。
2. **可追溯**：每个实体、字段、状态必须能对应到 PRD 的功能编号或页面流程；不为未定义功能建表。
3. **不物理删除**：内容和题目只下架；学员注销只匿名化，历史学习 / 刷题 / 面试记录保留用于统计。
4. **服务端为准**：分数、进度、错题、会话状态由服务端计算和保存；前端展示值必须能由原始记录重算。
5. **全局统一**：时间格式、状态枚举、命名风格全库一致，禁止各表自定义同义值。
6. **文档同步**：结构变更必须同步 ER 图、逻辑模型、DDL、迁移脚本与 API 契约。

---

## 2. 技术基线（已确认）

| 项目 | 决策 |
|---|---|
| 数据库 | MySQL 8.0+，InnoDB |
| 字符集 | utf8mb4，`utf8mb4_0900_ai_ci` |
| 主键 | `BIGINT UNSIGNED AUTO_INCREMENT`，API 以字符串返回 |
| 时间 | `DATETIME(3)`，统一 Asia/Shanghai |
| ORM / 迁移 | MyBatis-Plus 3.x + Flyway |
| 枚举 | `VARCHAR` + 应用层枚举 + `CHECK` 约束，不用 MySQL `ENUM` |
| JSON | 只用于不需要检索的稳定结构：题目选项、简答得分点、面试报告快照 |
| 关联字段 | 逻辑关联：**不建数据库外键**；关联字段建索引；应用层校验引用完整性；禁止 CASCADE |
| 后台角色 | 固定三角色枚举；不建角色 / 权限表，权限矩阵由代码维护 |

> 一期单库单机构，不引入分库分表、多租户字段、读写分离。

---

## 3. 设计流程与交付物

### 3.1 概念模型（ER）

- 输出 Mermaid ER 图，标注实体、关系、基数（1:1 / 1:N / M:N）与可选性。
- 必须覆盖：学员账号、后台账号与角色、方向 / 阶段 / 课程、刷题题目、练习会话与作答、错题、面试会话与作答、面试报告、操作日志。
- ER 图评审通过后才能进入逻辑模型。

### 3.2 逻辑模型（关系模式）

- 输出表清单：表名、字段、类型、可空、默认值、主键、关联字段、唯一约束、索引。
- 明确状态机与状态流转：内容五态（含审核通过待上架）、题目五态、练习 / 面试会话状态。
- 明确派生数据来源：阶段进度、方向进度、错题、正确率如何从原始记录计算。

### 3.3 物理模型（DDL / 迁移）

- 输出 MySQL DDL 与 Flyway migration（`V{n}__{说明}.sql`）。
- 每张表、每个字段必须有注释。
- 每个索引必须写明对应查询场景；禁止“先建了再说”。
- 种子数据与演示数据单独脚本，不混入业务迁移。

### 3.4 评审与落地

1. 设计评审：产品 / 后端 / 前端共同确认实体与状态。
2. 迁移评审：确认可回滚、锁表影响、数据回填方案。
3. 先测试库，再预发，最后生产。

---

## 4. 命名规范

| 对象 | 规则 | 示例 |
|---|---|---|
| 表名 | snake_case、单数、业务名词 | `student`、`learning_direction`、`practice_session` |
| 字段 | snake_case | `student_id`、`sort_order`、`created_at` |
| 布尔 | `is_` 前缀 | `is_required`、`is_recommended` |
| 时间 | `_at` 后缀 | `submitted_at`、`reviewed_at` |
| 状态 | `status` | `status`、`report_status` |
| 主键 | 统一 `id` | `id` |
| 关联字段 | `<实体>_id` | `course_id`、`student_id`；不建 `fk_` 约束 |
| 索引 | `idx_<table>_<cols>` | `idx_course_status_sort` |
| 唯一约束 | `uk_<table>_<cols>` | `uk_learning_record_student_course` |
| 逻辑关联 | 关联字段 + 索引 | `stage_id → learning_stage.id`（应用层校验） |

- 禁止使用数据库保留字、拼音缩写、无意义编号；表名不用复数。
- 关联表用 `<实体A>_<实体B>`，如 `admin_user_role`（如采用权限表）。

---

## 5. 字段与约束规范

### 5.1 通用字段

- 每张表必备：`id`、`created_at`、`updated_at`。
- 内容类表（方向 / 阶段 / 课程 / 题目）另加：`created_by`、`updated_by`；审核相关加 `reviewed_by`、`reviewed_at`、`reject_reason`。
- 默认 `NOT NULL` 并给默认值；只有语义上确实不存在时才允许 `NULL`。
- 分数、比例使用 `DECIMAL(5,2)` 或整数得分点，禁止用 `FLOAT` / `DOUBLE` 累计分数。

### 5.2 敏感数据

| 数据 | 规则 |
|---|---|
| 密码 | 只存 Argon2id / bcrypt 哈希，禁止明文、可逆加密 |
| 手机号 / 邮箱 | 加密存储（AES-256-GCM）+ HMAC-SHA256 哈希用于唯一约束与登录检索；展示、日志、PDF 必须脱敏 |
| 验证码 | 只存哈希 + 过期时间 + 使用状态，禁止明文 |
| 录音 | 不落库、不落盘长期保存；只存转写文本 |
| 会话 token | 只存哈希或 jti，不存明文 token |

### 5.3 删除与匿名化

- 内容与题目：`status = offline`，不设 `deleted_at`。
- 学员注销：`status = cancelled`，手机号 / 邮箱 / 昵称 / 头像匿名化，业务记录保留。
- 操作日志：支持超管批量软删除与恢复（`deleted_at` / `deleted_by`），列表默认隐藏；删除 / 恢复分别写入 `delete_operation_log` / `restore_operation_log` 审计日志，这两类记录不可再操作（2026-12-06 确认）。
- 其他业务表默认不做软删除；确需软删除时必须单独评审。
- 关联字段：不建数据库外键；删除 / 下架 / 引用完整性由应用层校验；禁止 `ON DELETE CASCADE`。

### 5.4 状态枚举（全库统一）

| 枚举 | 取值 |
|---|---|
| `content_status` | `draft` / `pending` / `approved` / `online` / `offline`（2026-12-06 新增 `approved`：审核通过、待内容运营上架） |
| `question_type` | `judgment` / `single` / `multiple` / `short` |
| `difficulty` | `basic` / `advanced` |
| `practice_mode` | `stage` / `course` / `wrong` / `exam` |
| `practice_status` | `in_progress` / `submitted` / `expired` |
| `interview_status` | `in_progress` / `generating` / `completed` / `failed` / `expired` |
| `admin_role` | `super_admin` / `content_operator` / `customer_service` |
| `account_status` | `active` / `disabled` / `cancelled` |

---

## 6. 本项目数据模型边界

### 6.1 必须存在的实体（依据 PRD）

| 领域 | 实体 | 说明 |
|---|---|---|
| 账号 | `student` | 学员账号、状态、匿名化字段 |
| 账号 | `verification_code` | 注册 / 登录 / 重置密码验证码 |
| 后台 | `admin_user` | 后台账号与角色 |
| 后台 | `operation_log` | 登录与增删改日志，保留 180 天 |
| 系统 | `system_setting` | 可编辑白名单设置（平台名称、验证码、登录限流） |
| 内容 | `learning_direction` | 方向 |
| 内容 | `learning_stage` | 阶段，归属方向 |
| 内容 | `course` | 课程（一个 B 站合集），归属阶段 |
| 内容 | `recommended_course` | 首页推荐课程与排序 |
| 题库 | `question` | 刷题题目，归属课程 |
| 题库 | `interview_question` | 面试题目，按方向 / 岗位 / 难度 / 轮次 |
| 学习 | `learning_record` | 学员标记学完，课程级 |
| 练习 | `practice_session` | 一次练习 / 模考 / 错题重练 |
| 练习 | `practice_answer` | 会话内逐题作答与判分 |
| 练习 | `wrong_question` | 错题本，按学员 + 题目唯一 |
| 面试 | `interview_session` | 一次 AI 面试会话 |
| 面试 | `interview_answer` | 主问题与追问作答、评分 |
| 面试 | `interview_report` | 报告快照、三项能力分、PDF 元数据 |
| 导入 | `import_batch` / `import_error_row` | Excel 导入批次与错误行；错误报告保留 30 天 |
| 文件 | `file_asset` | 封面、头像、题目图片元数据；一期本地磁盘，预留对象存储适配 |

### 6.2 明确不建表的对象（一期未定义）

- 订单、支付、会员、权益、优惠券
- 多机构 / 租户 / 校区
- 独立知识点体系
- 课程观看时长、播放进度（学习进度为学员自报）
- 排名、百分位、积分、勋章
- 录音文件、语音消息
- 站内消息 / 通知中心

### 6.3 关键关系与唯一约束

| 关系 | 约束 |
|---|---|
| 方向 1:N 阶段 1:N 课程 1:N 刷题题目 | 逻辑关联字段 + 索引 + 排序字段 |
| 学员 N:M 课程（学习记录） | `uk_learning_record_student_course (student_id, course_id)` |
| 练习会话 1:N 作答 | `uk_practice_answer_session_question (session_id, question_id)` |
| 学员 N:M 题目（错题本） | `uk_wrong_question_student_question (student_id, question_id)` |
| 面试会话 1:N 作答 | `uk_interview_answer_session_question (session_id, question_id)` |
| 面试会话 1:1 报告 | `uk_interview_report_session (session_id)` |
| 推荐课程 | `uk_recommended_course (course_id)` + `sort_order` |
| 后台账号 | `uk_admin_user_account (account)` |
| 学员账号 | `uk_student_phone`、`uk_student_email`（二选一注册，另一为空） |

### 6.4 派生数据规则

- 阶段进度 = 已学完必修课 / 阶段内已上架必修课；方向进度汇总阶段。
- 错题本由判分结果维护：答错收录、答对移出。
- 练习 / 模考成绩由 `practice_answer` 聚合，不单独存不可追溯的总分。
- 面试报告可存快照（生成时的题目、答案、评分），保证历史报告不随题库修改而变化。

---

## 7. 索引规范

- 所有逻辑关联字段必须有索引（用于查询与关联校验）。
- 唯一约束优先于普通索引。
- 联合索引遵循最左前缀，按真实查询设计：
  - `(student_id, created_at)`：我的练习 / 面试历史
  - `(status, sort_order)`：上架内容排序
  - `(stage_id, status)`：阶段内课程
  - `(course_id, status)`：课程题目
- 题干、解析、报告正文等长文本不建普通索引；如需搜索，单独评估全文索引。
- 新增索引必须附对应查询与 `EXPLAIN` 结果。
- 分页查询必须能命中索引；日志表超过 10 万行再评估归档或分区。

---

## 8. 数据保留与清理

| 数据 | 规则 |
|---|---|
| 操作日志 | 保留 180 天，定时清理；支持超管软删除 / 恢复，删除和恢复记录不可再操作 |
| 面试进行中会话 | 24 小时未完成置为 `expired`，按周清理 |
| 录音 | 不存储 |
| 注销账号 | 匿名化，业务记录保留 |
| 内容 / 题目 | 只下架，不删除 |
| 练习 / 面试记录 | 一期不设自动清理，用于历史与统计 |
| 导入错误报告 | 保留 30 天 |

---

## 9. 迁移与变更

- 只允许通过 Flyway 迁移修改结构；禁止在生产库手工 DDL。
- 每个迁移单一目的，必须提供 `upgrade` 与 `downgrade`；不可逆需注明原因。
- 迁移前备份；先测试库，再预发，最后生产。
- 大表变更评估锁表时间；1000 人规模优先选择在线 DDL 可用方案。
- 结构变更同步更新：ER 图、逻辑模型、DDL 文档、API 契约、README。

---

## 10. 安全与权限

- 应用账号只有 DML 权限；迁移账号单独；禁止应用账号执行 DDL。
- 数据库连接串走环境变量 / 密钥管理，不入库、不入仓。
- 生产数据导出需审批；禁止把手机号、邮箱、密码哈希写入日志。
- 后台操作日志记录：操作人、动作、对象、时间、IP，保留 180 天。

---

## 11. 设计评审清单

- [ ] 每个实体能追溯到 PRD 的流程 / 页面
- [ ] ER 图的实体、关系、基数完整
- [ ] 唯一约束与业务规则一致
- [ ] 状态枚举与 PRD 一致
- [ ] 逻辑关联与删除 / 下架策略明确
- [ ] 派生数据可由原始记录重算
- [ ] 索引有查询场景和 `EXPLAIN`
- [ ] 敏感字段存储、脱敏、日志规则明确
- [ ] 保留与清理规则明确
- [ ] 迁移可回滚
- [ ] 文档同步更新

---

## 12. 已确认决策与外部项

### 12.1 已确认

| # | 决策 |
|---|---|
| 1 | MySQL 8.0+ / InnoDB / `utf8mb4_0900_ai_ci` |
| 2 | 自增 `BIGINT` 主键，API 返回字符串 |
| 3 | MyBatis-Plus 3.x + Flyway |
| 4 | `DATETIME(3)`，统一 Asia/Shanghai |
| 5 | 不建物理外键；逻辑关联字段 + 索引；应用层校验引用完整性 |
| 6 | 题目选项 / 得分点 / 报告快照使用 JSON |
| 7 | 后台固定三角色枚举，不建权限表 |
| 8 | 手机号 / 邮箱加密存储 + HMAC 哈希检索 |
| 9 | 导入批次与错误行入库，错误报告保留 30 天 |
| 10 | 引入 `file_asset`，一期本地磁盘，预留对象存储适配 |
| 11 | 操作日志软删除 + 删除审计（2026-12-06 确认）；删除记录不可再删除 |
| 12 | 新增 `system_setting` 白名单配置表（2026-12-06 确认）；时区 / 文件存储 / 密码长度 / 日志保留保持只读 |

### 12.2 外部项（不阻塞规则执行）

- 短信 / 邮件服务商选型：实施阶段确定。
- 对象存储：二期或迁移时确定。
- 生产数据库托管方式：部署阶段确定。