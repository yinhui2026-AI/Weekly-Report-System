package com.weeklyreport.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PendingReportDto {
    private Long reportId;
    private String employeeName;
    private String cycleInfo;
    private BigDecimal totalHours;
    private LocalDateTime submitTime;
}
