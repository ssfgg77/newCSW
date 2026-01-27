CREATE TABLE order_audit (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  schwab_account_id VARCHAR(100) NOT NULL,
  action VARCHAR(50) NOT NULL,
  request_json TEXT,
  response_json TEXT,
  outcome VARCHAR(50),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
