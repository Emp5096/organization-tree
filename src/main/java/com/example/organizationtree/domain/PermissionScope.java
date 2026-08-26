package com.example.organizationtree.domain;

public enum PermissionScope {
    SELF,
    SELF_AND_CHILDREN;

    public static PermissionScope fromDatabase(String value) {
        return PermissionScope.valueOf(value);
    }
}
