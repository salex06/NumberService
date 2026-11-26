-- ============================================================
-- 0. Предварительная проверка: если imsi длиннее 15 — почистим
--    (баг генератора: mcc(3) + mnc(3) + msin(10) = 16 для IN)
-- ============================================================
UPDATE hlr_subscribers
SET imsi = substring(imsi FROM 1 FOR 15)
    WHERE length(imsi) > 15;

-- ============================================================
-- 1. Добавить home_country, home_city (сначала nullable)
-- ============================================================
ALTER TABLE hlr_subscribers
ADD COLUMN IF NOT EXISTS home_country CHAR(2),
ADD COLUMN IF NOT EXISTS home_city    VARCHAR(100);

-- ============================================================
-- 2. Заполнить home_country по mcc (ISO 3166-1 alpha-2)
-- ============================================================
UPDATE hlr_subscribers
SET home_country = CASE mcc
WHEN '250' THEN 'RU'
WHEN '257' THEN 'BY'
WHEN '282' THEN 'GE'
WHEN '310' THEN 'US'
WHEN '262' THEN 'DE'
WHEN '208' THEN 'FR'
WHEN '222' THEN 'IT'
WHEN '214' THEN 'ES'
WHEN '440' THEN 'JP'
WHEN '460' THEN 'CN'
WHEN '724' THEN 'BR'
WHEN '404' THEN 'IN'
WHEN '405' THEN 'IN'
WHEN '505' THEN 'AU'
WHEN '450' THEN 'KR'
WHEN '334' THEN 'MX'
WHEN '286' THEN 'TR'
WHEN '602' THEN 'EG'
WHEN '655' THEN 'ZA'
ELSE 'ZZ'
END
WHERE home_country IS NULL;

-- ============================================================
-- 3. Заполнить home_city: сначала location, иначе — дефолт страны
-- ============================================================
UPDATE hlr_subscribers
SET home_city = COALESCE(
    location,
    CASE home_country
    WHEN 'RU' THEN 'Moscow'
    WHEN 'US' THEN 'San Francisco'
    WHEN 'BY' THEN 'Minsk'
    WHEN 'GE' THEN 'Tbilisi'
    WHEN 'DE' THEN 'Berlin'
    WHEN 'FR' THEN 'Paris'
    WHEN 'IT' THEN 'Rome'
    WHEN 'ES' THEN 'Madrid'
    WHEN 'JP' THEN 'Tokyo'
    WHEN 'CN' THEN 'Beijing'
    WHEN 'BR' THEN 'Brasilia'
    WHEN 'IN' THEN 'New Delhi'
    WHEN 'AU' THEN 'Canberra'
    WHEN 'KR' THEN 'Seoul'
    WHEN 'MX' THEN 'Mexico City'
    WHEN 'TR' THEN 'Ankara'
    WHEN 'EG' THEN 'Cairo'
    WHEN 'ZA' THEN 'Pretoria'
    ELSE 'UNKNOWN'
    END,
    'UNKNOWN'
)
WHERE home_city IS NULL;

-- ============================================================
-- 4. Сделать home_country / home_city NOT NULL
-- ============================================================
ALTER TABLE hlr_subscribers
ALTER COLUMN home_country SET NOT NULL,
ALTER COLUMN home_city    SET NOT NULL;

-- ============================================================
-- 5. Ужесточить imsi: VARCHAR(20) → VARCHAR(15)
--    (после чистки в шаге 0 данные должны помещаться)
-- ============================================================
ALTER TABLE hlr_subscribers
ALTER COLUMN imsi TYPE VARCHAR(15);

-- ============================================================
-- 6. Добавить CHECK-constraints (idempotent — DROP IF EXISTS + ADD)
-- ============================================================
ALTER TABLE hlr_subscribers
DROP CONSTRAINT IF EXISTS chk_imsi_format,
DROP CONSTRAINT IF EXISTS chk_mcc_format,
DROP CONSTRAINT IF EXISTS chk_mnc_format,
DROP CONSTRAINT IF EXISTS chk_home_country,
DROP CONSTRAINT IF EXISTS chk_roaming_country_format,
DROP CONSTRAINT IF EXISTS chk_location_nonempty;

ALTER TABLE hlr_subscribers
ADD CONSTRAINT chk_imsi_format           CHECK (imsi ~ '^[0-9]{15}$'),
ADD CONSTRAINT chk_mcc_format            CHECK (mcc  ~ '^[0-9]{3}$'),
ADD CONSTRAINT chk_mnc_format            CHECK (mnc  ~ '^[0-9]{2,3}$'),
ADD CONSTRAINT chk_home_country          CHECK (home_country ~ '^[A-Z]{2}$'),
ADD CONSTRAINT chk_roaming_country_format CHECK (
    roaming_country IS NULL OR roaming_country ~ '^[A-Z]{2}$'
),
ADD CONSTRAINT chk_location_nonempty     CHECK (
    location IS NULL OR char_length(location) > 0
);

-- ============================================================
-- 7. Триггер: last_updated_at обновляется ТОЛЬКО при изменении
--    «сетевых» полей. simulated_at — не входит в список,
--    иначе поле теряет смысл (обновляется на каждом lookup).
-- ============================================================
CREATE OR REPLACE FUNCTION trg_hlr_set_updated_at() RETURNS trigger AS $$
BEGIN
IF  NEW.origin_network  IS DISTINCT FROM OLD.origin_network
OR NEW.current_network IS DISTINCT FROM OLD.current_network
OR NEW.is_ported       IS DISTINCT FROM OLD.is_ported
OR NEW.is_roaming      IS DISTINCT FROM OLD.is_roaming
OR NEW.roaming_country IS DISTINCT FROM OLD.roaming_country
OR NEW.live_status     IS DISTINCT FROM OLD.live_status
OR NEW.location        IS DISTINCT FROM OLD.location
OR NEW.msc_address     IS DISTINCT FROM OLD.msc_address
THEN
NEW.last_updated_at = NOW();
END IF;
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS hlr_set_updated_at ON hlr_subscribers;
CREATE TRIGGER hlr_set_updated_at
BEFORE UPDATE ON hlr_subscribers
FOR EACH ROW EXECUTE FUNCTION trg_hlr_set_updated_at();

-- ============================================================
-- 8. Индекс на home_country
-- ============================================================
CREATE INDEX IF NOT EXISTS ix_hlr_home_country
ON hlr_subscribers (home_country);