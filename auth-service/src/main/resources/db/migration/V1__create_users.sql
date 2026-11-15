CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       first_name VARCHAR(100),
                       last_name VARCHAR(100),
                       email VARCHAR(256) NOT NULL UNIQUE,
                       role VARCHAR(255) NOT NULL,
                       account_verified  BOOLEAN NOT NULL DEFAULT FALSE,
                       account_blocked   BOOLEAN NOT NULL DEFAULT FALSE,
                       account_deleted   BOOLEAN NOT NULL DEFAULT FALSE,
                       account_suspended BOOLEAN NOT NULL DEFAULT FALSE,
                       account_locked    BOOLEAN NOT NULL DEFAULT FALSE,
                       otp_code VARCHAR(100),
                       otp_code_verified BOOLEAN NOT NULL DEFAULT FALSE,
                       otp_expiry_date TIMESTAMP WITH TIME ZONE,
                       otp_attempts INT NOT NULL DEFAULT 0,
                       magic_link_token VARCHAR(255),
                       magic_link_expiry_date TIMESTAMP WITH TIME ZONE,
                       verify_magic_link_token VARCHAR(255),
                       forgot_password VARCHAR(255),
                       forgot_password_expiry_date TIMESTAMP WITH TIME ZONE,
                       reset_password VARCHAR(255),
                       failed_login_attempts INT NOT NULL DEFAULT 0,
                       locked_until TIMESTAMP WITH TIME ZONE,
                       created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                       updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_user_email ON users (email);
CREATE INDEX idx_user_magic_token ON users (magic_link_token);
CREATE INDEX idx_user_forgot_pw ON users (forgot_password);