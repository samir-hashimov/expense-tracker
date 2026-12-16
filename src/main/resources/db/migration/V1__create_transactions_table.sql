CREATE TABLE transactions (
                              id          BIGSERIAL       PRIMARY KEY,
                              type        VARCHAR(20)     NOT NULL,
                              category    VARCHAR(30)     NOT NULL,
                              amount      NUMERIC(12, 2)  NOT NULL,
                              description VARCHAR(255),
                              date        DATE            NOT NULL,
                              created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              updated_at  TIMESTAMP,

                              CONSTRAINT chk_transactions_type
                                  CHECK (type IN ('INCOME', 'EXPENSE')),
                              CONSTRAINT chk_transactions_amount
                                  CHECK (amount > 0)
);

CREATE INDEX idx_transactions_date     ON transactions (date);
CREATE INDEX idx_transactions_type     ON transactions (type);
CREATE INDEX idx_transactions_category ON transactions (category);