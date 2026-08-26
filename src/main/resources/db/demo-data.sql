INSERT INTO app_user (user_id, username, bank_id, status)
VALUES (1001, 'beijing_manager', 1, 1);
INSERT INTO app_user (user_id, username, bank_id, status)
VALUES (1002, 'guangdong_self_user', 1, 1);
INSERT INTO app_user (user_id, username, bank_id, status)
VALUES (1003, 'head_office_admin', 1, 1);
INSERT INTO app_user (user_id, username, bank_id, status)
VALUES (1004, 'chaoyang_self_user', 1, 1);

INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'CCB', NULL, '示例银行总行', 'HEAD_OFFICE', 1, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'BJ', 'CCB', '北京分行', 'FIRST_LEVEL_BRANCH', 1, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'BJ-CY', 'BJ', '朝阳支行', 'SUB_BRANCH', 1, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'BJ-CY-001', 'BJ-CY', '朝阳支行营业室', 'OUTLET', 1, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'BJ-XREG', 'BJ', '异地直属特殊机构', 'SPECIAL', 9, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'GD', 'CCB', '广东分行', 'FIRST_LEVEL_BRANCH', 2, 1);
INSERT INTO bank_org
    (bank_id, org_code, parent_code, org_name, org_type, sort_no, status)
VALUES
    (1, 'SZ', 'GD', '深圳分行', 'SECOND_LEVEL_BRANCH', 1, 1);

INSERT INTO user_org_permission (user_id, bank_id, org_code, scope_type)
VALUES (1001, 1, 'BJ', 'SELF_AND_CHILDREN');
INSERT INTO user_org_permission (user_id, bank_id, org_code, scope_type)
VALUES (1002, 1, 'GD', 'SELF');
INSERT INTO user_org_permission (user_id, bank_id, org_code, scope_type)
VALUES (1003, 1, 'CCB', 'SELF_AND_CHILDREN');
INSERT INTO user_org_permission (user_id, bank_id, org_code, scope_type)
VALUES (1004, 1, 'BJ-CY', 'SELF');

-- 闭包表包含 self(depth=0) 以及全部祖先-后代路径。
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'CCB', 0);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'BJ', 1);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'BJ-CY', 2);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'BJ-CY-001', 3);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'BJ-XREG', 2);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'GD', 1);
INSERT INTO bank_org_closure VALUES (1, 'CCB', 'SZ', 2);
INSERT INTO bank_org_closure VALUES (1, 'BJ', 'BJ', 0);
INSERT INTO bank_org_closure VALUES (1, 'BJ', 'BJ-CY', 1);
INSERT INTO bank_org_closure VALUES (1, 'BJ', 'BJ-CY-001', 2);
INSERT INTO bank_org_closure VALUES (1, 'BJ', 'BJ-XREG', 1);
INSERT INTO bank_org_closure VALUES (1, 'BJ-CY', 'BJ-CY', 0);
INSERT INTO bank_org_closure VALUES (1, 'BJ-CY', 'BJ-CY-001', 1);
INSERT INTO bank_org_closure VALUES (1, 'BJ-CY-001', 'BJ-CY-001', 0);
INSERT INTO bank_org_closure VALUES (1, 'BJ-XREG', 'BJ-XREG', 0);
INSERT INTO bank_org_closure VALUES (1, 'GD', 'GD', 0);
INSERT INTO bank_org_closure VALUES (1, 'GD', 'SZ', 1);
INSERT INTO bank_org_closure VALUES (1, 'SZ', 'SZ', 0);

INSERT INTO business_record VALUES
    (1, 1, 'BJ', DATE '2026-01-05', 'DEPOSIT', 1000.00);
INSERT INTO business_record VALUES
    (2, 1, 'BJ-CY', DATE '2026-01-10', 'DEPOSIT', 2000.00);
INSERT INTO business_record VALUES
    (3, 1, 'BJ-CY-001', DATE '2026-02-01', 'DEPOSIT', 3000.00);
INSERT INTO business_record VALUES
    (4, 1, 'BJ-CY-001', DATE '2026-02-02', 'LOAN', 500.00);
INSERT INTO business_record VALUES
    (5, 1, 'BJ-XREG', DATE '2026-03-01', 'DEPOSIT', 400.00);
INSERT INTO business_record VALUES
    (6, 1, 'GD', DATE '2026-01-15', 'DEPOSIT', 9000.00);
INSERT INTO business_record VALUES
    (7, 1, 'SZ', DATE '2026-01-20', 'LOAN', 8000.00);
INSERT INTO business_record VALUES
    (8, 1, 'BJ-CY', DATE '2025-12-31', 'DEPOSIT', 99999.00);
