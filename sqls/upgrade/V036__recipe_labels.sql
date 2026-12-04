ALTER TABLE recipe ADD COLUMN breakfast BOOLEAN NOT NULL DEFAULT FALSE,
 ADD COLUMN main_meal BOOLEAN NOT NULL DEFAULT FALSE,
 ADD COLUMN school BOOLEAN NOT NULL DEFAULT FALSE,
 ADD COLUMN home BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE recipe SET breakfast=TRUE, recipe_type='OTHER' WHERE recipe_type='BREAKFAST';

INSERT INTO schema_version(version, description) VALUES ('V036', 'Recipe meal and location labels') ON DUPLICATE KEY UPDATE version = 'V036';
