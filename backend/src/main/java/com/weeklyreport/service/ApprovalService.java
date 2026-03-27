package com.weeklyreport.service;

import com.weeklyreport.dto.ApproveRequestDto;
import com.weeklyreport.dto.PendingReportDto;
import com.weeklyreport.dto.RejectRequestDto;

import java.util.List;

public interface ApprovalService {
    List<PendingReportDto> getPendingReports();
    void approveReports(ApproveRequestDto dto, String leaderId);
    void rejectReport(RejectRequestDto dto, String leaderId);
}
