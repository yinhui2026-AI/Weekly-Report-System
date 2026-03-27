# 周报管理系统 (Weekly Report System) - 产品需求文档 (PRD)

## 1. 项目背景与目标
本项目旨在解决企业内部项目进度汇报不及时、维度不统一、审批流程繁琐等问题。通过“项目中心制”的设计理念，实现员工、领导及管理员的高效协同。

## 2. 目标用户与角色 (RBAC)
系统基于 **RBAC (Role-Based Access Control)** 模型，定义了三种核心角色：

| 角色 | 核心职责 | 权限范围 |
| :--- | :--- | :--- |
| **员工 (EMPLOYEE)** | 周报填报、草稿保存 | 仅限报备页 |
| **领导 (LEADER)** | 周报审批、查看看板 | 审批页、看板页 |
| **管理员 (ADMIN)** | 用户角色分配、页面字段配置 | 管理后台及所有业务页 |

## 3. 核心功能模块

### 3.1 认证与基础 (Auth)
- **注册/登录**: 支持中文字词姓名作为用户名登录。
- **权限校验**: 集成 Sa-Token，实现页面级与接口级的强制鉴权。

### 3.2 灵活报备 (Reporting) - 员工端
- **8阶段项目流转**: 支持“商机阶段、PoC阶段、产品设计、产品编码、产品测试、商务合同、项目交付、结束” 8 个维度的阶段选择。
- **草稿机制**: 支持本地 IndexedDB 与云端数据库双重草稿保存，防丢防丢。
- **商机联通**: 输入商机编号自动回显项目名称。

### 3.3 审核与决策 (Approval & Dashboard) - 领导端
- **批量审批**: 支持一键通过多条待审记录。
- **数据可视化**: 采用 ECharts 展示项目投入分布、活跃用户统计及工时趋势。

### 3.4 动态管控 (Admin Portal) - 管理员端
- **用户管理**: 动态调整用户身份（员工 <-> 领导）。
- **动态 UI 配置**: 可以在后台开启/关闭填报页、审批页、看板页的特定输入框或 UI 元素，实现“配置即响应”。

## 4. 技术栈 (Tech Stack)

### 后端 (Backend)
- **核心框架**: Spring Boot 3.2.4 (Java 17)
- **持久层**: MyBatis-Plus 3.5.7
- **安全鉴权**: Sa-Token 1.37.0 (集成 Redis 存储 Session)
- **数据库**: MySQL 8.0
- **缓存**: Redis 7.0

### 前端 (Frontend)
- **核心框架**: Vue 3.4 (Composition API)
- **构建工具**: Vite 5.x
- **UI 组件库**: Element Plus 2.6
- **状态管理**: Pinia (持久化存储 Auth 信息)
- **数据可视化**: ECharts 5.x

## 5. 核心 API 规范

### 认证接口 (`/api/v1/auth`)
- `POST /login`: 用户登录
- `POST /register`: 用户注册
- `POST /logout`: 登出

### 管理接口 (`/api/v1/admin`)
- `GET /users`: 获取全量用户列表
- `PUT /users/{userId}/role`: 更新用户角色
- `GET /fields`: 获取所有页面字段配置
- `PUT /fields/{id}`: 更新字段显隐状态

### 业务接口 (`/api/v1/report` & `/api/v1/system`)
- `POST /submit`: 提交/保存周报
- `GET /draft`: 获取最新周报草稿
- `GET /fields/{page}`: 获取当前页面生效的字段配置

## 6. 部署环境
- **Docker 化**: 提供 [docker-compose.yml](file:///d:/Myprogram/Weekly-report/docker-compose.yml) 一键拉起 MySQL 与 Redis 依赖环境。
- **开发工具**: Maven 3.x, Node.js 20+

---
> [!NOTE]
> 本文档基于当前 v1.1 稳定版代码库自动生成。
