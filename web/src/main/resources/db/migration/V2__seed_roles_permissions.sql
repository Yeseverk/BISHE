-- Baseline RBAC data. Admin accounts are created by application bootstrap or an ops script
-- because their token hashes must come from deployment secrets.

INSERT INTO admin_roles (id, code, name, description, status) VALUES
  ('ROLE-SUPER', 'SUPER_ADMIN', '超级管理员', '全平台配置、财务、内容、权限、备份与审计', 'ACTIVE'),
  ('ROLE-CS', 'CUSTOMER_SERVICE', '客服顾问', '线索跟进、沟通记录、报价与售后受理', 'ACTIVE'),
  ('ROLE-PM', 'PROJECT_OWNER', '项目负责人', '订单推进、交付登记、模板协作与售后处理', 'ACTIVE'),
  ('ROLE-DEV', 'DEVELOPER', '开发/辅导人员', '需求单查看、交付资料登记与售后协助', 'ACTIVE'),
  ('ROLE-FIN', 'FINANCE', '财务', '支付流水、退款审核、收入与对账', 'ACTIVE')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  status = VALUES(status);

INSERT INTO admin_permissions (id, code, name, description) VALUES
  ('PERM-USER-READ', 'user:read', '查看管理员', '查看后台用户和角色'),
  ('PERM-LEAD-READ', 'lead:read', '查看线索', '查看线索列表和详情'),
  ('PERM-LEAD-WRITE', 'lead:write', '管理线索', '更新线索状态、归属和沟通记录'),
  ('PERM-QUOTE-READ', 'quote:read', '查看报价', '查看报价记录'),
  ('PERM-QUOTE-WRITE', 'quote:write', '生成报价', '为线索生成报价'),
  ('PERM-ORDER-READ', 'order:read', '查看订单', '查看订单和阶段进度'),
  ('PERM-ORDER-WRITE', 'order:write', '管理订单', '创建订单、推进状态和分配负责人'),
  ('PERM-PAYMENT-READ', 'payment:read', '查看支付', '查看支付流水'),
  ('PERM-PAYMENT-WRITE', 'payment:write', '管理支付', '创建支付单和同步支付状态'),
  ('PERM-REFUND-READ', 'refund:read', '查看退款', '查看退款申请'),
  ('PERM-REFUND-WRITE', 'refund:write', '审核退款', '发起和审核退款'),
  ('PERM-DELIVERABLE-READ', 'deliverable:read', '查看交付', '查看交付资料'),
  ('PERM-DELIVERABLE-WRITE', 'deliverable:write', '登记交付', '登记交付资料和用户上传材料'),
  ('PERM-TEMPLATE-READ', 'template:read', '查看模板', '查看项目模板库'),
  ('PERM-TICKET-READ', 'ticket:read', '查看售后', '查看售后工单'),
  ('PERM-TICKET-WRITE', 'ticket:write', '处理售后', '受理、流转和解决售后工单'),
  ('PERM-CONTENT-READ', 'content:read', '查看内容', '查看内容配置'),
  ('PERM-CONTENT-WRITE', 'content:write', '管理内容', '管理前台内容块'),
  ('PERM-QUOTE-RULE-READ', 'quote-rule:read', '查看报价规则', '查看报价规则库'),
  ('PERM-QUOTE-RULE-WRITE', 'quote-rule:write', '管理报价规则', '维护报价规则库'),
  ('PERM-STYLE-READ', 'style:read', '查看风格库', '查看风格预设'),
  ('PERM-STYLE-WRITE', 'style:write', '管理风格库', '维护风格预设'),
  ('PERM-CATALOG-READ', 'catalog:read', '查看商品配置', '查看套餐和学校要求配置'),
  ('PERM-CATALOG-WRITE', 'catalog:write', '管理商品配置', '维护套餐和学校要求配置'),
  ('PERM-BACKUP-READ', 'backup:read', '查看备份', '查看和校验备份快照'),
  ('PERM-BACKUP-WRITE', 'backup:write', '创建备份', '创建数据备份快照'),
  ('PERM-ANALYTICS-READ', 'analytics:read', '查看数据', '查看经营、流量和系统健康数据'),
  ('PERM-AUDIT-READ', 'audit:read', '查看审计', '查看操作日志'),
  ('PERM-NOTIFICATION-READ', 'notification:read', '查看通知', '查看后台通知'),
  ('PERM-NOTIFICATION-WRITE', 'notification:write', '管理通知', '标记通知和处理提醒')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description);

INSERT IGNORE INTO admin_role_permissions (role_id, permission_id)
SELECT 'ROLE-SUPER', id FROM admin_permissions;

INSERT IGNORE INTO admin_role_permissions (role_id, permission_id)
SELECT 'ROLE-CS', id FROM admin_permissions
WHERE code IN (
  'lead:read', 'lead:write', 'quote:read', 'quote:write',
  'order:read', 'ticket:read', 'ticket:write', 'analytics:read',
  'content:read', 'style:read', 'catalog:read',
  'notification:read', 'notification:write'
);

INSERT IGNORE INTO admin_role_permissions (role_id, permission_id)
SELECT 'ROLE-PM', id FROM admin_permissions
WHERE code IN (
  'lead:read', 'quote:read', 'order:read', 'order:write',
  'deliverable:read', 'deliverable:write', 'template:read',
  'ticket:read', 'ticket:write', 'analytics:read',
  'style:read', 'catalog:read', 'notification:read', 'notification:write'
);

INSERT IGNORE INTO admin_role_permissions (role_id, permission_id)
SELECT 'ROLE-DEV', id FROM admin_permissions
WHERE code IN (
  'lead:read', 'order:read', 'deliverable:read', 'deliverable:write',
  'template:read', 'ticket:read', 'style:read', 'catalog:read'
);

INSERT IGNORE INTO admin_role_permissions (role_id, permission_id)
SELECT 'ROLE-FIN', id FROM admin_permissions
WHERE code IN (
  'lead:read', 'quote:read', 'order:read', 'payment:read', 'payment:write',
  'refund:read', 'refund:write', 'analytics:read',
  'notification:read', 'notification:write'
);
