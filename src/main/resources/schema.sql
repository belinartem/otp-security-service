CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    login VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(500) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'USER')),
    email VARCHAR(255),
    phone VARCHAR(50),
    telegram_chat_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS otp_config (
    id INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    code_length INTEGER NOT NULL CHECK (code_length BETWEEN 4 AND 10),
    ttl_seconds INTEGER NOT NULL CHECK (ttl_seconds BETWEEN 30 AND 86400),
    updated_at TIMESTAMP NOT NULL DEFAULT now()
);

INSERT INTO otp_config (id, code_length, ttl_seconds)
VALUES (1, 6, 300)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS otp_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    operation_id VARCHAR(255) NOT NULL,
    code VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED')),
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    used_at TIMESTAMP NULL
);

CREATE INDEX IF NOT EXISTS idx_otp_codes_user_operation
    ON otp_codes(user_id, operation_id);

CREATE INDEX IF NOT EXISTS idx_otp_codes_status_expires
    ON otp_codes(status, expires_at);
