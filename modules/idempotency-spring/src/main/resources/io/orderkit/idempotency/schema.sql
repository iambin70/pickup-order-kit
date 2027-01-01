CREATE TABLE idempotency_record (
	idempotency_key VARCHAR(128) PRIMARY KEY,
	fingerprint VARCHAR(64) NOT NULL,
	status VARCHAR(16) NOT NULL,
	response_status INT,
	response_content_type VARCHAR(128),
	response_body LONGTEXT,
	created_at BIGINT NOT NULL,
	completed_at BIGINT,
	expires_at BIGINT NOT NULL
);
