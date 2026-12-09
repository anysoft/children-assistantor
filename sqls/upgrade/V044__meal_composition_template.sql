CREATE TABLE meal_composition_template (
 meal_type VARCHAR(20) NOT NULL,
 slot_order INT NOT NULL,
 recipe_type VARCHAR(32) NOT NULL,
 PRIMARY KEY(meal_type,slot_order,recipe_type)
);
INSERT INTO meal_composition_template VALUES
 ('BREAKFAST',1,'STAPLE'),('BREAKFAST',1,'BREAKFAST'),('BREAKFAST',2,'MAIN_DISH'),
 ('LUNCH',1,'STAPLE'),('LUNCH',2,'MAIN_DISH'),('LUNCH',3,'SIDE_DISH'),
 ('DINNER',1,'STAPLE'),('DINNER',2,'MAIN_DISH'),('DINNER',3,'SIDE_DISH');
ALTER TABLE child_meal_plan_meal ADD source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
 ADD locked BOOLEAN NOT NULL DEFAULT FALSE, ADD locked_at DATETIME NULL, ADD locked_by BIGINT NULL;
UPDATE child_meal_plan_meal m SET source_type='AUTO_GENERATED'
 WHERE EXISTS(SELECT 1 FROM child_meal_plan_item i WHERE i.meal_plan_meal_id=m.id AND i.deleted=0)
 AND NOT EXISTS(SELECT 1 FROM child_meal_plan_item i WHERE i.meal_plan_meal_id=m.id AND i.deleted=0 AND i.item_source<>'AUTO_GENERATED');
CREATE TABLE recipe_alias(recipe_id BIGINT NOT NULL,alias_name VARCHAR(200) NOT NULL,
 PRIMARY KEY(recipe_id,alias_name), KEY idx_recipe_alias_name(alias_name));
CREATE TABLE meal_plan_operation(child_id BIGINT NOT NULL,user_id BIGINT NOT NULL,operation VARCHAR(20) NOT NULL,
 request_key VARCHAR(160) COLLATE utf8mb4_bin NOT NULL,request_hash CHAR(64) NOT NULL,result_json JSON NOT NULL,
 PRIMARY KEY(child_id,user_id,operation,request_key)) DEFAULT CHARSET=utf8mb4;
ALTER TABLE recipe_ingredient ADD ingredient_role VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN';
ALTER TABLE food_item ADD planning_group VARCHAR(32) NULL;
ALTER TABLE child_meal_plan_setting ADD composition_settings JSON NULL;
CREATE TABLE recipe_meal_type(recipe_id BIGINT NOT NULL,meal_type VARCHAR(24) NOT NULL,PRIMARY KEY(recipe_id,meal_type));
CREATE TABLE recipe_dish_role(recipe_id BIGINT NOT NULL,dish_role VARCHAR(24) NOT NULL,PRIMARY KEY(recipe_id,dish_role));
ALTER TABLE recipe ADD ingredients_complete BOOLEAN NULL;
INSERT INTO schema_version(version,description) VALUES('V044','Recipe-based meal composition');
