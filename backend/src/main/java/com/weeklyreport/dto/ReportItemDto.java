package com.weeklyreport.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ReportItemDto {

    /** 若为更新已有明细，传 itemId；新增则为 null */
    private Long itemId;

    @NotBlank(message = "商机编号不能为空")
    private String opportunityCode;

    // 非 CRM 模式下允许前端传项目名称
    private String projectName;

    @NotBlank(message = "工作类型不能为空")
    private String workType;

    @NotNull(message = "工时不能为空")
    @DecimalMin(value = "0.5", message = "单条工时最少为 0.5")
    private BigDecimal workHours;

    @NotBlank(message = "本周进展不能为空")
    @Size(min = 15, message = "进展描绘不少于 15 字")
    private String progressDetail;

    private String nextPlan;
}
