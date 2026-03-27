package com.weeklyreport.service.strategy.impl;

import com.weeklyreport.dto.OpportunityCheckResultDto;
import com.weeklyreport.exception.BusinessException;
import com.weeklyreport.service.strategy.OpportunityCheckService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 档位①：接规外部 CRM 的实现 (当前作为 Mock 占位使用)
 */
@Slf4j
@Service("crmApiCheckService")
public class CrmApiCheckServiceImpl implements OpportunityCheckService {

    @Override
    // 假设引入了 Sentinel : @SentinelResource(value = "crmApiCheck", fallback = "localFallback")
    public OpportunityCheckResultDto checkOpportunity(String opportunityCode, String employeeId) {
        log.info("采用 [CRM联通模式] 校验商机: {}", opportunityCode);
        
        if (!opportunityCode.matches("^[A-Z0-9_-]+$")) {
            throw BusinessException.invalidOpportunityCode();
        }

        // Mock Http 调用异常情况
        if (opportunityCode.startsWith("ERR_")) {
            throw new BusinessException(404, "CRM系统中不存在该商机号，请确认是否结案或归档");
        }

        // 模拟正常调用返回快照数据
        return OpportunityCheckResultDto.builder()
                .isValid(true)
                .source("CRM")
                .projectName("CRM抓取的同步项目 (" + opportunityCode + ")")
                .customerName("同步抓取客户")
                .stage("实施交付")
                .readonly(true)
                .build();
    }
    
    // public OpportunityCheckResultDto localFallback(String opportunityCode, String employeeId, Throwable ex) { ... 触发降级异步补偿纠偏 ... }
}
