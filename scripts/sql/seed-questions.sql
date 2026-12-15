-- 云枢智学 · 题库种子数据（开发环境）
-- 数据来源：prototype/assets/js/data.js（2026-12-06）
-- 刷题 30 道（每个方向 10 道）、面试 15 道（每个方向 5 道），全部直接上架。
-- 按「课程 + 题干」/「方向 + 题目」去重，可重复执行。
SET NAMES utf8mb4;
START TRANSACTION;

-- 刷题题库
-- AI 全栈开发 / judgment / Python 基础语法
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', 'Python 中的列表（list）是可变对象，创建后可以修改其中的元素。', '["正确","错误"]', '1', '列表是可变序列，支持 append、remove、下标赋值等修改操作；元组才是不可变序列。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'Python 基础语法'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Python 中的列表（list）是可变对象，创建后可以修改其中的元素。')
LIMIT 1;

-- AI 全栈开发 / single / Python 基础语法
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', '下列哪个关键字用于在 Python 中定义函数？', '["class","def","func","lambda"]', '1', 'Python 使用 def 定义普通函数；lambda 用于创建匿名函数。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'Python 基础语法'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '下列哪个关键字用于在 Python 中定义函数？')
LIMIT 1;

-- AI 全栈开发 / multiple / Git 与命令行基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '以下哪些属于 Git 的常用操作？', '["commit","push","pull","compile"]', '[0,1,2]', 'commit 提交本地改动，push 推送到远程，pull 拉取并合并；compile 是编译动作，不属于 Git 操作。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'Git 与命令行基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '以下哪些属于 Git 的常用操作？')
LIMIT 1;

-- AI 全栈开发 / short / Python 进阶：函数、面向对象、异常与文件
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '简述 Python 中装饰器的作用，并举一个典型使用场景。', NULL, '"装饰器用于在不修改原函数代码的情况下，为函数增加额外行为，例如日志记录、权限校验、缓存、计时等。它通常通过闭包实现，使用 @decorator 语法应用。"', '装饰器本质上是一个接收函数并返回新函数的高阶函数，用于在不修改原函数代码的前提下增强其行为。', 'advanced', '["不修改原函数代码","增强或包装函数行为","日志 / 权限 / 缓存等场景"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'Python 进阶：函数、面向对象、异常与文件'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '简述 Python 中装饰器的作用，并举一个典型使用场景。')
LIMIT 1;

-- AI 全栈开发 / single / Vue 3 入门与组件开发
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'Vue 3 中用于创建响应式数据的核心 API 是？', '["ref / reactive","useState","setState","observable"]', '0', 'Vue 3 组合式 API 使用 ref 和 reactive 创建响应式数据；useState/setState 是 React 的写法。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'Vue 3 入门与组件开发'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Vue 3 中用于创建响应式数据的核心 API 是？')
LIMIT 1;

-- AI 全栈开发 / multiple / MySQL 基础与 SQL 查询
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '下列哪些是 SQL 中常用的聚合函数？', '["COUNT","SUM","AVG","JOIN"]', '[0,1,2]', 'COUNT、SUM、AVG 都是聚合函数；JOIN 用于连接表，不是聚合函数。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'MySQL 基础与 SQL 查询'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '下列哪些是 SQL 中常用的聚合函数？')
LIMIT 1;

-- AI 全栈开发 / single / FastAPI 快速入门
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'FastAPI 中声明 GET 路由最常用的装饰器是？', '["@app.route","@app.get","@Controller","@RequestMapping"]', '1', 'FastAPI 使用 @app.get("/path") 声明 GET 接口，也支持 @app.post 等方法。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'FastAPI 快速入门'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'FastAPI 中声明 GET 路由最常用的装饰器是？')
LIMIT 1;

