package com.weeklyreport.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.weeklyreport.dto.ActiveProjectDto;
import com.weeklyreport.dto.ReportItemDto;
import com.weeklyreport.dto.SubmitReportDto;
import com.weeklyreport.entity.LocalProject;
import com.weeklyreport.entity.ReportItem;
import com.weeklyreport.entity.WeeklyReport;
import com.weeklyreport.exception.BusinessException;
import com.weeklyreport.mapper.LocalProjectMapper;
import com.weeklyreport.mapper.ReportItemMapper;
import com.weeklyreport.mapper.WeeklyReportMapper;
import com.weeklyreport.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final WeeklyReportMapper weeklyReportMapper;
    private final ReportItemMapper reportItemMapper;
    private final LocalProjectMapper localProjectMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<ActiveProjectDto> getActiveProjects(String employeeId) {
        int currentYear = LocalDateTime.now().getYear();
        List<ReportItem> items = reportItemMapper.selectActiveProjectsForEmployee(employeeId, currentYear);

        return items.stream().map(item -> {
            // 从本地关联查询项目名 (简单起见，后续可改用 SQL JOIN)
            LocalProject lp = localProjectMapper.selectById(item.getOpportunityCode());
            return ActiveProjectDto.builder()
                    .opportunityCode(item.getOpportunityCode())
                    .projectName(lp != null ? lp.getProjectName() : "未知商机")
                    .customerName(lp != null ? lp.getCustomerName() : "")
                    .lastProgressDetail(item.getProgressDetail())
                    .lastNextPlan(item.getNextPlan())
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> getDraftByCycle(String employeeId, String cycleInfo) {
        WeeklyReport report = weeklyReportMapper.selectOne(new LambdaQueryWrapper<WeeklyReport>()
                .eq(WeeklyReport::getEmployeeId, employeeId)
                .eq(WeeklyReport::getCycleInfo, cycleInfo));

        if (report == null) {
            return null; // 前端识别为无草稿，走全新填报逻辑
        }

        List<ReportItem> items = reportItemMapper.selectList(new LambdaQueryWrapper<ReportItem>()
                .eq(ReportItem::getReportId, report.getReportId()));

        // 计算 totalHours 回显
        BigDecimal totalHours = items.stream()
                .map(ReportItem::getWorkHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("reportId", report.getReportId());
        result.put("status", report.getStatus());
        result.put("totalHours", totalHours);
        // 为了和 DTO 一致方便阅读
        result.put("items", items.stream().map(this::convertToDto).collect(Collectors.toList()));

        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long submitReport(String employeeId, SubmitReportDto dto) {
        log.info("用户 {} 正在操作报备, 周期: {}, 动作: {}", employeeId, dto.getCycleInfo(), dto.getAction());

        // 1. 服务端强制安全计算总工时，防止 168h 被绕过
        BigDecimal totalHours = dto.getItems().stream()
                .map(ReportItemDto::getWorkHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if ("SUBMIT".equals(dto.getAction()) && totalHours.compareTo(new BigDecimal("168")) > 0) {
            throw BusinessException.workHoursExceeded();
        }

        // 2. 查主单记录
        WeeklyReport report = weeklyReportMapper.selectOne(new LambdaQueryWrapper<WeeklyReport>()
                .eq(WeeklyReport::getEmployeeId, employeeId)
                .eq(WeeklyReport::getCycleInfo, dto.getCycleInfo()));

        if (report != null) {
            if (report.getStatus() == WeeklyReport.STATUS_PENDING || report.getStatus() == WeeklyReport.STATUS_APPROVED) {
                throw BusinessException.reportAlreadySubmitted();
            }
            // 更新状态
            report.setStatus("SUBMIT".equals(dto.getAction()) ? WeeklyReport.STATUS_PENDING : WeeklyReport.STATUS_DRAFT);
            if ("SUBMIT".equals(dto.getAction())) {
                report.setSubmitTime(LocalDateTime.now());
            }
            weeklyReportMapper.updateById(report);

            // 清理旧明细重建（全量覆盖策略）
            reportItemMapper.delete(new LambdaQueryWrapper<ReportItem>().eq(ReportItem::getReportId, report.getReportId()));
        } else {
            // 新建主单
            report = new WeeklyReport();
            report.setEmployeeId(employeeId);
            report.setCycleInfo(dto.getCycleInfo());
            report.setStatus("SUBMIT".equals(dto.getAction()) ? WeeklyReport.STATUS_PENDING : WeeklyReport.STATUS_DRAFT);
            if ("SUBMIT".equals(dto.getAction())) {
                report.setSubmitTime(LocalDateTime.now());
            }
            weeklyReportMapper.insert(report);
        }

        // 3. 落库明细 & 刷新 LocalProject 正式挂档状态
        for (ReportItemDto itemDto : dto.getItems()) {
            ReportItem item = new ReportItem();
            item.setReportId(report.getReportId());
            item.setOpportunityCode(itemDto.getOpportunityCode());
            item.setWorkType(itemDto.getWorkType());
            item.setWorkHours(itemDto.getWorkHours());
            item.setProgressDetail(itemDto.getProgressDetail());
            item.setNextPlan(itemDto.getNextPlan());
            item.setOpportunitySnapshot(buildMockSnapshot(itemDto)); // 模拟后端写入防篡改快照
            reportItemMapper.insert(item);

            // 如果是正式提交，将草稿项目的状态洗正
            if ("SUBMIT".equals(dto.getAction()) && !ReportItem.NO_OPPORTUNITY.equals(itemDto.getOpportunityCode())) {
                LocalProject lp = localProjectMapper.selectById(itemDto.getOpportunityCode());
                if (lp != null && lp.getStatus() == LocalProject.STATUS_DRAFT) {
                    lp.setStatus(LocalProject.STATUS_FORMAL);
                    if (itemDto.getProjectName() != null) {
                        lp.setProjectName(itemDto.getProjectName()); // 回填最终修订的项目名称
                    }
                    localProjectMapper.updateById(lp);
                }
            }
        }

        return report.getReportId();
    }

    // 辅助转换方法
    private ReportItemDto convertToDto(ReportItem entity) {
        ReportItemDto dto = new ReportItemDto();
        dto.setItemId(entity.getItemId());
        dto.setOpportunityCode(entity.getOpportunityCode());
        dto.setWorkType(entity.getWorkType());
        dto.setWorkHours(entity.getWorkHours());
        dto.setProgressDetail(entity.getProgressDetail());
        dto.setNextPlan(entity.getNextPlan());
        return dto;
    }

    private String buildMockSnapshot(ReportItemDto dto) {
        try {
            Map<String, Object> snapshot = new HashMap<>();
            snapshot.put("opportunityCode", dto.getOpportunityCode());
            snapshot.put("timestamp", LocalDateTime.now().toString());
            return objectMapper.writeValueAsString(snapshot);
        } catch (Exception e) {
            log.error("构建商机快照失败", e);
            return "{}";
        }
    }
}
