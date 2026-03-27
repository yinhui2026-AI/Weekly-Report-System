package com.weeklyreport.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.weeklyreport.dto.DashboardOverviewDto;
import com.weeklyreport.dto.ExportReportItemDto;
import com.weeklyreport.mapper.LocalProjectMapper;
import com.weeklyreport.mapper.ReportItemMapper;
import com.weeklyreport.mapper.SysUserMapper;
import com.weeklyreport.mapper.WeeklyReportMapper;
import com.weeklyreport.entity.LocalProject;
import com.weeklyreport.entity.ReportItem;
import com.weeklyreport.entity.WeeklyReport;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.service.DashboardService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final WeeklyReportMapper weeklyReportMapper;
    private final ReportItemMapper reportItemMapper;
    private final SysUserMapper sysUserMapper;
    private final LocalProjectMapper localProjectMapper;

    @Override
    public DashboardOverviewDto getOverview(String timeRange) {
        // 1. 计算核心 KPI
        // 活跃人数 (本月)
        Long activeUsers = weeklyReportMapper.selectCount(
                new LambdaQueryWrapper<WeeklyReport>()
                        .ge(WeeklyReport::getSubmitTime, java.time.LocalDateTime.now().minusDays(30))
        );
        
        // 覆盖商机数
        Long activeProjects = reportItemMapper.selectCount(
                new LambdaQueryWrapper<ReportItem>()
                        .isNotNull(ReportItem::getOpportunityCode)
                        .ne(ReportItem::getOpportunityCode, "NONE")
        );

        // 总工时
        BigDecimal totalHours = reportItemMapper.selectList(null).stream()
                .map(ReportItem::getWorkHours)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DashboardOverviewDto.KpiCards kpi = DashboardOverviewDto.KpiCards.builder()
                .activeUsers(activeUsers.intValue())
                .activeProjects(activeProjects.intValue())
                .totalHours(totalHours)
                .submitRate(0.98) // 此处可进一步计算
                .isGrown(true)
                .build();

        // 2. 散点图数据 (商机投入四象限)
        // 统计逻辑：按商机分组，计算总周期内该商机的【总工时】和【投入的人员总数】
        List<DashboardOverviewDto.ScatterData> scatter = new ArrayList<>();
        List<ReportItem> allItems = reportItemMapper.selectList(
                new LambdaQueryWrapper<ReportItem>()
                        .isNotNull(ReportItem::getOpportunityCode)
                        .ne(ReportItem::getOpportunityCode, "NONE")
        );

        Map<String, List<ReportItem>> oppGroups = allItems.stream()
                .collect(java.util.stream.Collectors.groupingBy(ReportItem::getOpportunityCode));

        for (Map.Entry<String, List<ReportItem>> entry : oppGroups.entrySet()) {
            String oppCode = entry.getKey();
            List<ReportItem> items = entry.getValue();

            BigDecimal oppTotalHours = items.stream()
                    .map(ReportItem::getWorkHours)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 获取并行资源数 (参与该商机的人数)
            java.util.Set<String> empIds = items.stream()
                    .map(item -> {
                        WeeklyReport wr = weeklyReportMapper.selectById(item.getReportId());
                        return wr != null ? wr.getEmployeeId() : null;
                    })
                    .filter(java.util.Objects::nonNull)
                    .collect(java.util.stream.Collectors.toSet());

            LocalProject lp = localProjectMapper.selectById(oppCode);
            scatter.add(DashboardOverviewDto.ScatterData.builder()
                    .opportunityCode(oppCode)
                    .projectName(lp != null ? lp.getProjectName() : "未知商机")
                    .totalHours(oppTotalHours)
                    .parallelProjectCount(empIds.size())
                    .build());
        }

        // 3. 热力图数据 (团队效能)
        // 统计逻辑：按 周期+人员 分组，汇总该周的总工时
        List<DashboardOverviewDto.HeatmapData> heatmap = new ArrayList<>();
        // 获取所有已提交/通过的报表
        List<WeeklyReport> allReports = weeklyReportMapper.selectList(
                new LambdaQueryWrapper<WeeklyReport>()
                        .ne(WeeklyReport::getStatus, WeeklyReport.STATUS_DRAFT)
                        .orderByDesc(WeeklyReport::getSubmitTime)
                        .last("limit 50")
        );

        for (WeeklyReport r : allReports) {
            List<ReportItem> items = reportItemMapper.selectList(
                    new LambdaQueryWrapper<ReportItem>().eq(ReportItem::getReportId, r.getReportId())
            );
            BigDecimal weekHours = items.stream()
                    .map(ReportItem::getWorkHours)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            String empName = r.getEmployeeId();
            if (empName.matches("\\d+")) {
                SysUser u = sysUserMapper.selectById(Long.parseLong(empName));
                if (u != null) empName = u.getUsername();
            }

            heatmap.add(DashboardOverviewDto.HeatmapData.builder()
                    .employeeName(empName)
                    .cycleInfo(r.getCycleInfo())
                    .workHours(weekHours)
                    .build());
        }

        // 4. 商机维度聚合统计 (表格视图)
        List<DashboardOverviewDto.OpportunityStat> oppStats = new ArrayList<>();
        for (Map.Entry<String, List<ReportItem>> entry : oppGroups.entrySet()) {
            String oppCode = entry.getKey();
            List<ReportItem> items = entry.getValue();

            BigDecimal oppTotalHours = items.stream()
                    .map(ReportItem::getWorkHours)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            java.util.Set<String> employeeNames = new java.util.HashSet<>();
            for (ReportItem item : items) {
                WeeklyReport wr = weeklyReportMapper.selectById(item.getReportId());
                if (wr != null) {
                    String empName = wr.getEmployeeId();
                    if (empName.matches("\\d+")) {
                        SysUser u = sysUserMapper.selectById(Long.parseLong(empName));
                        if (u != null) empName = u.getUsername();
                    }
                    employeeNames.add(empName);
                }
            }

            LocalProject lp = localProjectMapper.selectById(oppCode);
            oppStats.add(DashboardOverviewDto.OpportunityStat.builder()
                    .opportunityCode(oppCode)
                    .projectName(lp != null ? lp.getProjectName() : "未知项目")
                    .stage(lp != null ? lp.getStage() : "未知阶段")
                    .totalHours(oppTotalHours)
                    .employeeNames(new ArrayList<>(employeeNames))
                    .build());
        }

        return DashboardOverviewDto.builder()
                .kpis(kpi)
                .opportunityStats(oppStats)
                .scatterPoints(scatter)
                .heatmapData(heatmap)
                .build();
    }

    @Override
    public void exportData(String timeRange, HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("周报导出明细_" + timeRange, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            // 查询全部已通过审核的报表 (STATUS_APPROVED = 3)
            List<WeeklyReport> reports = weeklyReportMapper.selectList(
                    new LambdaQueryWrapper<WeeklyReport>().eq(WeeklyReport::getStatus, 3)
            );

            List<ExportReportItemDto> exportList = new ArrayList<>();
            for (WeeklyReport r : reports) {
                List<ReportItem> items = reportItemMapper.selectList(
                        new LambdaQueryWrapper<ReportItem>().eq(ReportItem::getReportId, r.getReportId())
                );
                for (ReportItem item : items) {
                    ExportReportItemDto dto = new ExportReportItemDto();
                    dto.setEmployeeId(r.getEmployeeId());
                    dto.setCycleInfo(r.getCycleInfo());
                    dto.setOpportunityCode(item.getOpportunityCode());
                    dto.setWorkType(item.getWorkType());
                    dto.setWorkHours(item.getWorkHours());
                    dto.setProgressDetail(item.getProgressDetail());
                    dto.setNextPlan(item.getNextPlan());
                    dto.setSubmitTime(r.getSubmitTime());
                    exportList.add(dto);
                }
            }

            // EasyExcel 自动关闭流
            EasyExcel.write(response.getOutputStream(), ExportReportItemDto.class)
                    .sheet("周报明细数据")
                    .doWrite(exportList);

        } catch (IOException e) {
            log.error("导出Excel失败", e);
            throw new RuntimeException("导出Excel失败");
        }
    }
}
