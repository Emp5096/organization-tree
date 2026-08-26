-- 输出发生闭环的边和完整访问路径；深度限制只是最后兜底。
WITH RECURSIVE org_walk AS (
    SELECT
        o.bank_id,
        o.org_code AS start_code,
        o.org_code AS current_code,
        o.parent_code,
        JSON_ARRAY(o.org_code) AS visit_path,
        FALSE AS is_cycle,
        0 AS depth
    FROM bank_org o
    WHERE o.status = 1

    UNION ALL

    SELECT
        walk.bank_id,
        walk.start_code,
        parent.org_code,
        parent.parent_code,
        JSON_ARRAY_APPEND(walk.visit_path, '$', parent.org_code),
        parent.org_code MEMBER OF (walk.visit_path),
        walk.depth + 1
    FROM org_walk walk
    JOIN bank_org parent
      ON parent.bank_id = walk.bank_id
     AND parent.org_code = walk.parent_code
    WHERE walk.is_cycle = FALSE
      AND walk.depth < 50
)
SELECT
    bank_id,
    start_code,
    current_code AS repeated_code,
    visit_path
FROM org_walk
WHERE is_cycle = TRUE;
