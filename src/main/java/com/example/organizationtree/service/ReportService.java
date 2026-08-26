package com.example.organizationtree.service;

import com.example.organizationtree.config.DemoProperties;
import com.example.organizationtree.domain.BankOrg;
import com.example.organizationtree.domain.DatabaseDialect;
import com.example.organizationtree.domain.MetricSummary;
import com.example.organizationtree.domain.PermissionScope;
import com.example.organizationtree.domain.ReportStrategy;
import com.example.organizationtree.mapper.BankOrgMapper;
import com.example.organizationtree.mapper.BusinessReportMapper;
import com.example.organizationtree.mapper.UserOrgPermissionMapper;
import com.example.organizationtree.security.CurrentUserProvider;
import com.example.organizationtree.security.LoginUser;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    private final CurrentUserProvider currentUserProvider;
    private final BankOrgMapper bankOrgMapper;
    private final UserOrgPermissionMapper permissionMapper;
    private final BusinessReportMapper reportMapper;
    private final DemoProperties demoProperties;

    public ReportService(
        CurrentUserProvider currentUserProvider,
        BankOrgMapper bankOrgMapper,
        UserOrgPermissionMapper permissionMapper,
        BusinessReportMapper reportMapper,
        DemoProperties demoProperties
    ) {
        this.currentUserProvider = currentUserProvider;
        this.bankOrgMapper = bankOrgMapper;
        this.permissionMapper = permissionMapper;
        this.reportMapper = reportMapper;
        this.demoProperties = demoProperties;
    }

    public List<MetricSummary> aggregate(
        ReportStrategy strategy,
        String selectedOrgCode,
        LocalDate startDate,
        LocalDate endDateExclusive,
        String metricType
    ) {
        validateRange(startDate, endDateExclusive);
        LoginUser user = currentUserProvider.requiredUser();

        return switch (strategy) {
            case JAVA_RECURSIVE -> aggregateByJava(
                user,
                selectedOrgCode,
                startDate,
                endDateExclusive,
                metricType
            );
            case MYSQL_RECURSIVE -> {
                requireMySqlCompatible();
                yield reportMapper.aggregateByMySqlRecursive(
                    user.userId(),
                    user.bankId(),
                    selectedOrgCode,
                    startDate,
                    endDateExclusive,
                    metricType
                );
            }
            case ORACLE_CONNECT_BY -> {
                requireOracle();
                yield reportMapper.aggregateByOracleConnectBy(
                    user.userId(),
                    user.bankId(),
                    selectedOrgCode,
                    startDate,
                    endDateExclusive,
                    metricType
                );
            }
            case CLOSURE_TABLE -> reportMapper.aggregateByClosureTable(
                user.userId(),
                user.bankId(),
                selectedOrgCode,
                startDate,
                endDateExclusive,
                metricType
            );
        };
    }

    /**
     * 明确展示“全量查组织 -> Java DFS -> 机构 IN -> 数据库聚合”的过渡方案。
     */
    private List<MetricSummary> aggregateByJava(
        LoginUser user,
        String selectedOrgCode,
        LocalDate startDate,
        LocalDate endDateExclusive,
        String metricType
    ) {
        List<BankOrg> allOrganizations = bankOrgMapper.selectAllActive(user.bankId());
        OrgFlatIndex index = new OrgFlatIndex(allOrganizations);

        // OrgFlatIndex 对外返回只读集合，复制后再做权限交集，避免修改缓存/索引视图。
        Set<String> selectedScope = new LinkedHashSet<>(
            index.descendantsIncludingSelf(selectedOrgCode)
        );
        if (selectedScope.isEmpty()) {
            throw new IllegalArgumentException("机构不存在：" + selectedOrgCode);
        }

        Set<String> authorizedScope = new LinkedHashSet<>();
        permissionMapper.selectByUserAndBank(user.userId(), user.bankId())
            .forEach(permission -> {
                PermissionScope scope = PermissionScope.fromDatabase(permission.getScopeType());
                if (scope == PermissionScope.SELF) {
                    authorizedScope.add(permission.getOrgCode());
                } else {
                    authorizedScope.addAll(
                        index.descendantsIncludingSelf(permission.getOrgCode())
                    );
                }
            });

        selectedScope.retainAll(authorizedScope);
        if (selectedScope.isEmpty()) {
            throw new AccessDeniedException("所选机构与当前用户的数据权限没有交集");
        }

        return reportMapper.aggregateByOrgCodes(
            user.bankId(),
            selectedScope,
            startDate,
            endDateExclusive,
            metricType
        );
    }

    private void validateRange(LocalDate startDate, LocalDate endDateExclusive) {
        if (startDate == null || endDateExclusive == null) {
            throw new IllegalArgumentException("开始日期和结束日期不能为空");
        }
        if (!startDate.isBefore(endDateExclusive)) {
            throw new IllegalArgumentException("结束日期必须晚于开始日期");
        }
    }

    private void requireMySqlCompatible() {
        DatabaseDialect dialect = demoProperties.getDatabaseDialect();
        if (dialect != DatabaseDialect.MYSQL && dialect != DatabaseDialect.H2_MYSQL) {
            throw new IllegalArgumentException("当前数据源不是 MySQL 递归 CTE 方言");
        }
    }

    private void requireOracle() {
        if (demoProperties.getDatabaseDialect() != DatabaseDialect.ORACLE) {
            throw new IllegalArgumentException("请使用 oracle profile 运行 CONNECT BY 示例");
        }
    }
}
