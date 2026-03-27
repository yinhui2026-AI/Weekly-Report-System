package com.weeklyreport.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.weeklyreport.common.ApiResult;
import com.weeklyreport.dto.ActiveProjectDto;
import com.weeklyreport.dto.SubmitReportDto;
import com.weeklyreport.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SaCheckLogin
public class ReportController {

    private final ReportService reportService;

    /**
     * 3.2 获取员工活跃商机台账 (支持左侧快速一键续报)
     */
    @GetMapping("/projects/active")
    public ApiResult<List<ActiveProjectDto>> getActiveProjects() {
        String employeeId = StpUtil.getLoginIdAsString();
        return ApiResult.ok(reportService.getActiveProjects(employeeId));
    }

    /**
     * 3.3 查询当前周期草稿详情
     */
    @GetMapping("/reports/{cycleInfo}")
    public ApiResult<Map<String, Object>> getReportDraft(
            @PathVariable String cycleInfo) {
        String employeeId = StpUtil.getLoginIdAsString();
        Map<String, Object> draft = reportService.getDraftByCycle(employeeId, cycleInfo);
        return ApiResult.ok(draft);
    }

    /**
     * 3.4 暂存/正式提交周报
     */
    @PostMapping("/reports/submit")
    public ApiResult<Long> submitReport(
            @Valid @RequestBody SubmitReportDto dto) {
        String employeeId = StpUtil.getLoginIdAsString();
        Long reportId = reportService.submitReport(employeeId, dto);
        return ApiResult.ok(reportId);
    }
}
