package com.weeklyreport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RejectRequestDto {
    @NotNull(message = "周报ID不能为空")
    private String reportId;

    @NotBlank(message = "驳回原因不能为空")
    private String reason;
}
