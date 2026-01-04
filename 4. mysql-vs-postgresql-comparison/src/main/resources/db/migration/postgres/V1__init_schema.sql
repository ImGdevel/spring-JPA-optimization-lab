-- 주문/결제 도메인 스키마 (PostgreSQL 15+)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    external_id UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,
    external_id UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    total_amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    metadata JSONB,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE TABLE order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_code VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    price NUMERIC(18,2) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
    provider VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    metadata JSONB,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW()
);

-- 인덱스
CREATE INDEX idx_orders_user_status ON orders (user_id, status);
CREATE INDEX idx_orders_created_at_desc ON orders (created_at DESC);
CREATE INDEX idx_orders_metadata_gin ON orders USING GIN (metadata jsonb_path_ops);
CREATE INDEX idx_payments_status_provider ON payments (status, provider);
