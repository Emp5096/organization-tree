package com.example.organizationtree.service;

import cn.hutool.core.lang.tree.Tree;
import cn.hutool.core.lang.tree.TreeNodeConfig;
import cn.hutool.core.lang.tree.TreeUtil;
import com.example.organizationtree.domain.BankOrg;
import com.example.organizationtree.mapper.BankOrgMapper;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * 专门承载缓存代理，避免同一个类内部调用导致 @Cacheable 失效。
 */
@Component
public class OrgCacheStore {

    private final BankOrgMapper bankOrgMapper;

    public OrgCacheStore(BankOrgMapper bankOrgMapper) {
        this.bankOrgMapper = bankOrgMapper;
    }

    @Cacheable(cacheNames = "orgFlatIndex", key = "#bankId", sync = true)
    public OrgFlatIndex flatIndex(Long bankId) {
        return new OrgFlatIndex(bankOrgMapper.selectAllActive(bankId));
    }

    @Cacheable(cacheNames = "orgTree", key = "#bankId", sync = true)
    public List<Tree<String>> canonicalTree(Long bankId) {
        List<BankOrg> organizations = bankOrgMapper.selectAllActive(bankId);

        TreeNodeConfig config = new TreeNodeConfig();
        config.setIdKey("orgCode");
        config.setParentIdKey("parentCode");
        config.setNameKey("orgName");
        config.setWeightKey("sortNo");
        config.setChildrenKey("children");
        config.setDeep(30);

        return TreeUtil.build(
            organizations,
            OrgFlatIndex.VIRTUAL_ROOT,
            config,
            (organization, tree) -> {
                tree.setId(organization.getOrgCode());
                tree.setParentId(
                    organization.getParentCode() == null
                        ? OrgFlatIndex.VIRTUAL_ROOT
                        : organization.getParentCode()
                );
                tree.setName(organization.getOrgName());
                tree.setWeight(organization.getSortNo());
                tree.putExtra("orgType", organization.getOrgType());
            }
        );
    }

    @CacheEvict(cacheNames = {"orgFlatIndex", "orgTree"}, key = "#bankId")
    public void evict(Long bankId) {
        // 机构新增、移动、停用事务提交后调用；方法体无需操作。
    }
}
