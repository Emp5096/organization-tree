package com.example.organizationtree.service;

import com.example.organizationtree.domain.BankOrg;
import com.example.organizationtree.domain.OrgChildNode;
import com.example.organizationtree.domain.UserOrgPermission;
import com.example.organizationtree.mapper.BankOrgMapper;
import com.example.organizationtree.security.CurrentUserProvider;
import com.example.organizationtree.security.LoginUser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class LazyOrgService {

    private final CurrentUserProvider currentUserProvider;
    private final PermissionScopeService permissionScopeService;
    private final OrgCacheStore orgCacheStore;
    private final BankOrgMapper bankOrgMapper;

    public LazyOrgService(
        CurrentUserProvider currentUserProvider,
        PermissionScopeService permissionScopeService,
        OrgCacheStore orgCacheStore,
        BankOrgMapper bankOrgMapper
    ) {
        this.currentUserProvider = currentUserProvider;
        this.permissionScopeService = permissionScopeService;
        this.orgCacheStore = orgCacheStore;
        this.bankOrgMapper = bankOrgMapper;
    }

    /**
     * 逐级懒加载方案一：每次展开节点都查询数据库的直接子节点。
     * parentCode 上有联合索引，不扫描整张组织表。
     */
    public List<OrgChildNode> databaseChildren(String parentCode) {
        LoginUser user = currentUserProvider.requiredUser();
        Set<String> allowedCodes = permissionScopeService.authorizedOrgCodes(user);
        OrgFlatIndex index = orgCacheStore.flatIndex(user.bankId());

        if (parentCode == null || parentCode.isBlank()) {
            return permissionRootNodes(user, allowedCodes, index, true);
        }

        permissionScopeService.requireAuthorized(parentCode, allowedCodes);
        return bankOrgMapper.selectDirectChildren(user.bankId(), parentCode)
            .stream()
            .filter(org -> allowedCodes.contains(org.getOrgCode()))
            .map(org -> toChildNode(org, allowedCodes, index, false))
            .toList();
    }

    /**
     * 逐级懒加载方案二：首次全量查库并缓存 parent -> children Map，后续不访问数据库。
     */
    public List<OrgChildNode> cachedMapChildren(String parentCode) {
        LoginUser user = currentUserProvider.requiredUser();
        Set<String> allowedCodes = permissionScopeService.authorizedOrgCodes(user);
        OrgFlatIndex index = orgCacheStore.flatIndex(user.bankId());

        if (parentCode == null || parentCode.isBlank()) {
            return permissionRootNodes(user, allowedCodes, index, false);
        }

        permissionScopeService.requireAuthorized(parentCode, allowedCodes);
        return index.childrenOf(parentCode)
            .stream()
            .filter(org -> allowedCodes.contains(org.getOrgCode()))
            .map(org -> toChildNode(org, allowedCodes, index, false))
            .toList();
    }

    private List<OrgChildNode> permissionRootNodes(
        LoginUser user,
        Set<String> allowedCodes,
        OrgFlatIndex index,
        boolean queryDatabase
    ) {
        Map<String, UserOrgPermission> distinctRoots = new LinkedHashMap<>();
        permissionScopeService.permissionRoots(user)
            .forEach(permission -> distinctRoots.putIfAbsent(permission.getOrgCode(), permission));

        List<BankOrg> roots;
        if (queryDatabase) {
            roots = distinctRoots.isEmpty()
                ? List.of()
                : bankOrgMapper.selectByCodes(user.bankId(), distinctRoots.keySet());
        } else {
            roots = distinctRoots.keySet().stream()
                .map(index::get)
                .filter(java.util.Objects::nonNull)
                .toList();
        }

        return roots.stream()
            .filter(org -> allowedCodes.contains(org.getOrgCode()))
            // 对懒加载组件而言，权限根就是本次可见树的顶层，因此 parentCode 返回 null。
            .map(org -> toChildNode(org, allowedCodes, index, true))
            .toList();
    }

    private OrgChildNode toChildNode(
        BankOrg org,
        Set<String> allowedCodes,
        OrgFlatIndex index,
        boolean permissionRoot
    ) {
        return new OrgChildNode(
            org.getOrgCode(),
            permissionRoot ? null : org.getParentCode(),
            org.getOrgName(),
            org.getOrgType(),
            index.hasAllowedChildren(org.getOrgCode(), allowedCodes)
        );
    }
}
