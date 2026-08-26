-- Demo 用全量重建。上线时需要和组织关系变更放进受控批次或版本切换流程。
DELETE FROM bank_org_closure;

INSERT INTO bank_org_closure (
    bank_id,
    ancestor_code,
    descendant_code,
    depth
)
SELECT
    o.bank_id,
    CONNECT_BY_ROOT o.org_code AS ancestor_code,
    o.org_code AS descendant_code,
    LEVEL - 1 AS depth
FROM bank_org o
WHERE o.status = 1
START WITH o.status = 1
CONNECT BY NOCYCLE
       PRIOR o.bank_id = o.bank_id
   AND PRIOR o.org_code = o.parent_code;

COMMIT;
