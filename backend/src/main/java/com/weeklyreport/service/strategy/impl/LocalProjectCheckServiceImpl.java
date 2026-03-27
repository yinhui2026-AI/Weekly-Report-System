package com.weeklyreport.service.strategy.impl;

import com.weeklyreport.dto.OpportunityCheckResultDto;
import com.weeklyreport.entity.LocalProject;
import com.weeklyreport.exception.BusinessException;
import com.weeklyreport.mapper.LocalProjectMapper;
import com.weeklyreport.service.strategy.OpportunityCheckService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 档位②：手工独立建档模式的实现
 */
@Slf4j
@Service("localProjectCheckService")
@RequiredArgsConstructor
public class LocalProjectCheckServiceImpl implements OpportunityCheckService {

    private final LocalProjectMapper localProjectMapper;

    @Override
    public OpportunityCheckResultDto checkOpportunity(String opportunityCode, String employeeId) {
        log.info("采用 [本地手工模式] 校验商机: {}", opportunityCode);

        // 正则防线校验：必须是大写字母、数字、下划线、短横线
        if (!opportunityCode.matches("^[A-Z0-9_-]+$")) {
            throw BusinessException.invalidOpportunityCode();
        }

        LocalProject project = localProjectMapper.selectById(opportunityCode);
        
        if (project != null) {
            // 已建档，返回只读保护数据
            return OpportunityCheckResultDto.builder()
                    .isValid(true)
                    .source("LOCAL_DB")
                    .projectName(project.getProjectName())
                    .customerName(project.getCustomerName())
                    .stage(project.getStage())
                    .readonly(true)
                    .build();
        } else {
            // 首次填写，挂载"草稿挂档"记录，等周报真正提交时再激活
            LocalProject newDraft = new LocalProject();
            newDraft.setOpportunityCode(opportunityCode);
            newDraft.setProjectName("待补录手工项目 (" + opportunityCode + ")"); // 前端将解除只允许人工输入
            newDraft.setFirstCreatorId(employeeId);
            newDraft.setStatus(LocalProject.STATUS_DRAFT);
            localProjectMapper.insert(newDraft);

            return OpportunityCheckResultDto.builder()
                    .isValid(true)
                    .source("LOCAL_DB")
                    .projectName(null) // 交给前端手工输入
                    .readonly(false)   // 前端解锁项目名称输入框！
                    .build();
        }
    }
}
