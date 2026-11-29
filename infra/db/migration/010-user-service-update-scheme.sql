ALTER TABLE users
ADD COLUMN email VARCHAR(64) NOT NULL DEFAULT 'unknown';

ALTER TABLE user_profiles
DROP COLUMN name;

ALTER TABLE user_profiles
DROP COLUMN surname;

ALTER TABLE user_profiles
ADD COLUMN display_name VARCHAR(32) NOT NULL DEFAULT 'user';

ALTER TABLE user_profiles
ADD COLUMN avatar_url VARCHAR(512);

ALTER TABLE user_profiles
ADD COLUMN bio VARCHAR(1000);