# 项目中心制员工周报系统 —— 技术架构与实现落地指南 (基于 v8.0)

本文档旨在基于《项目中心制员工周报系统详细设计文档 v8.0》，为研发团队提供前后端框架选型、核心模块技术实现思路及核心系统接口规范定义。

---

## 1. 技术栈选型建议

针对企业级报工场景（包含并发突增、数据强一致性、多维统计图表），推荐以下成熟选型：

### 1.1 后端技术栈 (Java 生态优先)
- 若团队以 Node/Go 为主，可平替为 NestJS / Gin。此处以最主流的 Java 企业级方案为例：
- **核心框架**：`Spring Boot 3.x` + `JDK 17`
- **持久层框架**：`MyBatis-Plus` (方便处理单表 CRUD 及内置防 SQL 注入)
- **数据库**：`MySQL 8.0` (支持 JSON 字段，完美适配 `OpportunitySnapshot` 动态扩展快照)
- **缓存与消峰中间件**：`Redis` (Redisson 分布式锁、ZSet 限流、Hash 存储看板缓存)
- **容灾熔断**：`Sentinel` 或 `Resilience4j` (用于第 6.2 节 CRM 接口降级热切)
- **定时任务调度**：`XXL-JOB` (用于次周一晚 18:00 定时派发催交通知)

### 1.2 前端技术栈
- **核心框架**：`Vue 3` (Composition API) 或 `React 18` + `TypeScript`
- **UI 组件库**：`Element Plus` (Vue) 或 `Ant Design` (React)
- **状态管理**：`Pinia` (Vue) / `Zustand` (React)
- **可视化图表**：`Apache ECharts` (实现第 5 章各种下钻气泡图、漏斗图、甘特图等)
- **持久化微缓存**：`localforage` 或原生 `localStorage` (实现表单断网防丢)

---

## 2. 核心模块技术实现拆解

### 2.1 柔性双轨架构的运行时可切路由（接不接 CRM）
- **动态装配策略**：不要在 Controller 层写 `if/else`。实现一个 `OpportunityCheckService` 接口，下挂两个实现类 `CrmApiCheckServiceImpl` 与 `LocalProjectCheckServiceImpl`。
- **工厂路由切换**：为了允许系统管理员在运行期间动态关闭/开启 CRM 且无需重启项目，**不应**单纯使用 `@ConditionalOnProperty`。应当使用**策略路由工厂 (Strategy Factory)**，并在配置中心 (Nacos) 或全局配置表中监听 `Enable_CRM_Integration` 的变动，在 Factory 中动态返回对应的 Bean 实现，实现真正的业务热切换解耦。

### 2.2 防暴击与高并发削峰 (周二中午 11:55 场景)
- **前端防抖 (Debounce)**：提交按钮点击后立刻禁用（Loading 状态），防误触连击。
- **后端幂等性**：利用 Redis 缓存生成全局唯一的 `SubmitToken`。一笔周报进入时先用 `SETNX report_submit:{ReportID}` 加分布式锁。
- **异步 MQ 削峰落库**：当遇到高并发时，Controller 层接收 JSON 报文后直接压入 `RabbitMQ` 或 `Redis List`，并即时对前端返回 `HTTP 202 {"msg": "已受理"}`；后台独立消费者再进行匀速削峰落库 MySQL。

### 2.3 CRM 降级补偿异步纠偏逻辑 (网关死信重试)
- **降级触发**：在查 CRM 方法上标注 `@SentinelResource(fallback = "localFallback")`。一旦触发超时阈值（如 >1.2秒），立刻转入兜底方案。
- **执行补偿**：`localFallback` 会放行让其暂入本地记录库，并向消息队列发送一条 `RecheckMsg{OpportunityCode, ReportItemID}` 的核对消息。
- **带防雪崩死信的重试**：消费者收到消息后，每隔 30 分钟盲试一次。必须设置**最大重试次数上限（如 `maxRetries = 5`）**，超过 5 次若 CRM 依旧宕机，则消息推入**死信队列 (DLQ)** 并触发钉钉/企微告警转人工处理。若 5 次内试通且比对出数据不一致，则向员工推送"名称存在差异待确认"的站内提醒。

### 2.4 本地草稿防丢 (前端防混用关键点)
- **侦听机制**：在周报填报的大表单上开启深度监听 (Deep Watch)。
- **持久化节流 (Throttle)**：利用 `lodash.throttle` 在用户停止输入 3 秒后，执行存储操作。
- **用户隔离 Key 设计**：存入 `localStorage` 时，键值绝对不能写死！必须设计为 `Draft_Report_{employeeId}_{cycleInfo}`，严格按「人+报表周期」隔离，避免同一台电脑上不同员工轮流登录造成草稿串号串写。