-- AI 全栈开发 / short / RAG 与向量数据库入门
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '简述 RAG 的基本流程，并说明向量数据库在其中的作用。', NULL, '"RAG 的基本流程是：文档解析与切分 → 向量化并写入向量数据库 → 用户提问时检索相关片段 → 将片段作为上下文交给大模型生成回答。向量数据库负责存储向量并提供相似度检索，是召回相关知识的关键组件。"', 'RAG 通过检索外部知识增强大模型回答，核心是“先检索、再生成”。', 'advanced', '["文档切分 / 向量化","检索相关片段","拼接上下文交给大模型","向量数据库存储与相似度检索"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = 'RAG 与向量数据库入门'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '简述 RAG 的基本流程，并说明向量数据库在其中的作用。')
LIMIT 1;

-- AI 全栈开发 / judgment / 大模型 API 调用与提示词基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', '调用大模型 API 时，temperature 越高，输出通常越随机。', '["正确","错误"]', '1', 'temperature 控制采样随机性，值越高输出越发散、随机；值越低越确定。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = '大模型 API 调用与提示词基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '调用大模型 API 时，temperature 越高，输出通常越随机。')
LIMIT 1;

-- AI 全栈开发 / multiple / 实战：AI 知识库问答系统
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '一个 AI 知识库问答系统通常包含哪些部分？', '["文档解析与切分","向量检索","大模型生成","用户鉴权与前端"]', '[0,1,2,3]', '完整的知识库问答系统需要文档处理、检索、生成以及面向用户的前端与鉴权。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'AI 全栈开发' AND c.name = '实战：AI 知识库问答系统'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '一个 AI 知识库问答系统通常包含哪些部分？')
LIMIT 1;

-- Agent 开发 / judgment / 大模型原理与 API 调用
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', 'ReAct 模式的核心是让模型交替进行推理（Reason）和行动（Act）。', '["正确","错误"]', '1', 'ReAct 通过“思考 → 行动 → 观察”的循环，让模型在推理与工具调用之间交替推进任务。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = '大模型原理与 API 调用'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'ReAct 模式的核心是让模型交替进行推理（Reason）和行动（Act）。')
LIMIT 1;

-- Agent 开发 / single / Function Calling 与工具调用
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'Function Calling 的主要作用是？', '["让模型调用外部工具或函数","压缩模型参数","训练新模型","生成图片"]', '0', 'Function Calling 让模型按结构化格式请求调用外部工具，从而连接真实世界的数据与能力。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'Function Calling 与工具调用'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Function Calling 的主要作用是？')
LIMIT 1;

-- Agent 开发 / multiple / 记忆与上下文管理
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', 'Agent 的记忆机制通常包括哪些类型？', '["短期对话记忆","长期向量记忆","工具调用记录","模型预训练权重"]', '[0,1,2]', '短期记忆保存当前对话，长期记忆通常用向量库存储，工具调用记录也属于可回忆的上下文；预训练权重不是运行时记忆。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = '记忆与上下文管理'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Agent 的记忆机制通常包括哪些类型？')
LIMIT 1;

-- Agent 开发 / short / Agent 架构与 ReAct 模式
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '简述一个 Agent 从接收用户问题到给出答案的典型流程。', NULL, '"Agent 先理解并规划任务，然后选择合适的工具执行行动，观察工具返回结果，根据结果决定继续调用工具还是生成最终答案；整个过程可能循环多轮，直到满足终止条件。"', 'Agent 的核心是规划、行动、观察与迭代。', 'advanced', '["理解任务 / 规划","选择并调用工具","观察结果","迭代或生成最终答案"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'Agent 架构与 ReAct 模式'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '简述一个 Agent 从接收用户问题到给出答案的典型流程。')
LIMIT 1;

-- Agent 开发 / single / LangChain / LangGraph 入门
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'LangGraph 主要用于构建什么？', '["有状态的多步骤 Agent 工作流","前端页面","数据库迁移","模型训练"]', '0', 'LangGraph 用状态图描述节点与边，适合构建有状态、可循环、可人工介入的 Agent 工作流。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'LangChain / LangGraph 入门'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'LangGraph 主要用于构建什么？')
LIMIT 1;

