package com.example.organizationtree.service;

import com.example.organizationtree.domain.BankOrg;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 全量扁平机构的内存索引：orgCode -> node、parentCode -> children。
 * 适合单应用、机构规模不大且读多写少的场景。
 */
public final class OrgFlatIndex {

    public static final String VIRTUAL_ROOT = "__ROOT__";

    private final Map<String, BankOrg> byCode;
    private final Map<String, List<BankOrg>> childrenByParent;

    public OrgFlatIndex(List<BankOrg> organizations) {
        Map<String, BankOrg> codeMap = new HashMap<>();
        Map<String, List<BankOrg>> childrenMap = new HashMap<>();

        for (BankOrg organization : organizations) {
            BankOrg previous = codeMap.put(organization.getOrgCode(), organization);
            if (previous != null) {
                throw new IllegalStateException("机构编码重复：" + organization.getOrgCode());
            }
            String parentCode = normalizeParent(organization.getParentCode());
            childrenMap.computeIfAbsent(parentCode, ignored -> new ArrayList<>())
                .add(organization);
        }

        Comparator<BankOrg> comparator = Comparator
            .comparing(BankOrg::getSortNo, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(BankOrg::getOrgCode);
        childrenMap.values().forEach(children -> children.sort(comparator));

        this.byCode = Collections.unmodifiableMap(codeMap);
        Map<String, List<BankOrg>> immutableChildren = new HashMap<>();
        childrenMap.forEach((parent, children) ->
            immutableChildren.put(parent, List.copyOf(children))
        );
        this.childrenByParent = Collections.unmodifiableMap(immutableChildren);
    }

    public BankOrg get(String orgCode) {
        return byCode.get(orgCode);
    }

    public boolean contains(String orgCode) {
        return byCode.containsKey(orgCode);
    }

    public List<BankOrg> childrenOf(String parentCode) {
        return childrenByParent.getOrDefault(normalizeParent(parentCode), List.of());
    }

    public Set<String> descendantsIncludingSelf(String rootCode) {
        if (!contains(rootCode)) {
            return Set.of();
        }

        Set<String> result = new LinkedHashSet<>();
        LinkedHashSet<String> currentPath = new LinkedHashSet<>();
        collectDescendants(rootCode, result, currentPath);
        return Collections.unmodifiableSet(result);
    }

    public boolean hasAllowedChildren(String orgCode, Set<String> allowedCodes) {
        return childrenOf(orgCode).stream()
            .map(BankOrg::getOrgCode)
            .anyMatch(allowedCodes::contains);
    }

    private void collectDescendants(
        String orgCode,
        Set<String> result,
        LinkedHashSet<String> currentPath
    ) {
        if (!currentPath.add(orgCode)) {
            List<String> cyclePath = new ArrayList<>(currentPath);
            cyclePath.add(orgCode);
            throw new IllegalStateException(
                "组织关系存在循环：" + String.join(" -> ", cyclePath)
            );
        }

        if (result.add(orgCode)) {
            for (BankOrg child : childrenOf(orgCode)) {
                collectDescendants(child.getOrgCode(), result, currentPath);
            }
        }
        currentPath.remove(orgCode);
    }

    private static String normalizeParent(String parentCode) {
        return parentCode == null || parentCode.isBlank()
            ? VIRTUAL_ROOT
            : parentCode;
    }
}
