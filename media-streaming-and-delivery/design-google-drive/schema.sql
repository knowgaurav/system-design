CREATE TABLE users (
    user_id UUID PRIMARY KEY,
    email TEXT NOT NULL UNIQUE
);
INSERT INTO users VALUES
    ('00000000-0000-0000-0000-000000000001', 'owner@example.test'),
    ('00000000-0000-0000-0000-000000000002', 'reader@example.test'),
    ('00000000-0000-0000-0000-000000000003', 'editor@example.test');

CREATE TABLE files (
    file_id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    user_id UUID NOT NULL REFERENCES users,
    parent_id UUID REFERENCES files,
    size BIGINT NOT NULL,
    checksum CHAR(64) NOT NULL,
    latest_version INTEGER NOT NULL,
    is_folder BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_files_parent ON files(user_id, parent_id);
CREATE INDEX idx_files_updated ON files(user_id, updated_at DESC);

CREATE TABLE file_versions (
    version_id UUID PRIMARY KEY,
    file_id UUID NOT NULL REFERENCES files,
    version_number INTEGER NOT NULL,
    size BIGINT NOT NULL,
    checksum CHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID NOT NULL REFERENCES users,
    UNIQUE(file_id, version_number)
);
CREATE TABLE blocks (
    block_hash CHAR(64) PRIMARY KEY,
    storage_path TEXT NOT NULL,
    size INTEGER NOT NULL,
    reference_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE version_blocks (
    version_id UUID NOT NULL REFERENCES file_versions,
    block_order INTEGER NOT NULL,
    block_hash CHAR(64) NOT NULL REFERENCES blocks,
    PRIMARY KEY(version_id, block_order)
);
CREATE TABLE change_positions (
    user_id UUID PRIMARY KEY REFERENCES users,
    position BIGINT NOT NULL DEFAULT 0
);
INSERT INTO change_positions(user_id) SELECT user_id FROM users;
CREATE TABLE change_log (
    user_id UUID NOT NULL REFERENCES users,
    position BIGINT NOT NULL,
    file_id UUID NOT NULL REFERENCES files,
    version_id UUID NOT NULL REFERENCES file_versions,
    path TEXT NOT NULL,
    change_type TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    trace_id TEXT NOT NULL,
    PRIMARY KEY(user_id, position)
);
CREATE TABLE upload_sessions (
    upload_id UUID PRIMARY KEY,
    payload JSONB NOT NULL
);
CREATE TABLE upload_chunks (
    upload_id UUID NOT NULL REFERENCES upload_sessions,
    chunk_number INTEGER NOT NULL,
    block_hash CHAR(64) NOT NULL,
    size INTEGER NOT NULL,
    PRIMARY KEY(upload_id, chunk_number)
);
