CREATE TABLE app_user (
    user_id   NUMBER(19)     NOT NULL,
    username  VARCHAR2(64)   NOT NULL,
    bank_id   NUMBER(19)     NOT NULL,
    status    NUMBER(1)      NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (user_id)
);

CREATE TABLE bank_org (
    bank_id      NUMBER(19)     NOT NULL,
    org_code     VARCHAR2(64)   NOT NULL,
    parent_code  VARCHAR2(64),
    org_name     VARCHAR2(128)  NOT NULL,
    org_type     VARCHAR2(32)   NOT NULL,
    sort_no      NUMBER(10)     NOT NULL,
    status       NUMBER(1)      NOT NULL,
    CONSTRAINT pk_bank_org PRIMARY KEY (bank_id, org_code),
    CONSTRAINT fk_org_parent
        FOREIGN KEY (bank_id, parent_code)
        REFERENCES bank_org (bank_id, org_code)
);

CREATE INDEX idx_org_parent
    ON bank_org (bank_id, parent_code, status, sort_no);

CREATE TABLE user_org_permission (
    user_id     NUMBER(19)    NOT NULL,
    bank_id     NUMBER(19)    NOT NULL,
    org_code    VARCHAR2(64)  NOT NULL,
    scope_type  VARCHAR2(32)  NOT NULL,
    CONSTRAINT pk_user_org_permission
        PRIMARY KEY (user_id, bank_id, org_code, scope_type),
    CONSTRAINT fk_permission_user
        FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT fk_permission_org
        FOREIGN KEY (bank_id, org_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT ck_permission_scope
        CHECK (scope_type IN ('SELF', 'SELF_AND_CHILDREN'))
);

CREATE INDEX idx_permission_lookup
    ON user_org_permission (user_id, bank_id, scope_type, org_code);

CREATE TABLE bank_org_closure (
    bank_id          NUMBER(19)    NOT NULL,
    ancestor_code    VARCHAR2(64)  NOT NULL,
    descendant_code  VARCHAR2(64)  NOT NULL,
    depth             NUMBER(10)    NOT NULL,
    CONSTRAINT pk_bank_org_closure
        PRIMARY KEY (bank_id, ancestor_code, descendant_code),
    CONSTRAINT fk_closure_ancestor
        FOREIGN KEY (bank_id, ancestor_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT fk_closure_descendant
        FOREIGN KEY (bank_id, descendant_code)
        REFERENCES bank_org (bank_id, org_code),
    CONSTRAINT ck_closure_depth CHECK (depth >= 0)
);

CREATE INDEX idx_closure_descendant
    ON bank_org_closure (bank_id, descendant_code, ancestor_code);

CREATE TABLE business_record (
    record_id       NUMBER(19)     NOT NULL,
    bank_id         NUMBER(19)     NOT NULL,
    org_code        VARCHAR2(64)   NOT NULL,
    business_date   DATE           NOT NULL,
    metric_type     VARCHAR2(32)   NOT NULL,
    amount          NUMBER(20, 2)  NOT NULL,
    CONSTRAINT pk_business_record PRIMARY KEY (record_id),
    CONSTRAINT fk_business_org
        FOREIGN KEY (bank_id, org_code)
        REFERENCES bank_org (bank_id, org_code)
);

CREATE INDEX idx_business_org_date_metric
    ON business_record (bank_id, org_code, business_date, metric_type);

CREATE INDEX idx_business_date_org
    ON business_record (bank_id, business_date, org_code);