---

## 3. 核心系统接口规范定义 (API Spec)

所有接口必须携带 Headers: `Authorization: Bearer {JWT_Token}` 获取操作人。

### 3.1 【填报类】前端向后端校验关联商机（档位①和②共用）
**`POST /api/v1/projects/check`**
- **描述**：失焦后验证商机号合规性。出于对商业敏感数据的**防窥探保护**，废弃了原设计的 GET URL 传参，改为**采用 POST Body 配合 HTTPS 传输**，避免商机号明文暴露在服务器访问日志（Nginx）和浏览器历史记录中。
- **Request Body**:
```json
{
  "code": "PROJ_2026_09"
}
```
- **Response**:
```json
{
  "code": 200,
  "data": {
    "isValid": true,
    "source": "CRM",
    "projectName": "智慧城市一期", 
    "customerName": "市政局",
    "stage": "实施交付",         
    "readonly": true
  }
}
```

### 3.2 【填报类】获取员工活跃商机台账 (支持左侧快速一键续报)
**`GET /api/v1/projects/active`**
- **描述**：拉取该员工本年度报过工时且未结案的项目历史及对应上周期的 "nextPlan" 内容。采用独立 /projects 分支路由，彻底规避与 3.3 节 `{cycleInfo}` 通配路由产生的截断冲突。
- **Response**:
```json
{
  "code": 200,
  "data": [
    {
      "opportunityCode": "PROJ_2026_09",
      "projectName": "智慧城市一期",
      "customerName": "市政局",
      "lastProgressDetail": "完成了原型设计",
      "lastNextPlan": "下周开始前后端联调测试"
    }
  ]
}
```

### 3.3 【填报类】查询当前周期草稿详情
**`GET /api/v1/reports/{cycleInfo}`**
- **描述**：进入填报界面先查是否已有挂起的后台草稿，以避免覆盖。
- **Response**:
```json
{
  "code": 200,
  "data": {
    "reportId": "10928",
    "status": 0,
    "totalHours": 10.5,
    "items": [
      {
        "itemId": "15321",
        "opportunityCode": "PROJ_2026_09",
        "projectName": "智慧城市一期",
        "workType": "DEV",
        "workHours": 10.5,
        "progressDetail": "框架搭建完毕",
        "nextPlan": "核心模块开发"
      }
    ]
  }
}
```

### 3.4 【填报类】暂存/正式提交周报
**`POST /api/v1/reports/submit`**
- **描述**：保存草稿或提交给 Leader 审核。
- **注意**：接口入参中**不包含 `totalHours` 汇总字段**。总工时须由后端对 `items[].workHours` 进行 SUM 计算落库，禁止信任前端传入值，防止篡改绕过 168h 上限校验。
- **Body**:
```json
{
  "action": "SUBMIT",
  "cycleInfo": "2026-W12",
  "items": [
    {
      "itemId": "10928",
      "opportunityCode": "PROJ_2026_09", 
      "projectName": "智慧城市一期",
      "workType": "DEV",
      "workHours": 20.0,
      "progressDetail": "完成了后端API开发，已提测...",
      "nextPlan": "配合前端联调修复"
    }
  ]
}
```

### 3.5 【审批类】Leader 决策操作（通过 / 驳回）
**`POST /api/v1/approvals/approve`**  (支持批量通过)
> **必须且强制**：为防止 JS 超过 16 位整数（2^53-1）导致解析精度丢失，`reportIds` 数组中 BigInt 必须全部使用 `String` 包裹传输。
- **Body**:
```json
{
  "reportIds": ["10928", "10929", "10930"]
}
```

**`POST /api/v1/approvals/reject`**   (逐条驳回，严禁批量)
> **注意**：此处 `reportId` 的数据类型同样被严格约束为了 `String`。此外，必须附带非空的 `reason`。
- **Body**:
```json
{
  "reportId": "10928",
  "reason": "进展描绘不清晰，请重新细化投入工时占比"
}
```

### 3.6 【数据类】获取管理者 KPI 与图表大盘 (准实时看盘)
**`GET /api/v1/dashboard/overview`**
- **描述**：为避免大表联合查算锁表而直接读取 Redis Hash 中预先异步聚合好的结果。
- **Query Params**: `timeRange` (如 THIS_WEEK), `deptId` (可选，过滤部门层级)
- **Response**:
```json
{
  "code": 200,
  "data": {
    "kpi": { "activeUsers": 128, "totalHours": 5120.5, "submitRate": 0.95 },
    "bubbleChartData": [
      {"empId": "E001", "name": "张三", "totalHours": 55, "projectCount": 5, "levelWeight": 4.0},
      {"empId": "E002", "name": "李四", "totalHours": 12, "projectCount": 1, "levelWeight": 2.0}
    ]
  }
}
```

