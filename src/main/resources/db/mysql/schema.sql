CREATE TABLE app_user (
    user_id   BIGINT       NOT NULL,
    username  VARCHAR(64)  NOT NULL,
    bank_id   BIGINT       NOT NULL,
    status    TINYINT      NOT NULL,
    PRIMARY KEY (user_id)
) ENGINE = InnoDB;

CREATE TABLE bank_org (
    bank_id      BIGINT        NOT NULL,
    org_code     VARCHAR(64)   NOT NULL,
    parent_code  VARCHAR(64)   NULL,
    org_name     VARCHAR(128)  NOT NULL,
    org_type     VARCHAR(32)   NOT NULL,
    sort_no      INT           NOT NULL,
    status       TINYINT       NOT NULL,
    PRIMARY KEY (bank_id, org_code),
    CONSTRAINT fk_org_parent
        FOREIGN KEY (bank_id, parent_code)
        REFERENCES bank_org (bank_id, org_code),
    KEY idx_org_parent (bank_id, parent_code, status, sort_no)
) ENGINE = InnoDB;

CREATE TABLE user_org_permission (
    user_id     BIGINT       NOT NULL,
    bank_id     BIGINT       NOT NULL,
    org_code    VARCHAR(64)  NOT NULL,
    scope_type  VARCHAR(32)  NOT NULL,
    PRIMARY KEY (user_id, bank_id, org_code, scope_type),
    CONSTRAINT fk_permission_user
        FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT fk_permission_org
        FOREIGN KEY (bank_id, org_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT ck_permission_scope
        CHECK (scope_type IN ('SELF', 'SELF_AND_CHILDREN')),
    KEY idx_permission_lookup (user_id, bank_id, scope_type, org_code)
) ENGINE = InnoDB;

CREATE TABLE bank_org_closure (
    bank_id          BIGINT       NOT NULL,
    ancestor_code    VARCHAR(64)  NOT NULL,
    descendant_code  VARCHAR(64)  NOT NULL,
    depth             INT          NOT NULL,
    PRIMARY KEY (bank_id, ancestor_code, descendant_code),
    CONSTRAINT fk_closure_ancestor
        FOREIGN KEY (bank_id, ancestor_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT fk_closure_descendant
        FOREIGN KEY (bank_id, descendant_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT ck_closure_depth CHECK (depth >= 0),
    KEY idx_closure_descendant (bank_id, descendant_code, ancestor_code)
) ENGINE = InnoDB;

CREATE TABLE business_record (
    record_id       BIGINT         NOT NULL,
    bank_id         BIGINT         NOT NULL,
    org_code        VARCHAR(64)    NOT NULL,
    business_date   DATE           NOT NULL,
    metric_type     VARCHAR(32)    NOT NULL,
    amount          DECIMAL(20, 2) NOT NULL,
    PRIMARY KEY (record_id),
    CONSTRAINT fk_business_org
        FOREIGN KEY (bank_id, org_code)
        REFERENCES bank_org (bank_id, org_code),
    KEY idx_business_org_date_metric
        (bank_id, org_code, business_date, metric_type),
    KEY idx_business_date_org
        (bank_id, business_date, org_code)
) ENGINE = InnoDB;
