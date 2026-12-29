package com.finsight.controller;

import com.finsight.dto.AnalyticsSummaryResponse;
import com.finsight.dto.response.CategoryAnalyticsResponse;
import com.finsight.dto.MonthlyAnalyticsResponse;
import com.finsight.enums.TransactionType;
import com.finsight.service.AnalyticsService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }


    // Financial summary
    @GetMapping("/summary")
    public AnalyticsSummaryResponse getSummary(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        return analyticsService.getSummary(startDate, endDate);
    }


    // Monthly analytics
    @GetMapping("/monthly")
    public MonthlyAnalyticsResponse getMonthlyAnalytics(
            @RequestParam Integer year) {

        return analyticsService.getMonthlyAnalytics(year);
    }


    // Category breakdown
    @GetMapping("/categories")
    public CategoryAnalyticsResponse getCategoryBreakdown(

            @RequestParam TransactionType type,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        return analyticsService.getCategoryBreakdown(
                type,
                startDate,
                endDate
        );
    }
}