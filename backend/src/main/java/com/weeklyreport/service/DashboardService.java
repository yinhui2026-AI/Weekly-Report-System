package com.weeklyreport.service;

import com.weeklyreport.dto.DashboardOverviewDto;
import jakarta.servlet.http.HttpServletResponse;

public interface DashboardService {
    
    /**
     * 获取大盘聚合数据 (KPI卡片, 气泡图, 热力图)
     * @param timeRange "WEEK" | "MONTH" | "QUARTER"
     */
    DashboardOverviewDto getOverview(String timeRange);

    /**
     * 导出明细宽表
     */
    void exportData(String timeRange, HttpServletResponse response);
}
