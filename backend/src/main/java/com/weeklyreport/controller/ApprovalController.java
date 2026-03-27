package com.weeklyreport.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.weeklyreport.common.ApiResult;
import com.weeklyreport.dto.ApproveRequestDto;
import com.weeklyreport.dto.PendingReportDto;
import com.weeklyreport.dto.RejectRequestDto;
import com.weeklyreport.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@SaCheckRole(value = {"LEADER", "ADMIN"}, mode = SaMode.OR)
public class ApprovalController {

    private final ApprovalService approvalService;
    
    /**
     * 获取待审批周报列表
     */
    @GetMapping("/pending")
    public ApiResult<List<PendingReportDto>> getPending() {
        return ApiResult.ok(approvalService.getPendingReports());
    }

    /**
     * 3.5.1 批量通过周报
     */
    @PostMapping("/approve")
    public ApiResult<Void> approve(
            @Valid @RequestBody ApproveRequestDto dto) {
        String leaderId = StpUtil.getLoginIdAsString();
        approvalService.approveReports(dto, leaderId);
        return ApiResult.ok();
    }

    /**
     * 3.5.2 逐条驳回周报
     */
    @PostMapping("/reject")
    public ApiResult<Void> reject(
            @Valid @RequestBody RejectRequestDto dto) {
        String leaderId = StpUtil.getLoginIdAsString();
        approvalService.rejectReport(dto, leaderId);
        return ApiResult.ok();
    }
}
