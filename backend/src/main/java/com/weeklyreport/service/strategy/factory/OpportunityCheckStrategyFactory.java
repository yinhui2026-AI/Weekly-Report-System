package com.weeklyreport.service.strategy.factory;

import com.weeklyreport.service.strategy.OpportunityCheckService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 双轨策略分发工厂。
 * 屏蔽调用方的判断，利用 ApplicationContext 根据 YML 中的开关动态分发对应的 Bean 实现。
 * 若 Nacos 介入更新了 enable 属性，@Value 或者 @RefreshScope 将热捕获，达成热切。
 */
@Component
public class OpportunityCheckStrategyFactory {

    private final ApplicationContext context;

    @Value("${system.crm-integration.enabled:false}")
    private boolean crmEnabled;

    public OpportunityCheckStrategyFactory(ApplicationContext context) {
        this.context = context;
    }

    public OpportunityCheckService getService() {
        if (crmEnabled) {
            return context.getBean("crmApiCheckService", OpportunityCheckService.class);
        } else {
            return context.getBean("localProjectCheckService", OpportunityCheckService.class);
        }
    }
}
