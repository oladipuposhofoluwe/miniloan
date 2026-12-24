CREATE TABLE user_accounts (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    customer_id BIGINT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_accounts_email UNIQUE (email),
    CONSTRAINT ck_user_accounts_email_normalized CHECK (email = lower(btrim(email))),
    CONSTRAINT ck_user_accounts_role CHECK (role IN ('CUSTOMER', 'ADMIN')),
    CONSTRAINT ck_user_accounts_customer_id_for_role CHECK (role = 'ADMIN' OR customer_id IS NOT NULL),
    CONSTRAINT fk_user_accounts_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT uk_user_accounts_customer_id UNIQUE (customer_id)
);
