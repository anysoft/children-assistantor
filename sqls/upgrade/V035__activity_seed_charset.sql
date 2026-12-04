-- Restore only V020 activity labels with the exact latin1-to-UTF-8 corruption.
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE activity_type_definition AS activity
JOIN (
    SELECT 81201 AS id, 'WALKING' AS code, '步行' AS correct_name
    UNION ALL SELECT 81202 AS id, 'RUNNING' AS code, '跑步' AS correct_name
    UNION ALL SELECT 81203 AS id, 'CYCLING' AS code, '骑行' AS correct_name
    UNION ALL SELECT 81204 AS id, 'FOOTBALL' AS code, '足球' AS correct_name
    UNION ALL SELECT 81205 AS id, 'BASKETBALL' AS code, '篮球' AS correct_name
    UNION ALL SELECT 81206 AS id, 'BADMINTON' AS code, '羽毛球' AS correct_name
    UNION ALL SELECT 81207 AS id, 'TABLE_TENNIS' AS code, '乒乓球' AS correct_name
    UNION ALL SELECT 81208 AS id, 'TENNIS' AS code, '网球' AS correct_name
    UNION ALL SELECT 81209 AS id, 'SWIMMING' AS code, '游泳' AS correct_name
    UNION ALL SELECT 81210 AS id, 'JUMP_ROPE' AS code, '跳绳' AS correct_name
    UNION ALL SELECT 81211 AS id, 'DANCE' AS code, '舞蹈' AS correct_name
    UNION ALL SELECT 81212 AS id, 'GYMNASTICS' AS code, '体操' AS correct_name
    UNION ALL SELECT 81213 AS id, 'MARTIAL_ARTS' AS code, '武术' AS correct_name
    UNION ALL SELECT 81214 AS id, 'PLAYGROUND' AS code, '游乐场活动' AS correct_name
    UNION ALL SELECT 81215 AS id, 'PE_CLASS' AS code, '体育课' AS correct_name
    UNION ALL SELECT 81216 AS id, 'HIKING' AS code, '徒步' AS correct_name
    UNION ALL SELECT 81217 AS id, 'FREE_PLAY' AS code, '自由玩耍' AS correct_name
    UNION ALL SELECT 81218 AS id, 'OUTDOOR_GENERAL' AS code, '普通户外活动' AS correct_name
    UNION ALL SELECT 81219 AS id, 'OTHER' AS code, '其他活动' AS correct_name
) AS seed ON seed.id = activity.id AND seed.code = activity.activity_code
SET activity.name_cn = seed.correct_name
WHERE BINARY activity.name_cn =
    BINARY CONVERT(CONVERT(CAST(seed.correct_name AS BINARY) USING latin1) USING utf8mb4);

INSERT INTO schema_version(version, description)
VALUES ('V035', 'Repair UTF-8 activity seed labels')
ON DUPLICATE KEY UPDATE version = 'V035';
COMMIT;
