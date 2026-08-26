package com.example.organizationtree.domain;

public record OrgChildNode(
    String orgCode,
    String parentCode,
    String orgName,
    String orgType,
    boolean hasChildren
) {
}
