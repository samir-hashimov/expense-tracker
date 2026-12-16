CREATE TABLE users (
                       id         BIGSERIAL    PRIMARY KEY,
                       full_name  VARCHAR(100) NOT NULL,
                       email      VARCHAR(150) NOT NULL,
                       password   VARCHAR(255) NOT NULL,
                       created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE refresh_tokens (
                                id          BIGSERIAL    PRIMARY KEY,
                                token       VARCHAR(100) NOT NULL,
                                user_id     BIGINT       NOT NULL,
                                expiry_date TIMESTAMP    NOT NULL,
                                revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
                                created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT uk_refresh_tokens_token UNIQUE (token),
                                CONSTRAINT fk_refresh_tokens_user
                                    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);

DELETE FROM transactions;

ALTER TABLE transactions ADD COLUMN user_id BIGINT NOT NULL;

ALTER TABLE transactions
    ADD CONSTRAINT fk_transactions_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

CREATE INDEX idx_transactions_user_date ON transactions (user_id, date);

/*
DELETE FROM transactions sətri ona görədir ki, indiki test məlumatlarının sahibi yoxdur və NOT NULL sütun əlavə etmək mümkün olmazdı.
Real məlumatın olsaydı başqa yol seçərdik, amma indi yalnız test datası var.
*/