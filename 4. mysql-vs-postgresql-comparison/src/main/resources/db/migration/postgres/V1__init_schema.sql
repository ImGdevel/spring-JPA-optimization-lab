-- 공통 스키마 (PostgreSQL 15+)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS citext;

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    external_id UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    bio TEXT,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE TABLE posts (
    id BIGSERIAL PRIMARY KEY,
    external_id UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    status VARCHAR(30) NOT NULL,
    metadata JSONB,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

CREATE TABLE comments (
    id BIGSERIAL PRIMARY KEY,
    external_id UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    post_id BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    version BIGINT DEFAULT 0
);

-- 인덱스
CREATE INDEX idx_posts_user_status ON posts (user_id, status);
CREATE INDEX idx_posts_created_at_desc ON posts (created_at DESC);
CREATE INDEX idx_posts_metadata_gin ON posts USING GIN (metadata jsonb_path_ops);
CREATE INDEX idx_comments_post_created_at ON comments (post_id, created_at DESC);
