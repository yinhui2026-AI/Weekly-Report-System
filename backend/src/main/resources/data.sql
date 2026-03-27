-- 初始超级管理员 admin/admin123
INSERT IGNORE INTO `sys_user` (id, username, email, password, role_type) 
VALUES (1, 'admin', 'admin@weeklyreport.com', 'admin123', 'ADMIN');

-- 初始字段配置：填报页
INSERT IGNORE INTO `sys_field_config` (id, page_path, field_key, field_label, is_visible) VALUES 
(1, 'REPORT_FILL', 'project_name', '所在项目', 1),
(2, 'REPORT_FILL', 'work_type', '工作分类', 1),
(3, 'REPORT_FILL', 'work_hours', '投入工时', 1),
(4, 'REPORT_FILL', 'this_week_progress', '本周进度', 1),
(5, 'REPORT_FILL', 'next_plan', '下周计划', 1);

-- 初始字段配置：审批页
INSERT IGNORE INTO `sys_field_config` (id, page_path, field_key, field_label, is_visible) VALUES 
(6, 'REPORT_APPROVE', 'reject_reason', '驳回原因', 1);

-- 初始字段配置：看板页
INSERT IGNORE INTO `sys_field_config` (id, page_path, field_key, field_label, is_visible) VALUES 
(7, 'DASHBOARD', 'total_investment', '总计投入概览', 1);
