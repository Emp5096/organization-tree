package com.example.organizationtree.mapper;

import com.example.organizationtree.domain.MetricSummary;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface BusinessReportMapper {

    List<MetricSummary> aggregateByOrgCodes(
        @Param("bankId") Long bankId,
        @Param("orgCodes") Collection<String> orgCodes,
        @Param("startDate") LocalDate startDate,
        @Param("endDateExclusive") LocalDate endDateExclusive,
        @Param("metricType") String metricType
    );

    List<MetricSummary> aggregateByMySqlRecursive(
        @Param("userId") Long userId,
        @Param("bankId") Long bankId,
        @Param("selectedOrgCode") String selectedOrgCode,
        @Param("startDate") LocalDate startDate,
        @Param("endDateExclusive") LocalDate endDateExclusive,
        @Param("metricType") String metricType
    );

    List<MetricSummary> aggregateByOracleConnectBy(
        @Param("userId") Long userId,
        @Param("bankId") Long bankId,
        @Param("selectedOrgCode") String selectedOrgCode,
        @Param("startDate") LocalDate startDate,
        @Param("endDateExclusive") LocalDate endDateExclusive,
        @Param("metricType") String metricType
    );

    List<MetricSummary> aggregateByClosureTable(
        @Param("userId") Long userId,
        @Param("bankId") Long bankId,
        @Param("selectedOrgCode") String selectedOrgCode,
        @Param("startDate") LocalDate startDate,
        @Param("endDateExclusive") LocalDate endDateExclusive,
        @Param("metricType") String metricType
    );
}
