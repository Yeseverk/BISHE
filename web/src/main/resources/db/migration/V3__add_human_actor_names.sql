-- Preserve human-readable operator labels that are not always admin/student IDs.

ALTER TABLE deliverable_files
  ADD COLUMN uploaded_by_name VARCHAR(80) NULL AFTER uploaded_by_student_id;

ALTER TABLE after_sales_tickets
  ADD COLUMN handler_name VARCHAR(80) NULL AFTER handler_admin_id;
