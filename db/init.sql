-- 3. Dar poderes ao usuário para ele poder criar/alterar tabelas
ALTER DATABASE loghub OWNER TO loghub;
GRANT ALL PRIVILEGES ON DATABASE loghub TO loghub;

-- ============================================================
-- LogHub — DDL inicial (PostgreSQL 16)
-- Executado automaticamente pelo entrypoint do Docker Postgres.
-- ============================================================

-- Função utilitária para atualizar coluna updated_at
CREATE OR REPLACE FUNCTION public.fn_atualizar_atualizado_em()
RETURNS trigger AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ============================================================
-- Public — Products & Logistics Module (Current Schema)
-- ============================================================

-- 1. STORAGE LOCATION TABLE (Prerequisito para a FK de produtos)
CREATE TABLE IF NOT EXISTS tb_storage_location (
    storage_location_id  BIGSERIAL         PRIMARY KEY,
    corridor             VARCHAR(100)      NOT NULL,
    shelf                VARCHAR(100)      NOT NULL,
    drawer_box           VARCHAR(100)      NOT NULL
);

-- 2. PRODUCTS TABLE
CREATE TABLE IF NOT EXISTS tb_products (
    id                   BIGSERIAL         PRIMARY KEY,
    version              BIGINT NOT NULL DEFAULT 0,
    sku_code             VARCHAR(255)      NOT NULL,
    part_number          VARCHAR(255)      NOT NULL,
    oem                  VARCHAR(255)      NOT NULL,
    name                 VARCHAR(255)      NOT NULL,
    description          TEXT,
    stock_quantity       INT4              NOT NULL DEFAULT 0,
    price                NUMERIC(10,2)     NOT NULL,
    storage_location_id  INT4,
    cod_inter            VARCHAR(255),
    is_active            BOOL              NOT NULL DEFAULT TRUE,
    minstock             INT4              NOT NULL DEFAULT 5, -- Mapeado exatamente como na imagem ab.png
    registration_date    TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    CONSTRAINT uk_product_sku UNIQUE (sku_code),
    CONSTRAINT fk_product_storage_location FOREIGN KEY (storage_location_id) 
        REFERENCES tb_storage_location(storage_location_id)
);

-- ============================================================
-- PUBLIC — Usuários
-- ============================================================


