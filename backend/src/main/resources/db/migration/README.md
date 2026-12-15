# 数据库迁移

初始 DDL 由 `scripts/sql/schema.sql` 在开发环境数据卷首次创建时执行。

后续所有结构变更使用 Flyway，文件命名 `V{版本}__{说明}.sql`，例如：

```text
V2__add_practice_session_index.sql
```

- 已执行的迁移不得修改，只能新增。
- 生产应用账号不应拥有 DDL 权限；迁移由发布流程使用独立账号执行。
- 开发环境已开启 `baseline-on-migrate`，基线版本为 1，因此不会重复执行初始 schema。