-- Agent 开发 / multiple / MCP 协议与工具生态
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', 'MCP 协议可以解决哪些问题？', '["统一工具接入方式","让模型访问外部数据源","替代 HTTP 协议","标准化上下文传递"]', '[0,1,3]', 'MCP 关注模型与外部工具 / 数据源之间的标准化接入与上下文传递，并不替代 HTTP。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'MCP 协议与工具生态'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'MCP 协议可以解决哪些问题？')
LIMIT 1;

-- Agent 开发 / judgment / Agent 评测与调试
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', 'Agent 评测只需要看最终答案是否正确，不需要关心中间步骤。', '["正确","错误"]', '0', 'Agent 的过程同样重要：工具选择、调用次数、轨迹是否合理都会影响稳定性与成本，需要综合评估。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'Agent 评测与调试'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Agent 评测只需要看最终答案是否正确，不需要关心中间步骤。')
LIMIT 1;

-- Agent 开发 / short / Agent 评测与调试
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '设计 Agent 评测时，你会关注哪些指标？', NULL, '"可以从任务完成率、答案质量、工具调用正确率、步骤效率、平均轮次、失败率、延迟与成本等维度评估；同时要构建有代表性的任务集，并做回归测试。"', '评测应同时覆盖结果质量与过程质量。', 'advanced', '["任务完成率","工具调用正确率","步骤效率 / 轮次","答案质量与稳定性"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = 'Agent 评测与调试'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '设计 Agent 评测时，你会关注哪些指标？')
LIMIT 1;

-- Agent 开发 / single / 结构化输出与 JSON Schema
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', '约束模型输出结构化数据时，通常使用什么描述格式？', '["JSON Schema","CSV","XML DTD","YAML Anchor"]', '0', 'JSON Schema 可以描述字段、类型、必填项与嵌套结构，便于校验模型输出。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = '结构化输出与 JSON Schema'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '约束模型输出结构化数据时，通常使用什么描述格式？')
LIMIT 1;

-- Agent 开发 / multiple / 实战：企业知识库 Agent
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '企业知识库 Agent 上线前需要重点关注哪些问题？', '["权限与数据隔离","检索质量","调用成本与延迟","答案可追溯"]', '[0,1,2,3]', '企业场景需要同时考虑权限、检索效果、成本延迟以及答案来源的可追溯性。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Agent 开发' AND c.name = '实战：企业知识库 Agent'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '企业知识库 Agent 上线前需要重点关注哪些问题？')
LIMIT 1;

-- Java 开发 / judgment / Java 语法基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', 'Java 中的 String 是不可变对象。', '["正确","错误"]', '1', 'String 对象创建后不可修改，字符串拼接会产生新的 String 对象；需要频繁修改时应使用 StringBuilder。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'Java 语法基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Java 中的 String 是不可变对象。')
LIMIT 1;

-- Java 开发 / single / 集合框架
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', '下列哪个集合允许存储重复元素？', '["HashSet","ArrayList","TreeSet","HashMap 的 key 集合"]', '1', 'ArrayList 允许重复元素；Set 系列和 Map 的 key 都不允许重复。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = '集合框架'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '下列哪个集合允许存储重复元素？')
LIMIT 1;

-- Java 开发 / multiple / 异常、IO 与多线程基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '以下哪些属于 Java 中创建线程的常见方式？', '["继承 Thread","实现 Runnable","使用线程池","继承 Exception"]', '[0,1,2]', '继承 Thread、实现 Runnable、使用线程池都是常见方式；继承 Exception 与线程无关。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = '异常、IO 与多线程基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '以下哪些属于 Java 中创建线程的常见方式？')
LIMIT 1;

-- Java 开发 / short / 异常、IO 与多线程基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '简述线程池的核心参数及其作用。', NULL, '"核心参数包括核心线程数、最大线程数、空闲线程存活时间、任务队列、线程工厂和拒绝策略。核心线程数决定常驻线程，最大线程数决定并发上限，队列用于缓冲任务，拒绝策略决定任务过多时如何处理。"', '线程池通过复用线程、控制并发与排队策略来提升资源利用率。', 'advanced', '["核心线程数","最大线程数","空闲存活时间","任务队列","拒绝策略"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = '异常、IO 与多线程基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '简述线程池的核心参数及其作用。')
LIMIT 1;