### 3.7 【数据类】一键导出下钻明细 (Excel报表)
**`GET /api/v1/dashboard/export`**
- **描述**：导出当前用户可阅权限范围内符合条件的 `ReportItem` 明细透视宽表供财务对冲。
- **Query Params**:
  - `timeRange` (String，必填): 时间范围筛选，如 `THIS_MONTH`, `2026-Q1`
  - `deptId` (String，可选): 限定部门层级导出
  - `format` (String，可选，默认 xlsx): `xlsx` 或 `pdf`

---

## 4. 关键物理表结构范例 (DDL 节选)

**(1) 核心主表结构 `weekly_report`**
```sql
CREATE TABLE `weekly_report` (
  `report_id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` varchar(64) NOT NULL COMMENT '员工唯一标识工号',
  `cycle_info` varchar(16) NOT NULL COMMENT '周期标识，例如 2026-W12',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0-草稿, 1-待审, 2-驳回, 3-已通过',
  `submit_time` datetime DEFAULT NULL COMMENT '员工提交锁定的瞬时时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`report_id`),
  UNIQUE KEY `uk_emp_cycle` (`employee_id`,`cycle_info`) -- 防重索引
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报主单基础表';
```

**(2) 扩展属性极其灵活的明细子表 `report_item`**
```sql
CREATE TABLE `report_item` (
  `item_id` bigint NOT NULL AUTO_INCREMENT,
  `report_id` bigint NOT NULL COMMENT '外键，关联周报主表',
  `opportunity_code` varchar(64) NOT NULL COMMENT '商机主键，若无商机传 NONE',
  `work_type` varchar(32) NOT NULL COMMENT '工种阶段枚举值',
  `work_hours` decimal(5,1) NOT NULL COMMENT '考勤精度校验：0.5的倍数',
  `progress_detail` text NOT NULL COMMENT '核心工作进展',
  `next_plan` text DEFAULT NULL COMMENT '下阶段计划安排',
  `opportunity_snapshot` json DEFAULT NULL COMMENT '防篡改：后端主动捕获保存的JSON快照',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`item_id`),
  KEY `idx_opp_code` (`opportunity_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报明细行子表';
```

**(3) 轻量双轨模式下的本地项目挂库表 `local_project`**
```sql
CREATE TABLE `local_project` (
  `opportunity_code` varchar(64) NOT NULL,
  `project_name` varchar(255) NOT NULL,
  `customer_name` varchar(255) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0-草稿未固化，1-正式挂档记录',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`opportunity_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本地项目兜底维度字典';
```

**(4) 审批历史回溯追踪表 `review_record`**
```sql
CREATE TABLE `review_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT,
  `report_id` bigint NOT NULL COMMENT '关联被审核周报单号',
  `reviewer_id` varchar(64) NOT NULL COMMENT '审批动作执行人工号',
  `action` varchar(16) NOT NULL COMMENT 'PASS(通过) 或 REJECT(驳回)',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '退件驳回时的文字理由',
  `review_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`record_id`),
  KEY `idx_report_id` (`report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批操作履历流水表';
```

---

## 5. 建议研发推进流程里程碑

1. **Sprint 1 (结构基础设施建立)**：完成 RBAC 权限拉通；建表 `WeeklyReport` 并跑通【双轨动态工厂热切】，打通外部 CRM 测试桩的查询通道保障架构稳定。
2. **Sprint 2 (交互表单与本地微存防丢)**：实现前端单据组件；挂载 `localStorage` 实现周期员工唯一性 Key 拦截保存机制；并跑通 168h 极限与 POST Body 黑盒正则防呆机制开发。
3. **Sprint 3 (状态机与严密的审批流程闭环)**：打通"暂存-首次提交- Leader 下切驳回-更正重报"的复杂状态节点，包含时间窗口封锁与 Admin 越权开锁豁免开发。
4. **Sprint 4 (多线程图表池与离线解析导出)**：集成 `ECharts` 构建大盘管理看板；基于 Redis 铺放异步查算缓存加速查询；建立 RabbitMQ 补偿重试防挂并开发 Excel 跨线导出器完成交付闭环。

---
*文档版本：v1.0（对应设计文档 v8.0）*  
*更新时间：2026年3月*
