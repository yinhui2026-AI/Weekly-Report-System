package com.weeklyreport.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.weeklyreport.common.ApiResult;
import com.weeklyreport.entity.SysFieldConfig;
import com.weeklyreport.mapper.SysFieldConfigMapper;
import com.weeklyreport.mapper.SysUserMapper;
import com.weeklyreport.mapper.ReportItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 通用配置拉取接口
 */
@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
@SaCheckLogin
public class ConfigLoaderController {

    private final SysFieldConfigMapper sysFieldConfigMapper;
    private final SysUserMapper sysUserMapper;
    private final ReportItemMapper reportItemMapper;

    @GetMapping("/debug/users")
    public ApiResult<Object> getUsers() {
        return ApiResult.ok(sysUserMapper.selectList(null));
    }

    @GetMapping("/debug/items")
    public ApiResult<Object> getItems() {
        return ApiResult.ok(reportItemMapper.selectList(null));
    }

    /**
     * 获取指定页面所有可见的字段配置，供前端渲染
     */
    @GetMapping("/fields/{pagePath}")
    public ApiResult<List<String>> getVisibleFields(@PathVariable String pagePath) {
        List<SysFieldConfig> configs = sysFieldConfigMapper.selectList(
                new LambdaQueryWrapper<SysFieldConfig>()
                        .eq(SysFieldConfig::getPagePath, pagePath)
                        .eq(SysFieldConfig::getIsVisible, 1)
        );
        // 返回仅需展示的 field_key 列表
        List<String> visibleKeys = configs.stream().map(SysFieldConfig::getFieldKey).collect(Collectors.toList());
        return ApiResult.ok(visibleKeys);
    }
}
