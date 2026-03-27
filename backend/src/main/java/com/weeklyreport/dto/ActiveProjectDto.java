package com.weeklyreport.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ActiveProjectDto {
    private String opportunityCode;
    private String projectName;
    private String customerName;
    private String lastProgressDetail;
    private String lastNextPlan;
}
