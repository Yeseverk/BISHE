-- Preserve the display name used when an operator creates a backup snapshot.

ALTER TABLE backup_snapshots
  ADD COLUMN created_by_name VARCHAR(80) NULL AFTER created_by_admin_id;
