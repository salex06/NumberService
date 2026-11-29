CREATE TYPE comment_status_enum AS ENUM ('ACTIVE', 'HIDDEN', 'DELETED');

CREATE TABLE comments (
id                  UUID PRIMARY KEY,
number_id           UUID NOT NULL,
user_id             UUID,
author_display_name VARCHAR(100) NOT NULL,
author_avatar_url   VARCHAR(500),
text                TEXT NOT NULL,
status              comment_status_enum NOT NULL DEFAULT 'ACTIVE',
created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX ix_comments_number_id ON comments (number_id, created_at DESC);
CREATE INDEX ix_comments_user_id ON comments (user_id);