-- Java 开发 / single / Spring Boot 快速入门
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'Spring Boot 中用于声明 REST 控制器的注解是？', '["@Service","@RestController","@Repository","@ComponentScan"]', '1', '@RestController 组合了 @Controller 与 @ResponseBody，用于声明返回 JSON 的 REST 控制器。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'Spring Boot 快速入门'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Spring Boot 中用于声明 REST 控制器的注解是？')
LIMIT 1;

-- Java 开发 / multiple / HTTP 与 Java Web 基础
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '下列哪些是 HTTP 的常见请求方法？', '["GET","POST","PUT","DELETE"]', '[0,1,2,3]', 'GET、POST、PUT、DELETE 都是 HTTP 标准方法，分别对应查询、创建、更新、删除等语义。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'HTTP 与 Java Web 基础'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '下列哪些是 HTTP 的常见请求方法？')
LIMIT 1;

-- Java 开发 / single / MyBatis / MyBatis-Plus
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'single', 'MyBatis 中映射 SQL 语句的常见方式是？', '["XML Mapper 或注解","JSP 标签","CSS 选择器","YAML 配置"]', '0', 'MyBatis 支持 XML Mapper 与注解两种方式编写 SQL 映射。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'MyBatis / MyBatis-Plus'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'MyBatis 中映射 SQL 语句的常见方式是？')
LIMIT 1;

-- Java 开发 / short / Spring MVC 与 RESTful 接口
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'short', '简述 Spring 中事务失效的常见原因。', NULL, '"常见原因包括：方法不是 public、同类内部方法调用绕过代理、异常被捕获未抛出、异常类型不在回滚规则内、对象未被 Spring 管理、事务传播行为配置不当等。"', 'Spring 事务基于代理，代理未生效或异常处理不当都会导致事务失效。', 'advanced', '["方法非 public","同类内部调用","异常被捕获未抛出","未被 Spring 代理"]', 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'Spring MVC 与 RESTful 接口'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '简述 Spring 中事务失效的常见原因。')
LIMIT 1;

-- Java 开发 / judgment / Redis 入门与缓存实践
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'judgment', 'Redis 是一种关系型数据库。', '["正确","错误"]', '0', 'Redis 是内存键值数据库，通常归类为 NoSQL，不提供关系型数据库的表、外键与完整事务语义。', 'basic', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'Redis 入门与缓存实践'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = 'Redis 是一种关系型数据库。')
LIMIT 1;

-- Java 开发 / multiple / Redis 入门与缓存实践
INSERT INTO question (course_id, type, stem, options, answer, explanation, difficulty, score_points, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT c.id, 'multiple', '缓存常见问题包括哪些？', '["缓存穿透","缓存击穿","缓存雪崩","缓存一致性"]', '[0,1,2,3]', '这四类都是缓存设计与运维中的典型问题，需要分别采用布隆过滤器、互斥锁、过期时间打散、更新策略等手段处理。', 'advanced', NULL, 'online', 1, 1, 1, NOW(3)
FROM course c
JOIN learning_stage ls ON ls.id = c.stage_id
JOIN learning_direction ld ON ld.id = ls.direction_id
WHERE ld.name = 'Java 开发' AND c.name = 'Redis 入门与缓存实践'
  AND NOT EXISTS (SELECT 1 FROM question x WHERE x.course_id = c.id AND x.stem = '缓存常见问题包括哪些？')
LIMIT 1;

-- 面试题库
-- AI 全栈开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'AI 应用开发', 'basic', '初试', '请做一个简单的自我介绍，重点说明你和 AI 应用开发相关的经历。', '结构建议：教育 / 工作背景 → 与 AI 应用相关的项目或学习经历 → 掌握的技术栈（Python、FastAPI、RAG 等）→ 为什么想做 AI 应用开发。表达要具体，避免空泛形容词。', '你刚才提到的项目里，最有技术含量的一部分是什么？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'AI 全栈开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '请做一个简单的自我介绍，重点说明你和 AI 应用开发相关的经历。')
LIMIT 1;

