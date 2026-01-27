CREATE TABLE schwab_accounts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  connection_id BIGINT NOT NULL,
  schwab_account_id VARCHAR(100) NOT NULL,
  display_account_number VARCHAR(100),
  nickname VARCHAR(100),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_schwab_accounts_connection FOREIGN KEY (connection_id) REFERENCES schwab_connections(id)
);
