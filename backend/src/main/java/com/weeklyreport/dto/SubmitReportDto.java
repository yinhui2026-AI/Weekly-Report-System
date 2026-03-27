package com.weeklyreport.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class SubmitReportDto {

    /** "DRAFT" 或 "SUBMIT" */
    @NotBlank(message = "提交动作不允许为空")
    private String action;

    @NotBlank(message = "周期标识不允许为空")
    private String cycleInfo;

    @Valid
    @NotEmpty(message = "周报明细不允许为空")
    private List<ReportItemDto> items;
}
