package com.example.organizationtree.domain;

import java.math.BigDecimal;

public class MetricSummary {

    private String metricType;
    private Long businessCount;
    private BigDecimal totalAmount;

    public String getMetricType() {
        return metricType;
    }

    public void setMetricType(String metricType) {
        this.metricType = metricType;
    }

    public Long getBusinessCount() {
        return businessCount;
    }

    public void setBusinessCount(Long businessCount) {
        this.businessCount = businessCount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
}
