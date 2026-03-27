package com.weeklyreport.service.strategy;

import com.weeklyreport.dto.OpportunityCheckResultDto;

/**
 * 商机校验策略接口
 * 双轨架构核心：系统具备两种接轨模式，外部注入切换。
 */
public interface OpportunityCheckService {
    
    /**
     * 校验商机合法性并返回快照数据
     * @param opportunityCode 前端提交的商机编号 ([A-Z0-9_-]+)
     * @param employeeId 操作人工号（由于记录首次建档需要）
     * @return 校验结果及用于回显的工程名
     */
    OpportunityCheckResultDto checkOpportunity(String opportunityCode, String employeeId);
}
