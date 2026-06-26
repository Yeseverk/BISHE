UPDATE admin_users SET token_hash = NULL WHERE token_hash = '';

CREATE UNIQUE INDEX idx_admin_users_token_hash ON admin_users(token_hash);
