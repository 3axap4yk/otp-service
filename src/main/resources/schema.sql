-- Пользователи
CREATE TABLE IF NOT EXISTS users (
                                     id BIGSERIAL PRIMARY KEY,
                                     username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) CHECK (role IN ('ADMIN', 'USER')) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

-- Конфигурация OTP (ровно 1 запись)
CREATE TABLE IF NOT EXISTS otp_config (
                                          id INT PRIMARY KEY DEFAULT 1,
                                          code_length INT CHECK (code_length BETWEEN 4 AND 10) DEFAULT 6,
    ttl_seconds INT CHECK (ttl_seconds > 0) DEFAULT 300,
    CONSTRAINT single_row CHECK (id = 1)
    );
INSERT INTO otp_config (id, code_length, ttl_seconds)
VALUES (1, 6, 300) ON CONFLICT (id) DO NOTHING;

-- OTP-коды
CREATE TABLE IF NOT EXISTS otp_codes (
                                         id BIGSERIAL PRIMARY KEY,
                                         user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
    operation_id VARCHAR(100),
    code_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED')) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL
    );
CREATE INDEX IF NOT EXISTS idx_otp_user ON otp_codes(user_id);
CREATE INDEX IF NOT EXISTS idx_otp_expires ON otp_codes(expires_at);