-- Version columns for mutable business records. These are the foundation for
-- optimistic concurrency checks and audit-grade change tracking.

ALTER TABLE leads
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;

ALTER TABLE quotes
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;

ALTER TABLE service_orders
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;

ALTER TABLE payments
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;

ALTER TABLE refunds
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;

ALTER TABLE deliverable_files
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER created_at;

ALTER TABLE after_sales_tickets
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER resolved_at;

ALTER TABLE student_accounts
  ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER updated_at;
