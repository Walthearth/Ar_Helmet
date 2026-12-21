# AR Helmet · 列控巡检与远程协作系统

现场人员戴上 **Goolton H4000**，按步骤完成列控设备巡检，记录正常或异常、照片和语音备注。需要协助时，现场人员可以呼叫网页端专家。专家能在实时画面上标注，管理人员能在网页端复核记录、查看统计并导出 Excel。

部署示例使用 Windows、PowerShell 和本地 MySQL 8。眼镜端操作仅针对 H4000。参与开发请先阅读 [两人协作指南](CONTRIBUTING.md)。

| 想做什么 | 从哪里开始 |
| --- | --- |
| 演示一次完整巡检 | [演示流程](#演示流程) · [巡检与取证](#巡检与取证) |
| 在新电脑上运行 | [首次部署](#首次部署) · [运行配置](#运行配置) |
| 接手某个功能 | [源码地图](#源码地图) · [账号与会话](#账号与会话) · [网页管理](#网页管理) |
| 调整语音、识别或远程通话 | [语音与按键](#语音与按键) · [图像识别](#图像识别) · [远程协作](#远程协作) |
| 增加题目、查数据、定位故障 | [修改巡检题](#修改巡检题) · [数据与接口](#数据与接口) · [排查与验收](#排查与验收) |

> **首次接手请先看这里**
>
> 仓库提供源码、模型和 11 张开发表的结构。数据库账号、业务数据、照片、密钥、Nginx 和 Redis 程序需要单独准备。新库默认使用 `train_control_restored`。已有七表开发库请先看 [增量迁移说明](db_schema/README.md)，不要直接在现有库上重复初始化。

## 演示流程

准备一台运行网页与后端的电脑、一副 H4000、两个不同的测试账号，以及水瓶或手机。用演示库完成操作，避免产生真实业务记录。

1. **建立连接**。电脑打开 [网页端](http://localhost:5173/)，管理员登录后进入「远程协助」。眼镜登录现场账号，在首页确认用户名和权限。
2. **开始巡检**。进入「列控巡检」，从机柜检修第一题开始。选择「正常」，切到下一题，选一次「异常」以便后续复核。
3. **演示识别**。先按 [九点标定指南](h4000-app/README.md#h4000-实景标定) 完成标定，再按「识别」，让同距离的水瓶或手机进入视野，观察实景框与右侧题目。关闭识别后再演示语音「下一步」「上一步」。
4. **留存证据**。打开相机，拍照并确认，等待上传成功。再打开语音备注，确认识别文字。每组提交前核对本组照片与备注。
5. **发起协作**。从巡检页进入通话，选择在线网页账号。网页接听后画一个箭头，确认眼镜端能看到标注。挂断后返回巡检。
6. **完成并复核**。逐组预览、确认，完成全部 5 组 27 题。最后一组确认提交后，先在眼镜端查「巡检记录」，再到网页端按用户和时间查详情，核对异常、照片并导出 Excel。

只演示前两组时可展示输入与识别。完整记录查询从最后一组开始，演示数据回看时应准备一条已完成的记录。

## 系统架构

```mermaid
flowchart LR
  H["H4000 · Android"] -->|HTTP / WebSocket| J["Spring Boot · 8706 /api"]
  W["网页 · Vue 3"] --> N["Nginx · 5173"]
  N -->|HTTP / WebSocket| J
  H <-->|WebRTC 音视频| W
  J --> M[("MySQL · 业务记录")]
  J --> R[("Redis · 登录会话")]
  J --> F["本机目录 · 照片"]
  J --> L["模型服务 · AI 问答"]
  H --> A["Android ONNX · 巡检识别"]
  W --> B["浏览器 Worker · 通话识别"]
```

- **业务请求**由网页的 Axios 或眼镜的 Retrofit 发给 Java 后端。后端通过 Service、MyBatis-Plus 和 Mapper XML 访问数据库。两个客户端都不需要 MySQL 账号。
- **音视频**通过 WebRTC 传输。WebSocket 用于上线、呼叫、协商连接、同步标注和挂断。能看见在线用户只说明信令已连通。
- **目标检测**分别在眼镜和浏览器运行。**文字问答**由后端调用模型服务。两种 AI 功能有独立的依赖和故障排查方法。

## 源码地图

下文所说的 Android 类、网页文件和后端类，分别以表中相应源码目录为起点。点击目录可直接浏览。

| 目录或文件 | 职责 | 首先阅读 |
| --- | --- | --- |
| [H4000 源码](h4000-app/app/src/main/java/com/example/eyeandroidproject/) | 登录、首页、巡检、语音、相机、通话、指导书 | `LoginActivity.java`、`HomeActivity.java`、`PatroExamine/CheckActivityBase.java` |
| [Android 资源](h4000-app/app/src/main/res/) | 布局、按钮状态、文字、图标 | `layout/`、`drawable/`、`values/strings.xml` |
| [网页源码](eyes-check-web/src/) | Vue 3、TypeScript、Pinia、Ant Design Vue、ECharts | `main.ts`、`router/index.ts`、`components/HeaderNav.vue`、`views/` |
| [Java 源码](train_operate/src/main/java/com/example/train_operate/) | Spring Boot API、会话、业务、信令 | `TrainOperateApplication.java`、`controller/`、`service/impl/`、`entity/`、`mapper/` |
| [后端资源](train_operate/src/main/resources/) | 配置、运行时 SQL | `application*.yml`、`mapper/*.xml` |
| [数据库参考](db_schema/) | 推断的建表脚本和部分实体、Mapper 副本 | `init-local.sql`。实际运行的 SQL 请修改上面的后端资源目录 |
| [部署配置](nginx/conf/nginx.conf) | 单页应用回退、API 转发、WebSocket 升级 | `location /`、`location /api/` |

当前功能入口以 [AndroidManifest.xml](h4000-app/app/src/main/AndroidManifest.xml)、[HomeActivity](h4000-app/app/src/main/java/com/example/eyeandroidproject/HomeActivity.java) 和 [网页路由表](eyes-check-web/src/router/index.ts) 为准。首页的 `ctcs_nav` 实际打开远程协作。工程中还保留 `EscapeNavActivity`、`IndoorMapActivity`、`ArNavigationActivity`、`model/IndoorMapGraph` 和 `ui/ArPathOverlayView` 等导航代码，未列入当前四个首页入口。网页的 `/about`、`/user/mine` 是占位页，`/admin/test` 是测试页。

## 首次部署

### 1. 准备工具

| 部分 | 开发环境 | 检查方式 |
| --- | --- | --- |
| 后端 | JDK 17、Maven、Spring Boot 3.2.0 | `java -version`、`mvn -version`，两者都应指向 JDK 17 |
| 数据 | MySQL 8、Redis | `mysql --version`、`redis-cli ping`，后者预期返回 `PONG` |
| 网页 | 建议 Node.js 22 和 npm，Vite 6 | `node -v`、`npm -v` |
| H4000 | Android Studio、SDK Platform 36、Platform Tools、Gradle Wrapper 8.13 | `adb devices -l`，确认目标型号与授权状态 |
| 本地部署 | Windows 版 Nginx，开发时可以单独运行 Vite | 两者默认都使用 TCP 5173，同一时间选一个 |

```powershell
git clone https://github.com/Walthearth/Ar_Helmet.git
Set-Location .\Ar_Helmet
```

以下每个独立终端都从仓库根目录开始。首次构建会下载 Maven、npm 和 Gradle 依赖。离线环境应提前准备依赖缓存。

### 2. 准备数据库和账号

**已有恢复库**时，先连接本机 MySQL，在 MySQL 客户端执行下面的只读检查。应用默认库为 `train_control_restored`，连接用户为 `train_app`。

```powershell
mysql --host=127.0.0.1 --port=3306 --user=train_app --password train_control_restored
```

```sql
SELECT DATABASE();
SHOW TABLES;
SELECT identity, COUNT(*) AS active_accounts
FROM tb_user WHERE is_delete = 0 GROUP BY identity;
```

**只有源码**时，先检查 [init-local.sql](db_schema/init-local.sql)。它会显式创建并选择 `train_control_restored`。仅在独立的空白开发环境中执行以下命令。

```powershell
mysql --host=127.0.0.1 --user=root --password --execute="source db_schema/init-local.sql"
```

脚本不创建 MySQL 应用用户、不授权、不插入业务账号。由数据库管理员为实际应用账号配置目标库访问权限。已有旧版 `train_control` 库时，先核对实际库名，按照 [迁移说明](db_schema/README.md) 升级，并在后端启动前设置对应的 `SPRING_DATASOURCE_URL`。需要演示完整功能时，优先使用经授权的脱敏恢复库及配套图片目录。

首次登录需要已有的网页管理员和现场账号。网页登录要求 `identity = 1`。空库由维护人员通过受控初始化流程创建首个管理员，密码存储格式参见 `CommunityUtil.encryptWithSalt` 和 `UserServiceImpl.register`，不要直接写入明文密码。随后可在网页「用户管理」中添加现场用户。仓库未提供默认口令。

### 3. 启动 Java 后端

后端使用 JDK 17。构建依赖含历史版本的 `group.springframework.ai`，新电脑首次打包若无法下载，请向维护者确认可用的依赖仓库或经授权的本地缓存，不要直接替换为名称相近但接口不同的库。

先启动 MySQL、Redis，确认本机能访问这两个服务。在当前进程或 IDE 的运行配置中提供 [运行配置](#运行配置)里的变量。下例通过遮罩输入给当前终端赋值，避免把真实值写进命令历史。已有变量时跳过对应赋值。

```powershell
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:SPRING_DATASOURCE_USERNAME = 'train_app'
$env:SPRING_DATASOURCE_PASSWORD = (Get-Credential -UserName $env:SPRING_DATASOURCE_USERNAME -Message 'MySQL').GetNetworkCredential().Password
$env:JWT_SECRET = (Get-Credential -UserName 'JWT' -Message '输入本环境固定的签名密钥').GetNetworkCredential().Password
Set-Location .\train_operate
mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw '后端打包失败，请检查 Maven 输出' }
java -jar .\target\train_operate-0.0.1-SNAPSHOT.jar
```

看到 `Started TrainOperateApplication` 后，在另一窗口访问 [OpenAPI JSON](http://localhost:8706/api/v3/api-docs)。这一步验证服务及接口描述可用，数据库和 Redis 仍需通过实际登录验证。也可在 IDE 中直接运行 `TrainOperateApplication.main`。

如果启动时提示 OpenAI 模型配置缺失，请核对 `SPRING_AI_OPENAI_API_KEY` 以及服务地址。`AiChatConfig` 直接依赖 `OpenAiChatModel`，即使不打开问答页，也应检查该 Bean 是否完成初始化。

### 4. 启动网页

```powershell
Set-Location .\eyes-check-web
npm ci
# 首次在本机联调通话时可使用模板。已有文件时保留个人设置。
if (!(Test-Path .env.development.local)) { Copy-Item .env.development.local.example .env.development.local }
npm run dev
```

在 [本机网页](http://localhost:5173/) 打开首页。开发代理转发 `/api` 到 `http://localhost:8706`。两份 Vite 配置中都没有显式开启 WebSocket 代理。开发联调通话时，可在网页目录的 `.env.development.local` 中将两条信令地址直接指向后端，再重启 Vite。

```dotenv
VITE_BASE_URL=/api
VITE_STREAM_API_BASE_URL=/api
VITE_CHAT_URL=ws://localhost:8706/api/ws/signaling
VITE_VIDEO_URL=ws://localhost:8706/api/ws/signaling
```

网页在另一台电脑访问时，将信令地址里的 `localhost` 改为**浏览器可以访问的服务器地址**。Nginx 部署可用同一主机的 5173 端口代理信令。HTTPS 页面应配套 WSS。修改生产环境变量后需要重新构建。

### 5. 安装到 H4000

使用 Android Studio 打开 [h4000-app](h4000-app/)，配置 Android SDK，并在构建前配置百度语音参数。`compileSdk` 和 `targetSdk` 为 36，`minSdk` 为 24，打包 ARM 32 位和 64 位原生库。

```powershell
Set-Location .\h4000-app
.\gradlew.bat :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'APK 构建失败' }
adb devices -l
$serial = Read-Host '输入上面 H4000 对应的序列号'
adb -s $serial shell getprop ro.product.model
```

仅当返回型号确认为 H4000 时继续。保留同一个 PowerShell 窗口。

```powershell
adb -s $serial install -r .\app\build\outputs\apk\debug\app-debug.apk
adb -s $serial shell am start -n com.example.eyeandroidproject/.LoginActivity
```

按系统提示授予相机、麦克风权限。覆盖安装要求签名兼容。若签名不一致，先核对原签名及待保留的数据，避免直接卸载丢失本地内容。

### 6. 使用 Windows 部署脚本

| 入口 | 行为 | 使用条件 |
| --- | --- | --- |
| [start-all.bat](start-all.bat) | 构建网页、部署到 `nginx/html/eyes`，启动 Nginx、检查 Redis，校验数据库并启动 Java | 已执行 `npm ci`，本机 MySQL 已启动，脚本固定选择 `train_control_restored` |
| [start-backend-local.ps1](start-backend-local.ps1) | 单独校验数据库、重启本地 JAR，提示输入凭据 | 可用 `-Database`、`-MysqlClient` 指定库和 mysql.exe 路径 |
| [stop-all.bat](stop-all.bat) | 停止匹配的后端、旧检测进程、Redis、Nginx | **会按进程名强制停止 Redis**，共享环境应分别停止本项目服务。MySQL 独立管理 |

使用脚本前准备 `nginx/nginx.exe`、`Redis/redis-server.exe`（或已监听 6379 的 Redis）及 `backend-local/train_operate-0.0.1-SNAPSHOT.jar`。先停止正在使用旧 JAR 的本项目进程，再从根目录复制新包。使用上文已配置后端环境变量的终端运行。

```powershell
New-Item -ItemType Directory -Path .\backend-local -Force | Out-Null
Copy-Item .\train_operate\target\train_operate-0.0.1-SNAPSHOT.jar .\backend-local\
.\start-all.bat
```

脚本读取 `SPRING_DATASOURCE_USERNAME` 和 `SPRING_DATASOURCE_PASSWORD`，缺失时提示输入。启动日志位于 `logs/`。Nginx 运行后应检查首页、刷新二级路由、图片访问和 WebSocket 升级。当前巡检本地识别不依赖旧版 Python 检测脚本。

## 运行配置

[application.yml](train_operate/src/main/resources/application.yml) 默认启用 `pro`，根目录的本地启动流程使用 `dev`。分别核对 [开发配置](train_operate/src/main/resources/application-dev.yml) 和 [生产配置](train_operate/src/main/resources/application-pro.yml)。切换配置名不会自动切换数据库，最终连接由生效的 URL 决定。

| 位置 | 配置项 | 用途与修改方式 |
| --- | --- | --- |
| 后端进程 | `JWT_SECRET` | `JwtUtil` 通过 `System.getenv` 读取，空值会抛出异常。为同一环境保存稳定的签名密钥 |
| 后端进程 | `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` | 默认地址为 `127.0.0.1:3306/train_control_restored`。根目录脚本会组装本地 URL，换库时检查脚本参数 |
| 后端进程 | `SPRING_DATA_REDIS_HOST`、`SPRING_DATA_REDIS_PORT`、`SPRING_DATA_REDIS_PASSWORD` | 默认 `127.0.0.1:6379`，保存登录会话 |
| 后端进程 | `SPRING_AI_OPENAI_BASE_URL`、`SPRING_AI_OPENAI_API_KEY` | Spring AI 的兼容接口。仓库配置为 `https://api.deepseek.com` 和 `deepseek-r1`，使用前按实际服务核对模型名，修改 `spring.ai.openai.chat.options.model` |
| 网页目录 | `.env.development.local`、`.env.production.local` | HTTP、流式问答、设备列表信令和视频信令四项地址。浏览器可读取打包后的 `VITE_*` 值，模型服务密钥放后端 |
| H4000 构建环境 | `BAIDU_ASR_APP_ID`、`BAIDU_ASR_API_KEY`、`BAIDU_ASR_SECRET_KEY` | 放在用户目录的 `.gradle/gradle.properties` 或环境变量中。由 [app/build.gradle.kts](h4000-app/app/build.gradle.kts) 写入 BuildConfig 和 Manifest，修改后重建 APK |
| 扩展集成 | `ALIYUN_OSS_FILE_*`、`YUNWU_*`、`YUNXIN_*` | 对应 OSS、云屋和云信的预留或历史功能。当前本地照片和 WebRTC 主流程无需用这些配置替代本地服务 |

### 网络与设备发现

| 端口 | 谁连接谁 | 如何修改 |
| --- | --- | --- |
| TCP 5173 | 浏览器 → Vite 或 Nginx | 对照 `vite.config.js`、`vite.config.ts`、Nginx 的 `listen`、网页信令地址与后端 `CorsConfig` |
| TCP 8706 | 眼镜、网页代理 → Java | 改 `server.port` 后同步调整代理、脚本端口检查、直连信令和眼镜默认回退地址 |
| UDP 9898 | Java → 同一局域网内的眼镜 | 发送见 `config/UdpBroadcastConfig.java`，接收见 `MainApplication.java`、`Utils/UdpBroadcastReceiver.java` |
| TCP 3306 / 6379 | Java → MySQL / Redis | 本机运行时保留回环地址，眼镜不需要直接连接这两个端口 |

后端约每 5 秒广播一次 `EYE_SERVER|地址|端口`。眼镜通过 [ServerAddressStore](h4000-app/app/src/main/java/com/example/eyeandroidproject/Utils/ServerAddressStore.java) 检查可达性并缓存地址。`API/RetrofitClient.java` 根据当前地址创建 HTTP 客户端，`getWsUrl()` 拼出信令地址。

换电脑后先看日志中实际使用的 IP。多网卡环境检查广播是否选对网卡，访客 Wi-Fi 还要检查设备隔离。若现场不允许广播，可调整默认地址及缓存更新逻辑。已有缓存时，仅改 `DEFAULT_SERVER_IP` 可能不生效。

## 账号与会话

| 入口 | 现有实现 | 修改位置 |
| --- | --- | --- |
| H4000 登录 | 启动入口是 `LoginActivity`。登录发送 `userName`、`password`、`deviceType=ANDROID`，由 `UserInfoManager` 保存会话，`SplashActivity` 选择后续页面 | 登录界面改 `activity_login.xml`，本地状态改 `Manager/UserInfoManager.java` |
| H4000 首页 | `HomeActivity` 显示用户名和权限，管理四个入口、焦点和退出登录 | 改 `activity_home.xml`、`values/strings.xml` 和首页按键顺序。权限 0 显示普通用户，1 显示管理员 |
| 网页登录 | `/user/login` 发送 `deviceType=WEB`，当前登录页检查业务码 200 及 `identity === 1` | 改 `views/LoginView.vue`、`stores/authStore.ts`、`router/index.ts`，同步核对后端权限控制 |
| 用户维护 | `/admin/user-manager` 提供用户列表、新增、修改、删除、改密 | 改 `views/admin/UserManager.vue`、`components/AddUser.vue`、`UpdateUser.vue` 及 `UserController`、`UserServiceImpl` |
| 注册 | 登录页的注册入口提示暂未开放。独立 `RegisterView.vue` 使用旧字段和旧成功码 | 开放前对齐 `userName`、`password` 与业务码 200。服务端应限定可注册的角色 |

**一次登录请求怎样生效**

1. `POST /api/user/login` 进入 `UserServiceImpl.login`，查询 `tb_user` 中未删除的账号，调用 `CommunityUtil.verifyPassword` 校验。
2. `JwtUtil` 创建令牌。服务把用户信息写入 Redis 的 `login:token:<令牌>`。客户端后续请求把令牌原值放入 `Authorization`。
3. `RefreshTokenInterceptor` 根据 Redis 记录恢复 `UserHolder` 并续期。`LoginInterceptor` 对受保护请求检查当前用户，失效时返回 JSON 业务码 `202`。登出时后端删除对应 Redis 键。
4. JWT 中的过期时间设为 7 小时，Redis 初始及续期时间为 5 小时。当前拦截器按 Redis 记录恢复用户。修改会话策略时需一起检查 `JwtUtil`、`ReidsConstants`、两个拦截器和客户端失效处理。

后端 `RegexPatterns` 要求账号为 4–8 位英文字母或数字，密码为 6 位数字。网页登录表单还要求账号至少 5 位。联调用账号可取两者交集。调整规则时同步改登录、添加用户、修改密码以及两个客户端的校验提示。

## 巡检与取证

H4000 首页「列控巡检」打开 [CheckActivityBase.java](h4000-app/app/src/main/java/com/example/eyeandroidproject/PatroExamine/CheckActivityBase.java)。题目在 `loadQuestionData()` 中定义。每组第一项是标题，其余为题目。界面按组展开为连续的 27 题，使用 `groupStartIndices` 在总题号与组内位置之间转换。

| 题号 | 模块 | 记录内容 | Android 请求类 | 后端前缀 / 表 |
| --- | --- | --- | --- | --- |
| 1–6 | 机柜检修 | 通风、铭牌、接线、挡板、线缆、防雷 | `CabinetUpdateRequest` | `/cabinet` · `tb_cabinet` |
| 7–10 | 电源设备检修 | 端子、电压、过热、风扇 | `ElectricUpdateRequest` | `/electric` · `tb_electric` |
| 11–16 | 列控主机等设备检修 | 指示灯、维修机及通信状态 | `HostUpdateRequest` | `/host` · `tb_host` |
| 17–21 | 网络设备检修 | 交换机、电源、光口、电口、配线 | `NetworkUpdateRequest` | `/network` · `tb_network` |
| 22–27 | 系统试验 | 冗余、报文、切换、图示、连接、报警 | `ExperimentUpdateRequest` | `/experiment` · `tb_experiment` |

### 从作答到完整记录

- **单题作答**。页面动态创建正常、异常选项。正常保存为 `1`，异常保存为 `0`。本地 `SharedPreferences` 暂存答案、图片地址和接口返回。未作答与异常要分开处理。
- **组内复核**。`showGroupPreview()` 汇总本组。确认后 `submitGroupAnswersToBackend()` 分发给各组的 `submit...GroupAnswers()`，由 `Manager/*UpdateRequest` 组装请求、`API/*ApiService` 提交。最后一组另有确认提示。
- **组间关联**。后续组携带上一组的记录 ID 和类型。类型 1、2、3、4 依次对应机柜、电源、主机和网络。服务端以当前用户关联记录。
- **查询完整结果**。[TaskServiceImpl](train_operate/src/main/java/com/example/train_operate/service/impl/TaskServiceImpl.java) 从 `tb_experiment` 开始，沿 `previous_task_id` 逆向查网络、主机、电源和机柜。缺少最后一组时，前面已写入的组可能仍在数据库里。

### 照片、备注与布局

| 操作 | 数据如何流转 | 常见修改 |
| --- | --- | --- |
| 相机、重拍、确认 | CameraX 预览、拍照，确认后由 `FileUploadService` 发送 multipart 字段 `file`。后端返回图片路径，提交组时读取最新图片写入 `photoUrl` | 修改预览和按钮看 `openCameraPreview()`、`onPreviewConfirm()`。一组多图需要同步扩展请求、存储与网页展示 |
| 语音备注 | `onVoiceRemarkButtonClick()` 打开 `component/VoicePrintDialog`，确认后的文字保存到 `voiceRemark`，随组请求写入 `remark` | 如需逐题备注，应按题目代码存储并调整返回结构。当前备注是文字 |
| 右侧面板、字号、选项 | [activity_check_base.xml](h4000-app/app/src/main/res/layout/activity_check_base.xml) 控制 `controlPanel`、`inspectionPanelBody` 及上下按钮。题目与选项在 Java 中动态创建 | 联动修改 `addQuestion()`、`addQuestionReadOnly()`、`setInspectionSpacing()`、`applyGroupPreviewFullscreen()`，同时检查长题目、组预览和识别模式 |

上传服务的 `/upload/local` 与兼容路径 `/upload/oss` 当前都进入 `FileServiceImpl.uploadFileToLocal`。文件写入 `C:\train_operate_file\`，按日期和唯一文件名组织。数据库记录路径，浏览器通过 `/api/train_operate_file/...` 读取。恢复数据库时应另行恢复照片目录。

[LocalUpload.java](train_operate/src/main/java/com/example/train_operate/util/LocalUpload.java) 限制单图 4 MB，允许 JPEG、JPG、PNG、GIF。Spring multipart 上限为 10 MB。调大上传限制还须核对 Nginx 的 `client_max_body_size`。更换目录时同步检查 `FileUrlPatterns`、`FileUrlConstants`、`MvcConfig.addResourceHandlers` 和网页的 `utils/localPhotoSrc.ts`。

## 语音与按键

H4000 语音指令经过 [VoiceRecognitionHelper](h4000-app/app/src/main/java/com/example/eyeandroidproject/Utils/VoiceRecognitionHelper.java) 的百度 ASR 回调，再由 `BaseVoiceActivity.handleVoiceCommand()` 清洗和分发。通用指令包括「返回」「首页」，巡检专用指令由 `CheckActivityBase.handleExtraCommand()` 处理。

| 巡检时可以说 | 页面动作 | 注意事项 |
| --- | --- | --- |
| 正常、异常 | 选择当前题结论 | 建议直接说「异常」。现有代码先匹配包含「正常」的文本，「不正常」可能误选 |
| 下一步、上一步、继续 | 前进或回看 | 进入组预览后使用确认操作 |
| 拍照、照相 | 打开相机 | 预览中用实体按键或界面按钮拍照、重拍、确认 |
| 备注、标注 | 打开语音备注对话框 | 与通话画布的图形标注分开 |
| 指导书、手册、指南 | 打开巡检内置指导页 | 与首页联网指导书入口分开 |
| 通话、呼叫 | 打开远程协作 | 选定在线用户后发起呼叫 |
| 确认、提交、完成 | 执行当前可用的确认动作 | 核对当前焦点及最后一组提示 |

**增加指令**时先检查 `VoiceRecognitionHelper` 的短语筛选，再在页面的 `handleExtraCommand()` 分发到现有按钮处理函数。把有重叠的短语按具体程度排序，回归测试否定词、同音词、重复回调和连续两次指令。单题页增加了「识别」「视野标定」「近距离」「标准距离」「远距离」的命令分支。三个距离分别为 60、100、200 cm。相机占用期间用旋钮操作。

**调整连续识别**时查看 `DNN_END_SILENCE_MS`（450 ms）、`DNN_RESTART_INTERVAL_MS`（700 ms）、`ASR_EXIT_SETTLE_MS`（120 ms）和 `COMMAND_RECORDING_LIMIT_MS`（2200 ms）。这些参数分属不同阶段。先对照 ASR 结束和退出事件，再逐项调节。相机预览期间 `canStartVoiceRecognition()` 会阻止启动语音，关闭后再测恢复。

**修改旋钮与焦点**时检查 `dispatchKeyEvent()`、`onKeyDown()`、`updateVisualFocus()` 和预览模式下的按键处理。新增按钮后同时更新焦点列表、选中态和确认动作，避免按钮可见但无法通过旋钮到达。

## 图像识别

两端使用同一个 `yolov8n-640.onnx` 文件，推理位置和显示路径不同。当前模型用于演示常见物体识别，能框出人、水瓶、手机等对象。**模型没有提供机柜故障判定，检测框不会自动填写巡检结论。**

| 环节 | H4000 巡检 | 网页远程通话 |
| --- | --- | --- |
| 操作入口 | 巡检页「识别 / 关闭识别」 | 通话画布「开启 AI 目标识别」 |
| 模型目录 | `h4000-app/app/src/main/assets/` | `eyes-check-web/public/ai/` |
| 取帧 | [PatrolRecognitionPreview](h4000-app/app/src/main/java/com/example/eyeandroidproject/PatroExamine/PatrolRecognitionPreview.java) 使用 CameraX ImageAnalysis 读取校正方向后的帧，不显示预览 | [AnnotationCanvas.vue](eyes-check-web/src/components/AnnotationCanvas.vue) 从远程视频取帧，经 `ObjectDetectionService.ts` 交给 Worker |
| 推理 | [PatrolObjectDetector](h4000-app/app/src/main/java/com/example/eyeandroidproject/PatroExamine/PatrolObjectDetector.java) 使用 ONNX Runtime Android | [aiWorker.ts](eyes-check-web/src/workers/aiWorker.ts) 使用 ONNX Runtime Web 和 `public/ai/ort/` 下的 WASM |
| 结果 | 标定前仅报数量，标定后映射到全屏。推理间隔至少 180 ms，分析开始 800 ms 后过期，快速转动时隐藏框 | 浏览器画框，经 `annotation` 消息和 `ai-detection` 动作发往眼镜。发送最小间隔 500 ms |
| 调整位置 | 取帧和框样式改 Preview，解码与类别改 Detector | 检测改 Worker，显示改 Canvas，同步改 `VideoCall.vue` 和眼镜 `CallActivity.java` |

### 更换识别模型

1. 在仓库根目录核对两份文件的哈希。两端需要相同模型时，应得到相同的 SHA-256。
   ```powershell
   Get-FileHash .\h4000-app\app\src\main\assets\yolov8n-640.onnx
   Get-FileHash .\eyes-check-web\public\ai\yolov8n-640.onnx
   ```
2. 核对输入输出。现有预处理会保持宽高比、补边、按 RGB 归一化，输入为 `[1,3,640,640]`。解码按 `[1,4+类别数,候选数]` 读取中心点、宽高和类别分数。Android 还检查输出通道数与标签数组长度。
3. 同步修改 Android 的 `LABELS` 与网页的 `COCO_NAMES`、`INTERESTED_LABELS`。现有 COCO 80 类中选取 18 类显示。若改为专用类别或模型已内置 NMS，须按新输出改两端解码，不能只改中文名称。
4. 两端当前最低分数为 `0.30`，同类框的非极大值抑制阈值为 `0.45`，最多显示 20 个框。误检较多时先提高最低分数，漏检时先核对类别、取帧质量和缩放还原。
5. 启动 Vite，打开 [本地验证页](http://localhost:5173/ai-verify.html)，配合 `public/ai/samples/` 里的样例检查浏览器结果。重新构建、安装 H4000 APK，验证画面边缘、移动目标、关闭清框、连续开关和语音恢复。

## 远程协作

网页入口为 `/admin/devices` 和 `/admin/video-call`，眼镜入口为首页「远程协作」或巡检页「通话」。

| 阶段 | 如何实现 | 要改哪里 |
| --- | --- | --- |
| 在线列表 | 两端连到 `/api/ws/signaling` 并发送 `login`。后端按用户和连接维护在线状态，客户端处理 `online_users` | 网页 `DeviceList.vue`、`services/SignalingService.ts`，眼镜 `API/SignalingClient.java`、`adapter/OnlineUserAdapter.java`，后端 `OnlineUserServiceImpl` |
| 呼叫、接听、拒绝 | `call`、`call_answer`、`call_reject` 驱动通话状态和来电弹窗 | 网页来电样式看 `DeviceList.vue` 的 `call-overlay`，眼镜看 `CallActivity.java` 和 `activity_main_call.xml` |
| 房间与音视频 | `join` 后交换 `offer`、`answer`、ICE 候选。WebRTC 采集并播放音视频 | 网页 `services/WebRTCService.ts`、`VideoCall.vue`，眼镜 `Manager/WebRTCManager.java`，后端 `ws/manager/RoomManager.java` |
| 专家标注 | 网页画笔、矩形、箭头、文字和物体跟踪由 Canvas 处理，标注通过信令转发 | 网页 `AnnotationCanvas.vue`、`ObjectTrackingService.ts`，眼镜 `view/AnnotationOverlayView.java` 与 `view/AiBoxOverlayView.java` 分开绘制 |
| 挂断与重连 | `hangup`、`leave` 和连接关闭事件释放媒体、清理房间或更新在线状态 | 核对双方退出逻辑与 [SignalingHandler](train_operate/src/main/java/com/example/train_operate/hander/SignalingHandler.java)。源码目录实际拼作 `hander` |

修改标注协议时，同时核对两端消息类型、动作、帧尺寸和坐标换算。新增消息类型也要更新服务端分发。检查通话可达性时分别看信令和 ICE。当前 `/signaling/ice-servers` 返回 STUN 配置，跨网络场景仍需验证中继能力。

## 网页管理

新增页面通常需要改 `router/index.ts` 注册路径，改 `components/HeaderNav.vue` 添加菜单，在 `views/` 编写页面，并通过 `src/api/` 调用后端。权限要在服务端同步执行。

| 页面与路由 | 功能和实现 | 修改位置 |
| --- | --- | --- |
| 首页 `/` | 展示项目入口，跳转远程协助和 AI 助手 | `HomeView.vue`、`layouts/LayoutPage.vue`，页脚与内容区由路由 meta 控制 |
| 巡检记录 `/admin/record` | 按人员、时间查询，选择记录，导出 Excel | `admin/InspectionRecord.vue`、`api/renwuguanlijiekou.ts`、`TaskServiceImpl` |
| 详情 `/admin/recordDetail` | 列表把五组数据交给 Pinia 的 `taskStore`，详情页读取答案和照片 | `admin/RecodeDetail.vue`（文件名如此）、`stores/taskStore.ts`。刷新后状态可能丢失，要支持直达需按记录 ID 重新查询 |
| 数据可视化 `/common/echarts` | ECharts 显示总量、各模块正常与异常统计 | `common/EchartGraphView.vue` 修改图表，`TaskServiceImpl` 和各组 Mapper 修改统计口径 |
| 列控指导 `/admin/guide` | 展示日常巡检、集中检修两类内容，可编辑步骤及维护图片 | `admin/GuideBookView.vue`、`components/upload/PictureUpload.vue`、`utils/localPhotoSrc.ts` |
| AI 列控助手 `/common/AIChart` | 按会话流式显示回答，支持历史记录和删除 | `common/TrainControlAIAssistant.vue`、`streamRequest.ts`、后端 `AiChatController`、`AiChatServiceImpl` |

### 指导书有两个入口

- **首页「列控指导书」** 从 `PatroExamine/ManualListActivity` 进入 `GuideListActivity` 和 `GuideDetailActivity`。日常巡检、集中检修、故障判断分别使用 `routine`、`maintenance`、`fault`。数据接口在 `API/GuideApiService.java`。改步骤展示查 `StepAdapter`，故障条目查 `FaultAdapter`，分类介绍查 `GuideData`。
- **巡检内「指导书」** 由 `onGuideButtonClick()` 打开 `StaticGuideActivity`。该页面在客户端构造静态内容，修改网页上的联网指导书不会同步替换它。调整这个入口需要修改 `StaticGuideActivity.java` 和 `activity_static_guide.xml` 后重新安装。

### AI 问答与历史

`streamRequest.ts` 发出 `POST /api/ai/chat`，以 `chatId` 标记会话，以表单字段 `prompt` 提交问题。后端通过 `ChatClient` 返回 `Flux<String>`。修改助手的身份和提示词看 `config/AiChatConfig.java`，换模型看生效的 YAML。

会话 ID 由 `InMemoryChatHistoryRepository` 管理，消息内容由 `InMemoryChatMemory` 保存。重启 Java 后历史会丢失。如需持久化，应同时覆盖会话索引与消息存储，按用户隔离读取、删除和历史列表。连接外部模型前先确认问题内容适合发送给该服务。

## 数据与接口

### 数据表清单

| 表 | 用途 | `init-local.sql` 覆盖 |
| --- | --- | --- |
| `tb_user` | 业务账号、权限、显示名称、删除标记 | 有 |
| `tb_cabinet`、`tb_electric`、`tb_host`、`tb_network`、`tb_experiment` | 五组作答、关联 ID、用户、备注和照片路径 | 有 |
| `tb_daily_routine_inspection` | 日常巡检指导步骤，实体 `Inspection` | 有 |
| `tb_centralized_maintenance_guidelines` | 集中检修指导步骤，实体 `Examine` | 有 |
| `tb_instruction` | 故障判断指导，实体 `Instruction` | 有 |
| `tb_meeting_info`、`tb_meeting_member` | 会议及成员相关接口，区别于 WebSocket 的内存房间 | 有 |

初始化脚本涵盖以上 11 张表。约束和默认值由项目实体与 Mapper 推断，未对照生产库。`tb_meeting_member` 同时保留 XML 与 Java 使用的两个关联字段，详见 [数据库说明](db_schema/README.md)。新增表结构变更时提交编号迁移，并同步维护空库初始化脚本。

**备份范围**包括 MySQL、照片目录和受控保存的运行配置。Redis 会话、Java 进程内的在线列表与问答历史、眼镜本地临时答案、网页 Pinia 状态均有独立生命周期。只恢复 MySQL 无法恢复全部运行状态。

### 常用接口

以下路径统一省略 `/api`。普通响应通常包含 `code`、`message`、`data`，业务码 200 表示成功，201 表示失败，202 表示登录无效。Excel 下载、流式问答和 WebSocket 使用各自的协议。

| 模块 | 请求 | 说明 |
| --- | --- | --- |
| 用户 | `POST /user/login`、`POST /user/logout`、`GET /user/getUserList` | 账号会话和用户列表 |
| 在线状态 | `GET /user/online`、`GET /user/android-devices`、`GET /user/stats` | 设备和在线用户统计 |
| 分组保存 | `POST /cabinet/addCabinet`、`PUT /cabinet/updateCabinet`、`GET /cabinet/getCabinetById/{cabinetId}` | 其余四组按相同命名规则替换资源名与 ID |
| 个人与管理记录 | `GET /task/selectTaskDetailList`、`POST /task/selectAllTaskDetailList` | 前者基于当前用户，后者支持按用户和时间筛选 |
| 汇总 | `GET /task/selectTotalCount`、`GET /task/selectAllTaskNormalCount`、`GET /task/selectAllTaskAbnormalCount` | 仪表盘统计 |
| 导出与删除 | `POST /task/exportTaskExcel`、`DELETE /task/deleteTask/{id}` | 导出使用 EasyExcel 写响应流。删除逻辑从机柜记录向后查关联组 |
| 图片 | `POST /upload/local` | multipart 字段名为 `file` |
| 指导书 | `GET /DailyInspectionJudgment/listDailyInspectionJudgment`、`GET /CentralizedMaintenanceGuidelines/listDailyInspectionJudgment`、`GET /FaultDiagnosisInstruction/getAllInstruction` | 集中检修的列表方法同样叫 `listDailyInspectionJudgment`，路径区分大小写 |
| 问答 | `POST /ai/chat`、`GET /ai/getChatIds`、`GET /ai/getChatHistory`、`DELETE /ai/deleteChatHistory` | 历史查询按 `type` 和会话 ID 组织 |
| 信令与会议 | `WS /ws/signaling`、`GET /signaling/ice-servers`、`GET /signaling/room/{roomId}/users`、`POST /meetingInfo/selectHistoryMeetings` | 实时信令和历史会议分别维护 |

修改接口时先核对 Controller、DTO 和实体，再同步 Android 的 `API/`、`OV/`、`Manager/` 及网页类型。网页目录可用 `npm run openapi` 从本机接口描述生成代码，配置见 [openapi.config.js](eyes-check-web/openapi.config.js)。生成前保留原修改并审阅差异。仓库同时有 `request.js`、`request.ts` 和两份 Vite 配置，修改后通过浏览器网络面板确认生效版本。

## 修改巡检题

**仅修改题面**时，在 `loadQuestionData()` 中定位原题，保持顺序和字段不变。同步核对网页详情、眼镜记录、Excel 列名和指导文案。举例，第一题在各层的名称依次为 `fanCabinet` → `Cabinet.fanCabinet` → `tb_cabinet.fan_cabinet`。

**新增一道机柜题**时，假设新增字段 `doorSeal`，这一示例只说明改法，当前版本仍为 27 题。

1. **数据库**。为 `tb_cabinet` 新增 `door_seal`，设计旧记录的空值含义。历史上未检查的项目应与明确的异常区分。
2. **后端**。补充 `entity/Cabinet.java`、[CabinetMapper.xml](train_operate/src/main/resources/mapper/CabinetMapper.xml) 及相关 DTO。检查批量计数、按模块汇总、`TaskServiceImpl` 中固定的题数、全正常判断和异常数计算。同步核对 `ExperimentMapper.xml` 的导出查询和 Excel DTO。
3. **H4000**。更新 `loadQuestionData()`、`allQuestionCode`、多个 `questionCodes` 数组、预览回填及 `submitCabinetGroupAnswers()`。补充 `Manager/CabinetUpdateRequest.java`。检查记录页映射和异常提示是否仍与题号一致。
4. **网页**。修改 `RecodeDetail.vue` 和 API 类型，核对 `EchartGraphView.vue` 和导出表头。若组数或顺序也变化，要同时调整按数组下标读取的五组详情。
5. **验收**。用一条旧记录和两条新记录测试。新增题分别填正常和异常，检查回看、组间跳转、总题数 28、统计差值和 Excel 列。旧记录的未知项不能被算成新增异常。

## 排查与验收

| 现象 | 先查什么 | 进一步定位 |
| --- | --- | --- |
| 服务停在 Redis 之后 | 查看 `logs/` 中本次启动的输出和错误文件，检查凭据提示与 JAR 是否存在 | 对照 `JWT_SECRET`、JDK、实际库名、`tb_user` 权限和 8706 端口占用 |
| 眼镜无法登录 | 看 `RetrofitClient` 实际基址，检查 TCP 8706、UDP 9898、同一局域网 | 服务能收到请求后再查账号格式、业务码、MySQL 和 Redis |
| 显示已登录却返回 202 | 本地令牌仍存在时 Redis 会话可能已失效 | 重新登录，对照 `UserInfoManager.isLoggedIn()` 和 `RefreshTokenInterceptor` |
| 设备可见却无法接通 | 检查网页是否停留在设备列表，WebSocket 是否升级成功 | 先看双方是否收到呼叫与接听，再查麦克风、相机权限、媒体占用和 ICE 状态 |
| 拍照失败或照片不显示 | 区分上传请求失败、组提交失败和图片 GET 失败 | 检查 413、4 MB 限制、文件夹写权限、`photo_url` 及 URL 前缀 |
| 巡检记录缺失 | 按当前用户查 `tb_experiment`，检查 `is_delete` 和时间条件 | 沿 `previous_task_id` 逆向核对五组。眼镜从 `InspectionRecordsActivity` 到 `ModuleRecordsActivity` 读取个人任务 |
| 识别没有框 | 巡检模式先完成视野标定并保持头部稳定。用手机等已映射物体测试 | 眼镜看 `PatrolRecognition`，网页查模型和 WASM 请求、Worker 错误和类别映射 |
| 改动后没有生效 | 对照运行中的 APK、浏览器静态资源、JAR 路径 | 检查是否只改了数据库参考副本或只在源码目录生成了新包 |

### 开发检查

下面命令分别从仓库根目录运行。网页完整构建包含类型检查，单独执行 `build-only` 只验证打包。

```powershell
mvn -f .\train_operate\pom.xml test
npm --prefix .\eyes-check-web run type-check
npm --prefix .\eyes-check-web run build-only
.\h4000-app\gradlew.bat -p .\h4000-app :app:testDebugUnitTest :app:assembleDebug
```

联调时可在 PowerShell 检查本机端口，并指定 H4000 读取相关日志。分享前先移除账号、令牌、照片路径及业务内容。

```powershell
Get-NetTCPConnection -State Listen -LocalPort 5173,8706,3306,6379
adb -s $serial logcat -d -t 800 | Select-String 'RetrofitClient|UdpBroadcastReceiver|PatrolRecognition|BaseVoiceActivity|AndroidRuntime'
```

### 交付前检查清单

- [ ] 在独立环境完成安装，记录所用源码版本、数据库版本、JAR、网页构建和 APK 版本。
- [ ] 两端分别登录、退出、重新登录，确认在线列表随连接变化，旧会话失效后能恢复。
- [ ] 五组共 27 题全部提交，核对正常与异常、照片、备注、个人记录、管理端统计和导出。
- [ ] 验证旋钮焦点、连续语音、打开与关闭识别、拍照后恢复、通话后恢复。
- [ ] 验证双向呼叫、接听、拒绝、标注、识别框同步、挂断后再次呼叫。
- [ ] 验证三类联网指导书和巡检静态指导页，单独验证 AI 问答和重启后的历史行为。
- [ ] 上线前检查服务端角色权限、登录日志脱敏、语音配置分发、会话隔离、图片访问范围和备份恢复。当前登录代码含调试输出，避免直接分享原始日志。

本清单供部署与回归测试使用。仓库不附带完整业务数据和全部运行环境，清单中的项目需在目标环境逐项验证。
