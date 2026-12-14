# 列控巡检系统

- h4000-app 包含眼镜端工程和巡检目标识别。
- eyes-check-web 是网页端。本机环境变量可通过 .env.local 或 .env.*.local 设置。
- train_operate 包含 Maven 后端源码和当前 Java 修改。db_schema 提供本地 MySQL 表结构和 Mapper。
- 后端连接通过环境变量配置，包括 SPRING_DATASOURCE_URL、SPRING_DATASOURCE_USERNAME 和 SPRING_DATASOURCE_PASSWORD。Redis、模型服务和 OSS 的配置项见后端的应用配置文件。登录功能使用部署环境的 JWT_SECRET。云屋和云信通过 YUNWU_* 和 YUNXIN_* 环境变量配置。
- 根目录启动脚本使用本地的 Java 后端、MySQL、Redis、Nginx 和网页端。