CREATE TABLE IF NOT EXISTS tb_users (

    id BIGSERIAL PRIMARY KEY,

    account_locked BOOLEAN NOT NULL DEFAULT FALSE,
    address VARCHAR(255) NOT NULL,
    cpf VARCHAR(11) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    email VARCHAR(150) NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    inactivated_at TIMESTAMP,
    last_name VARCHAR(50) NOT NULL,
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(15),
    role VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_users_cpf UNIQUE (cpf),
    CONSTRAINT uk_users_email UNIQUE (email),

    CONSTRAINT chk_users_cpf_length 
        CHECK (char_length(cpf) = 11),

    CONSTRAINT chk_users_role 
        CHECK (role IN ('ROLE_ADMIN', 'ROLE_STOCKKEEPER', 'ROLE_CASHIER')),

    CONSTRAINT chk_users_status 
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TRIGGER trg_usuario_atualizado_em
    BEFORE UPDATE ON tb_users
    FOR EACH ROW EXECUTE FUNCTION fn_atualizar_atualizado_em();


-- ============================================================
-- PUBLIC — Password Reset Tokens
-- ============================================================

CREATE TABLE IF NOT EXISTS tb_password_reset_tokens (

    id BIGSERIAL PRIMARY KEY,

    token VARCHAR(255) NOT NULL,
    email VARCHAR(150) NOT NULL,

    expires_at TIMESTAMP NOT NULL,

    used BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT uk_password_reset_token UNIQUE (token)
);

-- ============================================================
-- PUBLIC — Vendas
-- ============================================================

CREATE TABLE IF NOT EXISTS sale (
    sale_id            INTEGER           GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_date          TIMESTAMP         NOT NULL,
    total_value         NUMERIC(10,2)     NOT NULL,
    total_discount      NUMERIC(10,2)     NOT NULL DEFAULT 0,
    final_value         NUMERIC(10,2)     NOT NULL,
    payment_method     VARCHAR(20)       NOT NULL,
    status              VARCHAR(20)       NOT NULL DEFAULT 'PENDING',
    observation          VARCHAR(500),
    user_id              BIGINT            NOT NULL,
    CONSTRAINT chk_sale_status CHECK (status IN ('PENDING','CONFIRMED','COMPLETED','CANCELLED')),
    CONSTRAINT chk_sale_payment_method CHECK (payment_method IN ('CASH','CREDIT_CARD','DEBIT_CARD','PIX')),
    CONSTRAINT fk_sale_user FOREIGN KEY (user_id) REFERENCES tb_users(id)
);

CREATE TABLE IF NOT EXISTS sale_item (
    item_id         INTEGER           GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_id        INTEGER           NOT NULL,
    product_id      INTEGER           NOT NULL,
    quantity      INTEGER           NOT NULL,
    unit_price  NUMERIC(12,2)     NOT NULL,
    discount        NUMERIC(12,2)     DEFAULT 0,
    subtotal    NUMERIC(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_sale_item_sale   FOREIGN KEY (sale_id)   REFERENCES sale(sale_id),
    CONSTRAINT fk_sale_item_tb_products FOREIGN KEY (product_id) REFERENCES tb_products(id)
);

-- ============================================================
-- PUBLIC — Audit Logs
-- ============================================================

CREATE TABLE IF NOT EXISTS audit_logs (
    id              SERIAL          PRIMARY KEY,
    event_id        TEXT            NOT NULL,
    type_event      TEXT            NOT NULL,
    data            TEXT,                                   -- Dados Json
    "user"          TEXT,
    "timestamp"     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    "user_id"       TEXT,
    status          TEXT            NOT NULL,               -- SUCCESS | FAILURE
    message_error   TEXT,
    topic           TEXT,                                   -- Nome do tópico Kafka
    sale_id         INTEGER,                                -- ID da venda relacionada (se aplicável)
    CONSTRAINT audit_logs_status_check CHECK (status IN ('SUCCESS','FAILURE'))
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_event_id    ON audit_logs (event_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_status      ON audit_logs (status);
CREATE INDEX IF NOT EXISTS idx_audit_logs_timestamp   ON audit_logs ("timestamp");

-- ============================================================
-- PUBLIC — Alerts
-- ============================================================

CREATE TABLE IF NOT EXISTS alerts (
    id              SERIAL          PRIMARY KEY,
    type            TEXT            NOT NULL,
    product_code    TEXT,
    title           TEXT            NOT NULL,
    description     TEXT            NOT NULL,
    tag             TEXT            NOT NULL,
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- ============================================================
-- PUBLIC — Payment
-- ============================================================

CREATE TABLE tb_payment (
    id              BIGSERIAL PRIMARY KEY,
    event_id        VARCHAR(36) NOT NULL UNIQUE,
    sale_id         BIGINT NOT NULL,
    status          VARCHAR(20) NOT NULL,
    processed_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_event_id
    ON tb_payment(event_id);
CREATE INDEX idx_payment_sale_id
    ON tb_payment(sale_id);

-- =========================================================
-- N8N
-- =========================================================

-- Extensão necessária para trabalhar com vetores
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS n8n_chat_histories (
    id SERIAL PRIMARY KEY,
    session_id VARCHAR(255) NOT NULL,
    message JSONB NOT NULL
);

CREATE TABLE IF NOT EXISTS document_vectors (
    id BIGSERIAL PRIMARY KEY,
    content TEXT,
    metadata JSONB,
    embedding VECTOR(1536)
);

-- ============================================================
-- Seed data
-- ============================================================

-- Admin user (senha: admin123, bcrypt)
INSERT INTO tb_users (
    full_name,
    first_name,
    last_name,
    cpf,
    email,
    password,
    address,
    phone,
    role,
    status,
    account_locked,
    created_at,
    updated_at,
    must_change_password
)
VALUES (
    'Leonardo Teixeira',
    'Leonardo',
    'Teixeira',
    '00000000000',
    'leonardo@loja.com',
    '$2a$12$6o8ktCDvOEpz95a01C0vNeJbS5aRj2KEqBFvPKJbwBL49MugXZqOW',
    'Tão tão distante',
    '(24)99999-9999',
    'ROLE_ADMIN',
    'ACTIVE',
    'FALSE',
    '2026-07-13 14:50:12',
    '2026-07-13 14:50:12',
    'TRUE'
)
ON CONFLICT (email) DO NOTHING;