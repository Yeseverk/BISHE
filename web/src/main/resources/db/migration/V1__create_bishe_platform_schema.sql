-- bishe-service-platform MySQL 8 schema
-- The current Java runtime can still use JsonStore; this migration is the target
-- relational model for the production persistence layer.

CREATE TABLE admin_roles (
  id VARCHAR(40) NOT NULL,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(80) NOT NULL,
  description VARCHAR(255) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_roles_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE admin_permissions (
  id VARCHAR(40) NOT NULL,
  code VARCHAR(80) NOT NULL,
  name VARCHAR(80) NOT NULL,
  description VARCHAR(255) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_permissions_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE admin_role_permissions (
  role_id VARCHAR(40) NOT NULL,
  permission_id VARCHAR(40) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (role_id, permission_id),
  CONSTRAINT fk_admin_role_permissions_role FOREIGN KEY (role_id) REFERENCES admin_roles(id),
  CONSTRAINT fk_admin_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES admin_permissions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE admin_users (
  id VARCHAR(40) NOT NULL,
  name VARCHAR(80) NOT NULL,
  role_id VARCHAR(40) NOT NULL,
  token_hash CHAR(64) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  last_login_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_admin_users_role_status (role_id, status),
  CONSTRAINT fk_admin_users_role FOREIGN KEY (role_id) REFERENCES admin_roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE student_accounts (
  id VARCHAR(40) NOT NULL,
  contact_hash CHAR(64) NOT NULL,
  contact_masked VARCHAR(80) NOT NULL,
  contact_encrypted VARBINARY(1024) NULL,
  display_name VARCHAR(80) NULL,
  token_hash CHAR(64) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  last_login_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_accounts_contact_hash (contact_hash),
  UNIQUE KEY uk_student_accounts_token_hash (token_hash),
  KEY idx_student_accounts_status_login (status, last_login_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE leads (
  id VARCHAR(40) NOT NULL,
  student_account_id VARCHAR(40) NULL,
  title VARCHAR(160) NOT NULL,
  summary VARCHAR(500) NULL,
  project_type VARCHAR(120) NOT NULL,
  visual_style VARCHAR(80) NOT NULL,
  tech_stack VARCHAR(160) NOT NULL,
  deadline VARCHAR(80) NULL,
  budget_intent VARCHAR(120) NULL,
  school_requirement TEXT NULL,
  contact_hash CHAR(64) NULL,
  contact_masked VARCHAR(80) NULL,
  contact_encrypted VARBINARY(1024) NULL,
  complexity VARCHAR(40) NULL,
  quality_score INT NOT NULL DEFAULT 0,
  quality_level VARCHAR(10) NULL,
  status VARCHAR(40) NOT NULL DEFAULT 'NEW',
  owner_admin_id VARCHAR(40) NULL,
  source VARCHAR(40) NOT NULL DEFAULT 'WEB',
  close_reason VARCHAR(160) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_leads_status_created (status, created_at),
  KEY idx_leads_owner_status (owner_admin_id, status),
  KEY idx_leads_contact_hash (contact_hash),
  KEY idx_leads_student_created (student_account_id, created_at),
  CONSTRAINT fk_leads_student_account FOREIGN KEY (student_account_id) REFERENCES student_accounts(id),
  CONSTRAINT fk_leads_owner_admin FOREIGN KEY (owner_admin_id) REFERENCES admin_users(id),
  CONSTRAINT chk_leads_quality_score CHECK (quality_score BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lead_modules (
  id BIGINT NOT NULL AUTO_INCREMENT,
  lead_id VARCHAR(40) NOT NULL,
  module_name VARCHAR(80) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_lead_modules_lead_name (lead_id, module_name),
  KEY idx_lead_modules_lead_sort (lead_id, sort_order),
  CONSTRAINT fk_lead_modules_lead FOREIGN KEY (lead_id) REFERENCES leads(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lead_deliverables (
  id BIGINT NOT NULL AUTO_INCREMENT,
  lead_id VARCHAR(40) NOT NULL,
  deliverable_name VARCHAR(80) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_lead_deliverables_lead_name (lead_id, deliverable_name),
  KEY idx_lead_deliverables_lead_sort (lead_id, sort_order),
  CONSTRAINT fk_lead_deliverables_lead FOREIGN KEY (lead_id) REFERENCES leads(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lead_risk_tags (
  id BIGINT NOT NULL AUTO_INCREMENT,
  lead_id VARCHAR(40) NOT NULL,
  tag_name VARCHAR(60) NOT NULL,
  severity VARCHAR(20) NOT NULL DEFAULT 'INFO',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_lead_risk_tags_lead_tag (lead_id, tag_name),
  KEY idx_lead_risk_tags_tag (tag_name),
  CONSTRAINT fk_lead_risk_tags_lead FOREIGN KEY (lead_id) REFERENCES leads(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE internal_work_orders (
  id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NULL,
  title VARCHAR(180) NOT NULL,
  summary TEXT NULL,
  roles_text TEXT NULL,
  modules_text TEXT NULL,
  business_flow TEXT NULL,
  database_design TEXT NULL,
  backend_plan TEXT NULL,
  frontend_plan TEXT NULL,
  deployment_plan TEXT NULL,
  defense_points TEXT NULL,
  risk_summary TEXT NULL,
  raw_content MEDIUMTEXT NULL,
  version INT NOT NULL DEFAULT 1,
  created_by_admin_id VARCHAR(40) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_internal_work_orders_lead (lead_id),
  KEY idx_internal_work_orders_order (order_id),
  CONSTRAINT fk_internal_work_orders_lead FOREIGN KEY (lead_id) REFERENCES leads(id),
  CONSTRAINT fk_internal_work_orders_created_by FOREIGN KEY (created_by_admin_id) REFERENCES admin_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lead_communication_logs (
  id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NULL,
  staff_admin_id VARCHAR(40) NULL,
  channel VARCHAR(40) NOT NULL DEFAULT 'NOTE',
  content TEXT NOT NULL,
  next_follow_time DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_lead_communication_logs_lead_created (lead_id, created_at),
  KEY idx_lead_communication_logs_next_follow (next_follow_time),
  CONSTRAINT fk_lead_communication_logs_lead FOREIGN KEY (lead_id) REFERENCES leads(id) ON DELETE CASCADE,
  CONSTRAINT fk_lead_communication_logs_staff FOREIGN KEY (staff_admin_id) REFERENCES admin_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE quotes (
  id VARCHAR(40) NOT NULL,
  lead_id VARCHAR(40) NOT NULL,
  package_type VARCHAR(80) NOT NULL,
  base_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  module_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  style_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  material_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  urgent_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  deposit_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  final_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  valid_until DATETIME(3) NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
  created_by_admin_id VARCHAR(40) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_quotes_lead_created (lead_id, created_at),
  KEY idx_quotes_status_valid (status, valid_until),
  CONSTRAINT fk_quotes_lead FOREIGN KEY (lead_id) REFERENCES leads(id),
  CONSTRAINT fk_quotes_created_by FOREIGN KEY (created_by_admin_id) REFERENCES admin_users(id),
  CONSTRAINT chk_quotes_amounts_non_negative CHECK (
    base_amount >= 0 AND module_amount >= 0 AND style_amount >= 0 AND material_amount >= 0
    AND urgent_amount >= 0 AND discount_amount >= 0 AND total_amount >= 0
    AND deposit_amount >= 0 AND final_amount >= 0
  ),
  CONSTRAINT chk_quotes_total_parts CHECK (
    total_amount = base_amount + module_amount + style_amount + material_amount + urgent_amount - discount_amount
  ),
  CONSTRAINT chk_quotes_payment_parts CHECK (deposit_amount + final_amount = total_amount)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE quote_scope_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  quote_id VARCHAR(40) NOT NULL,
  content VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_quote_scope_items_quote_sort (quote_id, sort_order),
  CONSTRAINT fk_quote_scope_items_quote FOREIGN KEY (quote_id) REFERENCES quotes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE quote_pricing_notes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  quote_id VARCHAR(40) NOT NULL,
  content VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_quote_pricing_notes_quote_sort (quote_id, sort_order),
  CONSTRAINT fk_quote_pricing_notes_quote FOREIGN KEY (quote_id) REFERENCES quotes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_orders (
  id VARCHAR(40) NOT NULL,
  student_account_id VARCHAR(40) NULL,
  lead_id VARCHAR(40) NOT NULL,
  quote_id VARCHAR(40) NOT NULL,
  title VARCHAR(180) NOT NULL,
  customer_contact_hash CHAR(64) NULL,
  customer_contact_masked VARCHAR(80) NULL,
  customer_contact_encrypted VARBINARY(1024) NULL,
  total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  unpaid_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  status VARCHAR(40) NOT NULL DEFAULT 'REQUIREMENT_CONFIRMING',
  current_stage VARCHAR(80) NOT NULL DEFAULT '需求确认',
  progress_percent INT NOT NULL DEFAULT 10,
  delivery_deadline DATETIME(3) NULL,
  after_sales_deadline DATETIME(3) NULL,
  owner_admin_id VARCHAR(40) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_service_orders_lead_quote (lead_id, quote_id),
  KEY idx_service_orders_status_deadline (status, delivery_deadline),
  KEY idx_service_orders_student_updated (student_account_id, updated_at),
  KEY idx_service_orders_owner_status (owner_admin_id, status),
  CONSTRAINT fk_service_orders_student FOREIGN KEY (student_account_id) REFERENCES student_accounts(id),
  CONSTRAINT fk_service_orders_lead FOREIGN KEY (lead_id) REFERENCES leads(id),
  CONSTRAINT fk_service_orders_quote FOREIGN KEY (quote_id) REFERENCES quotes(id),
  CONSTRAINT fk_service_orders_owner FOREIGN KEY (owner_admin_id) REFERENCES admin_users(id),
  CONSTRAINT chk_service_orders_progress CHECK (progress_percent BETWEEN 0 AND 100),
  CONSTRAINT chk_service_orders_amounts CHECK (
    total_amount >= 0 AND paid_amount >= 0 AND unpaid_amount >= 0 AND paid_amount + unpaid_amount = total_amount
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE internal_work_orders
  ADD CONSTRAINT fk_internal_work_orders_order FOREIGN KEY (order_id) REFERENCES service_orders(id);

ALTER TABLE lead_communication_logs
  ADD CONSTRAINT fk_lead_communication_logs_order FOREIGN KEY (order_id) REFERENCES service_orders(id) ON DELETE CASCADE;

CREATE TABLE order_milestones (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id VARCHAR(40) NOT NULL,
  milestone_name VARCHAR(120) NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  sort_order INT NOT NULL DEFAULT 0,
  completed_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_order_milestones_order_sort (order_id, sort_order),
  CONSTRAINT fk_order_milestones_order FOREIGN KEY (order_id) REFERENCES service_orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE order_status_events (
  id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NOT NULL,
  from_status VARCHAR(40) NULL,
  to_status VARCHAR(40) NOT NULL,
  stage VARCHAR(80) NULL,
  progress_percent INT NOT NULL DEFAULT 0,
  operator_admin_id VARCHAR(40) NULL,
  note VARCHAR(255) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_order_status_events_order_created (order_id, created_at),
  CONSTRAINT fk_order_status_events_order FOREIGN KEY (order_id) REFERENCES service_orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_order_status_events_operator FOREIGN KEY (operator_admin_id) REFERENCES admin_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payments (
  id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NOT NULL,
  payment_type VARCHAR(40) NOT NULL,
  channel VARCHAR(40) NOT NULL,
  client_request_id VARCHAR(80) NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  transaction_no VARCHAR(120) NULL,
  callback_payload TEXT NULL,
  paid_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_payments_client_request (client_request_id),
  UNIQUE KEY uk_payments_transaction_no (transaction_no),
  KEY idx_payments_order_status (order_id, status),
  KEY idx_payments_created_status (created_at, status),
  CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES service_orders(id),
  CONSTRAINT chk_payments_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payment_callbacks (
  id VARCHAR(40) NOT NULL,
  payment_id VARCHAR(40) NOT NULL,
  transaction_no VARCHAR(120) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  signature_hash CHAR(64) NULL,
  payload_masked TEXT NULL,
  result VARCHAR(30) NOT NULL,
  error_message VARCHAR(255) NULL,
  received_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_payment_callbacks_payment_received (payment_id, received_at),
  KEY idx_payment_callbacks_transaction (transaction_no),
  CONSTRAINT fk_payment_callbacks_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refunds (
  id VARCHAR(40) NOT NULL,
  payment_id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NOT NULL,
  request_amount DECIMAL(12,2) NOT NULL,
  approved_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  reason VARCHAR(500) NOT NULL,
  status VARCHAR(40) NOT NULL DEFAULT 'PENDING_REVIEW',
  reviewed_by_admin_id VARCHAR(40) NULL,
  reviewed_by_name VARCHAR(80) NULL,
  reviewed_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_refunds_payment_status (payment_id, status),
  KEY idx_refunds_order_created (order_id, created_at),
  CONSTRAINT fk_refunds_payment FOREIGN KEY (payment_id) REFERENCES payments(id),
  CONSTRAINT fk_refunds_order FOREIGN KEY (order_id) REFERENCES service_orders(id),
  CONSTRAINT fk_refunds_reviewer FOREIGN KEY (reviewed_by_admin_id) REFERENCES admin_users(id),
  CONSTRAINT chk_refunds_amounts CHECK (request_amount > 0 AND approved_amount >= 0 AND approved_amount <= request_amount)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE deliverable_files (
  id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NOT NULL,
  file_name VARCHAR(160) NOT NULL,
  file_type VARCHAR(40) NOT NULL,
  storage_key VARCHAR(255) NOT NULL,
  file_url VARCHAR(500) NULL,
  file_size BIGINT NOT NULL DEFAULT 0,
  checksum_sha256 CHAR(64) NULL,
  stage VARCHAR(80) NOT NULL,
  visibility VARCHAR(30) NOT NULL DEFAULT 'STUDENT',
  uploaded_by_admin_id VARCHAR(40) NULL,
  uploaded_by_student_id VARCHAR(40) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_deliverable_files_order_stage (order_id, stage),
  KEY idx_deliverable_files_created (created_at),
  CONSTRAINT fk_deliverable_files_order FOREIGN KEY (order_id) REFERENCES service_orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_deliverable_files_admin FOREIGN KEY (uploaded_by_admin_id) REFERENCES admin_users(id),
  CONSTRAINT fk_deliverable_files_student FOREIGN KEY (uploaded_by_student_id) REFERENCES student_accounts(id),
  CONSTRAINT chk_deliverable_files_size CHECK (file_size >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE after_sales_tickets (
  id VARCHAR(40) NOT NULL,
  order_id VARCHAR(40) NOT NULL,
  student_account_id VARCHAR(40) NULL,
  category VARCHAR(40) NOT NULL,
  title VARCHAR(120) NOT NULL,
  content TEXT NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
  priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
  handler_admin_id VARCHAR(40) NULL,
  resolution TEXT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  resolved_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  KEY idx_after_sales_tickets_order_status (order_id, status),
  KEY idx_after_sales_tickets_handler_status (handler_admin_id, status),
  KEY idx_after_sales_tickets_priority_created (priority, created_at),
  CONSTRAINT fk_after_sales_tickets_order FOREIGN KEY (order_id) REFERENCES service_orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_after_sales_tickets_student FOREIGN KEY (student_account_id) REFERENCES student_accounts(id),
  CONSTRAINT fk_after_sales_tickets_handler FOREIGN KEY (handler_admin_id) REFERENCES admin_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE project_templates (
  id VARCHAR(40) NOT NULL,
  template_name VARCHAR(120) NOT NULL,
  project_type VARCHAR(120) NOT NULL,
  tech_stack VARCHAR(160) NOT NULL,
  database_template TEXT NULL,
  page_template TEXT NULL,
  delivery_template TEXT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_project_templates_type_stack (project_type, tech_stack),
  KEY idx_project_templates_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE project_template_modules (
  id BIGINT NOT NULL AUTO_INCREMENT,
  template_id VARCHAR(40) NOT NULL,
  module_name VARCHAR(80) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_template_modules_name (template_id, module_name),
  CONSTRAINT fk_project_template_modules_template FOREIGN KEY (template_id) REFERENCES project_templates(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE quote_rules (
  id VARCHAR(40) NOT NULL,
  rule_type VARCHAR(40) NOT NULL,
  match_keyword VARCHAR(120) NOT NULL,
  label VARCHAR(120) NOT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  description VARCHAR(500) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_quote_rules_type_enabled (rule_type, enabled, sort_order),
  CONSTRAINT chk_quote_rules_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE style_presets (
  id VARCHAR(40) NOT NULL,
  name VARCHAR(80) NOT NULL,
  tone VARCHAR(120) NOT NULL,
  commercial_hook VARCHAR(255) NULL,
  hero_direction TEXT NULL,
  form_direction TEXT NULL,
  table_direction TEXT NULL,
  chart_direction TEXT NULL,
  motion_direction TEXT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_style_presets_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE style_preset_palette (
  id BIGINT NOT NULL AUTO_INCREMENT,
  style_preset_id VARCHAR(40) NOT NULL,
  color_value VARCHAR(32) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_style_preset_palette_style_sort (style_preset_id, sort_order),
  CONSTRAINT fk_style_preset_palette_style FOREIGN KEY (style_preset_id) REFERENCES style_presets(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_packages (
  id VARCHAR(40) NOT NULL,
  name VARCHAR(80) NOT NULL,
  badge VARCHAR(40) NULL,
  target_user VARCHAR(160) NULL,
  description TEXT NULL,
  anchor_price DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  deposit_rate DECIMAL(5,4) NOT NULL DEFAULT 0.0000,
  visual_level VARCHAR(80) NULL,
  delivery_cycle VARCHAR(80) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_service_packages_status_sort (status, sort_order),
  CONSTRAINT chk_service_packages_money CHECK (anchor_price >= 0 AND deposit_rate >= 0 AND deposit_rate <= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_package_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  package_id VARCHAR(40) NOT NULL,
  item_type VARCHAR(30) NOT NULL,
  content VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_service_package_items_package_sort (package_id, item_type, sort_order),
  CONSTRAINT fk_service_package_items_package FOREIGN KEY (package_id) REFERENCES service_packages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE school_requirements (
  id VARCHAR(40) NOT NULL,
  scenario VARCHAR(120) NOT NULL,
  match_keyword VARCHAR(120) NOT NULL,
  recommended_stack VARCHAR(160) NULL,
  recommended_package VARCHAR(80) NULL,
  reply_script TEXT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_school_requirements_status_sort (status, sort_order),
  KEY idx_school_requirements_keyword (match_keyword)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE school_requirement_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  requirement_id VARCHAR(40) NOT NULL,
  item_type VARCHAR(30) NOT NULL,
  content VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_school_requirement_items_requirement_sort (requirement_id, item_type, sort_order),
  CONSTRAINT fk_school_requirement_items_requirement FOREIGN KEY (requirement_id) REFERENCES school_requirements(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE content_blocks (
  id VARCHAR(40) NOT NULL,
  slot VARCHAR(80) NOT NULL,
  title VARCHAR(160) NOT NULL,
  subtitle VARCHAR(255) NULL,
  body TEXT NULL,
  cta_label VARCHAR(80) NULL,
  cta_target VARCHAR(255) NULL,
  visual_tag VARCHAR(80) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_content_blocks_slot_status_sort (slot, status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE operation_logs (
  id VARCHAR(40) NOT NULL,
  actor_admin_id VARCHAR(40) NULL,
  actor_name VARCHAR(80) NOT NULL,
  action VARCHAR(80) NOT NULL,
  target_type VARCHAR(60) NOT NULL,
  target_id VARCHAR(40) NULL,
  content TEXT NULL,
  request_id VARCHAR(80) NULL,
  ip_address VARCHAR(64) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_operation_logs_target (target_type, target_id, created_at),
  KEY idx_operation_logs_actor_created (actor_admin_id, created_at),
  KEY idx_operation_logs_action_created (action, created_at),
  CONSTRAINT fk_operation_logs_actor FOREIGN KEY (actor_admin_id) REFERENCES admin_users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notification_items (
  id VARCHAR(40) NOT NULL,
  audience VARCHAR(80) NOT NULL,
  scene VARCHAR(80) NOT NULL,
  title VARCHAR(160) NOT NULL,
  content TEXT NULL,
  level VARCHAR(20) NOT NULL DEFAULT 'INFO',
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  read_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  KEY idx_notification_items_audience_read (audience, is_read, created_at),
  KEY idx_notification_items_scene_created (scene, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE traffic_events (
  id VARCHAR(40) NOT NULL,
  session_id VARCHAR(120) NOT NULL,
  event_type VARCHAR(40) NOT NULL,
  page VARCHAR(120) NOT NULL,
  target VARCHAR(120) NULL,
  source VARCHAR(80) NULL,
  detail VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_traffic_events_created_type (created_at, event_type),
  KEY idx_traffic_events_session_created (session_id, created_at),
  KEY idx_traffic_events_page_created (page, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE backup_snapshots (
  id VARCHAR(40) NOT NULL,
  snapshot_path VARCHAR(500) NOT NULL,
  total_bytes BIGINT NOT NULL DEFAULT 0,
  manifest_path VARCHAR(500) NULL,
  checksum CHAR(64) NULL,
  verification_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
  verified_at DATETIME(3) NULL,
  created_by_admin_id VARCHAR(40) NULL,
  note VARCHAR(255) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_backup_snapshots_created (created_at),
  KEY idx_backup_snapshots_status (verification_status),
  CONSTRAINT fk_backup_snapshots_created_by FOREIGN KEY (created_by_admin_id) REFERENCES admin_users(id),
  CONSTRAINT chk_backup_snapshots_total_bytes CHECK (total_bytes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE backup_snapshot_files (
  id BIGINT NOT NULL AUTO_INCREMENT,
  backup_snapshot_id VARCHAR(40) NOT NULL,
  file_name VARCHAR(160) NOT NULL,
  bytes BIGINT NOT NULL DEFAULT 0,
  checksum_sha256 CHAR(64) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_backup_snapshot_files_snapshot_file (backup_snapshot_id, file_name),
  CONSTRAINT fk_backup_snapshot_files_snapshot FOREIGN KEY (backup_snapshot_id) REFERENCES backup_snapshots(id) ON DELETE CASCADE,
  CONSTRAINT chk_backup_snapshot_files_bytes CHECK (bytes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
