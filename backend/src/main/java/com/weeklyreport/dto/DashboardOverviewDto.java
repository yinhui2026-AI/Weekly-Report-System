package com.weeklyreport.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class DashboardOverviewDto {
    private KpiCards kpis;
    private List<OpportunityStat> opportunityStats; // 商机维度统计
    private List<ScatterData> scatterPoints; // 气泡图散点
    private List<HeatmapData> heatmapData;   // 热力格表

    @Data
    @Builder
    public static class OpportunityStat {
        private String opportunityCode;
        private String projectName;
        private String stage;
        private BigDecimal totalHours;
        private List<String> employeeNames;
    }

    @Data
    @Builder
    public static class KpiCards {
        private int activeUsers;
        private int activeProjects;
        private BigDecimal totalHours;
        private double submitRate;
        private boolean isGrown; // 用于环比红绿箭头
    }

    @Data
    @Builder
    public static class ScatterData {
        private String opportunityCode;
        private String projectName;
        private BigDecimal totalHours;     // X轴
        private int parallelProjectCount;  // Y轴
    }

    @Data
    @Builder
    public static class HeatmapData {
        private String employeeName;
        private String cycleInfo;          // 表示周级或者X轴时间
        private BigDecimal workHours;      // 色深决定因素
    }
}
