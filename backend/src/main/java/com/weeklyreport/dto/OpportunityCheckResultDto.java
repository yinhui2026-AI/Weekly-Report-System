package com.weeklyreport.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpportunityCheckResultDto {
    private boolean isValid;
    private String source; // "CRM" 或 "LOCAL_DB"
    private String projectName;
    private String customerName;
    private String stage;
    private boolean readonly;
}
