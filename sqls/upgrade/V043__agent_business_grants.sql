ALTER TABLE auth_api_key MODIFY scopes TEXT NOT NULL COMMENT 'Explicit scope codes and method/path grants',
 MODIFY child_ids TEXT NOT NULL COMMENT 'Comma-separated child IDs, or * for explicitly granted account scope';
INSERT INTO schema_version(version,description) VALUES('V043','Categorized Agent business API grants');
