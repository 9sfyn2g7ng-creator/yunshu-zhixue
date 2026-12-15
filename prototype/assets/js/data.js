/* =========================================================
   云枢智学 · 原型演示数据
   所有数据均为演示用途，不代表真实业务数据
   ========================================================= */
window.YS_DATA = (function () {
  "use strict";

  /* ---------- 课程与方向 ---------- */
  const courseMeta = {
    "Python 基础语法": { desc: "变量、数据类型、条件与循环、函数基础，建立编程思维。", duration: "8 小时", up: "黑马程序员", tags: ["零基础", "Python"] },
    "Python 进阶：函数、面向对象、异常与文件": { desc: "函数进阶、面向对象、异常处理与文件 IO，写出可维护的脚本。", duration: "10 小时", up: "黑马程序员", tags: ["OOP", "进阶"] },
    "Git 与命令行基础": { desc: "版本控制、分支合并、远程仓库与常用命令行操作。", duration: "4 小时", up: "尚硅谷", tags: ["Git", "工具"] },
    "HTML / CSS 基础": { desc: "页面结构、盒模型、Flex 布局与响应式基础。", duration: "9 小时", up: "尚硅谷", tags: ["前端", "布局"] },
    "JavaScript 基础": { desc: "语法、DOM、事件、异步与 ES6 常用特性。", duration: "14 小时", up: "黑马程序员", tags: ["JS", "前端"] },
    "Vue 3 入门与组件开发": { desc: "组合式 API、组件通信、路由与项目工程化。", duration: "12 小时", up: "尚硅谷", tags: ["Vue 3", "组件"] },
    "FastAPI 快速入门": { desc: "路由、依赖注入、数据校验与接口文档自动生成。", duration: "8 小时", up: "FastAPI 社区", tags: ["Python", "后端"] },
    "MySQL 基础与 SQL 查询": { desc: "建表、增删改查、聚合、连接与索引入门。", duration: "10 小时", up: "尚硅谷", tags: ["MySQL", "SQL"] },
    "RESTful API 设计与接口联调": { desc: "资源建模、状态码、鉴权与前后端联调规范。", duration: "5 小时", up: "黑马程序员", tags: ["API", "联调"] },
    "大模型 API 调用与提示词基础": { desc: "调用大模型接口、消息结构、提示词设计与流式输出。", duration: "7 小时", up: "AI 应用社区", tags: ["LLM", "Prompt"] },
    "RAG 与向量数据库入门": { desc: "文档切分、Embedding、相似度检索与上下文拼接。", duration: "9 小时", up: "AI 应用社区", tags: ["RAG", "向量库"] },
    "AI 应用前端交互实战": { desc: "流式对话、引用来源、加载态与错误处理的前端实现。", duration: "6 小时", up: "前端社区", tags: ["AI 前端", "实战"] },
    "Linux 基础与服务器部署": { desc: "常用命令、权限、进程、Nginx 与云服务器部署。", duration: "8 小时", up: "运维社区", tags: ["Linux", "部署"] },
    "Docker 入门": { desc: "镜像、容器、Dockerfile 与 Compose 编排。", duration: "5 小时", up: "运维社区", tags: ["Docker", "容器"] },
    "实战：AI 知识库问答系统": { desc: "从文档入库、检索到大模型回答，完成一个可上线的知识库应用。", duration: "16 小时", up: "项目实战营", tags: ["项目", "RAG"] },
    "实战：AI 应用全栈项目": { desc: "前端、后端、数据库与模型能力整合，完成全栈交付。", duration: "18 小时", up: "项目实战营", tags: ["项目", "全栈"] },

    "Python 基础与异步编程": { desc: "Python 基础、协程、async/await 与异步任务编排。", duration: "9 小时", up: "黑马程序员", tags: ["Python", "异步"] },
    "大模型原理与 API 调用": { desc: "Transformer 基础、上下文窗口、调用参数与成本控制。", duration: "8 小时", up: "AI 应用社区", tags: ["LLM", "原理"] },
    "提示词工程": { desc: "角色设定、少样本、思维链、结构化输出与提示词评测。", duration: "6 小时", up: "AI 应用社区", tags: ["Prompt", "评测"] },
    "Function Calling 与工具调用": { desc: "工具定义、参数校验、调用循环与错误恢复。", duration: "7 小时", up: "Agent 社区", tags: ["工具", "Agent"] },
    "结构化输出与 JSON Schema": { desc: "用 Schema 约束模型输出，提升解析稳定性。", duration: "4 小时", up: "Agent 社区", tags: ["JSON", "Schema"] },
    "Agent 架构与 ReAct 模式": { desc: "推理与行动循环、规划、工具选择与终止条件。", duration: "8 小时", up: "Agent 社区", tags: ["ReAct", "架构"] },
    "记忆与上下文管理": { desc: "短期对话记忆、长期向量记忆与上下文压缩策略。", duration: "6 小时", up: "Agent 社区", tags: ["记忆", "上下文"] },
    "RAG 与知识库检索": { desc: "检索增强生成在 Agent 中的工程化落地。", duration: "8 小时", up: "AI 应用社区", tags: ["RAG", "检索"] },
    "LangChain / LangGraph 入门": { desc: "链式调用、状态图、节点与边、持久化与人工介入。", duration: "10 小时", up: "Agent 社区", tags: ["LangGraph", "框架"] },
    "多 Agent 协作与工作流编排": { desc: "角色分工、消息传递、仲裁与工作流编排。", duration: "8 小时", up: "Agent 社区", tags: ["多 Agent", "工作流"] },
    "MCP 协议与工具生态": { desc: "MCP 的客户端 / 服务端模型、工具暴露与权限边界。", duration: "5 小时", up: "Agent 社区", tags: ["MCP", "协议"] },
    "Agent 评测与调试": { desc: "任务集构建、轨迹评估、失败归因与回归测试。", duration: "7 小时", up: "Agent 社区", tags: ["评测", "调试"] },
    "Agent 服务部署与监控": { desc: "服务化、限流、日志、追踪与成本监控。", duration: "6 小时", up: "运维社区", tags: ["部署", "监控"] },
    "实战：企业知识库 Agent": { desc: "面向企业文档的检索、权限与多轮问答 Agent。", duration: "16 小时", up: "项目实战营", tags: ["项目", "知识库"] },
    "实战：自动化工作流 Agent": { desc: "把重复业务流程拆成可观测、可回滚的 Agent 工作流。", duration: "16 小时", up: "项目实战营", tags: ["项目", "自动化"] },

    "Java 语法基础": { desc: "变量、流程控制、数组、方法与面向对象入门。", duration: "12 小时", up: "黑马程序员", tags: ["Java", "零基础"] },
    "面向对象与常用类库": { desc: "封装、继承、多态、接口与常用工具类。", duration: "10 小时", up: "黑马程序员", tags: ["OOP", "类库"] },
    "集合框架": { desc: "List、Set、Map 的实现原理、遍历与选择。", duration: "8 小时", up: "尚硅谷", tags: ["集合", "源码"] },
    "异常、IO 与多线程基础": { desc: "异常体系、文件 IO、线程创建与同步基础。", duration: "10 小时", up: "尚硅谷", tags: ["多线程", "IO"] },
    "JVM 基础与性能调优入门": { desc: "内存结构、垃圾回收、常见调优参数与排查工具。", duration: "7 小时", up: "JVM 社区", tags: ["JVM", "调优"] },
    "设计模式": { desc: "常用创建型、结构型与行为型模式及落地场景。", duration: "6 小时", up: "架构社区", tags: ["设计模式", "架构"] },
    "MySQL 与 SQL 进阶": { desc: "索引、执行计划、事务隔离与慢查询优化。", duration: "10 小时", up: "尚硅谷", tags: ["MySQL", "优化"] },
    "HTTP 与 Java Web 基础": { desc: "HTTP 协议、Servlet、会话与前后端交互。", duration: "8 小时", up: "尚硅谷", tags: ["HTTP", "Web"] },
    "Maven / Gradle 与项目管理": { desc: "依赖管理、生命周期、多模块与构建发布。", duration: "5 小时", up: "构建社区", tags: ["Maven", "工程化"] },
    "Spring Boot 快速入门": { desc: "自动配置、起步依赖、配置管理与 Web 开发。", duration: "12 小时", up: "尚硅谷", tags: ["Spring Boot", "后端"] },
    "Spring MVC 与 RESTful 接口": { desc: "控制器、参数绑定、统一响应与异常处理。", duration: "8 小时", up: "尚硅谷", tags: ["Spring MVC", "API"] },
    "MyBatis / MyBatis-Plus": { desc: "SQL 映射、动态 SQL、分页与代码生成。", duration: "7 小时", up: "尚硅谷", tags: ["MyBatis", "ORM"] },
    "Redis 入门与缓存实践": { desc: "数据结构、缓存读写、过期策略与常见缓存问题。", duration: "8 小时", up: "中间件社区", tags: ["Redis", "缓存"] },
    "消息队列入门（RabbitMQ / Kafka）": { desc: "消息模型、生产消费、可靠性与削峰场景。", duration: "7 小时", up: "中间件社区", tags: ["MQ", "异步"] },
    "Linux 与部署基础": { desc: "服务器环境、进程管理、日志与 Java 应用部署。", duration: "6 小时", up: "运维社区", tags: ["Linux", "部署"] },
    "实战：Spring Boot 后台管理系统": { desc: "权限、CRUD、分页、导入导出与接口文档。", duration: "18 小时", up: "项目实战营", tags: ["项目", "后台"] },
    "实战：高并发场景实践": { desc: "缓存、限流、异步化与压测下的性能优化。", duration: "16 小时", up: "项目实战营", tags: ["项目", "高并发"] }
  };

  /* ---------- B 站具体视频（课程 → 视频 / 封面 / 时长） ---------- */
  // 数据来自 B 站公开视频信息；封面用于课程卡片展示，时长按合集总时长计算。
  const biliMeta = {
    "Python 基础语法": { bvid: "BV1qW4y1a7fU", title: "黑马程序员python零基础全套教程，8天python从入门到精通，学python看这套就够了", owner: "黑马程序员", duration: 114020, videos: 164, pic: "https://i1.hdslb.com/bfs/archive/0c95a6ac5ae81dbc7425bb0c01604dbe3a99568d.jpg" },
    "Python 进阶：函数、面向对象、异常与文件": { bvid: "BV1U2WmzfEqp", title: "黑马程序员大模型Python语言进阶全套视频课程，从面向对象到数据结构与算法知识精讲+项目实战一套搞定", owner: "黑马程序员", duration: 128212, videos: 162, pic: "https://i2.hdslb.com/bfs/archive/03ae4d4d3cac500c0030ada92d63c51bf54aa551.jpg" },
    "Git 与命令行基础": { bvid: "BV1FE411P7B3", title: "【狂神说Java】Git最新教程通俗易懂", owner: "遇见狂神说", duration: 6570, videos: 14, pic: "https://i2.hdslb.com/bfs/archive/59388c8797eb7f01338da58433e476e776870407.jpg" },
    "HTML / CSS 基础": { bvid: "BV1p84y1P7Z5", title: "html+css教程，前端html5+css3零基础入门，web前端开发", owner: "尚硅谷", duration: 186133, videos: 199, pic: "https://i0.hdslb.com/bfs/archive/dc8eee829236b97467396b9d1c756a8d56c9c0bc.jpg" },
    "JavaScript 基础": { bvid: "BV1Y84y1L7Nn", title: "黑马程序员前端JavaScript入门到精通全套视频教程，javascript核心进阶ES6语法、API、js高级等基础知识和实战教程", owner: "黑马程序员", duration: 216624, videos: 200, pic: "https://i2.hdslb.com/bfs/archive/7cbcf700e3950f40dab97b5e57c8581733fdad22.jpg" },
    "Vue 3 入门与组件开发": { bvid: "BV1Za4y1r7KE", title: "尚硅谷Vue3入门到实战，最新版vue3+TypeScript前端开发教程", owner: "尚硅谷", duration: 50961, videos: 71, pic: "https://i1.hdslb.com/bfs/archive/4d48d4b6c959d6b94f26f52917e46f3b749eb0fd.jpg" },
    "FastAPI 快速入门": { bvid: "BV1zV2QBtE39", title: "黑马程序员PythonWeb开发：FastAPI从入门到实战视频教程，涵盖路由、依赖注入、Pydantic、异步编程、ORM、项目拆分、模型训练、部署、接口测试", owner: "黑马程序员", duration: 53729, videos: 68, pic: "https://i0.hdslb.com/bfs/archive/ed6ed6af07aa97020c56573f547f531d4f888eb3.jpg" },
    "MySQL 基础与 SQL 查询": { bvid: "BV1Cm421373b", title: "尚硅谷5天上手MySQL视频教程，mysql数据库安装到实战", owner: "尚硅谷", duration: 65265, videos: 106, pic: "https://i0.hdslb.com/bfs/archive/fae263200d4648725377e4b0c9d56496f409686e.png" },
    "RESTful API 设计与接口联调": { bvid: "BV1Ps4y1J7Ve", title: "3个半小时让你精通Restful API开发，不信来试一下~", owner: "浪飞yes", duration: 13093, videos: 25, pic: "https://i0.hdslb.com/bfs/archive/387f2928d51b51016a31cde923d2fdb23af09dcc.png" },
    "大模型 API 调用与提示词基础": { bvid: "BV16QHP6zEdi", title: "【B站强推】目前B站最详细的 API与大模型调用全套教程，手把手带你用Python调用大模型API！全程干货无废话，零基础也能懂！学完即可转型就业！！", owner: "Agent开发入门", duration: 127129, videos: 97, pic: "https://i2.hdslb.com/bfs/archive/b70b214a760b81275b3f98a1f240def974fb92da.jpg" },
    "RAG 与向量数据库入门": { bvid: "BV1HZgV6TEen", title: "【2026最新版】Milvus3.0向量数据库-新特性+RAG企业知识库教程！把AI大模型面试必备技能+简历+面试题+面试复盘一次性给大家讲明白！-码士集团", owner: "马士兵说", duration: 52322, videos: 83, pic: "https://i1.hdslb.com/bfs/archive/895296ba513ee6290e24a96aa51ccab08c1fd355.jpg" },
    "AI 应用前端交互实战": { bvid: "BV1gtPxesEFn", title: "【2025】基于Vue3+DeepSeek从0到1实现AI问答助手（已完结）", owner: "账号已注销", duration: 19098, videos: 32, pic: "https://i0.hdslb.com/bfs/archive/039215eeec38dd7e8ebb676daf2b47e749a43e77.jpg" },
    "Linux 基础与服务器部署": { bvid: "BV19W4y1w7cM", title: "Linux零基础教程，linux安装部署（虚拟机、Shell脚本、云服务器）", owner: "尚硅谷", duration: 39884, videos: 77, pic: "https://i2.hdslb.com/bfs/archive/28c19fdaa29e2dc2b07fc96954720f7207245f94.jpg" },
    "Docker 入门": { bvid: "BV1gr4y1U7CY", title: "Docker实战教程，跟架构师学docker，docker入门到大神", owner: "尚硅谷", duration: 48252, videos: 95, pic: "https://i0.hdslb.com/bfs/archive/1837c2df9648b732330e4fa84a59034f08599e33.jpg" },
    "实战：AI 知识库问答系统": { bvid: "BV1m682ziE9b", title: "从零RAG入门与大模型知识库问答系统开发实战！LangChain RAG API全体系教学，手撕工业级Agentic RAG系统开发！", owner: "九天Hector", duration: 15983, videos: 15, pic: "https://i0.hdslb.com/bfs/archive/92b3a44c50db1dee60edf02b7fb369e599e61811.jpg" },
    "实战：AI 应用全栈项目": { bvid: "BV1oD4yzgEip", title: "硅谷AI链习室项目， AI+单体架构Java项目实战", owner: "尚硅谷", duration: 82082, videos: 87, pic: "https://i2.hdslb.com/bfs/archive/a829708576df2d98b9cca0396dd92f846153f586.jpg" },
    "Python 基础与异步编程": { bvid: "BV1JsLDzAEGu", title: "Python 异步编程 | async + await + future | 用法 + 原理 + 案例 | 高频面试考点", owner: "孟宝亮", duration: 5579, videos: 6, pic: "https://i1.hdslb.com/bfs/archive/0ed4e4f4b2ffa6cb5e2844202b93e51a9368a7a6.png" },
    "大模型原理与 API 调用": { bvid: "BV11PWE6dEsm", title: "【2026最新版】大模型+提示词工程零基础完整教程，从AI基础、LLM原理、Prompt写法到实战应用，通俗讲清核心方法，小白和程序员都能跟着学", owner: "图灵课堂官方教学", duration: 40831, videos: 51, pic: "https://i2.hdslb.com/bfs/archive/f503ec5976ea0d555bbcd3f10d0df7863b76df31.jpg" },
    "提示词工程": { bvid: "BV1CiTj6ME8u", title: "【AI教程】B站最全最细的提示词工程零基础全套教程，7天从入门到精通提示词工程，学完即可就业！看完这一套提示词教程就够了！", owner: "智泊AI官网", duration: 13274, videos: 27, pic: "https://i2.hdslb.com/bfs/archive/f6a298b08258ba0f691e03b9ef73e7d552e38eb6.jpg" },
    "Function Calling 与工具调用": { bvid: "BV197Wd6rEwL", title: "【2026最新】B站最全最细Function Calling全套教程，从入门到实战！手把手拆解多工具串联与结果校验逻辑，一次性搞定生产级大模型Agent开发！", owner: "Agent开发入门", duration: 9745, videos: 12, pic: "https://i2.hdslb.com/bfs/archive/0000a11680dcde55035e9daef0b2789718cb6bf6.jpg" },
    "结构化输出与 JSON Schema": { bvid: "BV1cQgn6sES8", title: "为什么需要结构化输出？JSON结构化输出告别杂乱文案，提升你的工作效率！项目实战-简历助手—LLM大模型", owner: "AI算法工程师笔记-", duration: 7635, videos: 6, pic: "https://i0.hdslb.com/bfs/archive/63fcef84cd809d11b326088fa348046a978706cf.jpg" },
    "Agent 架构与 ReAct 模式": { bvid: "BV1aE7N67E6K", title: "【2026版】这绝对是B站讲的最好的React Agent智能体实战教程，AI应用开发新样式 全程干货无废话，学完即就业！学不会我退出AI圈！！！", owner: "大模型分享官", duration: 16520, videos: 18, pic: "https://i1.hdslb.com/bfs/archive/6205588e61383cf5e92d96b55f4df18cdc146a9f.jpg" },
    "记忆与上下文管理": { bvid: "BV1Q7uh6eEyM", title: "【2026最新】企业级Agent记忆系统实战：短期记忆处理+长期记忆实现+工作记忆隔离一次给你全讲透！", owner: "马士兵课堂", duration: 6423, videos: 8, pic: "https://i0.hdslb.com/bfs/archive/bd7f7653a488e342fd85592a290e006871c278e1.jpg" },
    "RAG 与知识库检索": { bvid: "BV1otokBpENn", title: "【大模型RAG】2026年B站最全最细的RAG知识库搭建系统教程，手把手教你搭建私有知识库，从入门到实战全流程教学！全程干货！少走99%的弯路！", owner: "AI应用开发-", duration: 41934, videos: 66, pic: "https://i2.hdslb.com/bfs/archive/a843b6f4d704d45385131cacd4f5c3dc2f964181.jpg" },
    "LangChain / LangGraph 入门": { bvid: "BV178w1z7EHQ", title: "黑马程序员2026最新版LangChain+LangGraph开发实战全套视频课程，从Agent开发，到LangSmith的监控、调试、评估一套搞定", owner: "黑马程序员", duration: 81002, videos: 87, pic: "https://i1.hdslb.com/bfs/archive/742a110f99a09aa6caff58cfc7d5d00081c4e200.jpg" },
    "多 Agent 协作与工作流编排": { bvid: "BV1361izDEwj", title: "手把手搭一套多Agent协作：主Agent派活、子Agent执行、轮询盯梢全过程｜Agent编排｜Skill｜提示词工程｜多模态识图-码士集团AI大模型", owner: "教计算机的老陈", duration: 37733, videos: 48, pic: "https://i2.hdslb.com/bfs/archive/2a22ee56544ed289b938a60619117083e4ce7d5e.png" },
    "MCP 协议与工具生态": { bvid: "BV1eK5DzHEWu", title: "MCP实战指南，mcp视频教程，2小时学透mcp", owner: "尚硅谷", duration: 7408, videos: 21, pic: "https://i2.hdslb.com/bfs/archive/149cc3aeda15db64ff4bfa6101bb476383198672.png" },
    "Agent 评测与调试": { bvid: "BV1kjsB6GE7b", title: "2026最热AI测试岗-AI大模型评测与自动化测试实战（LLM/RAG/Playwright），逼自己3小时测Agent入门精通！", owner: "码尚测试开发", duration: 61775, videos: 42, pic: "https://i0.hdslb.com/bfs/archive/d8ba4c5be63236bb8eacd88877e14f0be3a2d0e5.jpg" },
    "Agent 服务部署与监控": { bvid: "BV1z3NY66EY1", title: "尚硅谷LangGraph教程，langgraph入门，langgraph智能体项目实战", owner: "尚硅谷", duration: 76609, videos: 132, pic: "https://i0.hdslb.com/bfs/archive/cf9c4083f1c94f7820b32a76a196d7006fa13b48.jpg" },
    "实战：企业知识库 Agent": { bvid: "BV1q6k2zSEpE", title: "企业知识库与 Agent 工具实战！从 Milvus 检索到 MCP 双传输，再做 Skill 工作手册【AI大模型】【码士集团】", owner: "码士集团-码小爆", duration: 34075, videos: 45, pic: "https://i2.hdslb.com/bfs/archive/6b6156773c96e933297a3c87a2e8b87c19fa4fb7.jpg" },
    "实战：自动化工作流 Agent": { bvid: "BV1LjWv6QE4G", title: "Java全栈项目+Agent项目实战，Vue3+SpringBoot+Langchain智能工单Agent项目实战，适合前后端转AI全栈（已完结）", owner: "AI全栈项目", duration: 32813, videos: 46, pic: "https://i2.hdslb.com/bfs/archive/06bf7ac9acb9a1ff03eaed682df719c0b6b3c39b.jpg" },
    "Java 语法基础": { bvid: "BV1TJxCzSEEZ", title: "黑马程序员2026版AI+Java零基础全套视频课程，Java入门到大神AI智能应用开发，涵盖Java核心语法、大量力扣、牛客网算法训练及Java项目开发", owner: "黑马程序员", duration: 136033, videos: 149, pic: "https://i1.hdslb.com/bfs/archive/b8dc39786920f22f1ff0d297737d5added5a7096.jpg" },
    "面向对象与常用类库": { bvid: "BV1dR4y1o7ER", title: "黑马java基础教程，深入解析Java面向对象编程", owner: "黑马Java", duration: 17144, videos: 15, pic: "https://i1.hdslb.com/bfs/archive/70e3a961b257b801c4091a19f544b9e79d57b62a.png" },
    "集合框架": { bvid: "BV1Ku4y1R75F", title: "黑马Java集合框架全套教程，深入剖析java集合框架底层源码", owner: "黑马Java", duration: 24189, videos: 38, pic: "https://i2.hdslb.com/bfs/archive/3637193ad9c5721a46f182c74b7db48ce7c290f1.png" },
    "异常、IO 与多线程基础": { bvid: "BV1YT4y1H7YM", title: "尚硅谷2024最新Java入门视频教程（上部）java零基础入门教程", owner: "尚硅谷", duration: 103227, videos: 200, pic: "https://i1.hdslb.com/bfs/archive/db22b85625779736ba52cae304cb7faabfb8be73.jpg" },
    "JVM 基础与性能调优入门": { bvid: "BV1yE411Z7AP", title: "黑马程序员JVM完整教程，Java虚拟机快速入门，全程干货不拖沓", owner: "黑马程序员", duration: 63330, videos: 184, pic: "https://i0.hdslb.com/bfs/archive/09e3c6d8c6f2bfb2123aa53db6a8b73ced2b166d.jpg" },
    "设计模式": { bvid: "BV1G4411c7N4", title: "设计模式全套教程，图解Java设计模式+框架源码剖析", owner: "尚硅谷", duration: 119240, videos: 149, pic: "https://i0.hdslb.com/bfs/archive/d17dc8b1f4ac38ad252f9a04460a62f2ad323bfe.jpg" },
    "MySQL 与 SQL 进阶": { bvid: "BV1KW411u7vy", title: "尚硅谷MySQL数据库高级，mysql优化，数据库优化", owner: "尚硅谷", duration: 40856, videos: 61, pic: "https://i0.hdslb.com/bfs/archive/307acc828723bcdd69783ff617400033b1f67a14.png" },
    "HTTP 与 Java Web 基础": { bvid: "BV1Y7411K7zz", title: "尚硅谷最新版JavaWeb全套教程,javaweb零基础入门完整版", owner: "尚硅谷", duration: 165257, videos: 325, pic: "https://i2.hdslb.com/bfs/archive/989c887d9cfbf4d9295798cde667962bde39c968.jpg" },
    "Maven / Gradle 与项目管理": { bvid: "BV1Ah411S7ZE", title: "黑马程序员Maven全套教程，maven项目管理从基础到高级，Java项目开发必会管理工具maven", owner: "黑马程序员", duration: 20577, videos: 29, pic: "https://i1.hdslb.com/bfs/archive/71c0d09e97fe669c0050876c9dd355e2225f1b94.jpg" },
    "Spring Boot 快速入门": { bvid: "BV1Es4y1q7Bf", title: "springboot教程，SpringBoot3干货拉满，从零开始轻松拿下面试&加薪", owner: "尚硅谷", duration: 154210, videos: 143, pic: "https://i1.hdslb.com/bfs/archive/7623b31342ca1ef618e8f695b8fbf761b1548f56.jpg" },
    "Spring MVC 与 RESTful 接口": { bvid: "BV1mU4y1E7Zd", title: "大白话SpringMVC（idea/转换器/拦截器/form标签/rest接口）", owner: "V哥学it", duration: 34426, videos: 51, pic: "https://i0.hdslb.com/bfs/archive/873213272ba46c5fd5762e1ddcf917bf565a1e95.jpg" },
    "MyBatis / MyBatis-Plus": { bvid: "BV1VP4y1c7j7", title: "MyBatis零基础教程，mybatis快速上手，mybatis入门到项目实战", owner: "尚硅谷", duration: 36633, videos: 66, pic: "https://i0.hdslb.com/bfs/archive/22932ef09278e49b8bfdddd542330504eab9b759.jpg" },
    "Redis 入门与缓存实践": { bvid: "BV1cr4y1671t", title: "黑马程序员Redis入门到实战教程，深度透析redis底层原理+redis分布式锁+企业解决方案+黑马点评实战项目", owner: "黑马程序员", duration: 154132, videos: 175, pic: "https://i2.hdslb.com/bfs/archive/0165ebc12ef7e5c0922c4a9d25dd86b3bf643ac2.jpg" },
    "消息队列入门（RabbitMQ / Kafka）": { bvid: "BV1mN4y1Z7t9", title: "黑马程序员RabbitMQ入门到实战教程，MQ消息中间件，微服务rabbitmq消息队列实战，rabbitmq面试题一套全覆盖", owner: "黑马程序员", duration: 23606, videos: 31, pic: "https://i0.hdslb.com/bfs/archive/f80c1516c7771777aa7518968712c0dd58115b31.jpg" },
    "Linux 与部署基础": { bvid: "BV1n84y1i7td", title: "黑马程序员新版Linux零基础快速入门到精通，全涵盖linux系统知识、常用软件环境部署、Shell脚本、云平台实践、大数据集群项目实战等", owner: "黑马程序员", duration: 48103, videos: 61, pic: "https://i2.hdslb.com/bfs/archive/8524e06682ebbe47ec08e922d9743a10f9632378.jpg" },
    "实战：Spring Boot 后台管理系统": { bvid: "BV1Qe411V7TZ", title: "非常简单实用的前后端分离项目-仓库管理系统（Springboot+Vue）", owner: "编程界小明哥", duration: 41635, videos: 41, pic: "https://i2.hdslb.com/bfs/archive/e22c1e6a2c42440547fbeb57f47c8dd9cb904945.jpg" },
    "实战：高并发场景实践": { bvid: "BV1c341147xK", title: "【java秒杀项目实战】一天带你完全吃透电商项目高并发秒杀系统-SpringBoot+Redis轻松实现Java高并发秒杀系统（乐字节提供）毕业设计项目", owner: "码歌", duration: 62521, videos: 66, pic: "https://i1.hdslb.com/bfs/archive/e881c76a74642957b61ea361bf9a6f5f15b6cff6.png" },
  };

  const rawDirections = [
    {
      id: "ai", name: "AI 全栈开发", theme: "ai", icon: "sparkles",
      tagline: "从 Python 基础到 AI 应用上线",
      desc: "面向 AI 应用开发岗位，覆盖前端、后端、数据库、大模型 API 与 RAG，最终完成一个可上线的 AI 知识库问答系统。",
      stages: [
        ["编程基础", [
          ["Python 基础语法", "入门", true], ["Python 进阶：函数、面向对象、异常与文件", "入门", true], ["Git 与命令行基础", "入门", true]
        ]],
        ["Web 前端基础", [
          ["HTML / CSS 基础", "入门", true], ["JavaScript 基础", "入门", true], ["Vue 3 入门与组件开发", "进阶", true]
        ]],
        ["后端与数据库", [
          ["FastAPI 快速入门", "进阶", true], ["MySQL 基础与 SQL 查询", "入门", true], ["RESTful API 设计与接口联调", "进阶", false]
        ]],
        ["AI 应用开发", [
          ["大模型 API 调用与提示词基础", "进阶", true], ["RAG 与向量数据库入门", "进阶", true], ["AI 应用前端交互实战", "进阶", false]
        ]],
        ["工程化与部署", [
          ["Linux 基础与服务器部署", "进阶", true], ["Docker 入门", "进阶", false]
        ]],
        ["项目实战", [
          ["实战：AI 知识库问答系统", "实战", true], ["实战：AI 应用全栈项目", "实战", false]
        ]]
      ]
    },
    {
      id: "agent", name: "Agent 开发", theme: "agent", icon: "bot",
      tagline: "设计、开发、评测 AI Agent",
      desc: "从大模型 API 与提示词出发，学习工具调用、记忆、RAG、LangGraph 工作流与 Agent 评测，完成企业知识库 Agent。",
      stages: [
        ["基础准备", [
          ["Python 基础与异步编程", "入门", true], ["大模型原理与 API 调用", "入门", true]
        ]],
        ["提示词与工具调用", [
          ["提示词工程", "进阶", true], ["Function Calling 与工具调用", "进阶", true], ["结构化输出与 JSON Schema", "进阶", false]
        ]],
        ["Agent 核心能力", [
          ["Agent 架构与 ReAct 模式", "进阶", true], ["记忆与上下文管理", "进阶", true], ["RAG 与知识库检索", "进阶", true]
        ]],
        ["框架与工作流", [
          ["LangChain / LangGraph 入门", "进阶", true], ["多 Agent 协作与工作流编排", "实战", false], ["MCP 协议与工具生态", "进阶", false]
        ]],
        ["评测与上线", [
          ["Agent 评测与调试", "实战", true], ["Agent 服务部署与监控", "实战", false]
        ]],
        ["项目实战", [
          ["实战：企业知识库 Agent", "实战", true], ["实战：自动化工作流 Agent", "实战", false]
        ]]
      ]
    },
    {
      id: "java", name: "Java 开发", theme: "java", icon: "coffee",
      tagline: "面向 Java 后端岗位的系统路线",
      desc: "从 Java 基础、集合与并发，到 MySQL、Spring Boot、Redis 与项目实战，覆盖 Java 后端岗位的核心能力。",
      stages: [
        ["Java 基础", [
          ["Java 语法基础", "入门", true], ["面向对象与常用类库", "入门", true], ["集合框架", "入门", true]
        ]],
        ["Java 进阶", [
          ["异常、IO 与多线程基础", "进阶", true], ["JVM 基础与性能调优入门", "进阶", false], ["设计模式", "进阶", false]
        ]],
        ["数据库与 Web 基础", [
          ["MySQL 与 SQL 进阶", "进阶", true], ["HTTP 与 Java Web 基础", "进阶", true], ["Maven / Gradle 与项目管理", "入门", true]
        ]],
        ["Spring 生态", [
          ["Spring Boot 快速入门", "进阶", true], ["Spring MVC 与 RESTful 接口", "进阶", true], ["MyBatis / MyBatis-Plus", "进阶", true]
        ]],
        ["中间件与工程实践", [
          ["Redis 入门与缓存实践", "进阶", true], ["消息队列入门（RabbitMQ / Kafka）", "进阶", false], ["Linux 与部署基础", "进阶", false]
        ]],
        ["项目实战", [
          ["实战：Spring Boot 后台管理系统", "实战", true], ["实战：高并发场景实践", "实战", false]
        ]]
      ]
    }
  ];

  function formatDuration(sec) {
    if (!sec) return "";
    if (sec < 3600) return Math.max(1, Math.round(sec / 60)) + " 分钟";
    const h = sec / 3600;
    return (Math.round(h * 10) / 10) + " 小时";
  }

  const directions = rawDirections.map((d) => {
    const stages = d.stages.map(([stageName, courses], si) => {
      const stageId = `${d.id}-s${si + 1}`;
      return {
        id: stageId,
        directionId: d.id,
        index: si + 1,
        name: stageName,
        courses: courses.map(([name, difficulty, required], ci) => {
          const meta = courseMeta[name] || {};
          const bm = biliMeta[name] || {};
          const id = `${stageId}-c${ci + 1}`;
          return {
            id, name, difficulty, required,
            stageId, stageName, directionId: d.id, directionName: d.name,
            desc: meta.desc || `系统学习${name}的核心知识与实践。`,
            duration: bm.duration ? formatDuration(bm.duration) : (meta.duration || "6 小时"),
            up: bm.owner || meta.up || "云枢优选",
            tags: meta.tags || [],
            biliUrl: bm.bvid ? `https://www.bilibili.com/video/${bm.bvid}/` : "https://search.bilibili.com/all?keyword=" + encodeURIComponent(name),
            biliVideos: bm.videos || 0,
            biliTitle: bm.title || "",
            coverUrl: bm.pic || "",
            cover: `cover-${d.theme}`
          };
        })
      };
    });
    return { ...d, stages };
  });

  const allStages = directions.flatMap((d) => d.stages);
  const allCourses = allStages.flatMap((s) => s.courses);
  const requiredCourses = allCourses.filter((c) => c.required);

  /* ---------- 刷题题库（演示题） ---------- */
  const q = (id, directionId, stageId, courseName, type, difficulty, stem, options, answer, explanation, extra) => ({
    id, directionId, stageId, courseName, type, difficulty, stem, options, answer, explanation, ...(extra || {})
  });

  const questions = [
    q("q-ai-1", "ai", "ai-s1", "Python 基础语法", "judgment", "基础",
      "Python 中的列表（list）是可变对象，创建后可以修改其中的元素。",
      ["正确", "错误"], 0,
      "列表是可变序列，支持 append、remove、下标赋值等修改操作；元组才是不可变序列。"),
    q("q-ai-2", "ai", "ai-s1", "Python 基础语法", "single", "基础",
      "下列哪个关键字用于在 Python 中定义函数？",
      ["class", "def", "func", "lambda"], 1,
      "Python 使用 def 定义普通函数；lambda 用于创建匿名函数。"),
    q("q-ai-3", "ai", "ai-s1", "Git 与命令行基础", "multiple", "基础",
      "以下哪些属于 Git 的常用操作？",
      ["commit", "push", "pull", "compile"], [0, 1, 2],
      "commit 提交本地改动，push 推送到远程，pull 拉取并合并；compile 是编译动作，不属于 Git 操作。"),
    q("q-ai-4", "ai", "ai-s1", "Python 进阶：函数、面向对象、异常与文件", "short", "进阶",
      "简述 Python 中装饰器的作用，并举一个典型使用场景。",
      null, null,
      "装饰器本质上是一个接收函数并返回新函数的高阶函数，用于在不修改原函数代码的前提下增强其行为。",
      {
        reference: "装饰器用于在不修改原函数代码的情况下，为函数增加额外行为，例如日志记录、权限校验、缓存、计时等。它通常通过闭包实现，使用 @decorator 语法应用。",
        scorePoints: ["不修改原函数代码", "增强或包装函数行为", "日志 / 权限 / 缓存等场景"]
      }),
    q("q-ai-5", "ai", "ai-s2", "Vue 3 入门与组件开发", "single", "基础",
      "Vue 3 中用于创建响应式数据的核心 API 是？",
      ["ref / reactive", "useState", "setState", "observable"], 0,
      "Vue 3 组合式 API 使用 ref 和 reactive 创建响应式数据；useState/setState 是 React 的写法。"),
    q("q-ai-6", "ai", "ai-s3", "MySQL 基础与 SQL 查询", "multiple", "基础",
      "下列哪些是 SQL 中常用的聚合函数？",
      ["COUNT", "SUM", "AVG", "JOIN"], [0, 1, 2],
      "COUNT、SUM、AVG 都是聚合函数；JOIN 用于连接表，不是聚合函数。"),
    q("q-ai-7", "ai", "ai-s3", "FastAPI 快速入门", "single", "进阶",
      "FastAPI 中声明 GET 路由最常用的装饰器是？",
      ["@app.route", "@app.get", "@Controller", "@RequestMapping"], 1,
      "FastAPI 使用 @app.get(\"/path\") 声明 GET 接口，也支持 @app.post 等方法。"),
    q("q-ai-8", "ai", "ai-s4", "RAG 与向量数据库入门", "short", "进阶",
      "简述 RAG 的基本流程，并说明向量数据库在其中的作用。",
      null, null,
      "RAG 通过检索外部知识增强大模型回答，核心是“先检索、再生成”。",
      {
        reference: "RAG 的基本流程是：文档解析与切分 → 向量化并写入向量数据库 → 用户提问时检索相关片段 → 将片段作为上下文交给大模型生成回答。向量数据库负责存储向量并提供相似度检索，是召回相关知识的关键组件。",
        scorePoints: ["文档切分 / 向量化", "检索相关片段", "拼接上下文交给大模型", "向量数据库存储与相似度检索"]
      }),
    q("q-ai-9", "ai", "ai-s4", "大模型 API 调用与提示词基础", "judgment", "基础",
      "调用大模型 API 时，temperature 越高，输出通常越随机。",
      ["正确", "错误"], 0,
      "temperature 控制采样随机性，值越高输出越发散、随机；值越低越确定。"),
    q("q-ai-10", "ai", "ai-s6", "实战：AI 知识库问答系统", "multiple", "实战",
      "一个 AI 知识库问答系统通常包含哪些部分？",
      ["文档解析与切分", "向量检索", "大模型生成", "用户鉴权与前端"], [0, 1, 2, 3],
      "完整的知识库问答系统需要文档处理、检索、生成以及面向用户的前端与鉴权。"),

    q("q-agent-1", "agent", "agent-s1", "大模型原理与 API 调用", "judgment", "基础",
      "ReAct 模式的核心是让模型交替进行推理（Reason）和行动（Act）。",
      ["正确", "错误"], 0,
      "ReAct 通过“思考 → 行动 → 观察”的循环，让模型在推理与工具调用之间交替推进任务。"),
    q("q-agent-2", "agent", "agent-s2", "Function Calling 与工具调用", "single", "基础",
      "Function Calling 的主要作用是？",
      ["让模型调用外部工具或函数", "压缩模型参数", "训练新模型", "生成图片"], 0,
      "Function Calling 让模型按结构化格式请求调用外部工具，从而连接真实世界的数据与能力。"),
    q("q-agent-3", "agent", "agent-s3", "记忆与上下文管理", "multiple", "进阶",
      "Agent 的记忆机制通常包括哪些类型？",
      ["短期对话记忆", "长期向量记忆", "工具调用记录", "模型预训练权重"], [0, 1, 2],
      "短期记忆保存当前对话，长期记忆通常用向量库存储，工具调用记录也属于可回忆的上下文；预训练权重不是运行时记忆。"),
    q("q-agent-4", "agent", "agent-s3", "Agent 架构与 ReAct 模式", "short", "进阶",
      "简述一个 Agent 从接收用户问题到给出答案的典型流程。",
      null, null,
      "Agent 的核心是规划、行动、观察与迭代。",
      {
        reference: "Agent 先理解并规划任务，然后选择合适的工具执行行动，观察工具返回结果，根据结果决定继续调用工具还是生成最终答案；整个过程可能循环多轮，直到满足终止条件。",
        scorePoints: ["理解任务 / 规划", "选择并调用工具", "观察结果", "迭代或生成最终答案"]
      }),
    q("q-agent-5", "agent", "agent-s4", "LangChain / LangGraph 入门", "single", "进阶",
      "LangGraph 主要用于构建什么？",
      ["有状态的多步骤 Agent 工作流", "前端页面", "数据库迁移", "模型训练"], 0,
      "LangGraph 用状态图描述节点与边，适合构建有状态、可循环、可人工介入的 Agent 工作流。"),
    q("q-agent-6", "agent", "agent-s4", "MCP 协议与工具生态", "multiple", "进阶",
      "MCP 协议可以解决哪些问题？",
      ["统一工具接入方式", "让模型访问外部数据源", "替代 HTTP 协议", "标准化上下文传递"], [0, 1, 3],
      "MCP 关注模型与外部工具 / 数据源之间的标准化接入与上下文传递，并不替代 HTTP。"),
    q("q-agent-7", "agent", "agent-s5", "Agent 评测与调试", "judgment", "进阶",
      "Agent 评测只需要看最终答案是否正确，不需要关心中间步骤。",
      ["正确", "错误"], 1,
      "Agent 的过程同样重要：工具选择、调用次数、轨迹是否合理都会影响稳定性与成本，需要综合评估。"),
    q("q-agent-8", "agent", "agent-s5", "Agent 评测与调试", "short", "实战",
      "设计 Agent 评测时，你会关注哪些指标？",
      null, null,
      "评测应同时覆盖结果质量与过程质量。",
      {
        reference: "可以从任务完成率、答案质量、工具调用正确率、步骤效率、平均轮次、失败率、延迟与成本等维度评估；同时要构建有代表性的任务集，并做回归测试。",
        scorePoints: ["任务完成率", "工具调用正确率", "步骤效率 / 轮次", "答案质量与稳定性"]
      }),
    q("q-agent-9", "agent", "agent-s2", "结构化输出与 JSON Schema", "single", "基础",
      "约束模型输出结构化数据时，通常使用什么描述格式？",
      ["JSON Schema", "CSV", "XML DTD", "YAML Anchor"], 0,
      "JSON Schema 可以描述字段、类型、必填项与嵌套结构，便于校验模型输出。"),
    q("q-agent-10", "agent", "agent-s6", "实战：企业知识库 Agent", "multiple", "实战",
      "企业知识库 Agent 上线前需要重点关注哪些问题？",
      ["权限与数据隔离", "检索质量", "调用成本与延迟", "答案可追溯"], [0, 1, 2, 3],
      "企业场景需要同时考虑权限、检索效果、成本延迟以及答案来源的可追溯性。"),

    q("q-java-1", "java", "java-s1", "Java 语法基础", "judgment", "基础",
      "Java 中的 String 是不可变对象。",
      ["正确", "错误"], 0,
      "String 对象创建后不可修改，字符串拼接会产生新的 String 对象；需要频繁修改时应使用 StringBuilder。"),
    q("q-java-2", "java", "java-s1", "集合框架", "single", "基础",
      "下列哪个集合允许存储重复元素？",
      ["HashSet", "ArrayList", "TreeSet", "HashMap 的 key 集合"], 1,
      "ArrayList 允许重复元素；Set 系列和 Map 的 key 都不允许重复。"),
    q("q-java-3", "java", "java-s2", "异常、IO 与多线程基础", "multiple", "进阶",
      "以下哪些属于 Java 中创建线程的常见方式？",
      ["继承 Thread", "实现 Runnable", "使用线程池", "继承 Exception"], [0, 1, 2],
      "继承 Thread、实现 Runnable、使用线程池都是常见方式；继承 Exception 与线程无关。"),
    q("q-java-4", "java", "java-s2", "异常、IO 与多线程基础", "short", "进阶",
      "简述线程池的核心参数及其作用。",
      null, null,
      "线程池通过复用线程、控制并发与排队策略来提升资源利用率。",
      {
        reference: "核心参数包括核心线程数、最大线程数、空闲线程存活时间、任务队列、线程工厂和拒绝策略。核心线程数决定常驻线程，最大线程数决定并发上限，队列用于缓冲任务，拒绝策略决定任务过多时如何处理。",
        scorePoints: ["核心线程数", "最大线程数", "空闲存活时间", "任务队列", "拒绝策略"]
      }),
    q("q-java-5", "java", "java-s3", "Spring Boot 快速入门", "single", "进阶",
      "Spring Boot 中用于声明 REST 控制器的注解是？",
      ["@Service", "@RestController", "@Repository", "@ComponentScan"], 1,
      "@RestController 组合了 @Controller 与 @ResponseBody，用于声明返回 JSON 的 REST 控制器。"),
    q("q-java-6", "java", "java-s3", "HTTP 与 Java Web 基础", "multiple", "基础",
      "下列哪些是 HTTP 的常见请求方法？",
      ["GET", "POST", "PUT", "DELETE"], [0, 1, 2, 3],
      "GET、POST、PUT、DELETE 都是 HTTP 标准方法，分别对应查询、创建、更新、删除等语义。"),
    q("q-java-7", "java", "java-s4", "MyBatis / MyBatis-Plus", "single", "进阶",
      "MyBatis 中映射 SQL 语句的常见方式是？",
      ["XML Mapper 或注解", "JSP 标签", "CSS 选择器", "YAML 配置"], 0,
      "MyBatis 支持 XML Mapper 与注解两种方式编写 SQL 映射。"),
    q("q-java-8", "java", "java-s4", "Spring MVC 与 RESTful 接口", "short", "实战",
      "简述 Spring 中事务失效的常见原因。",
      null, null,
      "Spring 事务基于代理，代理未生效或异常处理不当都会导致事务失效。",
      {
        reference: "常见原因包括：方法不是 public、同类内部方法调用绕过代理、异常被捕获未抛出、异常类型不在回滚规则内、对象未被 Spring 管理、事务传播行为配置不当等。",
        scorePoints: ["方法非 public", "同类内部调用", "异常被捕获未抛出", "未被 Spring 代理"]
      }),
    q("q-java-9", "java", "java-s5", "Redis 入门与缓存实践", "judgment", "基础",
      "Redis 是一种关系型数据库。",
      ["正确", "错误"], 1,
      "Redis 是内存键值数据库，通常归类为 NoSQL，不提供关系型数据库的表、外键与完整事务语义。"),
    q("q-java-10", "java", "java-s5", "Redis 入门与缓存实践", "multiple", "进阶",
      "缓存常见问题包括哪些？",
      ["缓存穿透", "缓存击穿", "缓存雪崩", "缓存一致性"], [0, 1, 2, 3],
      "这四类都是缓存设计与运维中的典型问题，需要分别采用布隆过滤器、互斥锁、过期时间打散、更新策略等手段处理。")
  ];

  /* ---------- 面试题库（演示题） ---------- */
  const interviewQuestions = [
    {
      id: "i-ai-1", directionId: "ai", difficulty: "基础",
      question: "请做一个简单的自我介绍，重点说明你和 AI 应用开发相关的经历。",
      reference: "结构建议：教育 / 工作背景 → 与 AI 应用相关的项目或学习经历 → 掌握的技术栈（Python、FastAPI、RAG 等）→ 为什么想做 AI 应用开发。表达要具体，避免空泛形容词。",
      followUp: "你刚才提到的项目里，最有技术含量的一部分是什么？",
      followUpAnswer: "可以围绕检索链路、上下文控制、接口设计或效果评估展开，说明你的具体贡献。",
      scorePoints: ["背景清晰", "项目具体", "技术栈匹配", "表达有条理"]
    },
    {
      id: "i-ai-2", directionId: "ai", difficulty: "进阶",
      question: "你如何理解 RAG？在一个知识库问答项目里，你会怎样设计检索链路？",
      reference: "RAG 是检索增强生成：先检索外部知识，再把相关片段作为上下文交给大模型。链路设计应覆盖文档解析与切分、Embedding、向量库、召回与重排、上下文拼接、引用与评测。",
      followUp: "如果检索结果相关性不高，你会优先调整哪一层？为什么？",
      followUpAnswer: "可以从切分粒度、Embedding 模型、混合检索、重排模型、查询改写等角度分析，并说明取舍。",
      scorePoints: ["RAG 概念准确", "链路完整", "切分 / 向量化", "重排 / 评估"]
    },
    {
      id: "i-ai-3", directionId: "ai", difficulty: "基础",
      question: "FastAPI 和传统后端框架相比，你在项目里会怎么选型？",
      reference: "FastAPI 基于 Python 类型注解，自带数据校验与 OpenAPI 文档，异步性能好，适合 AI 应用与快速迭代；传统框架生态更成熟、团队熟悉度高。选型应结合团队技术栈、性能要求、生态与维护成本。",
      followUp: "如果团队没有 Python 经验，你还会坚持选 FastAPI 吗？",
      followUpAnswer: "应权衡学习成本与交付周期，可以先用团队熟悉的框架，把模型能力做成独立服务。",
      scorePoints: ["类型校验 / 文档", "异步与性能", "团队与生态", "选型有取舍"]
    },
    {
      id: "i-ai-4", directionId: "ai", difficulty: "进阶",
      question: "如果线上 AI 应用的响应延迟突然升高，你会如何排查？",
      reference: "先分层定位：前端与网络、API 网关、应用服务、模型调用、向量检索、数据库。查看监控与日志，区分是流量上涨、模型服务抖动、检索变慢还是下游依赖超时；再做限流、缓存、超时与降级。",
      followUp: "你会优先加缓存还是先扩容？判断依据是什么？",
      followUpAnswer: "先看瓶颈是否可缓存、命中率如何、扩容成本与恢复时间，再决定顺序。",
      scorePoints: ["分层排查", "监控与日志", "定位瓶颈", "限流 / 缓存 / 降级"]
    },
    {
      id: "i-ai-5", directionId: "ai", difficulty: "基础",
      question: "讲一个你做过的最有挑战的项目，你在其中承担了什么角色？",
      reference: "建议用 STAR 结构：背景与目标 → 你的职责 → 关键难点与方案 → 结果与复盘。重点说清楚“你做了什么”，而不是“团队做了什么”。",
      followUp: "如果重做一次，你会在哪个环节做得不一样？",
      followUpAnswer: "展示复盘能力：需求澄清、技术选型、测试策略、上线节奏等都可以。",
      scorePoints: ["背景与目标", "个人职责", "难点与方案", "结果与复盘"]
    },

    {
      id: "i-agent-1", directionId: "agent", difficulty: "基础",
      question: "请介绍你对 AI Agent 的理解，以及它和普通聊天机器人的区别。",
      reference: "Agent 能围绕目标进行规划、调用工具、观察结果并迭代，而聊天机器人主要是一问一答。Agent 的关键能力包括工具调用、记忆、状态管理与终止条件。",
      followUp: "在你看来，什么场景不适合用 Agent？",
      followUpAnswer: "规则明确、低延迟、强确定性或高风险场景，可能更适合传统程序或工作流。",
      scorePoints: ["目标与规划", "工具调用", "记忆 / 状态", "与聊天机器人区分"]
    },
    {
      id: "i-agent-2", directionId: "agent", difficulty: "进阶",
      question: "设计一个能查订单并处理退款的 Agent，你会如何划分工具和状态？",
      reference: "工具应职责单一：查订单、校验退款资格、发起退款、查询退款进度。状态包括用户身份、订单上下文、已调用工具、退款结果与异常。需要权限校验、幂等、人工介入与审计。",
      followUp: "退款这种高风险动作，你会让 Agent 直接执行吗？",
      followUpAnswer: "应设置确认、额度限制、人工审批与回滚机制，避免不可逆误操作。",
      scorePoints: ["工具职责单一", "状态设计", "权限与幂等", "高风险确认"]
    },
    {
      id: "i-agent-3", directionId: "agent", difficulty: "基础",
      question: "Function Calling 调用失败或返回异常时，你会怎么处理？",
      reference: "区分参数错误、权限错误、超时、下游异常与业务失败；做参数校验、重试与退避、错误信息回传模型、降级与兜底，并记录轨迹用于排查。",
      followUp: "重试几次比较合适？如何避免重复副作用？",
      followUpAnswer: "重试次数应有限并结合幂等键；对写操作要特别谨慎。",
      scorePoints: ["错误分类", "重试 / 退避", "错误回传", "幂等与兜底"]
    },
    {
      id: "i-agent-4", directionId: "agent", difficulty: "进阶",
      question: "如何评估一个 Agent 的效果？你会看哪些指标？",
      reference: "结果指标：任务完成率、答案正确率；过程指标：工具调用正确率、步骤数、失败率、延迟与成本；还需要有代表性的任务集、人工抽检与回归测试。",
      followUp: "如果任务完成率很高，但用户不满意，你会怎么分析？",
      followUpAnswer: "看答案质量、交互体验、澄清是否充分、是否存在“完成了但没解决”的情况。",
      scorePoints: ["任务完成率", "过程指标", "任务集", "回归与人工抽检"]
    },
    {
      id: "i-agent-5", directionId: "agent", difficulty: "基础",
      question: "讲一次你调试复杂 Agent 工作流时踩过的坑。",
      reference: "建议描述：现象 → 定位过程 → 根因 → 修复 → 预防。常见坑包括状态污染、工具返回格式不稳定、循环不终止、上下文过长、并发冲突等。",
      followUp: "你后来加了什么机制避免再次发生？",
      followUpAnswer: "可以谈日志与追踪、状态快照、超时与最大轮次、Schema 校验、回归用例。",
      scorePoints: ["现象描述", "定位过程", "根因分析", "预防机制"]
    },

    {
      id: "i-java-1", directionId: "java", difficulty: "基础",
      question: "请介绍你对 Java 后端开发的理解，以及你常用的技术栈。",
      reference: "可以围绕 Spring Boot、Spring MVC、MyBatis、MySQL、Redis、消息队列等展开，说明你负责过的模块与解决的问题，体现工程能力而不是只罗列名词。",
      followUp: "这些技术里，你最熟悉哪一个？举一个实际使用例子。",
      followUpAnswer: "选一个能讲深的技术点，说明场景、方案与结果。",
      scorePoints: ["技术栈完整", "项目经验", "职责清晰", "表达有条理"]
    },
    {
      id: "i-java-2", directionId: "java", difficulty: "进阶",
      question: "Spring Boot 自动配置的原理是什么？",
      reference: "Spring Boot 通过 @SpringBootApplication 开启自动配置，借助 spring.factories / AutoConfiguration.imports 加载配置类，再结合 @Conditional 系列注解按类路径、Bean、配置项等条件装配。",
      followUp: "如果两个自动配置类冲突，你会怎么排查？",
      followUpAnswer: "查看条件注解、排除自动配置、查看 Debug 报告与 Bean 定义来源。",
      scorePoints: ["@SpringBootApplication", "自动配置加载", "@Conditional", "冲突排查"]
    },
    {
      id: "i-java-3", directionId: "java", difficulty: "基础",
      question: "MySQL 索引失效的常见场景有哪些？",
      reference: "常见场景包括：对索引列使用函数或表达式、隐式类型转换、前导模糊匹配、OR 条件未全部命中索引、联合索引不满足最左前缀、数据区分度低等。",
      followUp: "你会怎么确认一条 SQL 到底有没有走索引？",
      followUpAnswer: "使用 EXPLAIN 查看执行计划，关注 type、key、rows、Extra 等字段。",
      scorePoints: ["函数 / 表达式", "隐式转换", "最左前缀", "EXPLAIN 验证"]
    },
    {
      id: "i-java-4", directionId: "java", difficulty: "进阶",
      question: "如何设计一个高并发场景下的缓存方案？",
      reference: "需要覆盖缓存选型、Key 设计、过期策略、更新与一致性、穿透 / 击穿 / 雪崩防护、热点 Key、降级与监控。根据一致性要求选择 Cache Aside、延迟双删或消息驱动更新。",
      followUp: "缓存和数据库不一致时，你会优先保证哪一边？为什么？",
      followUpAnswer: "取决于业务对一致性与可用性的要求，说明取舍与补偿机制。",
      scorePoints: ["缓存选型", "过期与更新", "穿透 / 击穿 / 雪崩", "一致性与监控"]
    },
    {
      id: "i-java-5", directionId: "java", difficulty: "基础",
      question: "讲一个你负责过的 Java 项目，重点说明你解决的技术难点。",
      reference: "用 STAR 结构描述项目背景、你的职责、难点、方案与结果。难点可以是性能、并发、数据一致性、线上故障排查等。",
      followUp: "这个方案上线后，效果如何量化？",
      followUpAnswer: "给出指标：响应时间、吞吐、错误率、成本或业务指标的变化。",
      scorePoints: ["项目背景", "个人职责", "技术难点", "结果量化"]
    }
  ];

  /* ---------- 看板数据 ---------- */
  const trendLabels = [];
  const trendValues = [128, 132, 126, 140, 138, 145, 150, 142, 155, 148, 160, 158, 165, 170, 162, 175, 168, 180, 176, 185, 178, 190, 186, 195, 188, 200, 192, 205, 198, 210];
  for (let i = 0; i < 30; i++) {
    const d = new Date(2026, 10, 4 + i);
    trendLabels.push(`${d.getMonth() + 1}/${d.getDate()}`);
  }
  const trend = trendLabels.map((label, i) => ({ label, value: trendValues[i] }));

  const dashboard = {
    trend,
    kpis: [
      { label: "注册学员", value: "1,024", delta: "+8.2%", dir: "up", spark: [760, 790, 810, 840, 860, 890, 905, 930, 950, 975, 992, 1024] },
      { label: "日活跃学员", value: "186", delta: "+3.1%", dir: "up", spark: [142, 150, 148, 160, 155, 168, 172, 166, 178, 182, 180, 186] },
      { label: "模考及格率", value: "72.4%", delta: "+2.3pp", dir: "up", spark: [64, 66, 65, 68, 69, 68, 70, 71, 70, 72, 71, 72.4] },
      { label: "面试平均分", value: "78.6", delta: "+1.4", dir: "up", spark: [72, 74, 73, 75, 76, 75, 77, 77, 78, 78, 79, 78.6] }
    ],
    directionProgress: [
      { name: "AI 全栈开发", value: 68 },
      { name: "Agent 开发", value: 54 },
      { name: "Java 开发", value: 73 }
    ],
    interviewAbilities: [
      { name: "基础知识", value: 82 },
      { name: "项目经验", value: 74 },
      { name: "表达逻辑", value: 79 }
    ],
    questionDistribution: [
      { name: "判断", value: 20, color: "var(--series-1)" },
      { name: "单选", value: 40, color: "var(--series-2)" },
      { name: "多选", value: 20, color: "var(--series-3)" },
      { name: "简答", value: 20, color: "var(--series-4)" }
    ],
    recentActivity: [
      { icon: "user", title: "陈同学 完成注册", sub: "来源：公网开放注册", time: "2 分钟前" },
      { icon: "check", title: "李同学 标记学完《FastAPI 快速入门》", sub: "方向：AI 全栈开发 / 阶段 3", time: "8 分钟前" },
      { icon: "clipboard", title: "王同学 完成模拟考试", sub: "阶段：Java 基础 · 得分 82", time: "21 分钟前" },
      { icon: "mic", title: "赵同学 完成 AI 面试", sub: "方向：Agent 开发 · 总分 81", time: "36 分钟前" },
      { icon: "upload", title: "内容运营 导入 24 道刷题", sub: "课程：MySQL 基础与 SQL 查询", time: "1 小时前" }
    ]
  };

  /* ---------- 后台演示数据 ---------- */
  const students = [
    { id: "s1", name: "林晓", account: "138****2043", join: "2026-10-12", active: "今天 09:42", status: "正常", direction: "AI 全栈开发", progress: 72 },
    { id: "s2", name: "陈默", account: "chen***@qq.com", join: "2026-10-18", active: "今天 08:15", status: "正常", direction: "Agent 开发", progress: 45 },
    { id: "s3", name: "王一凡", account: "139****8871", join: "2026-11-02", active: "昨天 21:30", status: "正常", direction: "Java 开发", progress: 63 },
    { id: "s4", name: "赵小满", account: "zhao***@163.com", join: "2026-11-05", active: "昨天 19:12", status: "正常", direction: "AI 全栈开发", progress: 38 },
    { id: "s5", name: "周子航", account: "137****5510", join: "2026-11-09", active: "3 天前", status: "禁用", direction: "Java 开发", progress: 12 },
    { id: "s6", name: "孙悦", account: "sun***@qq.com", join: "2026-11-12", active: "今天 10:05", status: "正常", direction: "Agent 开发", progress: 56 },
    { id: "s7", name: "李想", account: "136****3328", join: "2026-11-16", active: "昨天 14:22", status: "正常", direction: "AI 全栈开发", progress: 81 },
    { id: "s8", name: "吴桐", account: "wu***@outlook.com", join: "2026-11-20", active: "2 天前", status: "正常", direction: "Java 开发", progress: 29 },
    { id: "s9", name: "郑可", account: "135****9012", join: "2026-11-23", active: "今天 07:55", status: "正常", direction: "Agent 开发", progress: 18 },
    { id: "s10", name: "冯雨", account: "feng***@qq.com", join: "2026-11-27", active: "昨天 16:40", status: "已注销", direction: "AI 全栈开发", progress: 7 },
    { id: "s11", name: "何川", account: "133****7684", join: "2026-11-29", active: "今天 11:12", status: "正常", direction: "Java 开发", progress: 22 },
    { id: "s12", name: "许星", account: "xu***@163.com", join: "2026-12-01", active: "今天 09:01", status: "正常", direction: "Agent 开发", progress: 9 }
  ];

  const adminUsers = [
    { id: "u1", name: "超级管理员", account: "admin", role: "超级管理员", status: "正常", last: "今天 11:20" },
    { id: "u2", name: "内容运营 · 阿岚", account: "alan", role: "内容运营", status: "正常", last: "今天 10:48" },
    { id: "u3", name: "内容运营 · 小柯", account: "keke", role: "内容运营", status: "正常", last: "昨天 18:20" },
    { id: "u4", name: "客服 · 小夏", account: "xiaxia", role: "客服", status: "正常", last: "今天 09:30" },
    { id: "u5", name: "客服 · 老周", account: "laozhou", role: "客服", status: "停用", last: "2026-11-28" }
  ];

  const operationLogs = [
    { id: "l1", time: "2026-12-03 11:12", user: "超级管理员", action: "登录后台", target: "—", ip: "10.0.3.12" },
    { id: "l2", time: "2026-12-03 10:48", user: "内容运营 · 阿岚", action: "提交审核", target: "课程《Docker 入门》", ip: "10.0.3.18" },
    { id: "l3", time: "2026-12-03 10:22", user: "超级管理员", action: "审核通过", target: "课程《FastAPI 快速入门》", ip: "10.0.3.12" },
    { id: "l4", time: "2026-12-03 09:55", user: "客服 · 小夏", action: "重置密码", target: "学员 陈默", ip: "10.0.3.21" },
    { id: "l5", time: "2026-12-03 09:30", user: "客服 · 小夏", action: "登录后台", target: "—", ip: "10.0.3.21" },
    { id: "l6", time: "2026-12-02 18:20", user: "内容运营 · 小柯", action: "导入题目", target: "刷题题库 · 24 条", ip: "10.0.3.16" },
    { id: "l7", time: "2026-12-02 17:02", user: "超级管理员", action: "下架内容", target: "课程《实战：高并发场景实践》", ip: "10.0.3.12" },
    { id: "l8", time: "2026-12-02 15:41", user: "内容运营 · 阿岚", action: "编辑内容", target: "阶段《Web 前端基础》", ip: "10.0.3.18" }
  ];

  const roles = [
    { name: "超级管理员", desc: "后台全部功能；内容与题目审核；学员禁用 / 启用；系统管理", users: 1 },
    { name: "内容运营", desc: "方向 / 阶段 / 课程、刷题题库、面试题库的维护与提交审核", users: 2 },
    { name: "客服", desc: "查看学员信息与记录、重置密码", users: 2 }
  ];

  /* ---------- 推荐课程 ---------- */
  const recommendedIds = ["ai-s1-c1", "ai-s3-c1", "agent-s3-c1", "java-s4-c1"];

  /* ---------- 工具函数 ---------- */
  const byId = (arr, id) => arr.find((x) => x.id === id);
  const findDirection = (id) => directions.find((d) => d.id === id);
  const findStage = (id) => allStages.find((s) => s.id === id);
  const findCourse = (id) => allCourses.find((c) => c.id === id);
  const findQuestion = (id) => questions.find((x) => x.id === id);
  const findInterviewQuestion = (id) => interviewQuestions.find((x) => x.id === id);

  return {
    directions, allStages, allCourses, requiredCourses,
    questions, interviewQuestions, dashboard,
    students, adminUsers, operationLogs, roles,
    recommendedIds,
    byId, findDirection, findStage, findCourse, findQuestion, findInterviewQuestion,
    courseMeta
  };
})();