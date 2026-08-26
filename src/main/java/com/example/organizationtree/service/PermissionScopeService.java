package com.example.organizationtree.service;

import com.example.organizationtree.domain.PermissionScope;
import com.example.organizationtree.domain.UserOrgPermission;
import com.example.organizationtree.mapper.UserOrgPermissionMapper;
import com.example.organizationtree.security.LoginUser;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class PermissionScopeService {

    private final UserOrgPermissionMapper permissionMapper;
    private final OrgCacheStore orgCacheStore;

    public PermissionScopeService(
        UserOrgPermissionMapper permissionMapper,
        OrgCacheStore orgCacheStore
    ) {
        this.permissionMapper = permissionMapper;
        this.orgCacheStore = orgCacheStore;
    }

    public List<UserOrgPermission> permissionRoots(LoginUser user) {
        return permissionMapper.selectByUserAndBank(user.userId(), user.bankId());
    }

    public Set<String> authorizedOrgCodes(LoginUser user) {
        OrgFlatIndex index = orgCacheStore.flatIndex(user.bankId());
        Set<String> allowedCodes = new LinkedHashSet<>();

        for (UserOrgPermission permission : permissionRoots(user)) {
            if (!index.contains(permission.getOrgCode())) {
                continue;
            }

            PermissionScope scope = PermissionScope.fromDatabase(permission.getScopeType());
            if (scope == PermissionScope.SELF) {
                allowedCodes.add(permission.getOrgCode());
            } else {
                allowedCodes.addAll(
                    index.descendantsIncludingSelf(permission.getOrgCode())
                );
            }
        }

        return Set.copyOf(allowedCodes);
    }

    public void requireAuthorized(String orgCode, Set<String> authorizedCodes) {
        if (!authorizedCodes.contains(orgCode)) {
            throw new AccessDeniedException("无权访问机构：" + orgCode);
        }
    }
}
