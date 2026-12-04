-- Restore V016 system names imported with the MySQL latin1 client charset.
-- Match the exact corrupted bytes so correct names and custom edits are preserved.
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE nutrient_definition AS nutrient
JOIN (
    SELECT 1600000000000000001 AS id, 'ENERGY_KCAL' AS code, '能量' AS correct_name
    UNION ALL SELECT 1600000000000000002 AS id, 'PROTEIN_G' AS code, '蛋白质' AS correct_name
    UNION ALL SELECT 1600000000000000003 AS id, 'FAT_G' AS code, '脂肪' AS correct_name
    UNION ALL SELECT 1600000000000000004 AS id, 'CARBOHYDRATE_G' AS code, '碳水化合物' AS correct_name
    UNION ALL SELECT 1600000000000000005 AS id, 'DIETARY_FIBER_G' AS code, '膳食纤维' AS correct_name
    UNION ALL SELECT 1600000000000000006 AS id, 'TOTAL_SUGAR_G' AS code, '总糖' AS correct_name
    UNION ALL SELECT 1600000000000000007 AS id, 'ADDED_SUGAR_G' AS code, '添加糖' AS correct_name
    UNION ALL SELECT 1600000000000000008 AS id, 'CALCIUM_MG' AS code, '钙' AS correct_name
    UNION ALL SELECT 1600000000000000009 AS id, 'IRON_MG' AS code, '铁' AS correct_name
    UNION ALL SELECT 1600000000000000010 AS id, 'ZINC_MG' AS code, '锌' AS correct_name
    UNION ALL SELECT 1600000000000000011 AS id, 'IODINE_UG' AS code, '碘' AS correct_name
    UNION ALL SELECT 1600000000000000012 AS id, 'MAGNESIUM_MG' AS code, '镁' AS correct_name
    UNION ALL SELECT 1600000000000000013 AS id, 'PHOSPHORUS_MG' AS code, '磷' AS correct_name
    UNION ALL SELECT 1600000000000000014 AS id, 'POTASSIUM_MG' AS code, '钾' AS correct_name
    UNION ALL SELECT 1600000000000000015 AS id, 'SODIUM_MG' AS code, '钠' AS correct_name
    UNION ALL SELECT 1600000000000000016 AS id, 'SELENIUM_UG' AS code, '硒' AS correct_name
    UNION ALL SELECT 1600000000000000017 AS id, 'VITAMIN_A_UG_RAE' AS code, '维生素A' AS correct_name
    UNION ALL SELECT 1600000000000000018 AS id, 'VITAMIN_D_UG' AS code, '维生素D' AS correct_name
    UNION ALL SELECT 1600000000000000019 AS id, 'VITAMIN_E_MG' AS code, '维生素E' AS correct_name
    UNION ALL SELECT 1600000000000000020 AS id, 'VITAMIN_K_UG' AS code, '维生素K' AS correct_name
    UNION ALL SELECT 1600000000000000021 AS id, 'VITAMIN_B1_MG' AS code, '维生素B1' AS correct_name
    UNION ALL SELECT 1600000000000000022 AS id, 'VITAMIN_B2_MG' AS code, '维生素B2' AS correct_name
    UNION ALL SELECT 1600000000000000023 AS id, 'VITAMIN_B6_MG' AS code, '维生素B6' AS correct_name
    UNION ALL SELECT 1600000000000000024 AS id, 'VITAMIN_B12_UG' AS code, '维生素B12' AS correct_name
    UNION ALL SELECT 1600000000000000025 AS id, 'FOLATE_UG' AS code, '叶酸' AS correct_name
    UNION ALL SELECT 1600000000000000026 AS id, 'VITAMIN_C_MG' AS code, '维生素C' AS correct_name
) AS seed ON seed.id = nutrient.id AND seed.code = nutrient.nutrient_code
SET nutrient.nutrient_name_cn = seed.correct_name
WHERE BINARY nutrient.nutrient_name_cn =
    BINARY CONVERT(CONVERT(CAST(seed.correct_name AS BINARY) USING latin1) USING utf8mb4);

INSERT INTO schema_version(version, description)
VALUES ('V034', 'Repair UTF-8 nutrient seed labels')
ON DUPLICATE KEY UPDATE version = 'V034';
COMMIT;
