CREATE TABLE auth_user (
    customer_id UUID PRIMARY KEY,
    cpf VARCHAR(11) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_auth_user_customer FOREIGN KEY (customer_id)
        REFERENCES customer (id) ON DELETE CASCADE,
    CONSTRAINT uk_auth_user_cpf UNIQUE (cpf),
    CONSTRAINT ck_auth_user_cpf_format CHECK (cpf ~ '^[0-9]{11}$')
);
