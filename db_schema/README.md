# MySQL 8 开发库

这里维护与当前后端对应的建表脚本。字段根据 Java 实体和 Mapper XML 整理，表的约束、默认值及索引为开发环境设计。实际部署前请与目标库比较。目录内 `train_operate/` 是早期参考副本，运行时映射以 [后端资源目录](../train_operate/src/main/resources/mapper/) 为准。

## 选择一条路径

在仓库根目录用 PowerShell 执行。以下命令的 MySQL 账号需有相应建表权限，使用交互式密码输入。

**全新本机实例**。先检查 `train_control_restored` 确实为空。脚本显式创建并选择这个库，命令行指定其他库名不会改变脚本内的 `USE`。

```powershell
mysql --host=127.0.0.1 --user=root --password --execute="source db_schema/init-local.sql"
```

**已有七张表的开发库**。先备份并确认库名，下例使用 `train_control_restored`。旧版初始化创建的库可能叫 `train_control`，此时应将命令中的库名换成实际名称，后端连接地址也应一致。迁移脚本不切换数据库。

```powershell
mysql --host=127.0.0.1 --user=root --password --database=train_control_restored --execute="source db_schema/migrations/001_guides_and_meetings.sql"
```

两个入口都不删除旧表、不覆盖已有行，也不会修复同名表的缺列。已有完整恢复库请先对照结构，避免无关变更。建表后由本机管理员配置应用账号权限和测试账号。数据库不含现场数据。

## 检查

```sql
SELECT DATABASE();
SELECT table_name, COUNT(*) AS columns_count
FROM information_schema.columns
WHERE table_schema = DATABASE() AND table_name LIKE 'tb!_%' ESCAPE '!'
GROUP BY table_name ORDER BY table_name;
```

初版开发库预期共 11 张表、119 列。升级 001 新建集中检修、故障指导、会议和会议成员四张表。会议成员的 XML 用 `meeting_id`，Java 实体用 `meetingNo`，现保留 `meeting_id` 与 `meeting_no`，两列没有自动同步。历史代码对会议编号使用的 Java 类型也有差异，修改会议功能时要核对实际查询。

## 后续迁移

后续脚本使用 `002_描述.sql` 等递增编号。合并前检查编号冲突。分别测试从空库初始化、从上个版本升级、保留旧记录及必要的回退。MySQL 建表操作不能依靠普通事务撤销，回退优先恢复测试前的备份，保留新产生的业务记录。禁止把真实导出数据写入迁移脚本。
