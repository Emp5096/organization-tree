package com.example.organizationtree.controller;

import cn.hutool.core.lang.tree.Tree;
import com.example.organizationtree.domain.OrgChildNode;
import com.example.organizationtree.service.LazyOrgService;
import com.example.organizationtree.service.TreeUtilOrgService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orgs")
public class OrgController {

    private final TreeUtilOrgService treeUtilOrgService;
    private final LazyOrgService lazyOrgService;

    public OrgController(
        TreeUtilOrgService treeUtilOrgService,
        LazyOrgService lazyOrgService
    ) {
        this.treeUtilOrgService = treeUtilOrgService;
        this.lazyOrgService = lazyOrgService;
    }

    @GetMapping("/tree")
    public List<Tree<String>> fullTree() {
        return treeUtilOrgService.visibleTree();
    }

    @GetMapping("/lazy/database")
    public List<OrgChildNode> databaseChildren(
        @RequestParam(required = false) String parentCode
    ) {
        return lazyOrgService.databaseChildren(parentCode);
    }

    @GetMapping("/lazy/cache")
    public List<OrgChildNode> cachedChildren(
        @RequestParam(required = false) String parentCode
    ) {
        return lazyOrgService.cachedMapChildren(parentCode);
    }
}
