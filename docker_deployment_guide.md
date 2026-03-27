# 周报系统本地域名环境部署指南 (Docker Desktop)

为了在本地进行端到端的接口测试，我们需要拉起系统所需的数据库依赖：**MySQL** 和 **Redis**。通过 Docker Compose 可以一键完成环境的搭建并初始化相关配置。

## 前置准备

1. 确保您的电脑上已经安装并启动了 **Docker Desktop**。
   - 检查方法：在宿主机的命令行执行 `docker --version` 以及 `docker-compose --version`，确保有正常输出。
   - 在任务栏中确认 Docker Desktop 图标状态为 “Running”。

## 步骤 1：使用 docker-compose 一键启动服务

我已经为您在项目根目录生成了一份 [docker-compose.yml](file:///d:/Myprogram/Weekly-report/docker-compose.yml) 文件。按照以下步骤启动：

1. 打开一个终端（Command Prompt 或 PowerShell）。
2. 使用 `cd` 命令切换到项目根目录（该目录下包含刚才生成的 [docker-compose.yml](file:///d:/Myprogram/Weekly-report/docker-compose.yml) 文件）：
   ```bash
   cd d:\Myprogram\Weekly-report
   ```
3. 执行一键启动命令（`-d` 表示后台运行）：
   ```bash
   docker-compose up -d
   ```
   > 提示：第一次运行该命令时，Docker 会连接网络下载 `mysql:8.0` 和 `redis:7.0` 的官方镜像，由于文件较大，可能需要几分钟的时间，请耐心等待。下载完成后将会自动启动容器。

4. 验证服务是否成功运行：
   ```bash
   docker ps
   ```
   您将会看到 `weekly-report-mysql` 和 `weekly-report-redis` 两个容器处于 `Up` 状态，并且端口分别映射到了本地的 `3306` 和 `6379`。在 Docker Desktop 的界面（Containers 面板）中也能直观地看到这两个服务。

## 步骤 2：环境说明与配置细节

这份 [docker-compose.yml](file:///d:/Myprogram/Weekly-report/docker-compose.yml) 会自动完成以下配置，您**无需**再手动进行繁琐的设置：

- **MySQL配置**：
  - 端口映射：`3306:3306`。
  - 用户名/密码：自动初始化为 `root` / `root`。
  - 创建数据库：自动创建一个名为 `weekly_report` 的数据库，后端应用连接时将直接使用它。
  - 字符集与时区：默认集配置为 `utf8mb4`，时区设置为 `Asia/Shanghai`（上海时间），以避免时间读写的偏差问题。
  - 数据持久化：使用 Docker Volume (数据卷 `mysql-data`)，即使把容器删除了，重开容器之后数据依然会保留。

- **Redis配置**：
  - 端口映射：`6379:6379`。
  - 持久化配置：开启了 AOF (`appendonly yes`) 安全策略，数据落盘，安全不易丢失。
  - 无需密码直连，兼容当前的 application.yml 配置。

## 步骤 3：后端应用的兼容检查

系统会自动利用 Spring Boot 的 `spring.sql.init.mode=never`（或开启的 auto-ddl 行为）来进行建表。
在 [application.yml](file:///d:/Myprogram/Weekly-report/backend/src/main/resources/application.yml) 中，我们的配置已经是：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/weekly_report?...
    username: root
    password: root
```
这与此次 docker 拉起的配置**完全吻合**。

## 步骤 4：测试运行（连通性测试）

一旦上述的 `docker-compose up -d` 成功执行并且容器 Running 之后，我们就可以进行完整的测试了：

1. **重新测试后端**：运行 `mvnw test` 或者直接启动后端。不再会出现 `Communications link failure`。
2. **前后端联调测试**：启动后端服务和前端服务，通过浏览器或接口工具（API fox/Postman）访问后端即可正常落库并保存数据。

如果在启动容器的过程中遇到端口占用（例如本地原生已经安装过运行中的 mysql），您可以在 Docker Desktop 或命令行将原生 MySQL 停止，或者停掉占用进程，再执行 `docker-compose up -d`。

> 您可以随时执行 `docker-compose down` 命令来干净地关闭并移除这两个服务容器。
