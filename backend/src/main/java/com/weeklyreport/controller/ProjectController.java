package com.weeklyreport.controller;

import com.weeklyreport.common.ApiResult;
import com.weeklyreport.dto.OpportunityCheckResultDto;
import com.weeklyreport.service.strategy.factory.OpportunityCheckStrategyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final OpportunityCheckStrategyFactory strategyFactory;

    /**
     * 3.1 校验商机合法性（失焦自动触发）
     */
    @PostMapping("/check")
    public ApiResult<OpportunityCheckResultDto> checkOpportunity(
            @RequestBody Map<String, String> body,
            // 假设从 Header Token 取工号，临时写死方便调试
            @RequestHeader(value = "Authorization", defaultValue = "Bearer TEMP_E001") String token) {
        
        String code = body.get("code");
        // 简单模拟从 JWT 解析工号
        String employeeId = token.replace("Bearer ", "");
        
        OpportunityCheckResultDto result = strategyFactory.getService().checkOpportunity(code, employeeId);
        return ApiResult.ok(result);
    }
}