-- AI 全栈开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'AI 应用开发', 'advanced', '初试', '你如何理解 RAG？在一个知识库问答项目里，你会怎样设计检索链路？', 'RAG 是检索增强生成：先检索外部知识，再把相关片段作为上下文交给大模型。链路设计应覆盖文档解析与切分、Embedding、向量库、召回与重排、上下文拼接、引用与评测。', '如果检索结果相关性不高，你会优先调整哪一层？为什么？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'AI 全栈开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '你如何理解 RAG？在一个知识库问答项目里，你会怎样设计检索链路？')
LIMIT 1;

-- AI 全栈开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'AI 应用开发', 'basic', '初试', 'FastAPI 和传统后端框架相比，你在项目里会怎么选型？', 'FastAPI 基于 Python 类型注解，自带数据校验与 OpenAPI 文档，异步性能好，适合 AI 应用与快速迭代；传统框架生态更成熟、团队熟悉度高。选型应结合团队技术栈、性能要求、生态与维护成本。', '如果团队没有 Python 经验，你还会坚持选 FastAPI 吗？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'AI 全栈开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = 'FastAPI 和传统后端框架相比，你在项目里会怎么选型？')
LIMIT 1;

-- AI 全栈开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'AI 应用开发', 'advanced', '初试', '如果线上 AI 应用的响应延迟突然升高，你会如何排查？', '先分层定位：前端与网络、API 网关、应用服务、模型调用、向量检索、数据库。查看监控与日志，区分是流量上涨、模型服务抖动、检索变慢还是下游依赖超时；再做限流、缓存、超时与降级。', '你会优先加缓存还是先扩容？判断依据是什么？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'AI 全栈开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '如果线上 AI 应用的响应延迟突然升高，你会如何排查？')
LIMIT 1;

-- AI 全栈开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'AI 应用开发', 'basic', '初试', '讲一个你做过的最有挑战的项目，你在其中承担了什么角色？', '建议用 STAR 结构：背景与目标 → 你的职责 → 关键难点与方案 → 结果与复盘。重点说清楚“你做了什么”，而不是“团队做了什么”。', '如果重做一次，你会在哪个环节做得不一样？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'AI 全栈开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '讲一个你做过的最有挑战的项目，你在其中承担了什么角色？')
LIMIT 1;

-- Agent 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Agent 开发工程师', 'basic', '初试', '请介绍你对 AI Agent 的理解，以及它和普通聊天机器人的区别。', 'Agent 能围绕目标进行规划、调用工具、观察结果并迭代，而聊天机器人主要是一问一答。Agent 的关键能力包括工具调用、记忆、状态管理与终止条件。', '在你看来，什么场景不适合用 Agent？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Agent 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '请介绍你对 AI Agent 的理解，以及它和普通聊天机器人的区别。')
LIMIT 1;

-- Agent 开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Agent 开发工程师', 'advanced', '初试', '设计一个能查订单并处理退款的 Agent，你会如何划分工具和状态？', '工具应职责单一：查订单、校验退款资格、发起退款、查询退款进度。状态包括用户身份、订单上下文、已调用工具、退款结果与异常。需要权限校验、幂等、人工介入与审计。', '退款这种高风险动作，你会让 Agent 直接执行吗？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Agent 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '设计一个能查订单并处理退款的 Agent，你会如何划分工具和状态？')
LIMIT 1;

-- Agent 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Agent 开发工程师', 'basic', '初试', 'Function Calling 调用失败或返回异常时，你会怎么处理？', '区分参数错误、权限错误、超时、下游异常与业务失败；做参数校验、重试与退避、错误信息回传模型、降级与兜底，并记录轨迹用于排查。', '重试几次比较合适？如何避免重复副作用？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Agent 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = 'Function Calling 调用失败或返回异常时，你会怎么处理？')
LIMIT 1;

