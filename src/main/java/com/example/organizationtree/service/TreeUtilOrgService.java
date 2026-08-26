package com.example.organizationtree.service;

import cn.hutool.core.lang.tree.Tree;
import com.example.organizationtree.security.CurrentUserProvider;
import com.example.organizationtree.security.LoginUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * 全量查询 + TreeUtil + Caffeine 的完整级联树方案。
 */
@Service
public class TreeUtilOrgService {

    private final CurrentUserProvider currentUserProvider;
    private final PermissionScopeService permissionScopeService;
    private final OrgCacheStore orgCacheStore;

    public TreeUtilOrgService(
        CurrentUserProvider currentUserProvider,
        PermissionScopeService permissionScopeService,
        OrgCacheStore orgCacheStore
    ) {
        this.currentUserProvider = currentUserProvider;
        this.permissionScopeService = permissionScopeService;
        this.orgCacheStore = orgCacheStore;
    }

    public List<Tree<String>> visibleTree() {
        LoginUser user = currentUserProvider.requiredUser();
        Set<String> allowedCodes = permissionScopeService.authorizedOrgCodes(user);

        List<Tree<String>> result = new ArrayList<>();
        for (Tree<String> cachedRoot : orgCacheStore.canonicalTree(user.bankId())) {
            // 缓存中的 Tree 是共享可变对象，必须 clone 后再做权限剪枝。
            Tree<String> visibleRoot = prune(cachedRoot.cloneTree(), allowedCodes);
            if (visibleRoot != null) {
                result.add(visibleRoot);
            }
        }
        return result;
    }

    /**
     * 只保留有权限的节点以及到这些节点所必需的导航祖先。
     */
    private Tree<String> prune(Tree<String> node, Set<String> allowedCodes) {
        List<Tree<String>> visibleChildren = new ArrayList<>();
        List<Tree<String>> children = node.getChildren();
        if (children != null) {
            for (Tree<String> child : children) {
                Tree<String> visibleChild = prune(child, allowedCodes);
                if (visibleChild != null) {
                    visibleChildren.add(visibleChild);
                }
            }
        }

        boolean currentAllowed = allowedCodes.contains(node.getId());
        if (!currentAllowed && visibleChildren.isEmpty()) {
            return null;
        }

        node.setChildren(visibleChildren.isEmpty() ? null : visibleChildren);
        return node;
    }
}
