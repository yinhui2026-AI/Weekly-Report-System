package com.weeklyreport.controller;

import com.weeklyreport.common.ApiResult;
import com.weeklyreport.dto.DashboardOverviewDto;
import com.weeklyreport.service.DashboardService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 获取大盘核心数据
     */
    @GetMapping("/overview")
    public ApiResult<DashboardOverviewDto> getOverview(
            @RequestParam(defaultValue = "MONTH") String timeRange) {
        return ApiResult.ok(dashboardService.getOverview(timeRange));
    }

    /**
     * 导出工时台账流水
     */
    @GetMapping("/export")
    public void export(
            @RequestParam(defaultValue = "MONTH") String timeRange,
            HttpServletResponse response) {
        dashboardService.exportData(timeRange, response);
    }
}
