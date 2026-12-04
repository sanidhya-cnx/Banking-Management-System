CREATE TABLE IF NOT EXISTS customers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    balance DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT accounts_customer_fk FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT accounts_balance_nonnegative CHECK (balance >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    related_account_id BIGINT,
    transaction_type ENUM('DEPOSIT', 'WITHDRAWAL', 'TRANSFER_IN', 'TRANSFER_OUT') NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX transactions_account_history (account_id, created_at, id),
    CONSTRAINT transactions_account_fk FOREIGN KEY (account_id) REFERENCES accounts (id),
    CONSTRAINT transactions_related_account_fk FOREIGN KEY (related_account_id) REFERENCES accounts (id),
    CONSTRAINT transactions_amount_positive CHECK (amount > 0),
    CONSTRAINT transactions_related_account_check CHECK (
        (transaction_type IN ('DEPOSIT', 'WITHDRAWAL') AND related_account_id IS NULL)
        OR (transaction_type IN ('TRANSFER_IN', 'TRANSFER_OUT')
            AND related_account_id IS NOT NULL AND related_account_id <> account_id)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
