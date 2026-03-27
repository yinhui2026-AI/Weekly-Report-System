package com.weeklyreport;

import com.weeklyreport.dto.OpportunityCheckResultDto;
import com.weeklyreport.service.strategy.factory.OpportunityCheckStrategyFactory;
import com.weeklyreport.service.strategy.impl.LocalProjectCheckServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class OpportunityCheckStrategyFactoryTest {

    @Autowired
    private OpportunityCheckStrategyFactory factory;

    @Test
    public void testStrategySelection() {
        // 由于 YML 中默认 crm-integration.enabled = false
        // 工厂应返回 LocalProjectCheckServiceImpl
        assertTrue(factory.getService() instanceof LocalProjectCheckServiceImpl, 
            "默认配置下，工厂应该返回 LocalProjectCheckServiceImpl 的实例");
            
        OpportunityCheckResultDto result = factory.getService().checkOpportunity("PROJ_UNIT_TEST", "E001");
        assertTrue(result.isValid());
        assertEquals("LOCAL_DB", result.getSource());
    }
}
