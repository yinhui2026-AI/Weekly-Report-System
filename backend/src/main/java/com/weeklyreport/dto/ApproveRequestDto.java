package com.weeklyreport.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class ApproveRequestDto {
    @NotEmpty(message = "请至少选择一条周报")
    private List<String> reportIds; // Note: using String array in frontend to avoid BigInt JS issue
}
