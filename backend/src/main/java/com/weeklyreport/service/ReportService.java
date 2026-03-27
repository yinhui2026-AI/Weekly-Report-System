package com.weeklyreport.service;

import com.weeklyreport.dto.ActiveProjectDto;
import com.weeklyreport.dto.SubmitReportDto;
import java.util.List;
import java.util.Map;

public interface ReportService {

    /**
     * 获取员工当年活跃商机列表
     */
    List<ActiveProjectDto> getActiveProjects(String employeeId);

    /**
     * 获取指定周期的草稿详情
     */
    Map<String, Object> getDraftByCycle(String employeeId, String cycleInfo);

    /**
     * 暂存草稿 / 提交周报
     */
    Long submitReport(String employeeId, SubmitReportDto dto);
}
