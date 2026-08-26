-- Demo 用全量重建。生产环境可在机构变更事务中增量维护，或通过版本表原子切换。
DELETE FROM bank_org_closure;

INSERT INTO bank_org_closure (
    bank_id,
    ancestor_code,
    descendant_code,
    depth
)
WITH RECURSIVE closure_rows (
    bank_id,
    ancestor_code,
    descendant_code,
    depth
) AS (
    SELECT
        o.bank_id,
        o.org_code,
        o.org_code,
        0
    FROM bank_org o
    WHERE o.status = 1

    UNION ALL

    SELECT
        parent_path.bank_id,
        parent_path.ancestor_code,
        child.org_code,
        parent_path.depth + 1
    FROM closure_rows parent_path
    JOIN bank_org child
      ON child.bank_id = parent_path.bank_id
     AND child.parent_code = parent_path.descendant_code
    WHERE child.status = 1
      AND parent_path.depth < 50
)
SELECT
    bank_id,
    ancestor_code,
    descendant_code,
    depth
FROM closure_rows;
