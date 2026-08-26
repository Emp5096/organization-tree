package com.example.organizationtree.controller;

import com.example.organizationtree.domain.MetricSummary;
import com.example.organizationtree.domain.ReportStrategy;
import com.example.organizationtree.service.ReportService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PreAuthorize("hasAuthority('REPORT_QUERY')")
    @GetMapping("/aggregate")
    public List<MetricSummary> aggregate(
        @RequestParam ReportStrategy strategy,
        @RequestParam String orgCode,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDateExclusive,
        @RequestParam(required = false) String metricType
    ) {
        return reportService.aggregate(
            strategy,
            orgCode,
            startDate,
            endDateExclusive,
            metricType
        );
    }
}