-- Agent 开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Agent 开发工程师', 'advanced', '初试', '如何评估一个 Agent 的效果？你会看哪些指标？', '结果指标：任务完成率、答案正确率；过程指标：工具调用正确率、步骤数、失败率、延迟与成本；还需要有代表性的任务集、人工抽检与回归测试。', '如果任务完成率很高，但用户不满意，你会怎么分析？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Agent 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '如何评估一个 Agent 的效果？你会看哪些指标？')
LIMIT 1;

-- Agent 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Agent 开发工程师', 'basic', '初试', '讲一次你调试复杂 Agent 工作流时踩过的坑。', '建议描述：现象 → 定位过程 → 根因 → 修复 → 预防。常见坑包括状态污染、工具返回格式不稳定、循环不终止、上下文过长、并发冲突等。', '你后来加了什么机制避免再次发生？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Agent 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '讲一次你调试复杂 Agent 工作流时踩过的坑。')
LIMIT 1;

-- Java 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Java 后端开发', 'basic', '初试', '请介绍你对 Java 后端开发的理解，以及你常用的技术栈。', '可以围绕 Spring Boot、Spring MVC、MyBatis、MySQL、Redis、消息队列等展开，说明你负责过的模块与解决的问题，体现工程能力而不是只罗列名词。', '这些技术里，你最熟悉哪一个？举一个实际使用例子。', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Java 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '请介绍你对 Java 后端开发的理解，以及你常用的技术栈。')
LIMIT 1;

-- Java 开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Java 后端开发', 'advanced', '初试', 'Spring Boot 自动配置的原理是什么？', 'Spring Boot 通过 @SpringBootApplication 开启自动配置，借助 spring.factories / AutoConfiguration.imports 加载配置类，再结合 @Conditional 系列注解按类路径、Bean、配置项等条件装配。', '如果两个自动配置类冲突，你会怎么排查？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Java 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = 'Spring Boot 自动配置的原理是什么？')
LIMIT 1;

-- Java 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Java 后端开发', 'basic', '初试', 'MySQL 索引失效的常见场景有哪些？', '常见场景包括：对索引列使用函数或表达式、隐式类型转换、前导模糊匹配、OR 条件未全部命中索引、联合索引不满足最左前缀、数据区分度低等。', '你会怎么确认一条 SQL 到底有没有走索引？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Java 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = 'MySQL 索引失效的常见场景有哪些？')
LIMIT 1;

-- Java 开发 / 进阶
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Java 后端开发', 'advanced', '初试', '如何设计一个高并发场景下的缓存方案？', '需要覆盖缓存选型、Key 设计、过期策略、更新与一致性、穿透 / 击穿 / 雪崩防护、热点 Key、降级与监控。根据一致性要求选择 Cache Aside、延迟双删或消息驱动更新。', '缓存和数据库不一致时，你会优先保证哪一边？为什么？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Java 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '如何设计一个高并发场景下的缓存方案？')
LIMIT 1;

-- Java 开发 / 基础
INSERT INTO interview_question (direction_id, position, difficulty, round, question_text, reference_answer, follow_up_hint, status, created_by, updated_by, reviewed_by, reviewed_at)
SELECT ld.id, 'Java 后端开发', 'basic', '初试', '讲一个你负责过的 Java 项目，重点说明你解决的技术难点。', '用 STAR 结构描述项目背景、你的职责、难点、方案与结果。难点可以是性能、并发、数据一致性、线上故障排查等。', '这个方案上线后，效果如何量化？', 'online', 1, 1, 1, NOW(3)
FROM learning_direction ld
WHERE ld.name = 'Java 开发'
  AND NOT EXISTS (SELECT 1 FROM interview_question x WHERE x.direction_id = ld.id AND x.question_text = '讲一个你负责过的 Java 项目，重点说明你解决的技术难点。')
LIMIT 1;

COMMIT;
