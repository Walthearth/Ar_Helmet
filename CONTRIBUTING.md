# 两人协作指南

共同仓库是 [Walthearth/Ar_Helmet](https://github.com/Walthearth/Ar_Helmet)。双方使用各自的 GitHub 账号、各自的克隆和本地测试数据。运行环境见 [README](README.md#首次部署)。

## 第一次接手

1. 仓库所有者在 [协作者设置](https://github.com/Walthearth/Ar_Helmet/settings/access) 中邀请对方。对方接受邀请后，使用自己的账号登录 Git。
2. 仅在本机尚无工作副本时克隆。已有副本的开发者直接在仓库根目录执行第 3 步。

```powershell
git clone https://github.com/Walthearth/Ar_Helmet.git C:\Ar_Helmet
Set-Location C:\Ar_Helmet
```

3. 确认仓库地址和目标分支。下例负责网页，眼镜或后端开发者替换分支名。第一次切换时 Git 会根据同名远程分支创建本地分支。

```powershell
git remote -v
git fetch origin
git branch -a
git switch dev-web
git pull --ff-only
git merge origin/main
```

4. 网页开发在 `eyes-check-web` 下执行 `npm ci`，按需将 `.env.development.local.example` 复制为 `.env.development.local`。Android Studio 打开 `h4000-app`，后端 IDE 打开 `train_operate/pom.xml`。在仓库根目录执行 Git 命令。旧的部署目录和单独的网页仓库不会自动同步。

## 分支和职责

| 分支 | 主要目录 | 提交前验证 |
| --- | --- | --- |
| `main` | 双方可演示的共同版本 | 约定通过 PR 合入，由另一人检查 |
| `dev-android` | `h4000-app/` | 构建 APK，在 H4000 核对改动涉及的操作 |
| `dev-web` | `eyes-check-web/` | 执行 `npm run build`，用浏览器走完改动流程 |
| `dev-backend` | `train_operate/`、`db_schema/` | 打包并验证相关接口。更改表结构时额外验证新库和旧库 |

这三个开发分支是长期分支。开始前在 Issue 中写下负责人、要改的页面或接口及验收条件。一个人同时承担网页和后端时，先提交、切换分支后再改另一个模块。如果两个人同时开发同一个模块，各自从最新 `main` 创建独立短分支，例如 `fix/call-popup`，分别提 PR。

## 日常示例

在 `dev-web` 上完成一项修改后，从仓库根目录运行以下命令。把示例文件名替换成实际改动。

```powershell
git status -sb
git diff
npm --prefix eyes-check-web run build
git add -- eyes-check-web/src/views/DeviceList.vue
git diff --cached --check
git diff --cached
git commit -m "修正网页来电弹窗的图标位置"
git push -u origin dev-web
```

在 [Pull requests](https://github.com/Walthearth/Ar_Helmet/pulls) 建立 PR，目标选 `main`，来源选自己的开发分支。按模板填验证结果，请另一人检查变更。长期分支建议选 **Create a merge commit**，合并后保留开发分支。约定由两人执行，未配置强制审核规则。

下一次开始前确保工作区干净，再更新自己的分支。

```powershell
git switch dev-web
git pull --ff-only
git fetch origin
git merge origin/main
```

出现冲突时用 `git status` 找到文件，双方确认要保留的内容。编辑并测试后逐个 `git add`，再 `git commit`、`git push`。想取消本次未完成的合并时执行 `git merge --abort`。如果 `git pull --ff-only` 提示分叉，先核对各自的提交，避免强制推送。

## 接口与数据库协作

- 修改接口前，先在 Issue 中写清 URL、请求方法、字段、返回值、旧客户端兼容方式。先合并兼容旧版本的服务端，再更新网页与眼镜端。通话改动要一起核对 WebSocket 消息和两端画面。
- 每人使用独立的本机 MySQL 和 Redis。联调时双方客户端连接同一个测试后端。业务数据、密钥、数据库备份、Redis 快照和真实照片留在授权环境。
- 新库只执行 [完整初始化](db_schema/init-local.sql)。原七表库按 [迁移说明](db_schema/README.md) 升级。以后新增变更在同一个 PR 中更新初始化脚本、编号迁移、实体、Mapper、接口及测试说明。
- 不提交 `.env.local`、签名文件和生成的构建包。已跟踪的 `.env` 模板即使被忽略规则匹配仍会记录修改，提交前必须核对暂存区。不要把凭据放入网页的 `VITE_*` 变量。
- 交付时在 PR 中记录本次构建所用的依赖来源和版本。缺少历史依赖时先与维护者核对授权来源，避免把带现场配置的旧部署包发给其他人。
