CREATE TABLE user_roles (
    user_id     UUID         NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    granted_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role),
    CONSTRAINT chk_user_role CHECK (role IN ('USER', 'MODERATOR', 'ADMIN')),
    CONSTRAINT fk_user_roles_user
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_user_roles_role ON user_roles (role);

ALTER TABLE users
ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
CHECK (status IN ('ACTIVE', 'BLOCKED', 'DELETED'));