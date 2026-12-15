# 云枢智学

面向 1000 名以内学员的方向式学习平台：学习路线、B 站课程、刷题 / 模考、错题本、AI 面试与报告。一期仅 PC Web、单机构自营。

当前状态：**基础工程与内容 / 题库后台、学员学习（学习路线 / 我的学习 / 课程收藏）、刷题与错题本、AI 面试、错题 AI 已完成前后端联调**；AI 面试、练习简答判分、错题讲解与诊断已接入 OpenAI 兼容模型，并保留规则降级。

**在线演示（真实学员端前端 + 内置演示数据，无需后端）：<https://9sfyn2g7ng-creator.github.io/yunshu-zhixue/>**

## 技术栈

| 端 | 选型 |
|---|---|
| 前端 | Vue 3 + TypeScript + Vite + Vue Router + Pinia + Axios + Element Plus |
| 后端 | Java 17 + Spring Boot 3.3 + Spring Security + MyBatis-Plus + Flyway |
| 数据库 | MySQL 8.0（开发容器映射 `13306`） |
| 缓存 | Redis 7（验证码、限流、refresh 白名单） |
| 文件 | S3 兼容适配层 + MinIO SDK；开发环境 SeaweedFS |
| 契约 | REST + JSON，`/api/v1`，统一响应 `{ data, meta, request_id }` |

> 设计文档 `docs/design/02.整体架构设计.md` 原为 Python/FastAPI 方案；2026-12-06 经确认切换为 Java，实施口径见 `docs/design/06.Java技术栈实施说明.md`。

## 目录

```text
vibecoding/
├─ backend/        # Spring Boot API、单元测试、Dockerfile
├─ frontend/       # Vue 3 单 SPA（学员端 + 管理后台）
├─ deploy/         # 开发依赖 Docker Compose、脚本、SeaweedFS 配置
├─ docs/           # 设计文档与规则
├─ prototype/      # 交互原型（仅参考，不进入构建）
└─ scripts/sql/    # 初始 DDL
```

## 快速启动

### 1. 启动依赖服务

```bash
bash deploy/scripts/dev-up.sh
# Windows: deploy\scripts\dev-up.bat
```

会启动 MySQL（`127.0.0.1:13306`）、Redis（`127.0.0.1:6379`）、SeaweedFS（S3 `127.0.0.1:8333`）。首次启动会执行 `scripts/sql/schema.sql`。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- API：<http://127.0.0.1:8080>
- 健康检查：<http://127.0.0.1:8080/healthz>、<http://127.0.0.1:8080/readyz>
- 接口文档：<http://127.0.0.1:8080/swagger-ui.html>

### 3. 启动前端

```bash
cd frontend
pnpm install
pnpm dev
```

`pnpm dev` 会同时启动两个端口：

- 学员端：<http://127.0.0.1:5173>
- 管理端：<http://127.0.0.1:5174/admin/login>

也可以分开启动：`pnpm dev:student` / `pnpm dev:admin`。

## AI 模型配置

面试追问、面试报告、练习简答判分、错题讲解与薄弱点诊断使用 OpenAI 兼容的 Chat Completions 接口。密钥只通过环境变量注入：

```bash
AI_ENABLED=true
AI_BASE_URL=https://<your-endpoint>/v1
AI_API_KEY=<your-key>
AI_MODEL=<model-id>
AI_TIMEOUT=20s
```

本地开发可写入 `backend/.env.local`（已在 `.gitignore` 中忽略），然后：

```bash
cd backend
bash run-dev.sh
```

`run-dev.sh` 会加载 `.env.local` 后启动 Spring Boot。生产环境请在部署平台或 systemd 中注入同名环境变量，不要把密钥写进代码或前端。未配置或调用失败时自动使用规则兜底。

报告 PDF 的中文字体按以下顺序加载：`PDF_FONT_PATH` 指定的字体 → 内置字体（如存在）→ Windows / Linux 常见中文字体。Linux 生产环境如未安装中文字体，可安装 `fonts-wqy-microhei` / `fonts-noto-cjk`，或把字体文件上传到服务器并设置：

```bash
PDF_FONT_PATH=/usr/share/fonts/truetype/wqy/wqy-microhei.ttc
```

TTC 字体可用 `路径,序号`（如 `/path/font.ttc,0`）指定字体序号。

> PDF / 文件下载使用 S3 兼容存储的预签名 URL。生产环境需保证 `S3_ENDPOINT` 对浏览器可访问（公网地址或经 Nginx 反向代理），否则前端拿到链接后无法下载。

