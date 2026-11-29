CREATE TABLE tags (
    id          UUID         PRIMARY KEY,
    code        VARCHAR(50)  NOT NULL UNIQUE,
    label       VARCHAR(100) NOT NULL,
    weight      INT          NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

ALTER TABLE tags
ADD CONSTRAINT chk_tag_weight CHECK (weight BETWEEN 1 AND 50);

CREATE TABLE number_tags (
    number_id   UUID         NOT NULL,
    tag_id      UUID         NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    assigned_by UUID,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_number_tags PRIMARY KEY (number_id, tag_id)
);

CREATE INDEX ix_number_tags_tag_id ON number_tags (tag_id);

INSERT INTO tags (id, code, label, weight) VALUES
(gen_random_uuid(), 'SPAM',          'Спам',              30),
(gen_random_uuid(), 'FRAUD',         'Мошенничество',     50),
(gen_random_uuid(), 'TELEMARKETER',  'Реклама',           20),
(gen_random_uuid(), 'DEBT_COLLECTOR','Коллекторы',        15),
(gen_random_uuid(), 'SILENT_CALL',   'Молчаливые звонки', 10),
(gen_random_uuid(), 'DELIVERY',      'Доставка',           1),
(gen_random_uuid(), 'BANK',          'Банк',               1),
(gen_random_uuid(), 'GOVERNMENT',    'Государство',        1)
ON CONFLICT (code) DO NOTHING;