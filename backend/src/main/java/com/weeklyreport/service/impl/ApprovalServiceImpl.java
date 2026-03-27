package com.weeklyreport.service.impl;
import cn.dev33.satoken.stp.StpUtil;

import com.weeklyreport.dto.ApproveRequestDto;
import com.weeklyreport.dto.PendingReportDto;
import com.weeklyreport.dto.RejectRequestDto;
import com.weeklyreport.entity.ReportItem;
import com.weeklyreport.entity.ReviewRecord;
import com.weeklyreport.entity.WeeklyReport;
import com.weeklyreport.exception.BusinessException;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.mapper.ReportItemMapper;
import com.weeklyreport.mapper.ReviewRecordMapper;
import com.weeklyreport.mapper.SysUserMapper;
import com.weeklyreport.mapper.WeeklyReportMapper;
import com.weeklyreport.service.ApprovalService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final WeeklyReportMapper weeklyReportMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final ReportItemMapper reportItemMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public List<PendingReportDto> getPendingReports() {
        log.info("开始获取待审批周报列表...");
        try {
            // 1. 查询所有待审周报 (status = 1)
            List<WeeklyReport> reports = weeklyReportMapper.selectList(
                    new LambdaQueryWrapper<WeeklyReport>()
                            .eq(WeeklyReport::getStatus, WeeklyReport.STATUS_PENDING)
                            .orderByDesc(WeeklyReport::getSubmitTime)
            );

            List<PendingReportDto> resultList = new ArrayList<>();
            for (WeeklyReport report : reports) {
                // 2. 统计该周报总工时
                List<ReportItem> items = reportItemMapper.selectList(
                        new LambdaQueryWrapper<ReportItem>()
                                .eq(ReportItem::getReportId, report.getReportId())
                );
                BigDecimal totalHours = items.stream()
                        .filter(item -> item.getWorkHours() != null)
                        .map(ReportItem::getWorkHours)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                // 3. 构建 DTO (通过 employeeId 获取真实汉字名称)
                PendingReportDto dto = new PendingReportDto();
                dto.setReportId(report.getReportId());
                
                String employeeId = report.getEmployeeId();
                String displayName = employeeId; // 默认原样显示
                
                try {
                    // 情况 A: employeeId 是数字（新的存储方案）
                    if (employeeId.matches("\\d+")) {
                        SysUser user = sysUserMapper.selectById(Long.parseLong(employeeId));
                        if (user != null) {
                            displayName = user.getUsername();
                        }
                    } else {
                        // 情况 B: employeeId 是 UUID（旧 de token 方案），尝试反查
                        Object loginId = StpUtil.getLoginIdByToken(employeeId);
                        log.debug("反查 token: {}, 结果 loginId: {}", employeeId, loginId);
                        if (loginId != null && !loginId.toString().equals("-1") && !loginId.toString().startsWith("Default")) {
                            String loginIdStr = loginId.toString();
                            if (loginIdStr.matches("\\d+")) {
                                SysUser user = sysUserMapper.selectById(Long.parseLong(loginIdStr));
                                if (user != null) {
                                    displayName = user.getUsername();
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析提交人姓名失败 for id: {}", employeeId);
                }
                
                dto.setEmployeeName(displayName);
                dto.setCycleInfo(report.getCycleInfo());
                dto.setTotalHours(totalHours);
                dto.setSubmitTime(report.getSubmitTime());
                resultList.add(dto);
            }
            log.info("成功获取待审批列表，共 {} 条数据", resultList.size());
            return resultList;
        } catch (Exception e) {
            log.error("获取待审批列表失败: ", e);
            throw e;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void approveReports(ApproveRequestDto dto, String leaderId) {
        for (String idStr : dto.getReportIds()) {
            Long reportId = Long.valueOf(idStr);
            WeeklyReport report = weeklyReportMapper.selectById(reportId);
            if (report == null || report.getStatus() != WeeklyReport.STATUS_PENDING) {
                throw new BusinessException("周报 " + reportId + " 不在待审状态");
            }
            
            // 改变状态
            report.setStatus(WeeklyReport.STATUS_APPROVED);
            weeklyReportMapper.updateById(report);

            // 存入流水
            ReviewRecord record = new ReviewRecord();
            record.setReportId(reportId);
            record.setReviewerId(leaderId);
            record.setAction(ReviewRecord.ACTION_PASS);
            reviewRecordMapper.insert(record);
        }
        log.info("Leader {} 批量审批通过了 {} 份周报", leaderId, dto.getReportIds().size());
        
        // 后续可异步发布事件去刷新 Redis 大盘缓存
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void rejectReport(RejectRequestDto dto, String leaderId) {
        Long reportId = Long.valueOf(dto.getReportId());
        WeeklyReport report = weeklyReportMapper.selectById(reportId);
        if (report == null || report.getStatus() != WeeklyReport.STATUS_PENDING) {
            throw new BusinessException("该周报不在待审状态，无法驳回");
        }

        // 修改为主单为已驳回
        report.setStatus(WeeklyReport.STATUS_REJECTED);
        weeklyReportMapper.updateById(report);

        // 存入流水
        ReviewRecord record = new ReviewRecord();
        record.setReportId(reportId);
        record.setReviewerId(leaderId);
        record.setAction(ReviewRecord.ACTION_REJECT);
        record.setRejectReason(dto.getReason());
        reviewRecordMapper.insert(record);

        log.info("Leader {} 驳回了周报 {}, 原因: {}", leaderId, reportId, dto.getReason());
        // 后续可接入企业微信发送驳回通知卡片
    }
}