## 内容种子数据（开发环境）

`scripts/sql/seed-content.sql` 从 `prototype/assets/js/data.js` 生成，包含 3 个方向、18 个阶段、48 门课程（34 门必修上架、14 门选修草稿）和 4 门首页推荐；`scripts/sql/seed-questions.sql` 包含初始 30 道刷题与 15 道面试题；`scripts/sql/seed-questions-extra.sql` 由 `scripts/seed/generate_course_questions.py` 生成，为每门在线课程补齐至少 20 道练习题（判断 4 / 单选 8 / 多选 4 / 简答 4）；`scripts/sql/seed-interview-questions-extra.sql` 由 `scripts/seed/generate_interview_questions.py` 生成，为每方向默认岗位补到 basic / advanced × 初试 / 复试各 10 题。两个生成脚本都按业务键去重，可重复执行。

```bash
# 重新生成 / 补齐题库（读取 backend/.env.local 的 AI 配置）
python scripts/seed/generate_course_questions.py --apply
# 指定课程
python scripts/seed/generate_course_questions.py --course-ids 6,7 --apply
```

> 生成题目为 AI 辅助内容，上线前应由内容运营逐门审核；脚本只在开发/测试环境使用。

```bash
docker exec -i yunshu-mysql mysql --default-character-set=utf8mb4 \
  -uyunshu_app -pyunshu_dev_app_2026 yunshu_zhixue < scripts/sql/seed-content.sql

docker exec -i yunshu-mysql mysql --default-character-set=utf8mb4 \
  -uyunshu_app -pyunshu_dev_app_2026 yunshu_zhixue < scripts/sql/seed-questions.sql

docker exec -i yunshu-mysql mysql --default-character-set=utf8mb4 \
  -uyunshu_app -pyunshu_dev_app_2026 yunshu_zhixue < scripts/sql/seed-questions-extra.sql

docker exec -i yunshu-mysql mysql --default-character-set=utf8mb4 \
  -uyunshu_app -pyunshu_dev_app_2026 yunshu_zhixue < scripts/sql/seed-interview-questions-extra.sql
```

补题库脚本：

```bash
python scripts/seed/generate_course_questions.py --apply
python scripts/seed/generate_interview_questions.py --apply
```

## 开发账号（仅 dev 种子数据）

| 角色 | 账号 | 密码 |
|---|---|---|
| 学员 | `13800000000` | `Student@123` |
| 后台 | `admin` | 本地 `SEED_ADMIN_PASSWORD` 配置 |

开发验证码固定为 `123456`，由 `DEV_FIXED_CODE` 控制；生产环境必须为空。

## 验证码发送配置

- 开发环境未配置服务商时，验证码写入后端日志（`DEV ONLY`），固定码 `123456` 可直接联调。
- 生产环境支持：
  - **阿里云短信**：`AUTH_SMS_ENABLED=true` + `AUTH_SMS_ACCESS_KEY_ID` / `AUTH_SMS_ACCESS_KEY_SECRET` / `AUTH_SMS_SIGN_NAME` / `AUTH_SMS_TEMPLATE_CODE`（模板参数为 `code`）/ `AUTH_SMS_REGION_ID`
  - **阿里云号码认证服务（PNVS 短信认证）**：`AUTH_SMS_ENABLED=true` + `AUTH_SMS_PROVIDER=pns` + `AUTH_PNS_ENDPOINT` / `AUTH_PNS_SIGN_NAME` / `AUTH_PNS_TEMPLATE_CODE`，可选 `AUTH_PNS_SCHEME_NAME`、`AUTH_PNS_TEMPLATE_PARAM`；使用平台默认签名模板即可，无需自行申请短信签名
  - **SMTP 邮件**：`AUTH_EMAIL_ENABLED=true` + `AUTH_EMAIL_FROM` + `MAIL_HOST` / `MAIL_PORT` / `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_SSL`
- 生产环境一个服务商都没配置时，发送接口返回 `503 AUTH_CODE_SEND_FAILED`，不会假装成功。
- 密钥只放环境变量，不写代码或前端。

## 已实现的通用能力

