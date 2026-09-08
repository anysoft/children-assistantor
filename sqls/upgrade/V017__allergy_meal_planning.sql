-- Allergy & Meal Planning Core V1
CREATE TABLE allergen_definition (
 id BIGINT NOT NULL PRIMARY KEY,
 allergen_code VARCHAR(64) NOT NULL,
 name_cn VARCHAR(500) NULL,
 name_en VARCHAR(500) NULL,
 category VARCHAR(64) NULL,
 description TEXT NULL,
 sort_order INT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_allergen_code(allergen_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE food_allergen_mapping (
 id BIGINT NOT NULL PRIMARY KEY,
 food_id BIGINT NOT NULL,
 allergen_id BIGINT NOT NULL,
 relation_type VARCHAR(64) NOT NULL,
 data_source VARCHAR(64) NULL,
 data_quality VARCHAR(64) NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_food_allergen(food_id,allergen_id), KEY idx_food_allergen(allergen_id,relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_allergy (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 allergen_id BIGINT NOT NULL,
 allergy_status VARCHAR(64) NOT NULL,
 severity_level VARCHAR(64) NOT NULL,
 diagnosis_source VARCHAR(64) NOT NULL,
 diagnosed_at DATE NULL,
 avoidance_level VARCHAR(64) NOT NULL,
 medical_note TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_child_allergen(child_id,allergen_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_allergy_reaction (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 event_at DATETIME(6) NULL,
 food_id BIGINT NULL,
 meal_id BIGINT NULL,
 allergen_id BIGINT NULL,
 suspected_food_text VARCHAR(64) NULL,
 symptom_summary VARCHAR(500) NULL,
 severity_level VARCHAR(64) NOT NULL,
 treatment_note TEXT NULL,
 medical_visit_required TINYINT(1) NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_reaction_child_time(child_id,event_at,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_food_preference (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 food_id BIGINT NULL,
 food_category VARCHAR(64) NULL,
 preference_type VARCHAR(64) NULL,
 preference_level INT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_preference_child_food(child_id,food_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_code VARCHAR(64) NULL,
 name_cn VARCHAR(500) NULL,
 name_en VARCHAR(500) NULL,
 recipe_type VARCHAR(64) NULL,
 description TEXT NULL,
 instructions TEXT NULL,
 prep_minutes INT NULL,
 cook_minutes INT NULL,
 difficulty VARCHAR(64) NULL,
 serving_count DECIMAL(20,6) NULL,
 source_type VARCHAR(64) NULL,
 source_reference TEXT NULL,
 owner_user_id BIGINT NULL,
 visibility VARCHAR(64) NULL,
 verified TINYINT(1) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_recipe_code(recipe_code), KEY idx_recipe_type(recipe_type,status,verified)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe_ingredient (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_id BIGINT NOT NULL,
 food_id BIGINT NOT NULL,
 amount DECIMAL(20,6) NULL,
 unit VARCHAR(64) NULL,
 serving_id BIGINT NULL,
 grams_equivalent DECIMAL(20,6) NULL,
 ml_equivalent DECIMAL(20,6) NULL,
 is_optional TINYINT(1) NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_recipe_ingredient(recipe_id,food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe_nutrition_value (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_id BIGINT NOT NULL,
 nutrient_id BIGINT NOT NULL,
 amount_per_serving DECIMAL(20,6) NULL,
 coverage_percent DECIMAL(20,6) NULL,
 calculation_version VARCHAR(64) NULL,
 calculated_at DATETIME(6) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_recipe_nutrient(recipe_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_setting (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 enabled TINYINT(1) NULL,
 default_plan_days INT NULL,
 target_strategy VARCHAR(64) NULL,
 allergen_policy VARCHAR(64) NULL,
 max_recipe_repeat_per_week INT NULL,
 max_food_repeat_per_day INT NULL,
 prefer_recent_deficit_compensation TINYINT(1) NULL,
 prefer_favorite_food TINYINT(1) NULL,
 avoid_disliked_food TINYINT(1) NULL,
 max_prep_minutes INT NULL,
 max_cook_minutes INT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_setting_child(child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 plan_type VARCHAR(64) NOT NULL,
 start_date DATE NOT NULL,
 end_date DATE NOT NULL,
 plan_status VARCHAR(64) NOT NULL,
 generation_type VARCHAR(64) NOT NULL,
 nutrition_standard_code VARCHAR(64) NULL,
 based_on_start_date DATE NULL,
 based_on_end_date DATE NULL,
 version INT NULL,
 generation_explanation TEXT NULL,
 validation_warnings TEXT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_child_dates(child_id,start_date,end_date,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_day (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_id BIGINT NOT NULL,
 plan_date DATE NOT NULL,
 target_energy_kcal DECIMAL(20,6) NULL,
 nutrition_score DECIMAL(20,6) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_day(meal_plan_id,plan_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_meal (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_day_id BIGINT NOT NULL,
 meal_type VARCHAR(64) NOT NULL,
 planned_time TIME NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 actual_meal_id BIGINT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_meal_day(meal_plan_day_id,sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_item (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_meal_id BIGINT NOT NULL,
 recipe_id BIGINT NULL,
 food_id BIGINT NULL,
 planned_serving_amount DECIMAL(20,6) NULL,
 planned_grams DECIMAL(20,6) NULL,
 planned_ml DECIMAL(20,6) NULL,
 item_source VARCHAR(64) NULL,
 locked TINYINT(1) NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 food_name VARCHAR(500) NULL,
 recipe_name VARCHAR(500) NULL,
 source_version VARCHAR(64) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_item_meal(meal_plan_meal_id,sort_order), KEY idx_plan_item_food(food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_nutrition (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_day_id BIGINT NOT NULL,
 nutrient_id BIGINT NOT NULL,
 planned_amount DECIMAL(20,6) NULL,
 target_amount DECIMAL(20,6) NULL,
 completion_percent DECIMAL(20,6) NULL,
 coverage_percent DECIMAL(20,6) NULL,
 reference_type VARCHAR(64) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_day_nutrient(meal_plan_day_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO allergen_definition(id,allergen_code,name_cn,name_en,category,description,sort_order,status,deleted,created_by,updated_by) VALUES
(1700000000000000001,'MILK','牛奶','MILK','COMMON','标准化过敏原定义',1,'ACTIVE',0,0,0),
(1700000000000000002,'EGG','蛋','EGG','COMMON','标准化过敏原定义',2,'ACTIVE',0,0,0),
(1700000000000000003,'PEANUT','花生','PEANUT','COMMON','标准化过敏原定义',3,'ACTIVE',0,0,0),
(1700000000000000004,'TREE_NUT','树坚果','TREE_NUT','COMMON','标准化过敏原定义',4,'ACTIVE',0,0,0),
(1700000000000000005,'SOY','大豆','SOY','COMMON','标准化过敏原定义',5,'ACTIVE',0,0,0),
(1700000000000000006,'WHEAT','小麦','WHEAT','COMMON','标准化过敏原定义',6,'ACTIVE',0,0,0),
(1700000000000000007,'FISH','鱼','FISH','COMMON','标准化过敏原定义',7,'ACTIVE',0,0,0),
(1700000000000000008,'SHELLFISH','甲壳类/贝类','SHELLFISH','COMMON','标准化过敏原定义',8,'ACTIVE',0,0,0),
(1700000000000000009,'SESAME','芝麻','SESAME','COMMON','标准化过敏原定义',9,'ACTIVE',0,0,0),
(1700000000000000010,'OTHER','其他','OTHER','COMMON','标准化过敏原定义',10,'ACTIVE',0,0,0);
INSERT INTO schema_version(version,description) VALUES('V017','Allergy and Meal Planning Core V1');
