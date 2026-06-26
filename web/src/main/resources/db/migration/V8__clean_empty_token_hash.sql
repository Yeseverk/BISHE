-- 清理admin_users表中的空字符串token_hash
-- 确保唯一索引只针对非NULL值生效

-- 将空字符串改为NULL
UPDATE admin_users SET token_hash = NULL WHERE token_hash = '';
