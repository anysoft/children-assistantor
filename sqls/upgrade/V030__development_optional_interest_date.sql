-- An unknown interest start is not an invented historical date.
ALTER TABLE child_interest_strength MODIFY started_date DATE NULL;
INSERT INTO schema_version(version,description) VALUES('V030','Allow unknown interest start date');