- 统一响应 / 错误码 / 全局异常 / `request_id`（响应头 `X-Request-Id`）。
- 学员认证：验证码、注册、密码 / 验证码登录、refresh 轮换、退出、重置密码。
- 学员个人中心：昵称与头像修改；头像上传到 S3 兼容存储；注销账号需当前密码 + 二次确认，注销后匿名化联系方式与头像、吊销 refresh 并立即退出，学习 / 刷题 / 面试记录保留。
- 后台认证：独立登录入口、独立 JWT 签名域与 refresh Cookie。
- 学员端学习：侧边栏「学习」分为「学习路线 / 我的学习」；学习路线包含方向列表与方向详情、阶段折叠、课程卡片（B 站封面 / 时长 / P 数 / UP 主 / 难度 / 标签）、阶段与方向进度；支持「看到第 N 集」记录并从该集续播（首次打开未记录课程时弹窗确认集数）、进入课程记录、标记学完 / 撤销。
- 学员端我的学习：学习历史按最近学习时间展示进入过 / 已学完课程，支持按方向 / 阶段 / 状态筛选、课程名搜索与继续学习；我的收藏按收藏时间展示课程卡片，支持方向 / 阶段筛选、课程名搜索、收藏 / 取消收藏与继续学习；收藏入口在首页推荐课程和方向详情课程卡片。
- 学员端学习计划：学员自定义每周学习天数（1–7）与完成课程数（1–20），首页与我的学习展示本周进度、当前连续学习与历史最长连续；学习活跃日由进入课程、标记学完、提交练习 / 面试自动记录。
- 学员端课程笔记：课程卡片提供笔记入口，一门课一条文字笔记，可关联最近观看集数；我的学习新增「课程笔记」Tab，支持方向 / 阶段筛选、关键词搜索、编辑与删除。
- 学员端首页：继续学习（最近学习动作 / 阶段未完成，展示上次观看集数并从该集打开）、方向入口与进度、运营推荐课程、首页统计；支持进入课程记录、标记学完 / 撤销，课程打开 B 站。
- 后台数据看板：学员与活跃、学习完成率、刷题 / 模考、面试能力分、课程观看排行（累计观看人数 Top 10，按进入课程的去重学员统计）；默认近 30 天，可按方向 / 阶段筛选，趋势按日聚合，支持 CSV 导出。
- 后台内容管理：方向 / 阶段 / 课程的列表、新增、编辑、提交审核、审核、上架 / 下架、同父级排序；审核与上架分离（内容运营提交 / 上架，超管审核，超管可编辑与紧急下架）；首页推荐最多 20 门已上架课程；支持课程封面上传（内容运营）与 B 站封面回退、审核可见、驳回原因回显；支持课程 Excel 模板下载、同步逐行校验导入、错误行报告，导入只产生草稿。
- 后台题库管理：刷题题库 / 面试题库的列表、新增、编辑、提交审核、审核、上架 / 下架；内容运营维护 / 上架，超管审核；支持 Excel 模板下载、同步逐行校验导入、错误行报告，导入只产生草稿。
- 学员端刷题：阶段自由练习、课程专项练习、模拟考试与错题重练；按 10 / 20 / 30 题与顺序 / 随机组题，阶段 / 课程练习硬性按判断 20% / 单选 40% / 多选 20% / 简答 20% 抽题，题量不足按实际题量开始并提示；模考固定 20 题 / 30 分钟 / 60 分及格，基础 70% + 进阶 30%，优先未做过的题，到点自动交卷；练习记录按模式隔离（阶段 / 课程 / 模考 / 错题），支持时间范围、方向 / 阶段、状态、结果排序与题量筛选。
- 答题与会话恢复：题号导航、上一题 / 下一题、作答自动保存、手动「保存全部」（一次保存本轮所有已答题目）、整卷提交、未提交轮次跨设备恢复；顺序练习按“学员 + 范围 + 题量”续刷，随机练习每轮重新抽题；练习页展示净用时，离开 / 切标签 / 刷新自动暂停，服务端结算用时。开始后未保存任何一题就退出，不会在练习历史中留下空记录。
- 判分与结果：客观题同步判分，多选少选得部分分、错选不得分；简答题优先调用 OpenAI 兼容模型按得分点语义判分，返回逐点命中与点评，模型未配置、超时或返回不可解析时自动回退得分点关键词规则判分；简答判分异步执行，结果页自动轮询判分状态，失败可重试；结果页展示总分 / 正确率、分题型正确率、逐题答案与解析，支持重练本轮错题。
- 学员端错题本：答错自动收录、答对自动移出，按课程聚合、筛选、分页，支持查看正确答案 / 解析 / 得分点，支持选中题目、单课程或全部重练；错题重练即时反馈，并计入刷题历史；支持 AI 错题讲解（结合最近一次错误作答，可继续追问）与 AI 薄弱点诊断（按课程 / 阶段汇总薄弱知识点、错误模式与复习建议）。
- 学员端 AI 面试：方向 + 难度创建，共 5 题；只有开放性的题库主问题最多生成 1 次 AI 追问，追问占用下一题号并作为独立题目（如第 1 题的追问算第 2 题），追问之后下一题回到题库主问题，追问本身不再追问，第 5 题不再追问；文字作答 + 浏览器语音转写（音频不落盘），开始前录音用途告知；提交后不可修改，24 小时内可恢复；支持「结束面试」并明确提示本轮不保留；交卷后异步生成报告，展示总分、基础知识 / 项目经验 / 表达逻辑三项能力分、5 题逐题点评（追问独立成题）、参考答案、优势 / 不足 / 建议与同方向历史对比；面试记录在面试入口和个人中心可查。
- 面试追问与报告优先调用 OpenAI 兼容模型：逐题判断是否追问，追问必须作答；报告对 5 个题目槽（主问题 + 追问）逐题评分、点评并生成优势 / 不足 / 建议。未配置模型、超时或返回不可解析时自动回退到规则评分，面试不会作废；报告页展示实际使用的 `model_name` 与 `prompt_version`。题目不足 5 题时同方向补齐。
- 面试报告 PDF：报告完成后可在报告页下载；服务端用 OpenPDF 生成，页眉平台名、页脚报告编号与页码，写入 `file_asset(category=report_pdf)`，返回 10 分钟签名链接；首次下载生成，后续复用文件并累加下载次数。
- 后台学员管理：客服 / 超管可分页查询学员（昵称 / 方向 / 账号检索）、查看详情与学习 / 刷题 / 面试记录概览、重置密码、按当前筛选导出 CSV；超管可禁用 / 启用。联系方式只返回脱敏值，所有写操作与导出写审计日志。
- 后台操作日志：登录写入 `operation_log`，超级管理员可分页 / 按操作人、对象、日期查询，只保留最近 180 天；默认不显示批量操作，进入批量模式后可软删除，并可在“已删除”视图恢复；删除 / 恢复均写入不可再操作的审计日志。
- 系统管理：超级管理员可创建 / 编辑 / 停用 / 启用后台用户、重置密码；固定三角色只读；最后超级管理员与自我停用保护；所有写操作写审计日志。
- 系统设置：平台名称全站生效；验证码有效期 / 重发间隔 / 单日上限、登录失败次数 / 窗口可配置并立即生效；时区、文件存储、密码长度与日志保留保持只读。
- 账号状态每次请求校验；联系方式 AES-256-GCM 加密 + HMAC 检索 + 脱敏返回。
- 验证码哈希存储、60 秒重发、单日 10 次；登录失败限流。
- 文件上传（头像 / 题目图片 / 导入文件）到 S3 兼容存储，返回 10 分钟签名 URL；B 站课程封面经后端代理加载，服务端补齐 Referer 并缓存 1 天，避免 CDN 403 导致封面时有时无。
- 学员端 / 管理端两个构建入口与端口（开发 5173 / 5174）、路由守卫、401 自动刷新、Pinia 登录态、Element Plus 主题。

## 验证

```bash
# 后端单元测试
cd backend && mvn test

# 后端打包
cd backend && mvn -DskipTests package

# 前端类型检查 + 构建
cd frontend && pnpm build
```

## 待确认（不阻塞基础工程）

- 生产文件存储形态：Compose 默认 MinIO；也可替换为云 OSS / COS（S3 兼容）。
- 生产部署与 HTTPS 操作见 `deploy/PRODUCTION.md`。

> Excel 解析已确认使用 Apache POI；题库导入为同步解析（≤500 行）。

详见 `docs/design/06.Java技术栈实施说明.md`。

## 文档

- `云枢智学-需求文档.md`（含角色用例、功能模块图、用例图与业务流程图）
- `docs/design/01.功能模块梳理.md`
- `docs/design/02.整体架构设计.md`
- `docs/design/03.数据库设计.md`
- `docs/design/04.API接口设计.md`
- `docs/design/05.设计方案评审结果.md`
- `docs/design/06.Java技术栈实施说明.md`
- `docs/rules/database-rules.md`、`api-rules.md`、`testing-rules.md`