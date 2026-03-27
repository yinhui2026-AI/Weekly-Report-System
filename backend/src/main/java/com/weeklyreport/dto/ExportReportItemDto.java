package com.weeklyreport.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ExportReportItemDto {

    @ExcelProperty("工号")
    private String employeeId;

    @ExcelProperty("周期")
    private String cycleInfo;

    @ExcelProperty("商机编号")
    private String opportunityCode;

    @ExcelProperty("工作类型")
    private String workType;

    @ExcelProperty("耗用工时(h)")
    private BigDecimal workHours;

    @ExcelProperty("本周进展")
    private String progressDetail;

    @ExcelProperty("下阶段计划")
    private String nextPlan;

    @ExcelProperty("填报时间")
    private LocalDateTime submitTime;
}
